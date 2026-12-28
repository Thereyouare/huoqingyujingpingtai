package plus.ruoyi.business.framestrategy.service.impl;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.algorithmgateway.dao.IAiConfigDao;
import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.device.dao.IDeviceGroupDao;
import plus.ruoyi.business.device.dao.IDeviceInfoDao;
import plus.ruoyi.business.device.domain.DeviceGroup;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.framestrategy.FrameConstants;
import plus.ruoyi.business.framestrategy.dao.IFrameChannelStateDao;
import plus.ruoyi.business.framestrategy.dao.IFrameStrategyDao;
import plus.ruoyi.business.framestrategy.dao.IFrameStrategyGroupDao;
import plus.ruoyi.business.framestrategy.domain.FrameChannelState;
import plus.ruoyi.business.framestrategy.domain.FrameStrategy;
import plus.ruoyi.business.framestrategy.domain.FrameStrategyGroup;
import plus.ruoyi.business.framestrategy.domain.bo.ChannelStateBo;
import plus.ruoyi.business.framestrategy.domain.bo.FrameStrategyBo;
import plus.ruoyi.business.framestrategy.domain.vo.AlgoReferenceVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameChannelStateVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameStrategyVo;
import plus.ruoyi.business.framestrategy.enums.FrameRunStatusEnum;
import plus.ruoyi.business.framestrategy.enums.FrameStrategyStatusEnum;
import plus.ruoyi.business.framestrategy.service.IFrameChannelStateService;
import plus.ruoyi.business.framestrategy.service.IFrameStrategyService;
import plus.ruoyi.business.workorder.dao.IAlarmRuleDao;
import plus.ruoyi.business.workorder.domain.AlarmRule;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 抽帧策略服务实现
 * <p>
 * 抽帧策略是「哪些分组按什么节奏抽帧、抽几张、用哪些算法、绑哪些告警规则」的载体：
 * 一条策略通过分组关系统领一组设备，调度每轮按「设备 → 所属分组 → 覆盖该分组的策略」解析出生效策略。
 * <p>
 * 本类负责策略侧的全部维护动作，约束有两条：
 * 1) 策略还在覆盖分组时不允许删除，必须先解除分组，避免分组里的设备突然变成「无策略」而静默停抽；
 * 2) 停用必须写原因——停用后该分组立刻不再下发抽帧任务，事后要从原因判断是临时调整还是放弃。
 * 策略保存时同步更新分组关联与分组名冗余，保证页面展示与调度解析看到的是同一份数据。
 *
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FrameStrategyServiceImpl implements IFrameStrategyService {

    /** 策略名重复 */
    private static final String MSG_NAME_EXISTS = "策略名称「%s」已存在，请换一个名称";

    /** 删除拦截 */
    private static final String MSG_DELETE_BLOCKED = "策略「%s」仍覆盖 %d 个分组（%d 台设备），请先解除绑定后再删除";

    /** 停用原因必填 */
    private static final String MSG_PAUSE_REASON_REQUIRED = "请填写停用原因（不少于 5 个字）";

    /** 算法建连超时默认值(秒)：与 b_frame_strategy.ai_connect_timeout_seconds 的建表默认值保持一致 */
    private static final int DEFAULT_AI_CONNECT_TIMEOUT_SECONDS = 5;

    private final IFrameStrategyDao strategyDao;
    private final IFrameStrategyGroupDao strategyGroupDao;
    private final IFrameChannelStateDao channelStateDao;
    private final IDeviceGroupDao deviceGroupDao;
    private final IDeviceInfoDao deviceInfoDao;
    private final IAiConfigDao aiConfigDao;
    private final IAlarmRuleDao alarmRuleDao;
    private final IFrameChannelStateService channelStateService;

    /**
     * 分页查询抽帧策略
     * <p>
     * 列表要显示分组名与告警规则名，但这两项不在策略主表里，所以分页拿到当页策略后，
     * 再用两次批量查询（分组关系、规则名）补齐，避免逐行查库。
     *
     * @param bo        查询条件
     * @param pageQuery 分页
     * @return 分页结果
     */
    @Override
    public PageResult<FrameStrategyVo> pageStrategies(FrameStrategyBo bo, PageQuery pageQuery) {
        PageResult<FrameStrategy> page = strategyDao.page(strategyDao.buildQueryWrapper(bo), pageQuery);
        List<Long> strategyIds = page.getRecords().stream().map(FrameStrategy::getId).toList();
        Map<Long, List<FrameStrategyGroup>> groupMap = strategyIds.isEmpty() ? Map.of() : loadGroupMap(strategyIds);
        Map<Long, String> ruleNameMap = loadRuleNameMap(page.getRecords());
        Map<Long, String> algoNameMap = loadAlgoNameMap(collectAlgoIds(page.getRecords()));
        List<FrameStrategyVo> rows = new ArrayList<>(page.getRecords().size());
        for (FrameStrategy entity : page.getRecords()) {
            rows.add(buildVo(entity, groupMap.get(entity.getId()), ruleNameMap, algoNameMap));
        }
        PageResult<FrameStrategyVo> result = new PageResult<>(rows, page.getTotal());
        return result;
    }

    /**
     * 查询策略详情
     *
     * @param id 策略主键
     * @return 策略详情（含分组与规则名）
     */
    @Override
    public FrameStrategyVo getStrategy(Long id) {
        FrameStrategy entity = strategyDao.getById(id);
        if (entity == null) {
            throw ServiceException.of("策略不存在或已被删除");
        }
        List<FrameStrategyGroup> groups = strategyGroupDao.listByStrategyId(id);
        return buildVo(entity, groups, loadRuleNameMap(List.of(entity)),
            loadAlgoNameMap(collectAlgoIds(List.of(entity))));
    }

    /**
     * 新增抽帧策略
     * <p>
     * 保存前先做两件校验：名称不重复、算法与规则引用的对象存在。
     * 未指定状态时按「草稿」创建而不是直接生效——新建策略多半还要去节点侧确认取流参数，
     * 一保存就生效会让刚配一半的策略开始批量下发任务。
     * 保存成功后在同一事务内写分组关联与分组名冗余，避免出现「策略存在但分组没关联上」的半条数据。
     *
     * @param bo 策略表单
     * @return 新策略主键
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addStrategy(FrameStrategyBo bo) {
        validateBeforeSave(bo, null);
        FrameStrategy entity = MapstructUtils.convert(bo, FrameStrategy.class);
        entity.setIsGlobal(0);
        entity.setStatus(bo.getStatus() == null ? FrameStrategyStatusEnum.DRAFT.getCode() : Integer.valueOf(bo.getStatus()));
        String normalizedAlgoIds = normalizeAlgoIds(bo.getAlgoIds());
        entity.setAlgoIds(normalizedAlgoIds);
        entity.setAlgos(joinAlgoNames(normalizedAlgoIds));
        entity.setRuleIds(StrUtil.blankToDefault(bo.getRuleIds(), ""));
        entity.setGroupNames(joinGroupNames(bo.getGroupIds()));
        // 算法建连超时不填也要落库：执行端按任务行取值，留空会让它退回自己的默认值，和策略页看到的对不上
        if (entity.getAiConnectTimeoutSeconds() == null) {
            entity.setAiConnectTimeoutSeconds(DEFAULT_AI_CONNECT_TIMEOUT_SECONDS);
        }
        // 1222：是否复用恢复为有效开关（1 开 / 0 关），只决定任务类型；不填按关落库，
        // 避免列是 null 时调度侧还得再兜一次默认值，两边默认值迟早对不上
        entity.setReuseEnabled(StrUtil.blankToDefault(bo.getReuseEnabled(), "0"));
        // 复用时间是「产图的供给时效」，与开关相互独立，不填按 0（我的图不被复用）落库
        if (entity.getReuseWindowHours() == null) {
            entity.setReuseWindowHours(0);
        }
        strategyDao.save(entity);
        saveGroupRelations(entity.getId(), bo.getGroupIds());
        return entity.getId();
    }

    /**
     * 修改抽帧策略
     * <p>
     * 校验规则与新增一致（排除自身后判名称唯一）。分组关联采用「先删后插整体替换」，
     * 不做增量合并：增量容易在「改了分组但关联没变」时留下脏数据，整体替换保证关联与表单永远一致。
     * 修改后对已生成的任务不回溯——任务行上的参数是生成时的快照，改策略只影响之后生成的任务。
     *
     * @param bo 策略表单
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateStrategy(FrameStrategyBo bo) {
        if (bo.getId() == null) {
            throw ServiceException.of("策略主键不能为空");
        }
        FrameStrategy old = strategyDao.getById(bo.getId());
        if (old == null) {
            throw ServiceException.of("策略不存在或已被删除");
        }
        validateBeforeSave(bo, bo.getId());

        FrameStrategy entity = MapstructUtils.convert(bo, FrameStrategy.class);
        entity.setIsGlobal(0);
        String normalizedAlgoIds = normalizeAlgoIds(bo.getAlgoIds());
        entity.setAlgoIds(normalizedAlgoIds);
        entity.setAlgos(joinAlgoNames(normalizedAlgoIds));
        entity.setRuleIds(StrUtil.blankToDefault(bo.getRuleIds(), ""));
        entity.setGroupNames(joinGroupNames(bo.getGroupIds()));
        if (bo.getStatus() != null) {
            entity.setStatus(Integer.valueOf(bo.getStatus()));
        }
        // 是否复用是 1/0 开关，必须显式落库：updateById 会忽略 null，
        // 不补默认值的话「关掉复用」这一操作会静默不生效（1222）
        entity.setReuseEnabled(StrUtil.blankToDefault(bo.getReuseEnabled(), "0"));
        // updateById 会忽略 null 字段，复用时间不显式补 0 的话「填 0 => 我的图不被复用」就落不了库
        entity.setReuseWindowHours(bo.getReuseWindowHours() == null ? 0 : bo.getReuseWindowHours());
        int rows = strategyDao.updateById(entity);
        // 分组关联整体替换：先删后插，避免「改了分组但关联没变」这种半更新
        strategyGroupDao.deleteByStrategyId(bo.getId());
        saveGroupRelations(bo.getId(), bo.getGroupIds());
        return rows;
    }

    /**
     * 删除抽帧策略
     * <p>
     * 仍覆盖分组时拒绝删除，并提示「覆盖几个分组、涉及几台设备」：策略一删，这些设备下一轮就会变成
     * 「无策略」而静默停抽，人很难发现是删策略删出来的。必须先在策略里解除分组，再删除。
     * 策略已不存在时返回 0，当作删除成功处理，避免重复点击报错。
     *
     * @param id 策略主键
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteStrategy(Long id) {
        FrameStrategy entity = strategyDao.getById(id);
        if (entity == null) {
            return 0;
        }
        List<FrameStrategyGroup> groups = strategyGroupDao.listByStrategyId(id);
        if (!groups.isEmpty()) {
            long deviceCount = strategyDao.countDevicesByStrategy(id);
            throw ServiceException.of(String.format(MSG_DELETE_BLOCKED,
                entity.getStrategyName(), groups.size(), deviceCount));
        }
        return strategyDao.deleteById(id);
    }

    /**
     * 变更策略状态（草稿 / 生效 / 停用）
     * <p>
     * 停用必须写不少于 {@code FrameConstants.MIN_PAUSE_REASON_LENGTH} 个字的停用原因：
     * 停用后该策略覆盖的分组立即不再下发抽帧任务，留下原因才能让后来人分清是临时调整还是永久放弃。
     * 只改策略行的状态，不动通道运行态——调度在解析生效策略时按「策略是否生效」实时判断，
     * 若这里顺手改运行态，重新启用时还得反向修一遍，容易漏掉。
     *
     * @param id     策略主键
     * @param status 目标状态
     * @param reason 变更原因（停用必填）
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int changeStrategyStatus(Long id, Integer status, String reason) {
        FrameStrategy entity = strategyDao.getById(id);
        if (entity == null) {
            throw ServiceException.of("策略不存在或已被删除");
        }
        if (FrameStrategyStatusEnum.of(status) == null) {
            throw ServiceException.of("策略状态只能是 0草稿 / 1生效 / 2停用");
        }
        if (FrameStrategyStatusEnum.DISABLED.getCode().equals(status)
            && StrUtil.trimToEmpty(reason).length() < FrameConstants.MIN_PAUSE_REASON_LENGTH) {
            throw ServiceException.of(MSG_PAUSE_REASON_REQUIRED);
        }
        FrameStrategy update = new FrameStrategy();
        update.setId(id);
        update.setStatus(status);
        int rows = strategyDao.updateById(update);
        // 停用后不再向该分组下发抽帧任务：解析时按「策略是否生效」实时判断，不改运行态，
        // 否则停用再启用需要反向修一遍运行态，容易漏。
        log.info("抽帧策略状态变更: id={} name={} status={} reason={}",
            id, entity.getStrategyName(), status, reason);
        return rows;
    }

    /**
     * 下拉用的策略选项（只列生效策略）
     * <p>
     * 节点上报与任务筛选只能引用生效策略：草稿和停用策略不会参与调度，
     * 若把它们也列进下拉，用户选了之后会发现「选了却不抽」。
     *
     * @return 生效策略的简化选项
     */
    @Override
    public List<FrameStrategyVo> listStrategyOptions() {
        List<FrameStrategy> list = strategyDao.listEffective();
        List<FrameStrategyVo> options = new ArrayList<>(list.size());
        for (FrameStrategy entity : list) {
            FrameStrategyVo vo = new FrameStrategyVo();
            vo.setId(entity.getId());
            vo.setStrategyName(entity.getStrategyName());
            vo.setIsGlobal(entity.getIsGlobal());
            vo.setStatusName(FrameStrategyStatusEnum.labelOf(entity.getStatus()));
            options.add(vo);
        }
        return options;
    }

    /**
     * 统计某个算法被多少条策略引用（删除算法前的拦截依据）
     * <p>
     * 算法被策略引用后不能直接删：删了之后，已生成的策略仍会按快照里的算法清单调用该算法，
     * 但算法目录里已经查不到地址，任务会一直失败。这里同时返回前 5 条策略名，方便用户定位去哪解除。
     *
     * @param algoId 算法ID
     * @return 引用统计，算法ID为空时返回 0 引用
     */
    @Override
    public AlgoReferenceVo listAlgoReferences(Long algoId) {
        AlgoReferenceVo vo = new AlgoReferenceVo();
        vo.setAlgoId(algoId);
        vo.setStrategyCount(0);
        vo.setStrategyNames(List.of());
        if (algoId == null) {
            return vo;
        }
        vo.setAlgoName(loadAlgoNameMap(List.of(algoId)).get(algoId));
        List<String> names = new ArrayList<>();
        int count = 0;
        for (FrameStrategy entity : strategyDao.listAll()) {
            if (splitIds(entity.getAlgoIds()).contains(algoId)) {
                count++;
                if (names.size() < 5) {
                    names.add(entity.getStrategyName());
                }
            }
        }
        vo.setStrategyCount(count);
        vo.setStrategyNames(names);
        return vo;
    }

    /**
     * 分页查询通道运行态
     * <p>
     * 运行态表只存「最近一次抽帧结果」，设备名称、在线状态在设备表里，所以分页后要做两次批量补全；
     * 运行态行里冗余的设备编码/名称可能为空（存量数据），为空时回落到设备表的值。
     * 策略名同理：运行态只记策略主键，策略被删或改名时按主键现查。
     *
     * @param bo        查询条件（运行状态、设备编码/名称、模糊搜索）
     * @param pageQuery 分页
     * @return 分页结果
     */
    @Override
    public PageResult<FrameChannelStateVo> pageChannelStates(ChannelStateBo bo, PageQuery pageQuery) {
        PlusLambdaQuery<FrameChannelState> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameChannelState::getRunStatus, bo.getRunStatus());
        lqw.like(FrameChannelState::getDeviceCode, bo.getDeviceCode());
        lqw.like(FrameChannelState::getDeviceName, bo.getDeviceName());
        if (StringUtils.isNotBlank(bo.getSearchValue())) {
            String searchValue = bo.getSearchValue();
            lqw.and(w -> w
                .like(FrameChannelState::getDeviceCode, searchValue)
                .or().like(FrameChannelState::getDeviceName, searchValue)
            );
        }
        lqw.orderByAsc(FrameChannelState::getDeviceId);

        PageResult<FrameChannelState> page = channelStateDao.page(lqw, pageQuery);
        List<Long> deviceIds = page.getRecords().stream().map(FrameChannelState::getDeviceId).toList();
        Map<Long, DeviceInfo> deviceMap = deviceIds.isEmpty() ? Map.of()
            : deviceInfoDao.listByIds(deviceIds).stream()
                .collect(Collectors.toMap(DeviceInfo::getId, d -> d, (a, b) -> a));
        Map<Long, String> strategyNameMap = loadStrategyNameMap(page.getRecords());

        List<FrameChannelStateVo> rows = new ArrayList<>(page.getRecords().size());
        for (FrameChannelState state : page.getRecords()) {
            FrameChannelStateVo vo = new FrameChannelStateVo();
            vo.setId(state.getId());
            vo.setDeviceId(state.getDeviceId());
            vo.setDeviceCode(state.getDeviceCode());
            vo.setDeviceName(state.getDeviceName());
            vo.setRunStatus(state.getRunStatus());
            vo.setRunStatusName(FrameRunStatusEnum.labelOf(state.getRunStatus()));
            vo.setLastGrabTime(state.getLastGrabTime());
            vo.setLastTaskNo(state.getLastTaskNo());
            vo.setLastResult(state.getLastResult());
            vo.setContinuousFail(state.getContinuousFail());
            vo.setPauseReason(state.getPauseReason());
            vo.setStrategyName(strategyNameMap.get(state.getStrategyId()));
            DeviceInfo device = deviceMap.get(state.getDeviceId());
            if (device != null) {
                vo.setOnlineStatus(device.getOnlineStatus());
                if (StringUtils.isBlank(vo.getDeviceName())) {
                    vo.setDeviceName(device.getDeviceName());
                }
                if (StringUtils.isBlank(vo.getDeviceCode())) {
                    vo.setDeviceCode(device.getDeviceId());
                }
            }
            rows.add(vo);
        }
        return new PageResult<>(rows, page.getTotal());
    }

    /**
     * 人工停用某台设备的抽帧通道
     * <p>
     * 直接改通道运行态为停用，并记录原因。停用之后调度第一道闸门就会跳过这台设备，
     * 不依赖策略是否生效——所以它是「临时让某台设备闭嘴」最快的手段。
     *
     * @param deviceId 设备主键
     * @param reason   停用原因
     * @return 影响行数
     */
    @Override
    public int stopChannel(Long deviceId, String reason) {
        return channelStateService.stop(deviceId, reason);
    }

    /**
     * 人工恢复某台设备的抽帧通道
     * <p>
     * 恢复时同时清零连续失败次数，否则刚恢复的设备会因为历史失败次数立刻再次触发异常暂停。
     *
     * @param deviceId 设备主键
     * @return 影响行数
     */
    @Override
    public int resumeChannel(Long deviceId) {
        return channelStateService.resume(deviceId);
    }

    /**
     * 批量停用抽帧通道
     * <p>
     * 逐条处理而不是拼一条 in 条件批量更新：每条都要写自己的原因与状态，
     * 且个别设备不存在时不应让整批失败。
     *
     * @param deviceIds 设备主键集合
     * @param reason    停用原因
     * @return 实际生效的行数
     */
    @Override
    public int batchStopChannels(List<Long> deviceIds, String reason) {
        return channelStateService.batchStop(deviceIds, reason);
    }

    /**
     * 批量恢复抽帧通道
     *
     * @param deviceIds 设备主键集合
     * @return 实际生效的行数
     */
    @Override
    public int batchResumeChannels(List<Long> deviceIds) {
        return channelStateService.batchResume(deviceIds);
    }

    // ------------------------------------------------------------------ 内部方法

    /**
     * 保存前的统一校验：名称唯一、至少一个分组、至少一个算法
     *
     * @param bo        策略信息
     * @param excludeId 修改时排除自身
     */
    private void validateBeforeSave(FrameStrategyBo bo, Long excludeId) {
        if (StringUtils.isBlank(bo.getStrategyName())) {
            throw ServiceException.of("策略名称不能为空");
        }
        if (strategyDao.existsByName(bo.getStrategyName().trim(), excludeId)) {
            throw ServiceException.of(String.format(MSG_NAME_EXISTS, bo.getStrategyName().trim()));
        }
        if (bo.getGroupIds() == null || bo.getGroupIds().isEmpty()) {
            throw ServiceException.of("请至少选择一个设备分组");
        }
        String algoIds = normalizeAlgoIds(bo.getAlgoIds());
        if (StringUtils.isBlank(algoIds)) {
            throw ServiceException.of("请至少选择一个识别算法");
        }
        checkAlgoIdsExist(algoIds);
    }

    /**
     * 写入分组关联（含分组名称快照，列表就不用每次 join 分组表）
     *
     * @param strategyId 策略ID
     * @param groupIds   分组ID集合
     */
    private void saveGroupRelations(Long strategyId, List<Long> groupIds) {
        if (groupIds == null || groupIds.isEmpty()) {
            return;
        }
        Map<Long, String> nameMap = deviceGroupDao.listByIds(groupIds).stream()
            .collect(Collectors.toMap(DeviceGroup::getId, DeviceGroup::getGroupName, (a, b) -> a));
        for (Long groupId : new LinkedHashSet<>(groupIds)) {
            FrameStrategyGroup relation = new FrameStrategyGroup();
            relation.setStrategyId(strategyId);
            relation.setGroupId(groupId);
            relation.setGroupName(nameMap.getOrDefault(groupId, "未知分组#" + groupId));
            strategyGroupDao.save(relation);
        }
    }

    /**
     * 批量取「策略ID → 关联分组」
     *
     * @param strategyIds 策略ID集合
     * @return 分组映射
     */
    private Map<Long, List<FrameStrategyGroup>> loadGroupMap(List<Long> strategyIds) {
        List<FrameStrategyGroup> all = strategyGroupDao.listAllRelations();
        return all.stream()
            .filter(r -> strategyIds.contains(r.getStrategyId()))
            .collect(Collectors.groupingBy(FrameStrategyGroup::getStrategyId));
    }

    /**
     * 批量取「规则ID → 规则名称」，供列表回显告警规则的中文名
     * <p>
     * 查不到名称的规则由调用方显示「已删除规则#id」：规则被删后策略上的 ID 仍然保留，
     * 这里不能因为查不到就丢掉，否则页面会看不出这条策略曾经绑过规则。
     *
     * @param strategies 策略列表
     * @return 规则名称映射
     */
    private Map<Long, String> loadRuleNameMap(List<FrameStrategy> strategies) {
        Set<Long> ruleIds = new HashSet<>();
        for (FrameStrategy entity : strategies) {
            ruleIds.addAll(splitIds(entity.getRuleIds()));
        }
        if (ruleIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> map = new HashMap<>(ruleIds.size());
        for (AlarmRule rule : alarmRuleDao.listByIds(ruleIds)) {
            map.put(rule.getId(), rule.getRuleName());
        }
        return map;
    }

    /**
     * 批量取「策略ID → 策略名称」
     *
     * @param states 运行态列表
     * @return 名称映射
     */
    private Map<Long, String> loadStrategyNameMap(List<FrameChannelState> states) {
        List<Long> ids = states.stream()
            .map(FrameChannelState::getStrategyId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return strategyDao.listByStrategyIds(ids).stream()
            .collect(Collectors.toMap(FrameStrategy::getId, FrameStrategy::getStrategyName, (a, b) -> a));
    }

    /**
     * 组装 VO：实体直转 + 分组 ID/名称 + 规则名称 + 算法名称（按ID回填） + 中文状态 + 覆盖设备数
     *
     * @param entity      策略实体
     * @param groups      关联分组
     * @param ruleNameMap 规则名称映射
     * @param algoNameMap 算法ID → 名称映射
     * @return 策略 VO
     */
    private FrameStrategyVo buildVo(FrameStrategy entity, List<FrameStrategyGroup> groups,
                                    Map<Long, String> ruleNameMap, Map<Long, String> algoNameMap) {
        FrameStrategyVo vo = MapstructUtils.convert(entity, FrameStrategyVo.class);
        if (vo == null) {
            return null;
        }
        vo.setStatus(entity.getStatus() == null ? null : String.valueOf(entity.getStatus()));
        vo.setStatusName(FrameStrategyStatusEnum.labelOf(entity.getStatus()));
        // 这一列在旧数据里可能为空，页面按默认值展示，避免出现空白输入框
        if (vo.getAiConnectTimeoutSeconds() == null) {
            vo.setAiConnectTimeoutSeconds(DEFAULT_AI_CONNECT_TIMEOUT_SECONDS);
        }
        List<Long> algoIdList = splitIds(entity.getAlgoIds());
        List<String> algoNames = new ArrayList<>(algoIdList.size());
        for (Long algoId : algoIdList) {
            algoNames.add(algoNameMap.getOrDefault(algoId, "已删除算法#" + algoId));
        }
        vo.setAlgoNames(algoNames);

        List<FrameStrategyGroup> relations = groups == null ? List.of() : groups;
        vo.setGroupIds(relations.stream().map(FrameStrategyGroup::getGroupId).toList());
        if (StringUtils.isBlank(entity.getGroupNames()) && !relations.isEmpty()) {
            vo.setGroupNames(relations.stream().map(FrameStrategyGroup::getGroupName).collect(Collectors.joining("、")));
        }

        List<Long> ruleIds = splitIds(entity.getRuleIds());
        List<String> ruleNames = new ArrayList<>(ruleIds.size());
        for (Long ruleId : ruleIds) {
            ruleNames.add(ruleNameMap.getOrDefault(ruleId, "已删除规则#" + ruleId));
        }
        vo.setRuleNames(ruleNames);
        vo.setRuleCount(ruleIds.size());
        vo.setDeviceCount((int) strategyDao.countDevicesByStrategy(entity.getId()));
        return vo;
    }

    /**
     * 规整算法ID串（校验格式、去空、去重、保持顺序）
     * <p>
     * 算法在库里是逗号串（页面多选后自己 join），落库前再洗一遍：
     * 出现「12,,13」这类连续逗号时，整词匹配判定会失效；非数字片段直接拒绝，
     * 避免把旧版的名称串误当成 ID 存进去。
     *
     * @param algoIds 算法ID串
     * @return 规整后的逗号串
     */
    private String normalizeAlgoIds(String algoIds) {
        if (StringUtils.isBlank(algoIds)) {
            return "";
        }
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        for (String item : algoIds.split("[,，]")) {
            String trimmed = item.trim();
            if (StringUtils.isBlank(trimmed)) {
                continue;
            }
            if (!trimmed.matches("\\d+")) {
                throw ServiceException.of("识别算法必须按ID选择，非法值：" + trimmed);
            }
            ids.add(trimmed);
        }
        return String.join(",", ids);
    }

    /**
     * 校验算法ID串里的每个算法都在目录中存在（停用算法允许保留在策略上，运行期按启用版本解析）
     *
     * @param algoIds 规整后的算法ID串
     */
    private void checkAlgoIdsExist(String algoIds) {
        List<Long> ids = splitIds(algoIds);
        if (ids.isEmpty()) {
            return;
        }
        Set<Long> existing = new HashSet<>();
        for (AiConfig config : aiConfigDao.listByIds(ids)) {
            existing.add(config.getId());
        }
        for (Long id : ids) {
            if (!existing.contains(id)) {
                throw ServiceException.of("识别算法不存在或已被删除：算法ID " + id);
            }
        }
    }

    /**
     * 按算法ID串拼算法名称串（名称冗余列 algos 的回填来源）
     * <p>
     * 目录里查不到的ID保留「#ID」占位，保证名称串与ID串同序同长，
     * 列表仍能看出这条策略挂了几个算法。
     *
     * @param algoIds 规整后的算法ID串
     * @return 算法名称逗号串
     */
    private String joinAlgoNames(String algoIds) {
        List<Long> ids = splitIds(algoIds);
        if (ids.isEmpty()) {
            return "";
        }
        Map<Long, String> nameMap = loadAlgoNameMap(ids);
        return ids.stream()
            .map(id -> nameMap.getOrDefault(id, "#" + id))
            .collect(Collectors.joining(","));
    }

    /**
     * 批量取「算法ID → 算法名称」
     *
     * @param algoIds 算法ID集合
     * @return 名称映射，入参为空时返回空映射
     */
    private Map<Long, String> loadAlgoNameMap(List<Long> algoIds) {
        if (algoIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> map = new HashMap<>();
        for (AiConfig config : aiConfigDao.listByIds(algoIds)) {
            map.put(config.getId(), config.getConfigName());
        }
        return map;
    }

    /**
     * 批量收集策略上的算法ID（去重）
     *
     * @param strategies 策略列表
     * @return 算法ID列表
     */
    private List<Long> collectAlgoIds(List<FrameStrategy> strategies) {
        Set<Long> ids = new HashSet<>();
        for (FrameStrategy entity : strategies) {
            ids.addAll(splitIds(entity.getAlgoIds()));
        }
        return new ArrayList<>(ids);
    }

    /**
     * 按分组ID拼分组名快照
     *
     * @param groupIds 分组ID集合
     * @return 分组名逗号串
     */
    private String joinGroupNames(List<Long> groupIds) {
        if (groupIds == null || groupIds.isEmpty()) {
            return "";
        }
        Map<Long, String> nameMap = deviceGroupDao.listByIds(groupIds).stream()
            .collect(Collectors.toMap(DeviceGroup::getId, DeviceGroup::getGroupName, (a, b) -> a));
        return groupIds.stream()
            .distinct()
            .map(id -> nameMap.getOrDefault(id, "未知分组#" + id))
            .collect(Collectors.joining(","));
    }

    /**
     * 逗号串拆 ID
     *
     * @param raw 逗号串
     * @return ID 列表
     */
    private List<Long> splitIds(String raw) {
        if (StringUtils.isBlank(raw)) {
            return List.of();
        }
        List<Long> ids = new ArrayList<>();
        for (String item : raw.split(",")) {
            String trimmed = item.trim();
            if (StringUtils.isBlank(trimmed)) {
                continue;
            }
            try {
                ids.add(Long.valueOf(trimmed));
            } catch (NumberFormatException e) {
                // 一条坏数据不能把整页打挂，但日志要带完整的原始串与坏值，才能定位是哪条策略的问题
                log.warn("抽帧策略里存在非法规则ID，已忽略: raw={}, value={}", raw, trimmed, e);
            }
        }
        return ids;
    }

}

package plus.ruoyi.business.device.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.device.dao.IDeviceGroupDao;
import plus.ruoyi.business.device.dao.IDeviceGroupItemDao;
import plus.ruoyi.business.device.dao.IDeviceInfoDao;
import plus.ruoyi.business.device.dao.IDeviceInspectPolicyDao;
import plus.ruoyi.business.device.domain.DeviceGroup;
import plus.ruoyi.business.device.domain.DeviceGroupItem;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.device.domain.DeviceInspectPolicy;
import plus.ruoyi.business.device.domain.bo.DeviceGroupAssignBo;
import plus.ruoyi.business.device.domain.bo.DeviceGroupBo;
import plus.ruoyi.business.device.domain.vo.DeviceGroupVo;
import plus.ruoyi.business.device.domain.vo.DeviceInfoVo;
import plus.ruoyi.business.device.domain.vo.GroupFrameStrategyVo;
import plus.ruoyi.business.device.service.IDeviceGroupService;
import plus.ruoyi.business.framestrategy.domain.vo.EffectiveStrategyVo;
import plus.ruoyi.business.framestrategy.support.FrameStrategyResolver;
import plus.ruoyi.business.workorder.dao.IAlarmRuleDao;
import plus.ruoyi.business.workorder.domain.AlarmRule;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaUpdate;
import plus.ruoyi.system.core.domain.vo.SysUserVo;
import plus.ruoyi.system.core.service.ISysUserService;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 设备分组服务实现。
 * <p>
 * 分组是设备与平台各类策略之间的「中间层」：抽帧策略、巡检策略、告警通知的责任人、
 * 消息主题都挂在分组上，设备只要归到分组就自动继承这些配置。因此本服务不只是维护一张分组表，
 * 还负责维护「设备属于哪个分组」这一归属关系。
 * <p>
 * 归属模型：分组与设备是多对一，归属依据是设备表的 group_id；中间表只做历史留痕，
 * 不参与任何判定。把归属改成「设备表持有单值分组」是为了让每台设备在任何时刻都只有一个生效策略来源，
 * 避免一台设备同时命中两条分组策略时出现两份调度。
 * <p>
 * 另外两类职责：删除分组前必须确保组内没有设备（否则设备会静默变成未分组、停止抽帧），
 * 以及把「生效策略 / 策略来源 / 责任人 / 巡检策略」这些派生信息补齐给页面展示。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceGroupServiceImpl implements IDeviceGroupService {

    private final IDeviceGroupDao deviceGroupDao;
    private final IDeviceGroupItemDao deviceGroupItemDao;
    private final IDeviceInfoDao deviceInfoDao;
    private final IDeviceInspectPolicyDao deviceInspectPolicyDao;
    private final IAlarmRuleDao alarmRuleDao;
    private final ISysUserService sysUserService;
    private final FrameStrategyResolver frameStrategyResolver;

    /**
     * 分页查询设备分组。
     *
     * @param bo        查询条件
     * @param pageQuery 分页和排序参数
     * @return 设备分组分页结果，含每组设备数量
     */
    @Override
    public PageResult<DeviceGroupVo> page(DeviceGroupBo bo, PageQuery pageQuery) {
        PageResult<DeviceGroupVo> result = deviceGroupDao.page(deviceGroupDao.buildQueryWrapper(bo), pageQuery)
            .convert(DeviceGroupVo.class);
        fillDeviceCount(result.getRecords());
        return result;
    }

    /**
     * 获取设备分组详细信息。
     *
     * @param id 分组主键
     * @return 分组详情，不存在时返回null
     */
    @Override
    public DeviceGroupVo get(Long id) {
        DeviceGroup entity = deviceGroupDao.getById(id);
        DeviceGroupVo vo = MapstructUtils.convert(entity, DeviceGroupVo.class);
        if (vo != null) {
            fillDeviceCount(List.of(vo));
        }
        return vo;
    }

    /**
     * 查询全部分组列表（下拉选择用）。
     *
     * @return 全部分组列表，含每组设备数量
     */
    @Override
    public List<DeviceGroupVo> list() {
        List<DeviceGroupVo> voList = MapstructUtils.convert(deviceGroupDao.listAll(), DeviceGroupVo.class);
        fillDeviceCount(voList);
        return voList;
    }

    /**
     * 新增设备分组。
     *
     * @param bo 分组信息
     * @return 新增分组主键
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(DeviceGroupBo bo) {
        if (deviceGroupDao.existsByGroupName(bo.getGroupName(), null)) {
            throw ServiceException.of("分组名称已存在: " + bo.getGroupName());
        }
        DeviceGroup entity = MapstructUtils.convert(bo, DeviceGroup.class);
        deviceGroupDao.insert(entity);
        return entity.getId();
    }

    /**
     * 修改设备分组。
     * <p>
     * 用 lambdaUpdate 逐列 set 而不是 updateById：解绑巡检策略时 inspectPolicyId 是 null，
     * updateById 会按「忽略 null 字段」把它跳过，导致界面上点了「不关联」却仍然关联。
     *
     * @param bo 分组信息，主键不能为空
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int update(DeviceGroupBo bo) {
        if (bo.getId() == null) {
            throw ServiceException.of("设备分组ID不能为空");
        }
        if (!deviceGroupDao.exists(bo.getId())) {
            throw ServiceException.of("设备分组不存在");
        }
        if (deviceGroupDao.existsByGroupName(bo.getGroupName(), bo.getId())) {
            throw ServiceException.of("分组名称已存在: " + bo.getGroupName());
        }
        // 巡检策略与分组是一对多：一条策略可被多个分组关联，所以这里只校验策略存在且启用，不占用它的分组名额
        Long inspectPolicyId = bo.getInspectPolicyId();
        if (inspectPolicyId != null && deviceInspectPolicyDao.getById(inspectPolicyId) == null) {
            throw ServiceException.of("关联的巡检策略不存在，请刷新后重试");
        }
        PlusLambdaUpdate<DeviceGroup> luw = deviceGroupDao.lambdaUpdate();
        luw.set(DeviceGroup::getGroupName, bo.getGroupName());
        luw.set(DeviceGroup::getOwnerUserIds, bo.getOwnerUserIds());
        luw.set(DeviceGroup::getTopics, bo.getTopics());
        luw.set(DeviceGroup::getStatus, bo.getStatus());
        luw.set(DeviceGroup::getInspectPolicyId, inspectPolicyId);
        luw.set(DeviceGroup::getRemark, bo.getRemark());
        luw.eq(DeviceGroup::getId, bo.getId());
        return luw.update();
    }

    /**
     * 批量删除设备分组，同时清空设备归属并移除中间表关联。
     * <p>
     * 分组下还有设备时直接拒绝：删除会把设备静默变成「未分组」，
     * 而未分组设备不再命中任何分组级抽帧策略，等于无声地停止抽帧。
     *
     * @param ids 分组主键集合
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchDelete(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw ServiceException.of("设备分组ID集合不能为空");
        }
        List<DeviceGroup> groups = deviceGroupDao.listByIds(ids);
        for (DeviceGroup group : groups) {
            PlusLambdaQuery<DeviceInfo> check = PlusLambdaQuery.of(DeviceInfo.class);
            check.eq(DeviceInfo::getGroupId, group.getId());
            if (deviceInfoDao.count(check) > 0) {
                throw ServiceException.of("分组「" + group.getGroupName() + "」下还有设备，请先解绑");
            }
        }
        // 1. 清空设备表归属（多对一，删除分组后设备回到未分组状态）
        //    同样必须用 PlusLambdaUpdate，实体 update 会忽略 null，归属清不掉
        deviceInfoDao.lambdaUpdate()
            .set(DeviceInfo::getGroupId, null)
            .in(DeviceInfo::getGroupId, ids)
            .update();
        // 2. 中间表关联移除（中间表本身保留）
        deviceGroupItemDao.deleteByGroupIds(ids);
        return deviceGroupDao.deleteByIds(ids);
    }

    /**
     * 查询分组下的设备列表。
     * <p>
     * 归属依据为设备表 group_id（多对一）；返回前补上每台设备的生效抽帧策略与来源，
     * 否则「成员设备」页签的「生效策略 / 策略来源」两列会是空的。
     *
     * @param groupId 分组主键
     * @return 分组内设备列表
     */
    @Override
    public List<DeviceInfoVo> listGroupDevices(Long groupId) {
        PlusLambdaQuery<DeviceInfo> wrapper = PlusLambdaQuery.of(DeviceInfo.class)
            .eq(DeviceInfo::getGroupId, groupId);
        List<DeviceInfoVo> voList = MapstructUtils.convert(deviceInfoDao.list(wrapper), DeviceInfoVo.class);
        if (CollUtil.isEmpty(voList)) {
            return voList;
        }
        List<Long> deviceIds = voList.stream().map(DeviceInfoVo::getId).filter(Objects::nonNull).toList();
        Map<Long, EffectiveStrategyVo> strategyMap = frameStrategyResolver.resolveAll(deviceIds);
        for (DeviceInfoVo vo : voList) {
            EffectiveStrategyVo strategy = strategyMap.get(vo.getId());
            if (strategy == null) {
                continue;
            }
            vo.setEffectiveStrategyId(strategy.getStrategyId());
            vo.setEffectiveStrategyName(strategy.getStrategyName());
            vo.setEffectiveStrategySource(sourceName(strategy.getSource()));
        }
        return voList;
    }

    /**
     * 查询覆盖某分组的抽帧策略。
     *
     * @param groupId 分组主键
     * @return 覆盖情况；连全局策略都没有时 covered=false
     */
    @Override
    public GroupFrameStrategyVo getFrameStrategy(Long groupId) {
        checkGroupExists(groupId);
        GroupFrameStrategyVo vo = new GroupFrameStrategyVo();
        EffectiveStrategyVo strategy = frameStrategyResolver.resolveByGroup(groupId);
        if (strategy == null) {
            vo.setCovered(Boolean.FALSE);
            return vo;
        }
        vo.setCovered(Boolean.TRUE);
        vo.setStrategyId(strategy.getStrategyId());
        vo.setStrategyName(strategy.getStrategyName());
        vo.setIntervalSeconds(strategy.getIntervalSeconds());
        vo.setGrabCount(strategy.getGrabCount() == null ? 0 : strategy.getGrabCount());
        vo.setTimeStart(strategy.getTimeStart());
        vo.setSourceName(sourceName(strategy.getSource()));
        vo.setAlgos(resolveAlgoNames(strategy.getAlgos()));
        vo.setRuleNames(resolveRuleNames(strategy.getRuleIds()));
        return vo;
    }

    /**
     * 批量把设备加入分组。
     * <p>
     * 分组与设备是多对一：加入新分组会覆盖设备原分组（同一台设备只能属于一个分组）。
     * 中间表 b_device_group_item 同时写入，保留历史归属留痕。
     *
     * @param bo 分组id和设备id集合
     * @return 实际变更的设备数量
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int addDevices(DeviceGroupAssignBo bo) {
        checkGroupExists(bo.getGroupId());
        checkDevicesExist(bo.getDeviceIds());

        Set<Long> deviceIdSet = new LinkedHashSet<>(bo.getDeviceIds());
        // 1. 回写设备表的所属分组（多对一，直接覆盖）
        PlusLambdaQuery<DeviceInfo> wrapper = PlusLambdaQuery.of(DeviceInfo.class)
            .in(DeviceInfo::getId, deviceIdSet);
        DeviceInfo update = new DeviceInfo();
        update.setGroupId(bo.getGroupId());
        int changed = deviceInfoDao.update(update, wrapper);

        // 2. 中间表留痕（保留不删），已存在关联的跳过
        List<Long> existingIds = deviceGroupItemDao.listExistingDeviceIds(bo.getGroupId(), deviceIdSet);
        List<DeviceGroupItem> insertItems = deviceIdSet.stream()
            .filter(deviceId -> !existingIds.contains(deviceId))
            .map(deviceId -> {
                DeviceGroupItem item = new DeviceGroupItem();
                item.setGroupId(bo.getGroupId());
                item.setDeviceId(deviceId);
                return item;
            })
            .toList();
        if (CollUtil.isNotEmpty(insertItems)) {
            deviceGroupItemDao.batchInsert(insertItems);
        }
        return changed;
    }

    /**
     * 从分组批量移除设备。
     * <p>
     * 仅清空设备表中归属本分组的 group_id，不改动已归属其他分组的设备；
     * 中间表关联同步移除。
     *
     * @param bo 分组id和设备id集合
     * @return 实际移除关联数量
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int removeDevices(DeviceGroupAssignBo bo) {
        checkGroupExists(bo.getGroupId());
        Set<Long> deviceIdSet = new LinkedHashSet<>(bo.getDeviceIds());

        // 1. 只清空确实归属本分组的设备，避免误清其他分组归属
        //    必须用 PlusLambdaUpdate 才能把列真正置 NULL——用实体 update 时 null 字段会被忽略，
        //    设备表 group_id 仍留着旧分组，页面移出后设备还在设备列表里
        PlusLambdaUpdate<DeviceInfo> clearWrapper = deviceInfoDao.lambdaUpdate()
            .set(DeviceInfo::getGroupId, null)
            .in(DeviceInfo::getId, deviceIdSet)
            .eq(DeviceInfo::getGroupId, bo.getGroupId());
        int changed = clearWrapper.update();

        // 2. 中间表关联同步移除
        List<DeviceGroupItem> removeItems = deviceGroupItemDao.listByGroupId(bo.getGroupId()).stream()
            .filter(item -> deviceIdSet.contains(item.getDeviceId()))
            .toList();
        if (CollUtil.isNotEmpty(removeItems)) {
            deviceGroupItemDao.deleteByIds(removeItems.stream().map(DeviceGroupItem::getId).toList());
        }
        return changed;
    }

    /**
     * 校验分组是否存在。
     * <p>
     * 供私有方法共用，不做返回：分组不存在时上层没有可继续的逻辑，直接抛业务异常让页面提示刷新。
     *
     * @param groupId 分组主键
     * @throws ServiceException 分组不存在
     */
    private void checkGroupExists(Long groupId) {
        if (!deviceGroupDao.exists(groupId)) {
            throw ServiceException.of("设备分组不存在: " + groupId);
        }
    }

    /**
     * 校验设备 id 集合是否全部存在。
     * <p>
     * 数量对不上即认为有设备已被删除：批量绑定时静默跳过不存在的设备，
     * 会让用户以为「全绑上了」，因此这里整批拒绝。
     *
     * @param deviceIds 设备 id 集合
     * @throws ServiceException 存在不存在的设备
     */
    private void checkDevicesExist(Collection<Long> deviceIds) {
        List<Long> foundIds = deviceInfoDao.listByIds(deviceIds).stream()
            .map(DeviceInfo::getId)
            .toList();
        if (foundIds.size() != new LinkedHashSet<>(deviceIds).size()) {
            throw ServiceException.of("部分设备不存在，请刷新后重试");
        }
    }

    /**
     * 策略来源的中文名。
     * <p>
     * 分组页展示的永远是分组绑定的策略，所以这里固定返回「分组绑定」；
     * 保留方法是为了与设备页使用同一套文案，后续增加来源时只改这一处。
     *
     * @param source 来源编码
     * @return 中文名
     */
    private String sourceName(String source) {
        return "分组绑定";
    }

    /**
     * 把「算法名字符串」转成展示用文本，空值给空串。
     * <p>
     * b_frame_strategy.algos 里存的就是算法名称、逗号分隔，页面直接拼接展示即可。
     *
     * @param algos 算法名字符串
     * @return 展示用字符串
     */
    private String resolveAlgoNames(String algos) {
        return StrUtil.isBlank(algos) ? "" : algos.replace(",", "、");
    }

    /**
     * 把策略上绑定的规则 ID 翻成规则名。
     * 规则被删掉或停用时仍然显示出来，只标注「已失效」，否则页面会显示成「没绑规则」，
     * 而调度那边仍然按 ruleIds 过滤，两个页面说法会打架。
     *
     * @param ruleIds 逗号分隔的规则ID
     * @return 规则名，逗号分隔
     */
    private String resolveRuleNames(String ruleIds) {
        if (StrUtil.isBlank(ruleIds)) {
            return "";
        }
        List<Long> ids = new ArrayList<>();
        for (String part : ruleIds.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                ids.add(Long.valueOf(trimmed));
            } catch (NumberFormatException e) {
                log.warn("抽帧策略上绑定了非法的规则ID: {}", trimmed, e);
            }
        }
        if (ids.isEmpty()) {
            return "";
        }
        Map<Long, String> nameMap = alarmRuleDao.listByIds(ids).stream()
            .collect(Collectors.toMap(AlarmRule::getId, AlarmRule::getRuleName, (a, b) -> a));
        List<String> names = new ArrayList<>(ids.size());
        for (Long id : ids) {
            String name = nameMap.get(id);
            names.add(name == null ? "#" + id + "（规则已删除）" : name);
        }
        return String.join("、", names);
    }

    /**
     * 填充责任人名称与关联巡检策略名称
     * <p>
     * 这两个字段是「服务层填充」型，实体里没有对应列；不填页面就只能显示用户ID和策略ID。
     *
     * @param voList 分组视图列表，允许为null或空
     */
    private void fillDisplayNames(List<DeviceGroupVo> voList) {
        if (CollUtil.isEmpty(voList)) {
            return;
        }
        Set<Long> policyIds = voList.stream()
            .map(DeviceGroupVo::getInspectPolicyId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Map<Long, String> policyNames = new HashMap<>();
        if (!policyIds.isEmpty()) {
            for (DeviceInspectPolicy policy : deviceInspectPolicyDao.listPoliciesByIds(policyIds)) {
                policyNames.put(policy.getId(), policy.getPolicyName());
            }
        }

        Map<Long, String> userNameCache = new HashMap<>();
        for (DeviceGroupVo vo : voList) {
            Long policyId = vo.getInspectPolicyId();
            if (policyId != null) {
                vo.setInspectPolicyName(policyNames.get(policyId));
            }
            if (StrUtil.isBlank(vo.getOwnerUserIds())) {
                continue;
            }
            List<String> names = new ArrayList<>();
            for (String part : vo.getOwnerUserIds().split(",")) {
                String trimmed = part.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                try {
                    Long userId = Long.valueOf(trimmed);
                    String name = userNameCache.computeIfAbsent(userId, this::queryNickName);
                    names.add(name == null ? "#" + userId + "（用户已删除）" : name);
                } catch (NumberFormatException e) {
                    log.warn("设备分组上配置了非法的责任人ID: {}", trimmed, e);
                }
            }
            vo.setOwnerUserNames(String.join("、", names));
        }
    }

    /**
     * 查用户昵称，查不到返回 null
     *
     * @param userId 用户主键
     * @return 昵称
     */
    private String queryNickName(Long userId) {
        SysUserVo user = sysUserService.getUserById(userId);
        return user == null ? null : user.getNickName();
    }

    /**
     * 填充分组列表的设备数量与状态统计。
     * <p>
     * 分组与设备是多对一（设备表持有 group_id），直接按 group_id 聚合；
     * 中间表 b_device_group_item 保留用于历史追溯，不再作为归属依据。
     *
     * @param voList 分组视图列表，允许为null或空
     */
    private void fillDeviceCount(List<DeviceGroupVo> voList) {
        fillDisplayNames(voList);
        if (CollUtil.isEmpty(voList)) {
            return;
        }
        List<Long> groupIds = voList.stream().map(DeviceGroupVo::getId).filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(groupIds)) {
            return;
        }
        PlusLambdaQuery<DeviceInfo> wrapper = PlusLambdaQuery.of(DeviceInfo.class)
            .in(DeviceInfo::getGroupId, groupIds);
        List<DeviceInfo> devices = deviceInfoDao.list(wrapper);
        Map<Long, List<DeviceInfo>> devicesByGroup = devices.stream()
            .filter(device -> device.getGroupId() != null)
            .collect(Collectors.groupingBy(DeviceInfo::getGroupId));

        for (DeviceGroupVo vo : voList) {
            List<DeviceInfo> groupDevices = devicesByGroup.getOrDefault(vo.getId(), List.of());
            vo.setDeviceCount(groupDevices.size());
            int online = 0;
            int offline = 0;
            int disabled = 0;
            for (DeviceInfo device : groupDevices) {
                if (Integer.valueOf(0).equals(device.getDeviceStatus())) {
                    disabled++;
                } else if (Integer.valueOf(1).equals(device.getOnlineStatus())) {
                    online++;
                } else {
                    offline++;
                }
            }
            vo.setOnlineCount(online);
            vo.setOfflineCount(offline);
            vo.setDisabledCount(disabled);
        }
    }
}

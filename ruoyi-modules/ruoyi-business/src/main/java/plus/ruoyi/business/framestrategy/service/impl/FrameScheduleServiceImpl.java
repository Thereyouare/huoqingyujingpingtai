package plus.ruoyi.business.framestrategy.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.algorithmgateway.dao.IAiCallLogDao;
import plus.ruoyi.business.algorithmgateway.domain.AiCallLog;
import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiCallLogVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiAuthVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiOutputVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiParamVo;
import plus.ruoyi.business.algorithmgateway.service.IAiConfigService;
import plus.ruoyi.business.device.dao.IDeviceGroupItemDao;
import plus.ruoyi.business.device.dao.IDeviceInfoDao;
import plus.ruoyi.business.device.domain.DeviceGroupItem;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.framestrategy.FrameConstants;
import plus.ruoyi.business.framestrategy.dao.IFrameChannelStateDao;
import plus.ruoyi.business.framestrategy.dao.IFrameScheduleParamDao;
import plus.ruoyi.business.framestrategy.dao.IFrameScheduleRoundDao;
import plus.ruoyi.business.framestrategy.dao.IFrameTaskDao;
import plus.ruoyi.business.framestrategy.dao.IFrameStrategyDao;
import plus.ruoyi.business.framestrategy.dao.IFrameStrategyGroupDao;
import plus.ruoyi.business.nodemanage.dao.IFrameNodeDao;
import plus.ruoyi.business.nodemanage.domain.FrameNode;
import plus.ruoyi.business.framestrategy.domain.FrameChannelState;
import plus.ruoyi.business.framestrategy.domain.FrameScheduleParam;
import plus.ruoyi.business.framestrategy.domain.FrameScheduleRound;
import plus.ruoyi.business.framestrategy.domain.FrameTask;
import plus.ruoyi.business.framestrategy.domain.FrameStrategy;
import plus.ruoyi.business.framestrategy.domain.FrameStrategyGroup;
import plus.ruoyi.business.framestrategy.domain.bo.FrameScheduleParamBo;
import plus.ruoyi.business.framestrategy.domain.bo.FrameTaskQuery;
import plus.ruoyi.business.framestrategy.domain.vo.EffectiveStrategyVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameManualGrabVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameScheduleParamVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameScheduleRoundVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameStrategyDrillDownVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameTaskVo;
import plus.ruoyi.business.fire.frame.dao.IFrameGrabRecordDao;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.business.fire.frame.domain.FrameGrabRecord;
import plus.ruoyi.business.fire.frame.domain.FrameGrabRecordVo;
import plus.ruoyi.business.framestrategy.enums.FrameDeliverFailReasonEnum;
import plus.ruoyi.business.framestrategy.enums.FrameRunStatusEnum;
import plus.ruoyi.business.framestrategy.enums.FrameSkipReasonEnum;
import plus.ruoyi.business.framestrategy.enums.FrameStrategyStatusEnum;
import plus.ruoyi.business.framestrategy.enums.FrameTaskStatusEnum;
import plus.ruoyi.business.framestrategy.enums.FrameTaskTypeEnum;
import plus.ruoyi.business.framestrategy.service.IFrameChannelStateService;
import plus.ruoyi.business.framestrategy.service.IFrameScheduleService;
import plus.ruoyi.business.framestrategy.support.FrameScheduleJobApiClient;
import plus.ruoyi.business.framestrategy.support.FrameStrategyResolver;
import plus.ruoyi.business.framestrategy.support.FrameTaskProducer;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 抽帧调度服务实现
 * <p>
 * 一轮调度的顺序是「以策略为骨」：先读全量生效策略，按「执行开始时间 + 间隔」算出本轮
 * 到点的执行点，再按 分组 → 设备 → 算法 展开成抽帧任务，最后统一落库 + 投递 + 写轮次汇总。
 * 控制面只按策略「是否复用」开关决定任务类型（开=复用取图 2、关=取流抽帧 1）；
 * 复用哪一张、能不能复用、时效怎么判，都是数据采集端自己的事，控制面不参与。
 *
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FrameScheduleServiceImpl implements IFrameScheduleService {

    private static final DateTimeFormatter ROUND_NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String COLON = ":";
    private static final String COMMA = ",";

    /** 图片本地保留天数兜底值：策略未配置时用它，避免执行端拿到 null */
    private static final int DEFAULT_IMAGE_KEEP_DAYS = 7;

    /** 算法建连超时兜底值(秒)：与 b_frame_strategy.ai_connect_timeout_seconds 的建表默认值一致 */
    private static final int DEFAULT_AI_CONNECT_TIMEOUT_SECONDS = 5;

    private final IFrameScheduleParamDao scheduleParamDao;
    private final IFrameScheduleRoundDao scheduleRoundDao;
    private final IFrameTaskDao taskDao;
    private final IFrameChannelStateDao channelStateDao;
    private final IDeviceInfoDao deviceInfoDao;
    private final IDeviceGroupItemDao deviceGroupItemDao;
    private final IFrameStrategyDao strategyDao;
    private final IFrameStrategyGroupDao strategyGroupDao;
    private final IFrameNodeDao frameNodeDao;
    private final IFrameChannelStateService channelStateService;
    private final FrameStrategyResolver strategyResolver;
    private final FrameScheduleJobApiClient scheduleJobApiClient;
    private final FrameTaskProducer taskProducer;
    private final IFrameGrabRecordDao grabRecordDao;
    private final IAiCallLogDao aiCallLogDao;
    private final IAiConfigService aiConfigService;
    private final RedissonClient redissonClient;

    /**
     * 查询调度参数（含上一轮与下一轮时间）
     * <p>
     * 页面上的「下一轮时间」不是真实排期，而是「上一轮开始时间 + 触发周期」推算出来的：
     * 触发周期由需求提出人在 SnailJob 控制台配置，控制面实时读取，不持有排期，只能按周期倒推，
     * 所以这个值只用于让人判断「调度是否还活着」，不作为业务依据。
     * 读不到周期（未配置 / SnailJob 不可用 / 非 fixed 间隔）时周期为空、下一轮时间不推算，不回退写死值。
     *
     * @return 调度参数
     */
    @Override
    public FrameScheduleParamVo getScheduleParam() {
        FrameScheduleParam param = scheduleParamDao.getParam();
        FrameScheduleParamVo vo = new FrameScheduleParamVo();
        vo.setEnabled(param.getEnabled());
        // 触发周期由 SnailJob 控制台配置，实时读取真实值；页面只展示、不让人改；读不到为空，不写死兜底
        Integer cronSeconds = scheduleJobApiClient.getTriggerPeriodSeconds();
        vo.setCronSeconds(cronSeconds);
        vo.setDetailKeepDays(param.getDetailKeepDays());
        vo.setTrendKeepRounds(param.getTrendKeepRounds());
        vo.setFailRateThreshold(param.getFailRateThreshold());
        FrameScheduleRound last = scheduleRoundDao.getLast();
        if (last != null) {
            vo.setLastRoundTime(last.getBeginTime());
            vo.setLastRound(toRoundVo(last));
            if (last.getBeginTime() != null && cronSeconds != null) {
                vo.setNextRoundTime(new Date(last.getBeginTime().getTime() + cronSeconds * 1000L));
            }
        }
        return vo;
    }

    /**
     * 保存调度参数
     * <p>
     * 只落总开关、明细保留天数、趋势保留轮数、失败率阈值四项；触发周期配置在 SnailJob 控制台上，
     * 控制面只实时读，不从页面改，因为页面改的周期与外部调度器实际触发周期对不上，会让人误判调度频率。
     * 参数写入后下一轮即生效，不会中断正在进行的那一轮。
     *
     * @param bo 参数
     * @return 是否成功
     */
    @Override
    public boolean updateScheduleParam(FrameScheduleParamBo bo) {
        FrameScheduleParam param = scheduleParamDao.getParam();
        param.setEnabled(bo.getEnabled());
        param.setDetailKeepDays(bo.getDetailKeepDays());
        param.setTrendKeepRounds(bo.getTrendKeepRounds());
        param.setFailRateThreshold(bo.getFailRateThreshold());
        return scheduleParamDao.updateById(param) > 0;
    }

    /**
     * 执行一轮调度
     * <p>
     * 调度是多实例部署的，同一时刻只能有一轮在跑，否则同一台设备可能被判两次、生成两条任务，
     * 因此整轮用分布式锁保护：拿不到锁（说明上一轮还没结束）直接返回 null，本次跳过，不做排队。
     * 手动触发也不排队：现场连点两下「执行一轮」，第二下会被锁挡掉，避免一次改配置触发多轮重复任务。
     *
     * @param manual 是否手动触发（手动触发可绕过总开关，方便现场验证配置）
     * @return 本轮汇总，被分布式锁挡下时返回 null
     */
    @Override
    public FrameScheduleRoundVo runRound(boolean manual) {
        RLock lock = redissonClient.getLock(FrameConstants.SCHEDULE_LOCK_KEY);
        boolean locked = false;
        try {
            locked = lock.tryLock(0, FrameConstants.SCHEDULE_LOCK_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("获取抽帧调度锁被中断", e);
            return null;
        }
        if (!locked) {
            log.warn("抽帧调度正在执行, 本次跳过: manual={}", manual);
            return null;
        }
        try {
            return doRunRound(manual);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 一轮调度的主体（以策略为骨）
     * <p>
     * 定时任务每分钟触发一次，触发时刻为当前时间。一轮只做一件事：把「执行时间落在当前时间前 1 分钟内」
     * 的生效策略，按 分组 → 设备 → 算法 展开成抽帧任务并投递。
     * <p>
     * 处理顺序：
     * 1) 读全量：生效策略、策略-分组关联、分组-设备、设备、通道运行态；
     * 2) 逐生效策略判断「是否该执行」——策略的「执行开始时间 + 间隔」构成连续的执行时间序列，
     *    取执行时间 ∈ (当前时间 - 1 分钟, 当前时间] 的执行点；
     * 3) 到点的策略展开：分组策略取「其分组内的设备」，全局默认策略取「未被任何分组策略覆盖的设备」；
     * 4) 人工停用的设备不执行（不生成任务）；
     * 5) 投递前只筛「运行中（正常）」通道，非运行中通道的任务记失败、不投递。
     * <p>
     * 前置条件：总开关开启，或 {@code manual=true}；同一时刻只允许一轮（分布式锁由 {@link #runRound(boolean)} 保证）。
     * 后置条件：每台该执行的设备落库一条任务；本轮落库一条轮次汇总；过期数据被顺带清理。
     * 异常语义：不吞异常——失败向上抛，锁由 {@link #runRound(boolean)} 的 finally 释放。
     * 副作用：写任务、写轮次、投递信封、清理过期数据。
     * 能力边界：只决定「该不该抽、抽什么参数、任务类型（复用取图/取流抽帧）」并投递；不做复用判定、不取流、不调 AI。
     *
     * @param manual 是否手动触发（手动触发可绕过总开关）
     * @return 轮次汇总（生成 / 投递 / 失败等计数）
     */
    private FrameScheduleRoundVo doRunRound(boolean manual) {
        Date begin = new Date();
        FrameScheduleParam param = scheduleParamDao.getParam();
        FrameScheduleRound round = new FrameScheduleRound();
        round.setRoundNo(FrameConstants.ROUND_NO_PREFIX + LocalDateTime.now().format(ROUND_NO_FORMAT));
        round.setBeginTime(begin);
        round.setTotalDevices(0);
        round.setGeneratedCount(0);
        round.setDeliveredCount(0);
        round.setDeliverFailCount(0);
        round.setSkipCount(0);

        if (!"1".equals(param.getEnabled()) && !manual) {
            // 总开关关闭时不开抽帧：只留一条轮次记录，让人在调度页能看见「定时任务在跑，但业务开关是关的」
            round.setSkipSummary(FrameConstants.SKIP_SUMMARY_DISABLED);
            round.setEndTime(new Date());
            round.setCostMs(round.getEndTime().getTime() - begin.getTime());
            scheduleRoundDao.insert(round);
            return toRoundVo(round);
        }

        // 一次性预读：生效策略、策略-分组关联、设备、通道运行态，避免按策略/设备逐条回表
        List<FrameStrategy> strategies = strategyDao.listEffective();
        List<FrameStrategyGroup> relations = strategyGroupDao.listAllRelations();
        List<DeviceInfo> devices = deviceInfoDao.listAll();
        Map<Long, DeviceInfo> deviceMap = new HashMap<>();
        for (DeviceInfo device : devices) {
            deviceMap.put(device.getId(), device);
        }
        Map<Long, FrameChannelState> stateMap = loadStates(devices);

        // 分组 → 设备（去重），供「策略 → 分组 → 设备」展开
        List<Long> relationGroupIds = relations.stream().map(FrameStrategyGroup::getGroupId).distinct().toList();
        Map<Long, List<Long>> groupDevices = new HashMap<>();
        for (DeviceGroupItem item : deviceGroupItemDao.listByGroupIds(relationGroupIds)) {
            groupDevices.computeIfAbsent(item.getGroupId(), k -> new ArrayList<>()).add(item.getDeviceId());
        }
        // 策略 → 覆盖设备（按分组展开）；并记下已被分组策略覆盖的设备，供全局默认策略取补集
        Map<Long, List<Long>> strategyDevices = new LinkedHashMap<>();
        Set<Long> coveredDevices = new LinkedHashSet<>();
        for (FrameStrategyGroup relation : relations) {
            List<Long> ids = groupDevices.getOrDefault(relation.getGroupId(), List.of());
            strategyDevices.computeIfAbsent(relation.getStrategyId(), k -> new ArrayList<>()).addAll(ids);
            coveredDevices.addAll(ids);
        }

        String day = LocalDate.now().format(DAY_FORMAT);
        // 任务号 = FT + 当天日期 + 6 位序号，序号在 b_frame_task 上有唯一索引，必须当天全局递增
        int seqBase = taskDao.maxSeqOfDay(FrameConstants.TASK_NO_PREFIX + day) + 1;
        int seqCounter = 0;
        Date now = new Date();
        List<FrameTask> generated = new ArrayList<>();

        // 逐生效策略：不到点跳过；到点按「分组 → 设备 → 算法」展开生成抽帧任务
        for (FrameStrategy strategy : strategies) {
            if (!isDue(strategy, now)) {
                continue;
            }
            List<Long> targetDeviceIds;
            if (Objects.equals(strategy.getIsGlobal(), 1)) {
                // 全局默认策略：覆盖未被任何分组策略覆盖的设备
                targetDeviceIds = new ArrayList<>();
                for (DeviceInfo device : devices) {
                    if (!coveredDevices.contains(device.getId())) {
                        targetDeviceIds.add(device.getId());
                    }
                }
            } else {
                targetDeviceIds = strategyDevices.getOrDefault(strategy.getId(), List.of());
            }
            EffectiveStrategyVo vo = strategyResolver.of(strategy,
                Objects.equals(strategy.getIsGlobal(), 1) ? "GLOBAL" : FrameStrategyResolver.SOURCE_GROUP);
            for (Long deviceId : targetDeviceIds) {
                DeviceInfo device = deviceMap.get(deviceId);
                if (device == null) {
                    continue;
                }
                FrameChannelState state = stateMap.get(deviceId);
                // 人工停用的设备不执行：不生成任务
                if (state != null && FrameRunStatusEnum.MANUAL_STOP.getCode().equals(state.getRunStatus())) {
                    continue;
                }
                generated.add(buildTask(round.getRoundNo(), device, vo, strategy.getGroupNames(),
                    resolveTaskType(strategy), day, seqBase + seqCounter++));
            }
        }

        round.setTotalDevices(devices.size());
        round.setGeneratedCount(generated.size());
        Map<FrameDeliverFailReasonEnum, Integer> failCounter = new LinkedHashMap<>();
        for (FrameTask task : generated) {
            // 先落库再投递：执行端只按任务号回库读参数，落库成功才算任务真实存在
            task.setStatus(FrameTaskStatusEnum.DELIVERED.getCode());
            taskDao.insert(task);
            // 只投「运行中（正常）」通道；非运行中通道放弃该任务并记失败
            FrameChannelState state = stateMap.get(task.getDeviceId());
            boolean running = state == null || FrameRunStatusEnum.NORMAL.getCode().equals(state.getRunStatus());
            if (!running) {
                task.setStatus(FrameTaskStatusEnum.FAILED.getCode());
                task.setFailReason("设备通道不在运行状态，放弃本批抽帧任务");
                taskDao.updateById(task);
                round.setDeliverFailCount(round.getDeliverFailCount() + 1);
                continue;
            }
            boolean pipelineReady = taskProducer.messageCenterReady();
            boolean ok = taskProducer.send(task);
            if (ok) {
                round.setDeliveredCount(round.getDeliveredCount() + 1);
            } else {
                // 投不出去就标失败：失败原因分两种（管道没就绪 / 报文组装失败），由下一轮或手动触发重新生成
                FrameDeliverFailReasonEnum reason = pipelineReady
                    ? FrameDeliverFailReasonEnum.MESSAGE_TOO_LARGE : FrameDeliverFailReasonEnum.QUEUE_UNAVAILABLE;
                task.setStatus(FrameTaskStatusEnum.FAILED.getCode());
                task.setDeliverFailReason(reason.getCode());
                task.setFailReason(taskProducer.failReason(pipelineReady));
                taskDao.updateById(task);
                failCounter.merge(reason, 1, Integer::sum);
                round.setDeliverFailCount(round.getDeliverFailCount() + 1);
            }
        }

        round.setFailSummary(buildFailSummary(failCounter));
        round.setEndTime(new Date());
        round.setCostMs(round.getEndTime().getTime() - begin.getTime());
        scheduleRoundDao.insert(round);
        cleanup(param);
        log.info("抽帧调度完成: roundNo={} 设备={} 生成={} 投递={} 失败={} 耗时={}ms",
            round.getRoundNo(), round.getTotalDevices(), round.getGeneratedCount(), round.getDeliveredCount(),
            round.getDeliverFailCount(), round.getCostMs());
        return toRoundVo(round);
    }

    /**
     * 按策略手动抽帧
     * <p>
     * 与自动调度共用同一套「展开覆盖设备 → 组装快照 → 落库 → 投递」能力，不建第二套口径；
     * 差异只有三处拍板口径：绕过总开关（BR-05）、不写轮次（BR-06）、不加调度锁（BR-07）。
     * 任务号取「当日最大序号 + 1」起递增：与并发定时轮同号时库层唯一索引拒绝插入，
     * 本次触发整体报业务错误结束，此前已落库投递的任务照常有效（重试会再完整抽一轮，多抽的帧无害）。
     * <p>
     * 前置条件：策略存在且生效中（BR-01）。
     * 后置条件：每台覆盖设备（人工停用除外）落库一条任务；运行中通道投递，非运行中标失败。
     * 副作用：写任务、投递消息；不写轮次、不改策略与总开关。
     * 能力边界：只负责「立即抽一次、抽什么参数」并投递；不取流、不调 AI。
     *
     * @param strategyId 策略ID
     * @return 本次生成/投递/失败计数与失败原因摘要
     */
    @Override
    public FrameManualGrabVo manualGrab(Long strategyId) {
        if (strategyId == null) {
            throw ServiceException.of("策略标识不能为空");
        }
        FrameStrategy strategy = strategyDao.getById(strategyId);
        if (strategy == null) {
            throw ServiceException.of("抽帧策略不存在");
        }
        if (!FrameStrategyStatusEnum.EFFECTIVE.getCode().equals(strategy.getStatus())) {
            throw ServiceException.of("仅生效中的策略可手动抽帧");
        }

        // 覆盖设备按当前绑定实时展开：分组策略取本次绑定分组的设备并集；全局默认取未被任何分组策略覆盖的设备
        boolean global = Objects.equals(strategy.getIsGlobal(), 1);
        List<FrameStrategyGroup> relations = strategyGroupDao.listAllRelations();
        List<Long> relationGroupIds = relations.stream().map(FrameStrategyGroup::getGroupId).distinct().toList();
        Map<Long, List<Long>> groupDevices = new HashMap<>();
        for (DeviceGroupItem item : deviceGroupItemDao.listByGroupIds(relationGroupIds)) {
            groupDevices.computeIfAbsent(item.getGroupId(), k -> new ArrayList<>()).add(item.getDeviceId());
        }
        List<DeviceInfo> devices = deviceInfoDao.listAll();
        Map<Long, DeviceInfo> deviceMap = new HashMap<>();
        for (DeviceInfo device : devices) {
            deviceMap.put(device.getId(), device);
        }
        Set<Long> targetDeviceIds = new LinkedHashSet<>();
        if (global) {
            Set<Long> coveredDevices = new LinkedHashSet<>();
            for (FrameStrategyGroup relation : relations) {
                coveredDevices.addAll(groupDevices.getOrDefault(relation.getGroupId(), List.of()));
            }
            for (DeviceInfo device : devices) {
                if (!coveredDevices.contains(device.getId())) {
                    targetDeviceIds.add(device.getId());
                }
            }
        } else {
            for (FrameStrategyGroup relation : relations) {
                if (Objects.equals(relation.getStrategyId(), strategy.getId())) {
                    targetDeviceIds.addAll(groupDevices.getOrDefault(relation.getGroupId(), List.of()));
                }
            }
        }

        FrameManualGrabVo vo = new FrameManualGrabVo();
        vo.setStrategyId(strategy.getId());
        vo.setStrategyName(strategy.getStrategyName());
        vo.setGeneratedCount(0);
        vo.setDeliveredCount(0);
        vo.setFailCount(0);
        vo.setFailSummary("");
        if (targetDeviceIds.isEmpty()) {
            vo.setMessage("该策略当前无覆盖设备，未生成任务");
            return vo;
        }

        Map<Long, FrameChannelState> stateMap = loadStates(devices);
        EffectiveStrategyVo effective = strategyResolver.of(strategy, global ? "GLOBAL" : FrameStrategyResolver.SOURCE_GROUP);
        String day = LocalDate.now().format(DAY_FORMAT);
        int seqBase = taskDao.maxSeqOfDay(FrameConstants.TASK_NO_PREFIX + day) + 1;
        int seqCounter = 0;
        int generated = 0;
        int delivered = 0;
        int failed = 0;
        int manualStopSkipped = 0;
        Map<FrameDeliverFailReasonEnum, Integer> failCounter = new LinkedHashMap<>();
        try {
            for (Long deviceId : targetDeviceIds) {
                DeviceInfo device = deviceMap.get(deviceId);
                if (device == null) {
                    continue;
                }
                FrameChannelState state = stateMap.get(deviceId);
                // 人工停用的设备不生成任务（与自动调度同口径）
                if (state != null && FrameRunStatusEnum.MANUAL_STOP.getCode().equals(state.getRunStatus())) {
                    manualStopSkipped++;
                    continue;
                }
                FrameTask task = buildTask(null, device, effective, strategy.getGroupNames(),
                    resolveTaskType(strategy), day, seqBase + seqCounter++);
                generated++;
                // 先落库再投递：执行端只按任务号回库读参数；与并发定时轮同号时唯一索引拒绝，整体报错结束
                task.setStatus(FrameTaskStatusEnum.DELIVERED.getCode());
                taskDao.insert(task);
                // 只投「运行中（正常）」通道；非运行中通道放弃该任务并记失败
                boolean running = state == null || FrameRunStatusEnum.NORMAL.getCode().equals(state.getRunStatus());
                if (!running) {
                    task.setStatus(FrameTaskStatusEnum.FAILED.getCode());
                    task.setFailReason("设备通道不在运行状态，放弃本批抽帧任务");
                    taskDao.updateById(task);
                    failed++;
                    continue;
                }
                boolean pipelineReady = taskProducer.messageCenterReady();
                boolean ok = taskProducer.send(task);
                if (ok) {
                    delivered++;
                } else {
                    FrameDeliverFailReasonEnum reason = pipelineReady
                        ? FrameDeliverFailReasonEnum.MESSAGE_TOO_LARGE : FrameDeliverFailReasonEnum.QUEUE_UNAVAILABLE;
                    task.setStatus(FrameTaskStatusEnum.FAILED.getCode());
                    task.setDeliverFailReason(reason.getCode());
                    task.setFailReason(taskProducer.failReason(pipelineReady));
                    taskDao.updateById(task);
                    failCounter.merge(reason, 1, Integer::sum);
                    failed++;
                }
            }
        } catch (DuplicateKeyException e) {
            // 与并发定时轮（或另一次手动触发）任务号同号：已落库投递的部分照常有效，本次以业务错误结束
            throw ServiceException.of("手动抽帧与定时调度任务号冲突，请稍后重试");
        }

        vo.setGeneratedCount(generated);
        vo.setDeliveredCount(delivered);
        vo.setFailCount(failed);
        vo.setFailSummary(buildFailSummary(failCounter));
        if (manualStopSkipped > 0) {
            vo.setMessage(manualStopSkipped + " 台设备已人工停用，未参与本次抽帧");
        }
        log.info("按策略手动抽帧完成: strategyId={} 覆盖设备={} 生成={} 投递={} 失败={}",
            strategyId, targetDeviceIds.size(), generated, delivered, failed);
        return vo;
    }

    /**
     * 判断策略本轮是否到点执行
     * <p>
     * 策略的「执行开始时间 + 间隔」构成连续的执行时间序列（开始时间 + n × 间隔，跨天连续）。
     * 定时任务每分钟触发，只执行「执行时间落在 (当前时间 - 1 分钟, 当前时间]」内的点：
     * 每个执行点恰好落在唯一的一分钟窗口里，既不重复、也不漏。
     *
     * @param strategy 策略
     * @param now      当前时间（本轮触发时刻）
     * @return true 表示本轮该执行
     */
    private boolean isDue(FrameStrategy strategy, Date now) {
        Integer interval = strategy.getIntervalSeconds();
        if (interval == null || interval <= 0) {
            return false;
        }
        long intervalSec = interval.longValue();
        long nowSec = now.getTime() / 1000L;
        // 锚点 = 今天零点 + 开始时间的秒数；开始时间为空按 00:00（全天从零点起）
        long anchorSec = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toEpochSecond()
            + secondsOfDay(strategy.getTimeStart());
        // 最近一个「<= 现在」的执行点
        long lastPoint = anchorSec + Math.floorDiv(nowSec - anchorSec, intervalSec) * intervalSec;
        return lastPoint > nowSec - 60L && lastPoint <= nowSec;
    }

    /**
     * 执行开始时间 HH:mm（或 HH:mm:ss）转成一天内的秒数；空按 0（从零点起）
     *
     * @param timeStart 开始时刻
     * @return 一天内的秒数
     */
    private int secondsOfDay(String timeStart) {
        if (timeStart == null || timeStart.isBlank()) {
            return 0;
        }
        try {
            return LocalTime.parse(timeStart).toSecondOfDay();
        } catch (Exception e) {
            log.warn("策略执行开始时刻格式非法，按 00:00 处理: {}", timeStart);
            return 0;
        }
    }

    /**
     * 按策略「是否复用」开关决定任务类型
     * <p>
     * 开关开（reuse_enabled='1'）→ 复用取图(2)：执行端不拉流，复用库内已抓的图；
     * 关或空 → 取流抽帧(1)。判断**只看开关、不看复用时间**：复用时间是「本策略产出的图还能被谁复用多久」
     * （供给时效），与本次任务是否复用别人的图无关（1222 BR-01 / BR-04）。
     *
     * @param strategy 策略
     * @return 任务类型
     */
    private FrameTaskTypeEnum resolveTaskType(FrameStrategy strategy) {
        return "1".equals(strategy.getReuseEnabled()) ? FrameTaskTypeEnum.REUSE : FrameTaskTypeEnum.GRAB;
    }

    /**
     * 拼装任务对象
     *
     * @param roundNo     轮次号（手动抽帧不落轮次时为 null）
     * @param device      设备
     * @param strategy    策略
     * @param groupNames  分组名
     * @param type        任务类型
     * @param day         日期 yyyyMMdd
     * @param seq         序号
     * @return 任务
     */
    private FrameTask buildTask(String roundNo, DeviceInfo device, EffectiveStrategyVo strategy,
                                String groupNames, FrameTaskTypeEnum type, String day, int seq) {
        FrameTask task = new FrameTask();
        task.setRoundNo(roundNo);
        task.setTaskNo(FrameConstants.TASK_NO_PREFIX + day + String.format("%06d", Math.abs(seq) % 1_000_000));
        task.setDeviceId(device.getId());
        task.setDeviceCode(device.getDeviceId());
        task.setDeviceName(device.getDeviceName());
        task.setGroupNames(groupNames);
        task.setTaskType(type.getCode());
        task.setStatus(FrameTaskStatusEnum.GENERATED.getCode());
        if (strategy != null) {
            task.setStrategyId(strategy.getStrategyId());
            task.setStrategyName(strategy.getStrategyName());
            // 复用任务同样要跑算法：算法与参数快照照常下发，执行端据此重跑（1222 BR-08）
            task.setAlgoNames(strategy.getAlgos());
            fillParamSnapshot(task, strategy);
        }
        return task;
    }

    /**
     * 把策略参数快照写进任务行
     * <p>
     * 队列里只送信封，执行端按 taskId 回库读这些列，所以必须在这里一次性固化：
     * 执行端不该实现「通道级 > 分组继承 > 全局默认」的合并规则，也不该遇到「策略改到一半参数漂移」。
     * 复用任务（taskType=2）同样写全套参数——它也要调算法，只是不取流。
     *
     * @param task     任务
     * @param strategy 生效策略
     */
    private void fillParamSnapshot(FrameTask task, EffectiveStrategyVo strategy) {
        task.setStreamType(strategy.getStreamType());
        task.setGrabCount(strategy.getGrabCount());
        task.setTimeStart(strategy.getTimeStart());
        task.setImageWidth(strategy.getImageWidth());
        task.setImageHeight(strategy.getImageHeight());
        task.setImageQuality(strategy.getImageQuality());
        task.setConnectTimeoutSeconds(strategy.getConnectTimeout());
        task.setReadTimeoutSeconds(strategy.getReadTimeout());
        task.setRetryCount(strategy.getRetryCount());
        task.setRetryBackoffSeconds(strategy.getRetryBackoffSeconds());
        task.setAiMinIntervalSeconds(strategy.getAiMinIntervalSeconds());
        task.setAiConcurrency(strategy.getAiConcurrency());
        task.setBackoffThreshold(strategy.getBackoffThreshold());
        task.setBackoffSeconds(strategy.getBackoffSeconds());
        task.setPauseAfterFail(strategy.getPauseAfterFail());
        // 复用时间窗保留并随任务下发采集端（采集端据此判断复用窗口）；复用范围已由采集端自己决定，不再下发
        task.setReuseWindowHours(strategy.getReuseWindowHours() == null
            ? 0 : strategy.getReuseWindowHours());
        task.setRuleIds(strategy.getRuleIds() == null ? "" : strategy.getRuleIds());
        // 策略没配保留天数时按 7 天兜底：老策略是后加的这一列，历史行全是 null，
        // 让执行端拿到 null 去算清理时间会直接 NPE 或永远不清
        task.setImageKeepDays(strategy.getImageKeepDays() == null
            ? DEFAULT_IMAGE_KEEP_DAYS : strategy.getImageKeepDays());
        // 算法建连超时同理：老策略这一列是 null，执行端拿到 null 会退回自己的默认值，
        // 和策略页看到的数对不上，所以在这里统一落成 5 秒
        task.setAiConnectTimeoutSeconds(strategy.getAiConnectTimeoutSeconds() == null
            ? DEFAULT_AI_CONNECT_TIMEOUT_SECONDS : strategy.getAiConnectTimeoutSeconds());
        // 算法参数不含 appKey：密钥只走队列信封，库里不留明文（见《数据采集面》3.7 参数来源总表）
        applyAlgoSnapshot(task, strategy.getAlgoIds());
    }

    /**
     * 把策略引用的算法写成名称串 + 资产 ID 串 + 目录 ID 串
     * <p>
     * algo_json、algo_ids、algo_config_ids 必须<b>同序、同长</b>：执行端按第 i 个资产 ID 去
     * b_algorithm_asset 取接口地址，控制面回写时按第 i 个目录 ID 把帧记录里的算法名称映射成算法ID；
     * 少一个或错一位就会调到别的算法。所以名称串、JSON、两组 ID 串统一由一次快照结果拼出来，
     * 任何一方缺失都占位，不做二次过滤。
     *
     * @param task    任务
     * @param algoIds 策略里的算法ID串（逗号分隔，对应 b_ai_config.id）
     */
    private void applyAlgoSnapshot(FrameTask task, String algoIds) {
        List<IAiConfigService.AlgoSnapshot> snapshots = aiConfigService.resolveAlgoSnapshots(algoIds);
        if (snapshots.isEmpty()) {
            task.setAlgoNames("");
            task.setAlgoJson("");
            task.setAlgoIds("");
            task.setAlgoConfigIds("");
            return;
        }
        List<String> names = new ArrayList<>(snapshots.size());
        List<String> configIds = new ArrayList<>(snapshots.size());
        List<Map<String, Object>> items = new ArrayList<>(snapshots.size());
        for (IAiConfigService.AlgoSnapshot snapshot : snapshots) {
            names.add(snapshot.name());
            // 目录ID缺失时留空占位：只影响回写时按ID匹配规则（会回落按名称现查），不影响执行端
            configIds.add(snapshot.configId() == null ? "" : String.valueOf(snapshot.configId()));
            AiConfig config = snapshot.configId() == null ? null : aiConfigService.getEnabledById(snapshot.configId());
            // 启用的算法至少要有一个输入参数，否则执行端会拿空请求体去打对方接口，
            // 表面上是"调用成功、没识别到"，排查起来只能翻对接日志。
            // 启用闸门已经拦过这种配置，这里再兜一次：老数据、绕过闸门改库的，都不许静默跑空请求。
            if (config != null && CollUtil.isEmpty(snapshot.params())) {
                throw ServiceException.of("算法「" + snapshot.name() + "」未配置输入参数，任务生成中止");
            }
            // 快照里的参数/鉴权/输出取自启用那一刻的配置，保证一轮调度内所有设备用同一份口径
            // 这里不能用 continue：跳过会让 JSON 比名称串/ID 串短一格，
            // 执行端按第 i 位取算法参数就会整体错位。
            // 目录里查不到（被停用或删了）就放一个只有名称的空对象占位，保持各串同序同长。
            items.add(config == null ? placeholderAlgoItem(snapshot.name()) : buildAlgoItem(config, snapshot));
        }
        task.setAlgoNames(String.join(COMMA, names));
        task.setAlgoIds(String.join(COMMA, configIds));
        task.setAlgoConfigIds(String.join(COMMA, configIds));
        task.setAlgoJson(items.isEmpty() ? "" : JSONUtil.toJsonStr(items));
    }

    /**
     * 目录里查不到算法时的占位项
     * <p>
     * 只保留名称，让 algo_json 的条数与 algo_names / algo_ids 对齐；
     * 执行端读到没有 apiUrl 的项会按「该位置无可用算法」处理，不会去调空地址。
     *
     * @param algoName 策略里写的算法名称
     * @return 占位参数
     */
    private Map<String, Object> placeholderAlgoItem(String algoName) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", algoName);
        // 三个配置键始终写出：执行端按固定结构读，缺键会被当成老快照，
        // 目录里查不到算法时也要给出空列表/空对象，保证每个算法项形状一致。
        item.put("params", new ArrayList<Map<String, Object>>());
        item.put("auth", new LinkedHashMap<String, Object>());
        item.put("outputs", new ArrayList<Map<String, Object>>());
        return item;
    }

    /**
     * 单个算法的参数快照
     * <p>
     * appKey 是密文，绝不写进任务；执行端用信封里的 secrets 解出明文密钥。
     *
     * @param config   算法目录记录
     * @param snapshot 目录解析出的三段配置（输入参数 / 鉴权与传输 / 输出规则）
     * @return 有序的参数字段
     */
    private Map<String, Object> buildAlgoItem(AiConfig config, IAiConfigService.AlgoSnapshot snapshot) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", config.getConfigName());
        item.put("version", config.getVersion());
        item.put("platform", config.getPlatform());
        item.put("apiUrl", config.getApiUrl());
        item.put("appId", config.getAppId());
        item.put("region", config.getRegion());
        item.put("deviceUuid", config.getDeviceUuid());
        item.put("timeout", config.getTimeout());
        item.put("retryTimes", config.getRetryTimes());
        item.put("callMode", config.getCallMode());
        item.put("params", paramItems(snapshot.params()));
        item.put("auth", authItem(snapshot.auth()));
        item.put("outputs", outputItems(snapshot.outputs()));
        return item;
    }

    /**
     * 输入参数快照
     * <p>
     * 字段名与执行端 AlgorithmSpec.ParamSpec 一一对应，改这里必须同步改执行端。
     *
     * @param params 参数配置
     * @return 参数项列表
     */
    private List<Map<String, Object>> paramItems(List<AiParamVo> params) {
        List<Map<String, Object>> items = new ArrayList<>();
        if (CollUtil.isEmpty(params)) {
            return items;
        }
        for (AiParamVo param : params) {
            Map<String, Object> item = new LinkedHashMap<>();
            // 树坐标三件套：执行端按 parentId 递归组对象/数组，按 nodeType 判定容器
            item.put("parentId", param.getParentId());
            item.put("keySegment", param.getKeySegment());
            item.put("nodeType", param.getNodeType());
            // 数组元素类型：nodeType=5 时必填，执行端按它建「新增元素」节点并校验子节点一致性
            item.put("elementType", param.getElementType());
            item.put("paramCategory", param.getParamCategory());
            item.put("paramType", param.getParamType());
            item.put("paramKey", param.getParamKey());
            item.put("valueSource", param.getValueSource());
            item.put("valueExpr", param.getValueExpr());
            item.put("fixedValue", param.getFixedValue());
            item.put("imageMode", param.getImageMode());
            item.put("valueWrap", param.getValueWrap());
            item.put("required", param.getRequired());
            item.put("sortNo", param.getSortNo());
            item.put("secretRef", param.getSecretRef());
            item.put("encryptFlag", param.getEncryptFlag());
            // 以下为兼容旧执行端的附加键，可缺省，但整份快照里不允许再出现 stepNo
            item.put("paramName", param.getParamName());
            item.put("isBase", param.getIsBase());
            item.put("needInput", param.getNeedInput());
            item.put("varName", param.getVarName());
            item.put("dependsOn", param.getDependsOn());
            item.put("id", param.getId());
            items.add(item);
        }
        return items;
    }

    /**
     * 鉴权与传输快照
     *
     * @param auth 鉴权配置
     * @return 鉴权项
     */
    private Map<String, Object> authItem(AiAuthVo auth) {
        Map<String, Object> item = new LinkedHashMap<>();
        if (auth == null) {
            return item;
        }
        item.put("httpMethod", auth.getHttpMethod());
        item.put("contentType", auth.getContentType());
        // 请求头清单：变量行 + 请求头行，每项 {name,enabled,send,sep,segments}
        item.put("headers", auth.getHeaders());
        item.put("authType", auth.getAuthType());
        item.put("headerName", auth.getHeaderName());
        item.put("headerPrefix", auth.getHeaderPrefix());
        item.put("tokenExpr", auth.getTokenExpr());
        item.put("signAlg", auth.getSignAlg());
        item.put("signSource", auth.getSignSource());
        item.put("signOrder", auth.getSignOrder());
        item.put("signTemplate", auth.getSignTemplate());
        item.put("signOutput", auth.getSignOutput());
        item.put("tsUnit", auth.getTsUnit());
        item.put("tsOffsetSeconds", auth.getTsOffsetSeconds());
        item.put("nonceMode", auth.getNonceMode());
        return item;
    }

    /**
     * 输出规则快照
     *
     * @param outputs 输出配置
     * @return 输出项列表
     */
    private List<Map<String, Object>> outputItems(List<AiOutputVo> outputs) {
        List<Map<String, Object>> items = new ArrayList<>();
        if (CollUtil.isEmpty(outputs)) {
            return items;
        }
        for (AiOutputVo output : outputs) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("slot", output.getSlot());
            item.put("fieldName", output.getFieldName());
            item.put("fieldPath", output.getFieldPath());
            item.put("altPaths", output.getAltPaths());
            item.put("valueType", output.getValueType());
            item.put("valueMap", output.getValueMap());
            item.put("compareOp", output.getCompareOp());
            item.put("compareValue", output.getCompareValue());
            item.put("textExtract", output.getTextExtract());
            item.put("regexExpr", output.getRegexExpr());
            item.put("aggregate", output.getAggregate());
            // 取值内容：1 字段值（默认）/ 2 对象键名（键即告警类型类返回用）
            item.put("valueFrom", output.getValueFrom());
            item.put("defaultValue", output.getDefaultValue());
            item.put("required", output.getRequired());
            items.add(item);
        }
        return items;
    }

    /**
     * 读运行态，顺带把没有记录的设备补上（新设备第一次参与调度就能被观测页看见）
     *
     * @param devices 设备列表
     * @return 设备 → 运行态
     */
    private Map<Long, FrameChannelState> loadStates(List<DeviceInfo> devices) {
        Map<Long, FrameChannelState> map = new HashMap<>();
        for (FrameChannelState state : channelStateDao.listAllState()) {
            map.put(state.getDeviceId(), state);
        }
        for (DeviceInfo device : devices) {
            if (!map.containsKey(device.getId())) {
                map.put(device.getId(), channelStateService.getOrCreate(device.getId(), device.getDeviceId(), device.getDeviceName()));
            }
        }
        return map;
    }

    /**
     * 拼投递失败汇总
     *
     * @param counter 计数
     * @return 形如 QUEUE:3
     */
    private String buildFailSummary(Map<FrameDeliverFailReasonEnum, Integer> counter) {
        if (counter.isEmpty()) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        counter.forEach((reason, count) -> parts.add(reason.getSummaryKey() + COLON + count));
        return String.join(COMMA, parts);
    }

    /**
     * 清理过期数据：任务明细按保留天数，轮次按保留轮数
     * <p>
     * 每轮调度末尾顺手清一次，不单独起定时任务：清理量很小，且能保证「有人调度就有人清理」。
     * 两项保留值为空或 ≤0 时跳过对应清理，不会把数据全删掉。
     *
     * @param param 调度参数
     */
    private void cleanup(FrameScheduleParam param) {
        Integer keepDays = param.getDetailKeepDays();
        if (keepDays != null && keepDays > 0) {
            Date before = new Date(System.currentTimeMillis() - keepDays * 24L * 60L * 60L * 1000L);
            int removed = taskDao.deleteBefore(before);
            if (removed > 0) {
                log.info("清理过期抽帧任务明细 {} 条（保留 {} 天）", removed, keepDays);
            }
        }
        Integer keepRounds = param.getTrendKeepRounds();
        if (keepRounds != null && keepRounds > 0) {
            scheduleRoundDao.deleteBeyond(keepRounds);
        }
    }

    /**
     * 分页查询调度轮次
     * <p>
     * 轮次是「这一轮调度发生了什么」的汇总行，带跳过原因与投递失败原因的计数串，页面的调度明细页按轮次展开。
     *
     * @param pageQuery 分页
     * @return 分页结果
     */
    @Override
    public PageResult<FrameScheduleRoundVo> pageRound(PageQuery pageQuery) {
        PageResult<FrameScheduleRound> page = scheduleRoundDao.page(
            plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery.of(), pageQuery);
        List<FrameScheduleRoundVo> list = page.getRecords().stream().map(this::toRoundVo).toList();
        return new PageResult<>(list, page.getTotal());
    }

    /**
     * 查询最近若干轮（趋势图用）
     * <p>
     * 不传或传非法值按 24 轮兜底：一轮 30 秒，24 轮约 12 分钟，正好是页面默认观察窗口。
     *
     * @param count 轮数
     * @return 轮次列表（时间正序）
     */
    @Override
    public List<FrameScheduleRoundVo> listRecentRounds(Integer count) {
        int size = count == null || count <= 0 ? 24 : count;
        return scheduleRoundDao.listRecent(size).stream().map(this::toRoundVo).toList();
    }

    /**
     * 分页查询调度明细（任务）
     *
     * @param query     查询条件
     * @param pageQuery 分页
     * @return 分页结果
     */
    @Override
    public PageResult<FrameTaskVo> pageTask(FrameTaskQuery query, PageQuery pageQuery) {
        PageResult<FrameTask> page = taskDao.page(taskDao.buildQueryWrapper(query), pageQuery);
        List<FrameTask> records = page.getRecords();
        Map<Long, String> nodeNames = toNodeNameMap(records);
        List<FrameTaskVo> vos = records.stream().map(t -> toTaskVo(t, nodeNames)).toList();
        fillImageSource(records, vos);
        return new PageResult<>(vos, page.getTotal());
    }

    /**
     * 查询任务详情
     *
     * @param id 任务主键
     * @return 任务，不存在时返回 null
     */
    @Override
    public FrameTaskVo getTask(Long id) {
        FrameTask task = taskDao.getById(id);
        if (task == null) {
            return null;
        }
        return toTaskVo(task, toNodeNameMap(List.of(task)));
    }

    /**
     * 导出调度明细
     * <p>
     * 与分页查询共用同一套查询条件，但一次性取全量，因此不设上限，导出前应先在页面上把条件收窄。
     *
     * @param query 查询条件
     * @return 列表
     */
    @Override
    public FrameStrategyDrillDownVo getStrategyDrillDown(Long strategyId, FrameTaskQuery taskQuery, PageQuery pageQuery) {
        FrameStrategyDrillDownVo drillDownVo = new FrameStrategyDrillDownVo();
        drillDownVo.setStrategyId(strategyId);
        drillDownVo.setStrategyName(strategyNameOf(strategyId));
        drillDownVo.setStatusCounts(taskDao.countByStatusOfStrategy(strategyId));
        // 任务归属由路径上的 strategyId 固定，请求体里的 strategyId 不允许改归属
        taskQuery.setStrategyId(strategyId);
        drillDownVo.setTasks(pageTask(taskQuery, pageQuery));
        return drillDownVo;
    }

    /**
     * 读取策略名：策略可能已被删除，此时返回 null，页面呈现"原策略已删除"。
     * 任务与帧是独立落库的历史事实，不因策略删除而不可追溯。
     */
    private String strategyNameOf(Long strategyId) {
        FrameStrategy strategy = strategyDao.getById(strategyId);
        return strategy == null ? null : strategy.getStrategyName();
    }

    @Override
    public List<FrameGrabRecordVo> getTaskFrames(Long id) {
        FrameTask task = taskDao.getById(id);
        if (task == null) {
            return List.of();
        }
        List<FrameGrabRecordVo> frames = new ArrayList<>();
        for (FrameGrabRecord record : grabRecordDao.listByTaskNo(task.getTaskNo())) {
            frames.add(MapstructUtils.convert(record, FrameGrabRecordVo.class));
        }
        return frames;
    }

    /**
     * 查询任务的 AI 调用记录（每帧 × 每算法一条）
     * <p>
     * 第二层帧详情换用 AI 调用记录展示：算法名 / 调用时间 / 耗时 / 入参 / 出参都在这张表，
     * 帧记录上的 ai_* 字段只保留主算法汇总。图片按 grab_record_id 回溯帧记录 base64。
     *
     */
    @Override
    public List<AiCallLogVo> getTaskAiLogs(Long id) {
        FrameTask task = taskDao.getById(id);
                if (task == null || StringUtils.isBlank(task.getTaskNo())) {
            return List.of();
        }
        List<AiCallLog> logs = aiCallLogDao.listByTaskNo(task.getTaskNo());
        if (logs.isEmpty()) {
            return List.of();
        }
        // 按 grabRecordId 预取帧图片，行内直接带 base64，前端不必逐条补图
        List<Long> recordIds = logs.stream()
            .map(AiCallLog::getGrabRecordId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        Map<Long, String> imageMap = new HashMap<>();
        if (!recordIds.isEmpty()) {
            for (FrameGrabRecord record : grabRecordDao.listByIds(recordIds)) {
                imageMap.put(record.getId(), record.getImageBase64());
            }
        }
        List<AiCallLogVo> result = new ArrayList<>();
        for (AiCallLog log : logs) {
            AiCallLogVo vo = MapstructUtils.convert(log, AiCallLogVo.class);
            if (log.getGrabRecordId() != null) {
                vo.setImageBase64(imageMap.get(log.getGrabRecordId()));
            }
            result.add(vo);
        }
        return result;
    }

    @Override
    public List<FrameTaskVo> exportTask(FrameTaskQuery query) {
        List<FrameTask> tasks = taskDao.list(taskDao.buildQueryWrapper(query));
        Map<Long, String> nodeNames = toNodeNameMap(tasks);
        List<FrameTaskVo> vos = tasks.stream().map(t -> toTaskVo(t, nodeNames)).toList();
        fillImageSource(tasks, vos);
        return vos;
    }

    /**
     * 按任务行里的执行节点主键批量取节点名称
     * <p>
     * 任务表只存节点主键（1218 消息留痕 R2 口径），名称是展示用的关联信息：
     * 一页任务逐行回查节点表是 N+1，所以一次批量取；节点已删除的主键查不到名称，展示时回「-」。
     *
     * @param tasks 任务行（取其中非空的 nodeId）
     * @return 节点主键 → 节点名称
     */
    private Map<Long, String> toNodeNameMap(List<FrameTask> tasks) {
        List<Long> nodeIds = tasks.stream()
            .map(FrameTask::getNodeId).filter(Objects::nonNull).distinct().toList();
        if (nodeIds.isEmpty()) {
            return Map.of();
        }
        return frameNodeDao.listByIds(nodeIds).stream()
            .collect(Collectors.toMap(FrameNode::getId, FrameNode::getNodeName, (a, b) -> a));
    }

    /**
     * 任务实体转 VO（补中文名），页面与导出共用
     *
     * @param task      任务
     * @param nodeNames 节点主键 → 名称（批量预取，见 {@link #toNodeNameMap}）
     * @return VO
     */
    /**
     * 填充任务的图片来源统计（复用 / 本次取流的帧数量）
     * <p>
     * 帧记录按任务号归集，来源事实是采集端写的 reuse_hit；一张图没回写时数量为 null，
     * 前端用 null 识别「还没有帧记录」。
     *
     */
    private void fillImageSource(List<FrameTask> tasks, List<FrameTaskVo> vos) {
        Set<String> taskNos = tasks.stream()
            .map(FrameTask::getTaskNo)
            .filter(StringUtils::isNotBlank)
            .collect(Collectors.toSet());
        if (taskNos.isEmpty()) {
            return;
        }
        Map<String, Map<Integer, Long>> counts;
        counts = grabRecordDao.reuseSourceCountsByTaskNos(taskNos);
        if (counts.isEmpty()) {
            return;
        }
        for (FrameTaskVo vo : vos) {
            Map<Integer, Long> c = counts.get(vo.getTaskNo());
            if (c == null) {
                continue;
            }
            Long reuse = c.get(1);
            Long grab = c.get(0);
            vo.setReuseFrames(reuse == null ? 0 : reuse.intValue());
            vo.setGrabbedFrames(grab == null ? 0 : grab.intValue());
        }
    }

    private FrameTaskVo toTaskVo(FrameTask task, Map<Long, String> nodeNames) {
        FrameTaskVo vo = new FrameTaskVo();
        vo.setId(task.getId());
        vo.setTaskNo(task.getTaskNo());
        vo.setRoundNo(task.getRoundNo());
        vo.setDeviceId(task.getDeviceId());
        vo.setDeviceCode(task.getDeviceCode());
        vo.setDeviceName(task.getDeviceName());
        vo.setGroupNames(task.getGroupNames());
        vo.setStrategyName(task.getStrategyName());
        vo.setAlgoNames(task.getAlgoNames());
        vo.setTaskType(task.getTaskType());
        vo.setTaskTypeName(FrameTaskTypeEnum.labelOf(task.getTaskType()));
        vo.setStatus(task.getStatus());
        vo.setStatusName(FrameTaskStatusEnum.labelOf(task.getStatus()));
        vo.setSkipReason(task.getSkipReason());
        vo.setSkipReasonName(FrameSkipReasonEnum.labelOf(task.getSkipReason()));
        vo.setDeliverFailReason(task.getDeliverFailReason());
        vo.setDeliverFailReasonName(FrameDeliverFailReasonEnum.labelOf(task.getDeliverFailReason()));
        vo.setFailReason(task.getFailReason());
        vo.setGrabTime(task.getGrabTime());
        vo.setBeginTime(task.getBeginTime());
        vo.setEndTime(task.getEndTime());
        vo.setCostMs(task.getCostMs());
        vo.setNodeId(task.getNodeId());
        vo.setNodeName(task.getNodeId() == null ? null
            : nodeNames.getOrDefault(task.getNodeId(), "-"));
        return vo;
    }

    /**
     * 轮次实体转 VO
     *
     * @param round 轮次
     * @return VO
     */
    private FrameScheduleRoundVo toRoundVo(FrameScheduleRound round) {
        FrameScheduleRoundVo vo = new FrameScheduleRoundVo();
        vo.setId(round.getId());
        vo.setRoundNo(round.getRoundNo());
        vo.setBeginTime(round.getBeginTime());
        vo.setEndTime(round.getEndTime());
        vo.setCostMs(round.getCostMs());
        vo.setTotalDevices(round.getTotalDevices());
        vo.setGeneratedCount(round.getGeneratedCount());
        vo.setDeliveredCount(round.getDeliveredCount());
        vo.setDeliverFailCount(round.getDeliverFailCount());
        vo.setSkipCount(round.getSkipCount());
        vo.setSkipSummary(round.getSkipSummary());
        vo.setFailSummary(round.getFailSummary());
        return vo;
    }
}

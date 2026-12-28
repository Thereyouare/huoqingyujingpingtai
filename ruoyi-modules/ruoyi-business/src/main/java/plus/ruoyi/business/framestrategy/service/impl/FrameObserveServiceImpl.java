package plus.ruoyi.business.framestrategy.service.impl;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.device.dao.IDeviceGroupDao;
import plus.ruoyi.business.device.dao.IDeviceGroupItemDao;
import plus.ruoyi.business.device.dao.IDeviceInfoDao;
import plus.ruoyi.business.device.domain.DeviceGroup;
import plus.ruoyi.business.device.domain.DeviceGroupItem;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.framestrategy.FrameConstants;
import plus.ruoyi.business.framestrategy.dao.IFrameCallLogDao;
import plus.ruoyi.business.framestrategy.dao.IFrameChannelStateDao;
import plus.ruoyi.business.framestrategy.dao.IFrameScheduleParamDao;
import plus.ruoyi.business.framestrategy.domain.FrameChannelState;
import plus.ruoyi.business.framestrategy.domain.vo.EffectiveStrategyVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameChannelHealthVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameDeviceStatVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameApiCostVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameCallTypeStatVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameFailReasonStatVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameObserveVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameStageCostVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameStatusCountVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameTrendVo;
import plus.ruoyi.business.framestrategy.enums.FrameChannelHealthEnum;
import plus.ruoyi.business.framestrategy.enums.FrameRunStatusEnum;
import plus.ruoyi.business.framestrategy.enums.FrameStageEnum;
import plus.ruoyi.business.framestrategy.enums.FrameTaskStatusEnum;
import plus.ruoyi.business.framestrategy.mapper.FrameTaskMapper;
import plus.ruoyi.business.framestrategy.service.IFrameObserveService;
import plus.ruoyi.business.framestrategy.support.FrameStrategyResolver;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 抽帧运行观测服务实现
 * <p>
 * 统计口径写死在代码里而不是散在 SQL 里，是因为页面上的「成功率」必须和调度页看到的失败数对得上：
 * 成功率分母只算「已完成 + 已失败」，被跳过的任务不进分母——设备停用、间隔未到这些跳过本来就不是失败。
 *
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FrameObserveServiceImpl implements IFrameObserveService {

    private static final int DEFAULT_HOURS = 24;
    private static final int MAX_TREND_LIMIT = 2000;
    private static final String TYPE_DAY = "day";
    private static final String HOUR_FORMAT = "%Y-%m-%d %H:00";
    private static final String DAY_FORMAT = "%Y-%m-%d";
    private static final int FAIL_REASON_TOP = 10;
    private static final int FAIL_REASON_MAX_LENGTH = 60;
    private static final String CALL_TYPE_VIDEO_CLOUD = "VIDEO_CLOUD";
    private static final String CALL_TYPE_STREAM = "STREAM";
    private static final String CALL_TYPE_GRAB = "GRAB";
    private static final String CALL_TYPE_FILE = "FILE";
    private static final String CALL_TYPE_AI = "AI";

    private final FrameTaskMapper frameTaskMapper;
    private final IFrameChannelStateDao channelStateDao;
    private final IFrameScheduleParamDao scheduleParamDao;
    private final IDeviceInfoDao deviceInfoDao;
    private final IDeviceGroupDao deviceGroupDao;
    private final IDeviceGroupItemDao deviceGroupItemDao;
    private final FrameStrategyResolver strategyResolver;
    private final IFrameCallLogDao frameCallLogDao;

    /**
     * 观测总览（一个时间窗口内的抽帧大盘）
     * <p>
     * 汇总顺序：先按状态计任务数，再按设备取平均耗时并用「参与统计的任务数」加权汇总，
     * 最后用同一个分母算成功率与失败率。
     * <p>
     * 口径要点：
     * 1) 成功率分母只算「已完成 + 已失败」，被跳过的任务不进分母——设备停用、间隔未到这些跳过本来就不是失败；
     * 2) 耗时用加权平均而不是「设备平均值的再平均」，设备任务量差异很大时后者会被小设备拉偏；
     * 3) 接口耗时单独统计（要求两个时间都有值），无样本时留空由页面显示「—」，避免被误读成零耗时。
     *
     * @param hours 统计窗口（小时），为空或非法时按 24 小时
     * @return 观测总览
     */
    @Override
    public FrameObserveVo getObserve(Integer hours) {
        int window = normalizeHours(hours);
        Date begin = windowBegin(window);
        List<FrameStatusCountVo> statusCounts = frameTaskMapper.statusCounts(begin);
        List<FrameDeviceStatVo> deviceStats = frameTaskMapper.deviceStats(begin);

        int taskCount = 0;
        int done = 0;
        int fail = 0;
        int skip = 0;
        // 按任务状态计任务数：成功/失败/跳过分别落袋
        for (FrameStatusCountVo row : statusCounts) {
            int count = row.getCount() == null ? 0 : row.getCount().intValue();
            taskCount += count;
            if (FrameTaskStatusEnum.DONE.getCode().equals(row.getStatus())) {
                done += count;
            } else if (FrameTaskStatusEnum.FAILED.getCode().equals(row.getStatus())) {
                fail += count;
            } else if (FrameTaskStatusEnum.SKIPPED.getCode().equals(row.getStatus())) {
                skip += count;
            }
        }

        long costSum = 0L;
        long grabSum = 0L;
        long countedSum = 0L;
        // 耗时按「设备均值 × 该设备参与统计的任务数」加权汇总，简单平均会被小设备拉偏
        for (FrameDeviceStatVo device : deviceStats) {
            long counted = device.getCountedCount() == null ? 0L : device.getCountedCount();
            countedSum += counted;
            costSum += (device.getAvgCostMs() == null ? 0L : device.getAvgCostMs()) * counted;
            grabSum += (device.getAvgGrabCostMs() == null ? 0L : device.getAvgGrabCostMs()) * counted;
        }

        FrameObserveVo vo = new FrameObserveVo();
        vo.setHours(window);
        vo.setTotalDevices(deviceInfoDao.listAll().size());
        vo.setActiveDevices(deviceStats.size());
        vo.setTaskCount(taskCount);
        vo.setDoneCount(done);
        vo.setFailCount(fail);
        vo.setSkipCount(skip);
        vo.setSuccessRate(rate(done, done + fail));
        vo.setFailRate(rate(fail, done + fail));
        vo.setAvgCostMs(countedSum == 0 ? 0L : costSum / countedSum);
        vo.setAvgGrabCostMs(countedSum == 0 ? 0L : grabSum / countedSum);
        vo.setSampleCount((int) countedSum);
        // 接口耗时单独取：它只统计「两个时间都有值」的任务，样本数可能与任务数不等
        FrameApiCostVo apiCost = frameTaskMapper.apiCost(begin);
        if (apiCost != null && apiCost.getApiSampleCount() != null && apiCost.getApiSampleCount() > 0) {
            vo.setAvgApiCostMs(apiCost.getAvgApiCostMs());
            vo.setApiSampleCount(apiCost.getApiSampleCount());
        } else {
            // 没有样本时留 null，页面显示「—」——用 0 会被误读成「接口零耗时」
            vo.setAvgApiCostMs(null);
            vo.setApiSampleCount(0);
        }
        vo.setFailRateThreshold(scheduleParamDao.getParam().getFailRateThreshold());
        return vo;
    }

    /**
     * 抽帧趋势
     * <p>
     * 按小时或按天分桶，返回每个桶的任务量与成功/失败数，页面用来画趋势线。
     * 分桶在库里按时间格式串分组（{@code %Y-%m-%d %H:00} / {@code %Y-%m-%d}），
     * 这样相邻两台控制面节点按同一口径出图，不会因为应用服务器时区或语言环境算出不同的桶键。
     *
     * @param hours 统计窗口（小时）
     * @param type  day=按天，其它=按小时
     * @return 趋势点列表（时间正序）
     */
    @Override
    public List<FrameTrendVo> getTrend(Integer hours, String type) {
        int window = normalizeHours(hours);
        String format = TYPE_DAY.equalsIgnoreCase(type) ? DAY_FORMAT : HOUR_FORMAT;
        return frameTaskMapper.trend(windowBegin(window), format);
    }

    /**
     * 通道健康列表（按设备逐行给出健康结论）
     * <p>
     * 每行把四路信息拼在一起：任务统计（成功率、失败次数、最后一次时间）、运行态（状态与暂停原因）、
     * 当前生效策略与所属分组、健康级别。
     * <p>
     * 健康级别是「相对平台平均」判的，不是绝对阈值：先算全平台加权平均抓帧耗时，
     * 再拿每台设备与它比，避免整体网络变慢时所有设备一起亮红灯。
     * 排序把异常放在最前、亚健康其次——出问题的设备不该藏在一百多行之后。
     *
     * @param hours 统计窗口（小时）
     * @return 健康列表（异常优先）
     */
    @Override
    public List<FrameChannelHealthVo> pageChannelHealth(Integer hours) {
        int window = normalizeHours(hours);
        Date begin = windowBegin(window);
        List<FrameDeviceStatVo> stats = frameTaskMapper.deviceStats(begin);
        if (stats.isEmpty()) {
            return List.of();
        }
        Map<Long, DeviceInfo> deviceMap = new HashMap<>();
        for (DeviceInfo device : deviceInfoDao.listAll()) {
            deviceMap.put(device.getId(), device);
        }
        List<Long> deviceIds = stats.stream().map(FrameDeviceStatVo::getDeviceId).filter(java.util.Objects::nonNull).toList();
        Map<Long, EffectiveStrategyVo> strategyMap = strategyResolver.resolveAll(deviceIds);
        Map<Long, FrameChannelState> stateMap = new HashMap<>();
        for (FrameChannelState state : channelStateDao.listAllState()) {
            stateMap.put(state.getDeviceId(), state);
        }
        Map<Long, String> groupNames = loadGroupNames(deviceIds);

        long grabTotal = 0L;
        long grabCount = 0L;
        for (FrameDeviceStatVo device : stats) {
            long counted = device.getCountedCount() == null ? 0L : device.getCountedCount();
            if (counted > 0 && device.getAvgGrabCostMs() != null) {
                grabTotal += device.getAvgGrabCostMs() * counted;
                grabCount += counted;
            }
        }
        double platformAvgGrab = grabCount == 0 ? 0.0 : (double) grabTotal / grabCount;

        List<FrameChannelHealthVo> list = new ArrayList<>(stats.size());
        for (FrameDeviceStatVo device : stats) {
            DeviceInfo info = deviceMap.get(device.getDeviceId());
            FrameChannelState state = stateMap.get(device.getDeviceId());
            EffectiveStrategyVo strategy = strategyMap.get(device.getDeviceId());
            FrameChannelHealthVo vo = new FrameChannelHealthVo();
            vo.setDeviceId(device.getDeviceId());
            vo.setDeviceCode(info == null ? "" : info.getDeviceId());
            vo.setDeviceName(info == null ? "" : info.getDeviceName());
            vo.setGroupNames(groupNames.getOrDefault(device.getDeviceId(), ""));
            vo.setStrategyName(strategy == null ? "" : strategy.getStrategyName());
            vo.setRunStatus(state == null ? FrameRunStatusEnum.NORMAL.getCode() : state.getRunStatus());
            vo.setRunStatusName(FrameRunStatusEnum.labelOf(vo.getRunStatus()));
            vo.setFailCount(device.getFailCount() == null ? 0 : device.getFailCount().intValue());
            vo.setAvgGrabCostMs(device.getAvgGrabCostMs());
            vo.setLastGrabTime(device.getLastTaskTime());
            vo.setMainFailReason(device.getMainFailReason());
            vo.setPauseReason(state == null ? null : state.getPauseReason());
            double successRate = rate(device.getDoneCount() == null ? 0 : device.getDoneCount().intValue(),
                device.getCountedCount() == null ? 0 : device.getCountedCount().intValue());
            vo.setSuccessRate(successRate);
            FrameChannelHealthEnum health = judgeHealth(state, successRate, device.getAvgGrabCostMs(), platformAvgGrab);
            vo.setHealthStatus(health.getCode());
            vo.setHealthStatusName(health.getLabel());
            list.add(vo);
        }
        // 异常的在最前面，其次亚健康：出问题的设备不该藏在一百多行后面
        list.sort(Comparator.comparing(FrameChannelHealthVo::getHealthStatus).reversed());
        return list;
    }

    /**
     * 各阶段耗时（抓流 / 解码 / 编码 / 推送）
     * <p>
     * 四个阶段各自从任务表取耗时样本再求分位值，样本上限 {@code MAX_TREND_LIMIT} 条，
     * 防止窗口拉长后把几十万行拉进内存。样本为空时该阶段返回零值而不是报错，
     * 页面据此显示「本窗口无样本」，而不是整块图表消失。
     *
     * @param hours 统计窗口（小时）
     * @return 四个阶段的耗时统计（顺序与 {@code FrameStageEnum} 一致）
     */
    @Override
    public List<FrameStageCostVo> listStageCost(Integer hours) {
        int window = normalizeHours(hours);
        Date begin = windowBegin(window);
        List<FrameStageCostVo> list = new ArrayList<>(FrameStageEnum.values().length);
        for (FrameStageEnum stage : FrameStageEnum.values()) {
            List<Integer> samples = switch (stage) {
                case GRAB -> frameTaskMapper.grabStageSamples(begin, MAX_TREND_LIMIT);
                case DECODE -> frameTaskMapper.decodeStageSamples(begin, MAX_TREND_LIMIT);
                case ENCODE -> frameTaskMapper.encodeStageSamples(begin, MAX_TREND_LIMIT);
                case PUSH -> frameTaskMapper.pushStageSamples(begin, MAX_TREND_LIMIT);
            };
            list.add(buildStageCost(stage, samples));
        }
        return list;
    }

    /**
     * 失败原因分布（Top N）
     * <p>
     * 首选按「调用日志 + 调用类型」聚合：只有调用日志能分清「视频云取地址失败」和「算法超时」，
     * 而任务表上的 fail_reason 只是一句拼好的文字，运维没法据此判断该找视频云还是找算法方。
     * 调用日志还没有数据时（执行端未接入）回落到按任务表聚合，保证页面不至于空着。
     *
     * @param hours 统计窗口（小时）
     * @return 失败原因列表（按次数倒序，最多 {@code FAIL_REASON_TOP} 条）
     */
    @Override
    public List<FrameFailReasonStatVo> listFailReasonStats(Integer hours) {
        int window = normalizeHours(hours);
        Date begin = windowBegin(window);
        // 首选调用日志：能分清「视频云取地址失败」和「算法超时」，这是运维真正要区分的东西
        List<FrameCallTypeStatVo> byType = frameCallLogDao.countFailByCallType(begin, FAIL_REASON_TOP);
        List<FrameFailReasonStatVo> list = new ArrayList<>(byType.size());
        int total = 0;
        for (FrameCallTypeStatVo item : byType) {
            total += item.getFailCount() == null ? 0 : item.getFailCount();
        }
        for (FrameCallTypeStatVo item : byType) {
            FrameFailReasonStatVo vo = new FrameFailReasonStatVo();
            vo.setCallType(item.getCallType());
            vo.setCallTypeName(callTypeName(item.getCallType()));
            // 展示成「VIDEO_CLOUD（视频云取地址）」的形式，前端图表直接当标签用
            String label = vo.getCallTypeName() + "：" + StrUtil.nullToEmpty(item.getLastError());
            vo.setReason(StrUtil.subPre(label, FAIL_REASON_MAX_LENGTH));
            vo.setCount(item.getFailCount() == null ? 0 : item.getFailCount());
            vo.setRatio(rate(vo.getCount(), total));
            list.add(vo);
        }
        if (!list.isEmpty()) {
            return list;
        }
        // 兜底：调用日志还没接上（执行端未上线）时仍按任务表聚合，页面不至于空着
        List<FrameFailReasonStatVo> fallback = frameTaskMapper.failReasons(begin, FAIL_REASON_TOP);
        int fbTotal = 0;
        for (FrameFailReasonStatVo vo : fallback) {
            fbTotal += vo.getCount() == null ? 0 : vo.getCount();
        }
        for (FrameFailReasonStatVo vo : fallback) {
            vo.setRatio(rate(vo.getCount() == null ? 0 : vo.getCount(), fbTotal));
        }
        return fallback;
    }

    /**
     * 调用类型中文名
     * <p>
     * 不用字典翻译：这五个值是执行端与控制面的代码契约（见 {@code b_frame_call_log.call_type}），
     * 走字典反而多一处「字典没配就显示英文」的风险。
     *
     * @param callType 类型编码
     * @return 中文名，未知类型原样返回
     */
    private String callTypeName(String callType) {
        if (callType == null) {
            return "未知";
        }
        return switch (callType) {
            case CALL_TYPE_VIDEO_CLOUD -> "视频云取地址";
            case CALL_TYPE_STREAM -> "拉流";
            case CALL_TYPE_GRAB -> "抽帧";
            case CALL_TYPE_FILE -> "落盘";
            case CALL_TYPE_AI -> "算法调用";
            default -> callType;
        };
    }

    /**
     * 导出观测数据
     * <p>
     * 导出内容与页面上的通道健康表完全一致（同一个方法产出），保证「看到的」和「导出的」口径统一，
     * 不做二次统计。
     *
     * @param hours 统计窗口（小时）
     * @return 健康列表
     */
    @Override
    public List<FrameChannelHealthVo> exportObserve(Integer hours) {
        return pageChannelHealth(hours);
    }

    /**
     * 组装单阶段耗时
     *
     * @param stage   阶段
     * @param samples 样本（毫秒）
     * @return VO
     */
    private FrameStageCostVo buildStageCost(FrameStageEnum stage, List<Integer> samples) {
        FrameStageCostVo vo = new FrameStageCostVo();
        vo.setStage(stage.getCode());
        vo.setStageName(stage.getLabel());
        List<Integer> list = samples == null ? List.of() : samples.stream().filter(java.util.Objects::nonNull).sorted().toList();
        vo.setSampleCount(list.size());
        vo.setSampleEnough(list.size() >= FrameConstants.MIN_P95_SAMPLE);
        if (list.isEmpty()) {
            vo.setAvgMs(0L);
            vo.setP95Ms(0L);
            vo.setMaxMs(0L);
            return vo;
        }
        long sum = 0L;
        for (Integer value : list) {
            sum += value;
        }
        vo.setAvgMs(sum / list.size());
        // P95 用「排序后取第 95 百分位下标」算：MySQL 8 没有 PERCENTILE_CONT，避免窗口函数在不同版本上的写法差异。
        // 样本数不足 MIN_P95_SAMPLE 时样本够不够的标记会置否，页面据此提示「样本不足仅供参考」
        int index = (int) Math.ceil(list.size() * 0.95) - 1;
        vo.setP95Ms((long) list.get(Math.max(0, Math.min(index, list.size() - 1))));
        vo.setMaxMs((long) list.get(list.size() - 1));
        return vo;
    }

    /**
     * 判定通道健康度
     * <p>
     * 判定顺序：运行态异常暂停 → 成功率 ≤0 → 成功率低于 {@code HEALTH_SUCCESS_RATE_SUB} → 取流耗时超过
     * 平台均值的 {@code HEALTH_SLOW_RATIO} 倍 → 正常。
     * 成功率与耗时都用「相对」口径而非绝对分钟数：不同厂家的设备取流耗时天然差很多，
     * 用绝对阈值只会让低端设备永远亮黄灯。
     *
     * @param state         运行态
     * @param successRate   窗口成功率
     * @param avgGrabCost   该设备平均取流耗时
     * @param platformAvg   全平台平均取流耗时
     * @return 健康度
     */
    private FrameChannelHealthEnum judgeHealth(FrameChannelState state, double successRate,
                                               Long avgGrabCost, double platformAvg) {
        if (state != null && FrameRunStatusEnum.ABNORMAL_PAUSE.getCode().equals(state.getRunStatus())) {
            return FrameChannelHealthEnum.ABNORMAL;
        }
        if (successRate <= 0) {
            return FrameChannelHealthEnum.ABNORMAL;
        }
        if (successRate < FrameConstants.HEALTH_SUCCESS_RATE_SUB) {
            return FrameChannelHealthEnum.SUB_HEALTHY;
        }
        if (avgGrabCost != null && platformAvg > 0 && avgGrabCost > platformAvg * FrameConstants.HEALTH_SLOW_RATIO) {
            return FrameChannelHealthEnum.SUB_HEALTHY;
        }
        return FrameChannelHealthEnum.NORMAL;
    }

    /**
     * 读设备分组名
     *
     * @param deviceIds 设备主键
     * @return 设备 → 分组名
     */
    private Map<Long, String> loadGroupNames(List<Long> deviceIds) {
        Map<Long, String> result = new HashMap<>();
        if (deviceIds == null || deviceIds.isEmpty()) {
            return result;
        }
        Map<Long, List<Long>> deviceToGroups = new HashMap<>();
        for (DeviceGroupItem item : deviceGroupItemDao.listByDeviceIds(deviceIds)) {
            deviceToGroups.computeIfAbsent(item.getDeviceId(), k -> new ArrayList<>()).add(item.getGroupId());
        }
        List<Long> allGroupIds = deviceToGroups.values().stream().flatMap(List::stream).distinct().toList();
        if (allGroupIds.isEmpty()) {
            return result;
        }
        Map<Long, String> nameById = new HashMap<>();
        for (DeviceGroup group : deviceGroupDao.listByIds(allGroupIds)) {
            nameById.put(group.getId(), group.getGroupName());
        }
        deviceToGroups.forEach((deviceId, groupIds) -> {
            List<String> names = new ArrayList<>();
            for (Long groupId : groupIds) {
                String name = nameById.get(groupId);
                if (name != null) {
                    names.add(name);
                }
            }
            result.put(deviceId, String.join("、", names));
        });
        return result;
    }

    /**
     * 百分比（保留两位小数）
     *
     * @param part  分子
     * @param total 分母
     * @return 百分比，分母为 0 时返回 0
     */
    private double rate(int part, int total) {
        if (total <= 0) {
            return 0.0;
        }
        return BigDecimal.valueOf(part * 100.0 / total).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * 归一化窗口小时数
     *
     * @param hours 入参
     * @return 有效小时数
     */
    private int normalizeHours(Integer hours) {
        if (hours == null || hours <= 0) {
            return DEFAULT_HOURS;
        }
        return hours;
    }

    /**
     * 窗口起点
     *
     * @param hours 小时数
     * @return 时间
     */
    private Date windowBegin(int hours) {
        return new Date(System.currentTimeMillis() - hours * 60L * 60L * 1000L);
    }
}

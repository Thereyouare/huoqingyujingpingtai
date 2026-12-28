package plus.ruoyi.business.mq.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.mq.dao.IMqMessageDao;
import plus.ruoyi.business.mq.domain.MqMessage;
import plus.ruoyi.business.mq.domain.MqPipeline;
import plus.ruoyi.business.mq.domain.vo.MqPipelineRatioVo;
import plus.ruoyi.business.mq.domain.vo.MqProgressVo;
import plus.ruoyi.business.mq.domain.vo.MqQueueStatusVo;
import plus.ruoyi.business.mq.domain.vo.MqStatVo;
import plus.ruoyi.business.mq.domain.vo.MqTrendVo;
import plus.ruoyi.business.mq.enums.MqBizTypeEnum;
import plus.ruoyi.business.mq.enums.MqLagStateEnum;
import plus.ruoyi.business.mq.enums.MqMessageStatusEnum;
import plus.ruoyi.business.mq.service.IMqMonitorService;
import plus.ruoyi.business.mq.service.IMqPipelineService;
import plus.ruoyi.business.notify.dao.INotifyRecordDao;
import plus.ruoyi.business.notify.domain.NotifyRecord;
import plus.ruoyi.business.notify.domain.vo.NotifyChannelVo;
import plus.ruoyi.business.notify.enums.NotifyChannelTypeEnum;
import plus.ruoyi.business.notify.enums.NotifyEventTypeEnum;
import plus.ruoyi.business.notify.enums.NotifySendStatusEnum;
import plus.ruoyi.business.notify.service.INotifyChannelService;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.common.redis.utils.RedisUtils;
import plus.ruoyi.system.core.domain.vo.SysUserVo;
import plus.ruoyi.system.core.service.ISysUserService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 消息中枢监控服务实现。
 * <p>
 * 指标口径统一为「库内状态」：队列里只传 id，Kafka 的 lag 反映不出库里还有多少条没处理完，
 * 所以待处理量一律 countPending，消费速率一律按 consume_time 的时间窗口统计。
 * <p>
 * 对外提供四类视图：顶部统计（全库口径）、队列状态（按管道看速率与预计追平时间）、
 * 生产/消费趋势（按时间桶聚合）、消费进度（各状态的累计条数）。积压预警不走独立表，直接落通知记录。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MqMonitorServiceImpl implements IMqMonitorService {

    /** 队列状态默认统计窗口（分钟） */
    private static final int DEFAULT_QUEUE_WINDOW_MINUTES = 5;

    /** 趋势默认窗口（分钟） */
    private static final int DEFAULT_TREND_WINDOW_MINUTES = 60;

    /** 窗口上限：再大就变成全表扫描，页面下拉也只到 60 分钟 */
    private static final int MAX_WINDOW_MINUTES = 1440;

    /** 预警采样固定按 5 分钟窗口算速率，避免一次采样扫太宽 */
    private static final int WARN_WINDOW_MINUTES = 5;

    /** 预警抑制锁前缀：同一管道在一个预警间隔内只提醒一次 */
    private static final String LAG_WARN_LOCK_PREFIX = "mq:lag:warn:";

    /** 找不到站内消息渠道时的占位渠道ID（列不允许为空，用 0 明确表示「系统预警，无真实渠道」） */
    private static final long PLACEHOLDER_CHANNEL_ID = 0L;

    private final IMqPipelineService mqPipelineService;
    private final IMqMessageDao mqMessageDao;
    private final INotifyRecordDao notifyRecordDao;
    private final INotifyChannelService notifyChannelService;
    private final ISysUserService sysUserService;

    /**
     * 顶部统计：全库待消费量、今日消费与最终失败数、今日平均耗时、阻塞管道数、按业务类型的积压分布
     * <p>
     * 「今日」按服务器零点切；阻塞判定与队列状态页共用同一套窗口口径（默认 5 分钟）。
     *
     * @return 统计视图
     */
    @Override
    public MqStatVo getStatistics() {
        Date now = DateUtils.getNowDate();
        Date todayStart = DateUtil.beginOfDay(now);
        Date windowStart = new Date(now.getTime() - DEFAULT_QUEUE_WINDOW_MINUTES * 60L * 1000L);
        long windowSeconds = DEFAULT_QUEUE_WINDOW_MINUTES * 60L;

        MqStatVo stat = new MqStatVo();
        stat.setPendingCount(mqMessageDao.countPendingAll());
        stat.setConsumedToday(mqMessageDao.countConsumedSinceAll(todayStart));
        stat.setFailedToday(mqMessageDao.countFinalFailedSinceAll(todayStart));
        stat.setAvgConsumeMs(avgConsumeMs(todayStart, now));

        List<MqPipeline> pipelines = mqPipelineService.listEnabled();
        long blockedCount = 0;
        List<MqPipelineRatioVo> ratios = new ArrayList<>();
        for (MqPipeline pipeline : pipelines) {
            long pending = mqMessageDao.countPending(pipeline.getId());
            long consumedInWindow = mqMessageDao.countConsumedSince(pipeline.getId(), windowStart);
            if (MqLagStateEnum.BLOCKED.getCode().equals(judgeState(pipeline, pending, consumedInWindow, windowStart))) {
                blockedCount++;
            }
            MqPipelineRatioVo ratio = new MqPipelineRatioVo();
            ratio.setBizTypeName(MqBizTypeEnum.labelOf(pipeline.getBizType()));
            ratio.setPendingCount(pending);
            ratio.setConsumeRate(computeRate(consumedInWindow, windowSeconds));
            ratios.add(ratio);
        }
        stat.setBlockedPipelineCount(blockedCount);
        stat.setRatioList(ratios);
        return stat;
    }

    /**
     * 队列状态：按启用管道逐个给出积压量、窗口消费速率、预计追平时间与状态
     *
     * @param minutes 统计窗口（分钟），为空取默认 5 分钟，超上限按上限收敛
     * @return 队列状态列表
     */
    @Override
    public List<MqQueueStatusVo> listQueueStatus(Integer minutes) {
        int window = resolveWindow(minutes, DEFAULT_QUEUE_WINDOW_MINUTES);
        long windowSeconds = window * 60L;
        Date now = DateUtils.getNowDate();
        Date windowStart = new Date(now.getTime() - windowSeconds * 1000L);

        List<MqQueueStatusVo> list = new ArrayList<>();
        for (MqPipeline pipeline : mqPipelineService.listEnabled()) {
            long pending = mqMessageDao.countPending(pipeline.getId());
            long consumedInWindow = mqMessageDao.countConsumedSince(pipeline.getId(), windowStart);
            BigDecimal rate = computeRate(consumedInWindow, windowSeconds);

            MqQueueStatusVo vo = new MqQueueStatusVo();
            vo.setPipelineId(pipeline.getId());
            vo.setPipelineName(pipeline.getPipelineName());
            vo.setTopicName(pipeline.getTopicName());
            vo.setConsumerGroup(pipeline.getConsumerGroup());
            vo.setPendingCount(pending);
            vo.setConsumedCount(mqMessageDao.countByStatus(pipeline.getId(), MqMessageStatusEnum.CONSUMED.getCode()));
            vo.setRatePerSecond(rate);
            vo.setLagMinutes(resolveLagMinutes(pending, rate));
            vo.setLagState(judgeState(pipeline, pending, consumedInWindow, windowStart));
            vo.setLastConsumeTime(mqMessageDao.lastConsumeTime(pipeline.getId()));
            vo.setLastProduceTime(mqMessageDao.lastProduceTime(pipeline.getId()));
            list.add(vo);
        }
        return list;
    }

    /**
     * 生产/消费趋势：按时间桶统计各时段的入队数与消费完成数
     * <p>
     * 窗口 ≤60 分钟按 1 分钟一桶，更长窗口按 5 分钟一桶，起点对齐到整桶，
     * 保证相邻两次刷新的时间标签稳定、不会整条折线横向抖动。
     *
     * @param pipelineId 管道ID，为空统计全部管道
     * @param minutes    窗口（分钟），为空取默认 60 分钟
     * @return 趋势点列表（连续的时间桶，无数据补 0）
     */
    @Override
    public List<MqTrendVo> getQueueTrend(Long pipelineId, Integer minutes) {
        int window = resolveWindow(minutes, DEFAULT_TREND_WINDOW_MINUTES);
        // 窗口越大桶越粗：60 分钟以内按分钟画点，更长窗口按 5 分钟一桶，避免一次返回几百个点
        int bucketMinutes = window <= 60 ? 1 : 5;
        long bucketMillis = bucketMinutes * 60L * 1000L;
        Date now = DateUtils.getNowDate();
        long endMs = now.getTime();
        long beginMs = endMs - window * 60L * 1000L;
        // 对齐到整桶，保证相邻两次刷新时间桶的标签稳定
        beginMs = beginMs - beginMs % bucketMillis;
        Date begin = new Date(beginMs);
        Date end = new Date(endMs);

        Map<String, Long> produceBuckets = countBuckets(
            mqMessageDao.listProduceTimes(pipelineId, begin, end), bucketMillis, true);
        Map<String, Long> consumeBuckets = countBuckets(
            mqMessageDao.listConsumeTimes(pipelineId, begin, end), bucketMillis, false);

        List<MqTrendVo> trend = new ArrayList<>();
        for (long bucketStart = beginMs; bucketStart <= endMs; bucketStart += bucketMillis) {
            String label = DateUtil.format(new Date(bucketStart), "HH:mm");
            MqTrendVo vo = new MqTrendVo();
            vo.setTimePoint(label);
            vo.setProduceCount(produceBuckets.getOrDefault(label, 0L));
            vo.setConsumeCount(consumeBuckets.getOrDefault(label, 0L));
            trend.add(vo);
        }
        return trend;
    }

    /**
     * 消费进度：按管道统计各终态的累计条数、最早待消费时间与最近消费时间
     * <p>
     * 只读视图，不提供位点重置：位点由执行端自行提交，控制面强行改写会造成重复消费。
     *
     * @return 进度列表
     */
    @Override
    public List<MqProgressVo> listProgress() {
        List<MqProgressVo> list = new ArrayList<>();
        for (MqPipeline pipeline : mqPipelineService.listEnabled()) {
            MqProgressVo vo = new MqProgressVo();
            vo.setPipelineId(pipeline.getId());
            vo.setPipelineName(pipeline.getPipelineName());
            vo.setConsumerGroup(pipeline.getConsumerGroup());
            vo.setPendingCount(mqMessageDao.countPending(pipeline.getId()));
            vo.setConsumedCount(mqMessageDao.countByStatus(pipeline.getId(),
                MqMessageStatusEnum.CONSUMED.getCode()));
            vo.setFinalFailedCount(mqMessageDao.countByStatus(pipeline.getId(),
                MqMessageStatusEnum.FINAL_FAILED.getCode()));
            vo.setCanceledCount(mqMessageDao.countByStatus(pipeline.getId(),
                MqMessageStatusEnum.CANCELED.getCode()));
            vo.setEarliestPendingTime(mqMessageDao.earliestPendingTime(pipeline.getId()));
            vo.setLastConsumeTime(mqMessageDao.lastConsumeTime(pipeline.getId()));
            list.add(vo);
        }
        return list;
    }

    /**
     * 积压预警采样：遍历启用管道，积压达到阈值的写一条预警并计数
     * <p>
     * 先抢锁再算速率：抢不到锁说明本间隔内已经提醒过，没必要再做统计。
     * 阈值与抑制间隔都读管道配置，未配置阈值视为不预警。
     *
     * @return 本轮实际写出的预警条数
     */
    @Override
    public int sampleAndWarn() {
        Date now = DateUtils.getNowDate();
        Date windowStart = new Date(now.getTime() - WARN_WINDOW_MINUTES * 60L * 1000L);
        long windowSeconds = WARN_WINDOW_MINUTES * 60L;
        int warned = 0;
        for (MqPipeline pipeline : mqPipelineService.listEnabled()) {
            long pending = mqMessageDao.countPending(pipeline.getId());
            long threshold = pipeline.getLagWarnThreshold() == null ? Long.MAX_VALUE : pipeline.getLagWarnThreshold();
            if (pending <= 0 || pending < threshold) {
                continue;
            }
            if (!acquireWarnLock(pipeline)) {
                continue;
            }
            long consumedInWindow = mqMessageDao.countConsumedSince(pipeline.getId(), windowStart);
            BigDecimal rate = computeRate(consumedInWindow, windowSeconds);
            long lagMinutes = resolveLagMinutes(pending, rate);
            writeWarnRecord(pipeline, pending, threshold, rate, lagMinutes);
            warned++;
        }
        return warned;
    }

    /**
     * 抢占预警抑制锁。
     * <p>
     * 不主动释放：租约到期才释放，租约长度正好等于管道的预警间隔，
     * 于是「同一管道一个间隔内只提醒一次」由 Redis 天然实现，不需要额外的标记字段。
     *
     * @param pipeline 管道
     * @return 抢到锁返回 true
     */
    private boolean acquireWarnLock(MqPipeline pipeline) {
        // 配置缺失时按最短间隔（1 分钟）抑制，避免空配置导致每轮调度都发一条预警
        int intervalMinutes = pipeline.getLagWarnIntervalMinutes() == null || pipeline.getLagWarnIntervalMinutes() <= 0
            ? 1 : pipeline.getLagWarnIntervalMinutes();
        RLock lock = RedisUtils.getLock(LAG_WARN_LOCK_PREFIX + pipeline.getId());
        try {
            return lock.tryLock(0, intervalMinutes, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("获取积压预警锁被中断：pipelineId={}", pipeline.getId(), e);
            return false;
        }
    }

    /**
     * 写一条积压预警记录。
     * <p>
     * 预警作为通知记录落库，而不是在消息中枢另建一张预警表：
     * 通知记录页本来就按事件类型聚合，运维只看一处就能把「告警-工单-积压」串起来。
     *
     * @param pipeline  管道
     * @param pending   当前积压条数
     * @param threshold 预警阈值
     * @param rate      当前消费速率
     * @param lagMinutes 预计追平分钟数，无法估算时为 -1
     */
    private void writeWarnRecord(MqPipeline pipeline, long pending, long threshold, BigDecimal rate, long lagMinutes) {
        NotifyChannelVo stationChannel = findStationChannel();
        NotifyRecord record = new NotifyRecord();
        record.setEventType(NotifyEventTypeEnum.QUEUE_LAG.getCode());
        record.setBizId(pipeline.getId());
        record.setBizNo(StrUtil.subPre(pipeline.getPipelineName(), 64));
        // channel_type 在通知记录表上是 NOT NULL 且限定字典值，站内消息是唯一「不依赖外部网关」的类型
        record.setChannelType(NotifyChannelTypeEnum.IN_SITE.getCode());
        record.setChannelId(stationChannel == null ? PLACEHOLDER_CHANNEL_ID : stationChannel.getId());
        record.setChannelName(stationChannel == null ? "消息中枢预警" : stationChannel.getChannelName());
        record.setReceiverInfo(buildReceiverInfo(pipeline.getWarnReceiverIds()));
        record.setSendCount(1);
        record.setSendTime(DateUtils.getNowDate());
        if (stationChannel == null) {
            // 没有站内渠道也照样落库：预警是「发生过的事实」，不能因为渠道没配就把记录丢掉
            record.setSendStatus(NotifySendStatusEnum.FAILED.intCode());
            record.setFailReason("未配置站内消息渠道，预警仅落库未送达");
        } else {
            record.setSendStatus(NotifySendStatusEnum.DELIVERED.intCode());
        }
        String content = StrUtil.format(
            "消息管道「{}」积压 {} 条，已超过阈值 {} 条；最近 5 分钟消费速率 {} 条/秒，预计约 {} 分钟追平。"
                + "排查顺序：1) 消费节点是否在线；2) Topic 分区与消费组是否匹配；3) 业务处理是否变慢。",
            pipeline.getPipelineName(), pending, threshold, rate.toPlainString(),
            lagMinutes < 0 ? "无法估算（当前窗口零消费）" : lagMinutes);
        try {
            notifyRecordDao.insert(record);
            log.warn("消息积压预警已落库：pipeline={}, pending={}, threshold={}, content={}",
                pipeline.getPipelineName(), pending, threshold, content);
        } catch (Exception e) {
            // 预警失败不能拖垮调度任务本身：记错误日志，下一轮继续采样
            log.error("消息积压预警落库失败：pipeline={}", pipeline.getPipelineName(), e);
        }
    }

    /**
     * 找一条启用的站内消息渠道。
     *
     * @return 渠道，找不到返回 null
     */
    private NotifyChannelVo findStationChannel() {
        try {
            List<NotifyChannelVo> channels = notifyChannelService.listEnabled();
            if (CollUtil.isNotEmpty(channels)) {
                return channels.stream()
                    .filter(channel -> NotifyChannelTypeEnum.IN_SITE.getCode().equals(channel.getChannelType()))
                    .findFirst()
                    .orElse(null);
            }
        } catch (Exception e) {
            log.warn("站内消息渠道查询失败，预警按占位渠道落库", e);
        }
        return null;
    }

    /**
     * 接收人摘要：有姓名用姓名，取不到就退回ID，便于页面上点开用户。
     *
     * @param receiverIds 逗号分隔的用户ID
     * @return 摘要串
     */
    private String buildReceiverInfo(String receiverIds) {
        List<Long> ids = parseIds(receiverIds);
        if (CollUtil.isEmpty(ids)) {
            // 方案约定：接收人为空时只记录不发送，这里留空串即可
            return "接收人：未配置";
        }
        Map<Long, String> names = new HashMap<>();
        try {
            List<SysUserVo> users = sysUserService.listUsersByIdsAndDeptId(ids, null);
            if (users != null) {
                users.forEach(user -> names.put(user.getUserId(),
                    StrUtil.blankToDefault(user.getNickName(), user.getUserName())));
            }
        } catch (Exception e) {
            log.warn("预警接收人姓名查询失败，降级为按ID展示", e);
        }
        StringBuilder builder = new StringBuilder("接收人：");
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) {
                builder.append('、');
            }
            builder.append(StrUtil.blankToDefault(names.get(ids.get(i)), String.valueOf(ids.get(i))));
        }
        return builder.toString();
    }

    /**
     * 平均消费耗时：只取今日消费完成的记录，逐条算 consume_time - consume_start_time。
     * <p>
     * 用一组时间字段而不是 SQL 的 avg(timestampdiff)：跨库方言差异大，且这里量级只有一天的数据。
     *
     * @param begin 起始时刻
     * @param end   结束时刻
     * @return 平均毫秒数，没有样本返回 0
     */
    private Long avgConsumeMs(Date begin, Date end) {
        List<MqMessage> messages = mqMessageDao.listConsumedDurations(begin, end);
        long total = 0L;
        long count = 0L;
        for (MqMessage message : messages) {
            if (message.getConsumeStartTime() == null || message.getConsumeTime() == null) {
                continue;
            }
            long duration = message.getConsumeTime().getTime() - message.getConsumeStartTime().getTime();
            if (duration < 0) {
                continue;
            }
            total += duration;
            count++;
        }
        return count == 0 ? 0L : total / count;
    }

    /**
     * 速率计算（条/秒，保留两位）。
     *
     * @param consumed      窗口内消费条数
     * @param windowSeconds 窗口秒数
     * @return 速率
     */
    private BigDecimal computeRate(long consumed, long windowSeconds) {
        if (windowSeconds <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(consumed).divide(BigDecimal.valueOf(windowSeconds), 2, RoundingMode.HALF_UP);
    }

    /**
     * 预计追平时间（分钟）。
     *
     * @param pending 积压条数
     * @param rate    速率
     * @return 分钟数；速率为 0 时返回 -1（无法估算）
     */
    private long resolveLagMinutes(long pending, BigDecimal rate) {
        if (rate == null || rate.signum() <= 0) {
            return -1L;
        }
        return Math.round(pending / rate.doubleValue() / 60D);
    }

    /**
     * 判定队列状态。
     * <p>
     * 窗口内零消费且窗口开始前就已有积压 → 阻塞（消费链路可能整体挂掉，比单纯积压更严重）；
     * 否则积压超过阈值 → 积压；其余正常。
     *
     * @param pipeline         管道
     * @param pending          积压条数
     * @param consumedInWindow 窗口内消费条数
     * @param windowStart      窗口起点
     * @return 状态编码
     */
    private String judgeState(MqPipeline pipeline, long pending, long consumedInWindow, Date windowStart) {
        if (consumedInWindow == 0 && pending > 0 && mqMessageDao.existsPendingBefore(pipeline.getId(), windowStart)) {
            return MqLagStateEnum.BLOCKED.getCode();
        }
        long threshold = pipeline.getLagWarnThreshold() == null ? Long.MAX_VALUE : pipeline.getLagWarnThreshold();
        return pending >= threshold ? MqLagStateEnum.LAGGING.getCode() : MqLagStateEnum.NORMAL.getCode();
    }

    /**
     * 把时间列表按桶聚合。
     *
     * @param messages      只含时间字段的消息
     * @param bucketMillis  桶宽（毫秒）
     * @param produceSide   true 取 produceTime，false 取 consumeTime
     * @return 桶标签 -> 条数
     */
    private Map<String, Long> countBuckets(List<MqMessage> messages, long bucketMillis, boolean produceSide) {
        Map<String, Long> buckets = new HashMap<>();
        for (MqMessage message : messages) {
            Date time = produceSide ? message.getProduceTime() : message.getConsumeTime();
            if (time == null) {
                continue;
            }
            long bucketStart = time.getTime() - time.getTime() % bucketMillis;
            String label = DateUtil.format(new Date(bucketStart), "HH:mm");
            buckets.merge(label, 1L, Long::sum);
        }
        return buckets;
    }

    /**
     * 解析窗口参数：空/非正按默认值，超过上限按上限。
     *
     * @param minutes      入参
     * @param defaultValue 默认值
     * @return 实际窗口分钟数
     */
    private int resolveWindow(Integer minutes, int defaultValue) {
        int window = minutes == null || minutes <= 0 ? defaultValue : minutes;
        if (window > MAX_WINDOW_MINUTES) {
            throw ServiceException.of(StrUtil.format("统计窗口最大 {} 分钟，请缩小范围", MAX_WINDOW_MINUTES));
        }
        return window;
    }

    /**
     * 解析逗号分隔的用户ID。
     *
     * @param csv 配置串
     * @return ID列表
     */
    private List<Long> parseIds(String csv) {
        List<Long> ids = new ArrayList<>();
        if (StrUtil.isBlank(csv)) {
            return ids;
        }
        for (String item : StrUtil.splitTrim(csv, ',')) {
            try {
                ids.add(Long.valueOf(item));
            } catch (NumberFormatException e) {
                log.warn("预警接收人ID「{}」不是合法数字，已忽略", item, e);
            }
        }
        return ids;
    }
}

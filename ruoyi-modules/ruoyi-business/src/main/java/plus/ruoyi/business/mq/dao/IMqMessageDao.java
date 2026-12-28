package plus.ruoyi.business.mq.dao;

import plus.ruoyi.business.mq.domain.MqMessage;
import plus.ruoyi.business.mq.domain.bo.MqMessageBo;
import plus.ruoyi.business.mq.enums.MqFailReasonEnum;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Date;
import java.util.List;

/**
 * 消息主表数据访问接口。
 * <p>
 * 所有状态流转都用「条件更新」实现（update ... where msg_status = 前置状态），
 * 这样并发下只有一个执行者能成功，不需要额外加锁：
 * 消费领取、消费完成、置最终失败、到期重投、人工重投/取消都依赖这个语义。
 *
 */
public interface IMqMessageDao extends IBaseDao<MqMessage> {

    /**
     * 构造消息明细查询条件（时间范围由 bo.beginTime/endTime 给定）。
     *
     * @param bo 查询参数
     * @return 组装好的查询条件
     */
    PlusLambdaQuery<MqMessage> buildQueryWrapper(MqMessageBo bo);

    /**
     * 统计某管道未消费完的消息条数（待消费+消费中+待重试）。
     *
     * @param pipelineId 管道ID
     * @return 条数
     */
    long countPending(Long pipelineId);

    /**
     * 按 Topic 统计未消费完的消息条数（供节点订阅页展示积压）。
     *
     * @param topicName Topic 短名
     * @return 条数
     */
    long countPendingByTopic(String topicName);

    /**
     * 统计全系统未消费完的消息条数。
     *
     * @return 条数
     */
    long countPendingAll();

    /**
     * 统计某管道指定状态的消息条数。
     *
     * @param pipelineId 管道ID
     * @param status     状态字典值
     * @return 条数
     */
    long countByStatus(Long pipelineId, String status);

    /**
     * 统计某管道自某时刻起消费完成的消息条数（窗口速率用）。
     *
     * @param pipelineId 管道ID
     * @param since      起始时刻
     * @return 条数
     */
    long countConsumedSince(Long pipelineId, Date since);

    /**
     * 统计某管道自某时刻起最终失败的消息条数。
     *
     * @param pipelineId 管道ID
     * @param since      起始时刻
     * @return 条数
     */
    long countFinalFailedSince(Long pipelineId, Date since);

    /**
     * 统计全系统自某时刻起消费完成的消息条数（今日已消费）。
     *
     * @param since 起始时刻
     * @return 条数
     */
    long countConsumedSinceAll(Date since);

    /**
     * 统计全系统自某时刻起最终失败的消息条数（今日失败）。
     *
     * @param since 起始时刻
     * @return 条数
     */
    long countFinalFailedSinceAll(Date since);

    /**
     * 判断某管道在某时刻之前是否已有未消费完的消息（用于区分「阻塞」与「刚积压」）。
     *
     * @param pipelineId 管道ID
     * @param before     时刻
     * @return 存在返回 true
     */
    boolean existsPendingBefore(Long pipelineId, Date before);

    /**
     * 取某管道最早一条未消费完消息的生产时间。
     *
     * @param pipelineId 管道ID
     * @return 生产时间，无积压返回 null
     */
    Date earliestPendingTime(Long pipelineId);

    /**
     * 取某管道最近一次消费完成时间。
     *
     * @param pipelineId 管道ID
     * @return 时间，从未消费返回 null
     */
    Date lastConsumeTime(Long pipelineId);

    /**
     * 按 Topic 取最近一次消费完成时间。
     *
     * @param topicName Topic 短名
     * @return 时间，从未消费返回 null
     */
    Date lastConsumeTimeByTopic(String topicName);

    /**
     * 取某管道最近一次消息生产时间。
     *
     * @param pipelineId 管道ID
     * @return 时间，从未生产返回 null
     */
    Date lastProduceTime(Long pipelineId);

    /**
     * 条件更新：领取消息（待消费 → 消费中）。
     *
     * @param id 消息ID
     * @return 领取成功返回 true，已被别人领取或状态已变返回 false
     */
    boolean markConsuming(Long id);

    /**
     * 条件更新：消费成功（消费中 → 已消费），并清理失败信息。
     *
     * @param id 消息ID
     * @return 影响行数
     */
    int markConsumed(Long id);

    /**
     * 条件更新：置最终失败（消费中 → 最终失败），必写失败原因与截断后的详情。
     *
     * @param id         消息ID
     * @param failReason 失败原因
     * @param failDetail 失败详情（调用方已截断）
     * @return 影响行数
     */
    int markFinalFailed(Long id, MqFailReasonEnum failReason, String failDetail);

    /**
     * 条件更新：置待重试（消费中 → 待重试），记录下次重投时间与重试次数。
     *
     * @param id            消息ID
     * @param failReason    失败原因
     * @param failDetail    失败详情（调用方已截断）
     * @param nextRetryTime 下次重投时间
     * @param retryCount    本次失败后的已重试次数
     * @return 影响行数
     */
    int markRetryOrFail(Long id, MqFailReasonEnum failReason, String failDetail,
                        Date nextRetryTime, int retryCount);

    /**
     * 记录一次成功投递（投递次数 +1，刷新最近投递时间）。
     *
     * @param id 消息ID
     * @return 影响行数
     */
    int markDispatched(Long id);

    /**
     * 条件更新：到期重试（待重试 → 待消费），清空下次重投时间。
     *
     * @param id 消息ID
     * @return 影响行数
     */
    int markRetryToPending(Long id);

    /**
     * 查询可补投的待消费消息（按生产时间升序，先到先投）。
     *
     * @param pipelineId 管道ID
     * @param limit      本批上限（读管道 dispatch_batch_size）
     * @return 待投递消息（只取必要字段，不带 payload）
     */
    List<MqMessage> listDispatchable(Long pipelineId, int limit);

    /**
     * 查询已到重投时间的待重试消息。
     *
     * @param pipelineId 管道ID
     * @param now        当前时刻
     * @param limit      本批上限
     * @return 待重投消息（只取必要字段）
     */
    List<MqMessage> listDueRetry(Long pipelineId, Date now, int limit);

    /**
     * 条件更新：人工重投（最终失败 → 待消费）。
     * <p>
     * 重投同时把重试次数与失败信息清零：否则消息一失败就立刻又达到重试上限，
     * 人工重投等于没投。
     *
     * @param id 消息ID
     * @return 影响行数（0 表示状态已被并发修改）
     */
    int replayOne(Long id);

    /**
     * 逻辑删除超期的终态消息（已消费/最终失败/已取消）。
     *
     * @param pipelineId 管道ID
     * @param before     保留期截止时刻
     * @return 影响行数
     */
    int deleteExpiredFinal(Long pipelineId, Date before);

    /**
     * 查询某时间段内消费完成的消息（只取开始/完成时间，用于算平均耗时）。
     *
     * @param begin 起始时刻
     * @param end   结束时刻
     * @return 只含时间字段的消息列表
     */
    List<MqMessage> listConsumedDurations(Date begin, Date end);

    /**
     * 查询某时间段内生产的消息时间（趋势图用）。
     *
     * @param pipelineId 管道ID，null 表示全部管道
     * @param begin      起始时刻
     * @param end        结束时刻
     * @return 只含 produce_time 的消息列表
     */
    List<MqMessage> listProduceTimes(Long pipelineId, Date begin, Date end);

    /**
     * 查询某时间段内消费完成的消息时间（趋势图用）。
     *
     * @param pipelineId 管道ID，null 表示全部管道
     * @param begin      起始时刻
     * @param end        结束时刻
     * @return 只含 consume_time 的消息列表
     */
    List<MqMessage> listConsumeTimes(Long pipelineId, Date begin, Date end);
}

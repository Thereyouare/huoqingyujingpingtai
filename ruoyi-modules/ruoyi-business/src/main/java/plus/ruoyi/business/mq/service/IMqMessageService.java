package plus.ruoyi.business.mq.service;

import plus.ruoyi.business.mq.domain.MqMessage;
import plus.ruoyi.business.mq.domain.MqPipeline;
import plus.ruoyi.business.mq.domain.bo.MqMessageBo;
import plus.ruoyi.business.mq.domain.vo.MqMessageDetailVo;
import plus.ruoyi.business.mq.domain.vo.MqMessageVo;
import plus.ruoyi.business.mq.enums.MqBizTypeEnum;
import plus.ruoyi.business.mq.enums.MqFailReasonEnum;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.Date;
import java.util.List;

/**
 * 消息主表服务接口（生产入库 + 消费状态流转 + 明细查询 + 单条处置）。
 * <p>
 * 消费侧不直接用这个接口改库，而是统一走 MqMessageRecorder：
 * 状态流转的判定（能不能领取、第几次重试、是否超限）必须只有一处实现。
 *
 */
public interface IMqMessageService {

    /**
     * 生产入库：落一条待消费消息。
     * <p>
     * 只入库不投递，投递由 MqMessageProducer 在入库成功后调用网关完成，
     * 这样即使投递失败，消息也已经在库里，下一轮调度可以补投。
     *
     * @param pipeline   命中的启用管道（提供 topic/consumerGroup/业务类型）
     * @param bizType    业务类型
     * @param msgKey     业务键（设备编码#帧号等，可为空）
     * @param deviceCode 设备编码，可为空
     * @param payload    完整报文
     * @return 新消息主键
     */
    Long create(MqPipeline pipeline, MqBizTypeEnum bizType, String msgKey, String deviceCode, String payload);

    /**
     * 回填入库报文里的消息主键占位。
     * <p>
     * 抽帧任务报文由组装器在拿到消息主键<b>之前</b>生成（占位为 0）。投递信封已在投递前替换为真实主键，
     * 本方法只把库内那份脱敏副本的占位同样回填，保证页面排查时库内报文与实际投递的报文一致。
     * 不重发消息、不改状态列，只更新报文相关列。
     *
     * @param id      消息主键
     * @param payload 替换后的报文
     * @return 影响行数
     */
    int patchMsgId(Long id, String payload);

    /**
     * 按主键查消息实体（消费链路使用，含 payload）。
     *
     * @param id 消息ID
     * @return 消息实体，不存在返回 null
     */
    MqMessage getById(Long id);

    /**
     * 领取消息（待消费 → 消费中），返回 false 表示消息被别人处理过/已被取消。
     *
     * @param id 消息ID
     * @return 领取成功返回 true
     */
    boolean markConsuming(Long id);

    /**
     * 标记消费成功（消费中 → 已消费）。
     *
     * @param id 消息ID
     * @return 影响行数
     */
    int markConsumed(Long id);

    /**
     * 标记最终失败（消费中 → 最终失败），必写失败原因与截断后的详情。
     *
     * @param id         消息ID
     * @param failReason 失败原因
     * @param failDetail 失败详情（未截断的原始摘要）
     * @return 影响行数
     */
    int markFinalFailed(Long id, MqFailReasonEnum failReason, String failDetail);

    /**
     * 标记待重试（消费中 → 待重试），并写入下次重投时间与已重试次数。
     *
     * @param id            消息ID
     * @param failReason    失败原因
     * @param failDetail    失败详情
     * @param nextRetryTime 下次重投时间
     * @param retryCount    已重试次数
     * @return 影响行数
     */
    int markRetryOrFail(Long id, MqFailReasonEnum failReason, String failDetail,
                        Date nextRetryTime, int retryCount);

    /**
     * 分页查询消息明细（列表不含 payload）。
     *
     * @param bo        查询条件（必须带生产时间范围）
     * @param pageQuery 分页参数
     * @return 消息分页数据
     */
    PageResult<MqMessageVo> page(MqMessageBo bo, PageQuery pageQuery);

    /**
     * 查询消息详情（含完整报文与处置留痕）。
     *
     * @param id 消息ID
     * @return 详情
     */
    MqMessageDetailVo getDetail(Long id);

    /**
     * 单条重投：仅「最终失败」可重投，改回待消费后等下一轮调度投递。
     *
     * @param id     消息ID
     * @param reason 处置原因（10~512 字）
     * @return 影响行数
     */
    int replay(Long id, String reason);

    /**
     * 导出用列表（不分页，同样不含 payload）。
     *
     * @param bo 查询条件
     * @return 消息列表
     */
    List<MqMessageVo> listForExport(MqMessageBo bo);

    /**
     * 按 Topic 统计未消费完的消息条数（供节点订阅页展示积压）。
     *
     * @param topicName Topic 短名
     * @return 条数
     */
    long countPendingByTopic(String topicName);

    /**
     * 按 Topic 取最近一次消费完成时间。
     *
     * @param topicName Topic 短名
     * @return 时间，从未消费返回 null
     */
    Date lastConsumeTimeByTopic(String topicName);
}

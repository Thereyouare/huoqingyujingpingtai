package plus.ruoyi.business.mq.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.mq.dao.IMqMessageDao;
import plus.ruoyi.business.mq.domain.MqMessage;
import plus.ruoyi.business.mq.domain.MqPipeline;
import plus.ruoyi.business.mq.enums.MqBizTypeEnum;
import plus.ruoyi.business.mq.enums.MqFailReasonEnum;
import plus.ruoyi.business.mq.enums.MqMessageStatusEnum;
import plus.ruoyi.business.mq.service.IMqDispatchService;
import plus.ruoyi.business.mq.service.IMqPipelineService;
import plus.ruoyi.business.mq.support.MqDispatchGateway;
import plus.ruoyi.business.framestrategy.dao.IFrameTaskDao;
import plus.ruoyi.business.framestrategy.domain.FrameTask;
import plus.ruoyi.business.framestrategy.support.FrameTaskMessageAssembler;
import plus.ruoyi.common.core.utils.DateUtils;

import java.util.Date;
import java.util.List;

/**
 * 消息补投服务实现。
 * <p>
 * 补投的两类来源：
 * 1) 待消费但可能没投进队列的消息（生产时 Kafka 抖动、或人工重投改回待消费）；
 * 2) 待重试且已到 next_retry_time 的消息（消费失败的自动重试）。
 * 两者都在「先改库状态、再投递」的顺序下执行，避免消息被投出去而库里状态没动。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MqDispatchServiceImpl implements IMqDispatchService {

    private final IMqPipelineService mqPipelineService;
    private final IMqMessageDao mqMessageDao;
    private final MqDispatchGateway mqDispatchGateway;
    private final IFrameTaskDao frameTaskDao;
    private final FrameTaskMessageAssembler frameTaskMessageAssembler;

    /**
     * 执行一轮补投：遍历启用管道，逐条把消息投进队列
     * <p>
     * 每条管道内先处理到期重试，再处理待消费；两条列表各受 dispatch_batch_size 限制，
     * 因此单轮最多投 batchSize × 2 条。投递失败的消息保持原状态，留待下一轮。
     *
     * @return 本轮成功投递的条数
     */
    @Override
    public int dispatchDue() {
        if (!mqDispatchGateway.isAvailable()) {
            // 未接入时不投递：此时根本没有消费者，投出去的消息会一直堆积在队列里，
            // 等 Kafka 接入后反而要手动清理积压
            log.info("消息队列未接入，跳过本轮补投");
            return 0;
        }
        int dispatched = 0;
        for (MqPipeline pipeline : mqPipelineService.listEnabled()) {
            Integer configuredBatchSize = pipeline.getDispatchBatchSize();
            if (configuredBatchSize == null || configuredBatchSize <= 0) {
                // 批量大小是管道配置项，读不到就跳过，不在代码里塞默认值
                log.warn("管道「{}」未配置投递批量，跳过本轮补投", pipeline.getPipelineName());
                continue;
            }
            int batchSize = configuredBatchSize;
            dispatched += dispatchDueRetry(pipeline, batchSize);
            dispatched += dispatchPending(pipeline, batchSize);
        }
        if (dispatched > 0) {
            log.info("本轮消息补投完成，成功投递 {} 条", dispatched);
        }
        return dispatched;
    }

    /**
     * 先把到期的重试消息转回待消费并投递。
     * <p>
     * 先挑重试再挑待消费：重试消息已经等了一个间隔，业务上比新消息更「急」。
     *
     * @param pipeline 管道
     * @param batchSize 本批上限
     * @return 成功投递条数
     */
    private int dispatchDueRetry(MqPipeline pipeline, int batchSize) {
        Date now = DateUtils.getNowDate();
        List<MqMessage> dueRetry = mqMessageDao.listDueRetry(pipeline.getId(), now, batchSize);
        int dispatched = 0;
        for (MqMessage message : dueRetry) {
            // 条件更新：只有「待重试」且已到期的那一条才能转回待消费，
            // 并发下被取消/被其它实例先处理掉的消息会更新失败，直接跳过
            if (mqMessageDao.markRetryToPending(message.getId()) == 0) {
                continue;
            }
            if (send(pipeline, message)) {
                dispatched++;
            }
        }
        return dispatched;
    }

    /**
     * 补投待消费消息。
     * <p>
     * 不做条件预更新：投递成功才把状态改成「已投递」，失败就留在待消费，
     * 因此这一步只是「再试一次」，重复投递由消费侧的幂等闸门兜住。
     *
     * @param pipeline 管道
     * @param batchSize 本批上限
     * @return 成功投递条数
     */
    private int dispatchPending(MqPipeline pipeline, int batchSize) {
        List<MqMessage> pendings = mqMessageDao.listDispatchable(pipeline.getId(), batchSize);
        int dispatched = 0;
        for (MqMessage message : pendings) {
            if (send(pipeline, message)) {
                dispatched++;
            }
        }
        return dispatched;
    }

    /**
     * 投递一条消息并记录投递次数。
     * <p>
     * 投递失败只记日志、保留待消费状态，下一轮继续补投：
     * 这里的失败是「队列暂时不可用」，不是消息本身有问题，不能直接判最终失败。
     * <p>
     * 主题优先取消息自身的 topic（投递时快照，避免管道改主题后旧消息投错地方），
     * 没有快照才用管道当前配置。报文来源由 {@link #resolvePayload} 决定：
     * 普通业务直接照抄库里的全文，抽帧任务按 task_no 回表重新组装信封。
     *
     * @param pipeline 管道
     * @param message  消息
     * @return 投递成功返回 true
     */
    private boolean send(MqPipeline pipeline, MqMessage message) {
        String topicName = message.getTopicName() == null ? pipeline.getTopicName() : message.getTopicName();
        String dispatchPayload = resolvePayload(message);
        if (dispatchPayload == null) {
            // 含密钥的任务类消息必须回表重组，组不出来说明原任务已经不可再投（终态或被清理），
            // 继续留在「待消费」里只会每轮白跑一次，直接判最终失败并说清原因
            mqMessageDao.updateById(buildExpired(message));
            log.warn("补投失败：按 msg_key 回表也重组不出报文，判最终失败: msgId={}, msgKey={}",
                message.getId(), message.getMsgKey());
            return false;
        }
        try {
            mqDispatchGateway.send(topicName, String.valueOf(message.getId()), dispatchPayload);
            mqMessageDao.markDispatched(message.getId());
            return true;
        } catch (Exception e) {
            log.warn("消息补投失败，保留待消费状态等下一轮：msgId={}, topic={}", message.getId(), topicName, e);
            return false;
        }
    }

    /**
     * 决定这一条要投什么
     * <p>
     * 不含密钥的业务类型（图片识别 / 告警通知 / 外部推送）库里那份就是全文，直接照抄；
     * 抽帧任务（{@code biz_type=1}）的库里副本是脱敏的（{@code secrets} 全是 {@code ***}），
     * 必须按 {@code msg_key}（= 任务号）回 {@code b_frame_task} 重新组装，否则执行端拿不到凭证。
     *
     * @param message 消息
     * @return 投递报文；含密钥类且重组不出来时返回 null
     */
    private String resolvePayload(MqMessage message) {
        if (!MqBizTypeEnum.FRAME_TASK.getCode().equals(message.getBizType())) {
            return message.getPayload();
        }
        FrameTask task = frameTaskDao.getByTaskNo(message.getMsgKey());
        String envelope = frameTaskMessageAssembler.rebuildEnvelope(task);
        if (envelope == null) {
            return null;
        }
        return frameTaskMessageAssembler.withMsgId(envelope, message.getId());
    }

    /**
     * 造一条「报文已过期」的最终失败更新
     * <p>
     * 只改状态与原因，不动其它列：补投链路不负责维护重试次数，那个字段属于消费侧。
     *
     * @param message 原消息
     * @return 待更新的消息对象
     */
    private MqMessage buildExpired(MqMessage message) {
        MqMessage update = new MqMessage();
        update.setId(message.getId());
        update.setMsgStatus(MqMessageStatusEnum.FINAL_FAILED.getCode());
        update.setFailReason(MqFailReasonEnum.PAYLOAD_EXPIRED.getCode());
        update.setFailDetail(MqFailReasonEnum.PAYLOAD_EXPIRED.getLabel() + "：任务已终态或已被清理，无法重新组装报文");
        return update;
    }
}

package plus.ruoyi.business.mq.support;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.mq.domain.MqMessage;
import plus.ruoyi.business.mq.domain.MqPipeline;
import plus.ruoyi.business.mq.enums.MqFailReasonEnum;
import plus.ruoyi.business.mq.service.IMqMessageService;
import plus.ruoyi.business.mq.service.IMqPipelineService;
import plus.ruoyi.common.core.utils.DateUtils;

import java.util.Date;
import java.util.function.Consumer;

/**
 * 消息消费记录器（消费侧唯一入口）。
 * <p>
 * 契约：
 * 1) 先抢「消费中」状态，抢到才执行业务，实现「一条消息只被消费一次」；
 * 2) 业务失败不向外抛出异常，转成「待重试」或「最终失败」落库；
 * 3) 重试次数与重试间隔全部取管道配置，不在代码里写死。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MqMessageRecorder {

    private final IMqMessageService mqMessageService;
    private final IMqPipelineService mqPipelineService;

    /**
     * 消费一条消息。
     *
     * @param msgId   消息主键（队列里传的就是它）
     * @param handler 业务处理逻辑，入参为完整报文
     * @return 处理成功返回 true；消息不存在、被并发领取或处理失败返回 false
     */
    public boolean consume(Long msgId, Consumer<String> handler) {
        if (msgId == null) {
            return false;
        }
        MqMessage message = mqMessageService.getById(msgId);
        if (message == null) {
            // 清理任务可能已经删掉过期消息，此时库里没有报文可取，直接跳过即可
            log.info("消息不存在或已被清理，跳过消费：msgId={}", msgId);
            return false;
        }
        // 幂等闸门：只有把「待消费」条件更新成「消费中」成功的线程才有权消费，
        // 重复投递的同一条消息在起点被挡住，避免同报文被两个消费实例处理两次
        if (!mqMessageService.markConsuming(msgId)) {
            log.info("消息已被其它消费者领取或已进入终态，跳过：msgId={}, status={}", msgId, message.getMsgStatus());
            return false;
        }
        try {
            handler.accept(message.getPayload());
            mqMessageService.markConsumed(msgId);
            return true;
        } catch (Exception e) {
            // 消费失败不向 MQ 抛出：抛出让 MQ 自己重投会绕过库里的状态机，
            // 同一消息可能在旧消费者未落库时被新消费者再次领取。重试节奏改由 next_retry_time 驱动。
            recordFailure(message, e);
            return false;
        }
    }

    /**
     * 以「报文为准」消费一条消息
     * <p>
     * 与 {@link #consume(Long, Consumer)} 的区别：报文由调用方从队列里拿到直接传入，
     * 而不是从 {@code b_mq_message.payload} 读回。用于「库里存脱敏副本、队列里发真实信封」的场景
     * （抽帧任务就是这种：库里的 {@code secrets} 是 {@code ***}，拿它去执行业务会失败）。
     * <p>
     * 状态机与幂等闸门完全复用：先抢「消费中」，成功后置「已消费」，失败按管道配置转「待重试 / 最终失败」。
     *
     * @param msgId   消息主键
     * @param payload 队列里的真实报文
     * @param handler 业务处理逻辑
     * @return 处理成功返回 true
     */
    public boolean consume(Long msgId, String payload, Consumer<String> handler) {
        if (msgId == null) {
            return false;
        }
        MqMessage message = mqMessageService.getById(msgId);
        if (message == null) {
            log.info("消息不存在或已被清理，跳过消费：msgId={}", msgId);
            return false;
        }
        if (!mqMessageService.markConsuming(msgId)) {
            log.info("消息已被其它消费者领取或已进入终态，跳过：msgId={}, status={}", msgId, message.getMsgStatus());
            return false;
        }
        try {
            handler.accept(StrUtil.blankToDefault(payload, message.getPayload()));
            mqMessageService.markConsumed(msgId);
            return true;
        } catch (Exception e) {
            recordFailure(message, e);
            return false;
        }
    }

    /**
     * 只推进状态，不执行业务
     * <p>
     * 给「控制面只是通知一下、真正干活的是别的进程」的场景用：
     * 抽帧任务由执行端执行，但消费位点是共享的——执行端消费了它，控制面这条消息就该显示「已消费」，
     * 否则消息页永远停在「待消费」，运维会以为积压了。
     *
     * @param msgId 消息主键
     * @return 是否推进成功
     */
    public boolean markHandled(Long msgId) {
        if (msgId == null) {
            return false;
        }
        if (!mqMessageService.markConsuming(msgId)) {
            return false;
        }
        mqMessageService.markConsumed(msgId);
        return true;
    }

    /**
     * 失败落库：按管道配置决定「待重试」还是「最终失败」。
     *
     * @param message 已领取的消息
     * @param e       消费异常
     */
    private void recordFailure(MqMessage message, Exception e) {
        MqFailReasonEnum reason = MqFailReasonEnum.fromException(e);
        String detail = StrUtil.subPre(buildDetail(e), MqDefinition.FAIL_DETAIL_LENGTH);
        MqPipeline pipeline = mqPipelineService.getById(message.getPipelineId());
        if (pipeline == null) {
            // 管道被删后消息失去了重试口径：直接判最终失败，避免无上限地占用调度批次
            mqMessageService.markFinalFailed(message.getId(), reason, detail);
            log.error("消息所属管道不存在，按最终失败处理：msgId={}", message.getId(), e);
            return;
        }
        int retryMax = nvl(pipeline.getRetryMax());
        int retryCount = nvl(message.getRetryCount()) + 1;
        if (retryMax <= 0 || retryCount > retryMax) {
            mqMessageService.markFinalFailed(message.getId(), reason, detail);
            log.error("消息消费最终失败（第 {} 次）：msgId={}", retryCount, message.getId(), e);
            return;
        }
        int intervalSeconds = nvl(pipeline.getRetryIntervalSeconds());
        Date nextRetryTime = new Date(DateUtils.getNowDate().getTime() + intervalSeconds * 1000L);
        mqMessageService.markRetryOrFail(message.getId(), reason, detail, nextRetryTime, retryCount);
        log.warn("消息消费失败，{} 秒后重试（第 {}/{} 次）：msgId={}", intervalSeconds, retryCount, retryMax,
            message.getId(), e);
    }

    /**
     * 失败详情：保留异常类型，排查时能区分「拉流超时」和「空指针」。
     *
     * @param e 异常
     * @return 详情串
     */
    private String buildDetail(Exception e) {
        return e.getClass().getSimpleName() + ": " + StrUtil.nullToEmpty(e.getMessage());
    }

    /**
     * 空值按 0 处理（管道配置允许留空）
     *
     * @param value 配置值
     * @return 非空值，null 转 0
     */
    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}

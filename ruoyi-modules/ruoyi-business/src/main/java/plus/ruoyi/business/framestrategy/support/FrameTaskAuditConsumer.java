package plus.ruoyi.business.framestrategy.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.mq.support.MqMessageRecorder;

/**
 * 抽帧任务投递旁路监听（控制面侧）
 * <p>
 * 抽帧任务的消费位点由执行端推进（DP-12），但控制面这条消息如果没人碰，
 * {@code b_mq_message.msg_status} 会永远停在「待消费」，消息明细页看起来像积压。
 * <p>
 * 这里用<b>独立消费组</b>再监听一次同一个主题：不与执行端抢消息，只做一件事——
 * 把库里那条本控制面自己产出的消息从「待消费」推进到「已消费」。
 * <p>
 * 为什么独立消费组而不是共用：共用会与执行端形成「谁先抢到谁处理」的竞争，
 * 抢到的如果是控制面，任务就真的没人执行了。旁路监听只解决「看得见状态」，
 * 不承担任何业务语义，解析失败也只是少推一条状态，重新投或下一次补投能自愈。
 *
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "kafka", name = "enabled", havingValue = "true")
public class FrameTaskAuditConsumer {

    /** 旁路消费组后缀：与执行端的消费组区分开，避免抢同一个分区的消息 */
    private static final String AUDIT_GROUP_SUFFIX = "-control-audit";

    private final MqMessageRecorder mqMessageRecorder;

    /**
     * 旁路消费一条任务信封
     * <p>
     * 消费组名取 {@code kafka.consumer.group-id} 加后缀，随环境配置走，不在代码里写死集群。
     * 这里只读 {@code msgId} 并推进状态，不校验 {@code secrets}——
     * 密钥是给执行端用的，控制面多看一眼就多一份泄露面。
     * <p>
     * 解析失败只记 warn 不抛：旁路监听挂掉不影响任何业务，但它的报错往往是上游报文格式变了，
     * 所以要留下完整堆栈方便定位。
     *
     * @param message 信封 JSON 串
     */
    @KafkaListener(topics = "${frame.task.topic:frame-task}",
        groupId = "${kafka.consumer.group-id:ruoyi-default-group}" + AUDIT_GROUP_SUFFIX)
    public void onMessage(String message) {
        if (StrUtil.isBlank(message)) {
            return;
        }
        Long msgId;
        try {
            JSONObject json = JSONUtil.parseObj(message);
            msgId = json.getLong("msgId");
        } catch (Exception e) {
            // 信封解析失败往往是上游发消息格式变了，必须 warn + 完整堆栈才能定位
            log.warn("任务信封解析失败，旁路监听跳过: {}", StrUtil.subPre(message, 200), e);
            return;
        }
        if (msgId == null || msgId <= 0) {
            // msgId 还在占位 0 上说明组装时还没入库，那条消息不该出现在队列里，交给补投链路处理
            log.debug("任务信封缺少有效 msgId，旁路监听跳过");
            return;
        }
        try {
            mqMessageRecorder.markHandled(msgId);
        } catch (Exception e) {
            log.warn("推进任务消息状态失败: msgId={}", msgId, e);
        }
    }
}

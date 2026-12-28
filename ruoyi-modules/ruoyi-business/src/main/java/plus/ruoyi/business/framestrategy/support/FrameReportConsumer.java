package plus.ruoyi.business.framestrategy.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.framestrategy.service.IFrameTaskReportService;

/**
 * 抽帧任务回写消费者（控制面侧）
 * <p>
 * 监听 {@code frame-task-report}：执行端把结果写进库之后，投一个 3 字段信封
 * （{@code msgId} / {@code taskId} / {@code taskNo}）通知控制面。这里<strong>不解析业务字段</strong>，
 * 拿到 {@code taskId} 就交给 {@link IFrameTaskReportService#onReported(Long, String)} 回库读。
 * <p>
 * 为什么不用 {@code MqMessageRecorder}：那套流程是给「消息即业务数据」的管道用的（先查 payload、再处理、再改状态）。
 * 回写流程里业务数据在库里、控制面这侧没有对应的 {@code b_mq_message} 行要改状态
 * ——执行端自己已经把 {@code b_mq_message.msg_status} 更新过了（DP-12）。
 * 硬套会让每条回写都在消息明细页多出一条查不到的记录。
 * <p>
 * 返回 -1（尚未终态）时的处理：不抛异常而是正常 ack，让执行端那条消息自然消费完毕；
 * 任务侧的超时判定由控制面在观测页与 {@code b_node_event} 里暴露，
 * 这条消息本身不需要为「执行端还没写完」而反复重投。
 *
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "kafka", name = "enabled", havingValue = "true")
public class FrameReportConsumer {

    /**
     * 回写主题短名
     * <p>
     * 真实主题名以配置项 {@code frame.report.topic} 为准（默认就是短名本身）；
     * 生产环境要带前缀时改配置即可，不在代码里拼 {@code kafka.topic-prefix}，
     * 否则改环境就得改代码。
     */
    private static final String TOPIC_REPORT = "frame-task-report";

    /** 信封里必须有的字段名，缺一个就无法定位任务 */
    private static final String FIELD_MSG_ID = "msgId";
    private static final String FIELD_TASK_ID = "taskId";
    private static final String FIELD_TASK_NO = "taskNo";

    private final IFrameTaskReportService taskReportService;

    /**
     * 消费一条回写信封
     * <p>
     * 主题名走 {@code frame.report.topic} 配置项（默认 {@code frame-task-report}），
     * 需要与环境里的 {@code kafka.topic-prefix} 一致——生产用配置文件区分 topic，
     * 不在代码里写死前缀，否则改环境就得改代码。
     * <p>
     * 只取三个定位字段就转交业务层，不在这里解析任何业务字段；
     * 业务层返回负数表示「任务还没写到终态」，此时不重投也不报错，等执行端下一次回写即可。
     *
     * @param message 信封 JSON 串
     */
    @KafkaListener(topics = "${frame.report.topic:frame-task-report}",
        groupId = "${kafka.consumer.group-id:ruoyi-default-group}")
    public void onMessage(String message) {
        if (StrUtil.isBlank(message)) {
            return;
        }
        Long taskId;
        String taskNo;
        JSONObject json = JSONUtil.parseObj(message);
        taskId = json.getLong(FIELD_TASK_ID);
        taskNo = json.getStr(FIELD_TASK_NO);
        // msgId 只用于日志串联：执行端先写库再发消息，控制面靠 taskId 就能定位，msgId 缺失不影响处理
        Long msgId = json.getLong(FIELD_MSG_ID);
        log.debug("收到抽帧回写信封: msgId={} taskId={} taskNo={}", msgId, taskId, taskNo);
        int frames = taskReportService.onReported(taskId, taskNo);
        if (frames < 0) {
            log.info("抽帧回写信封已收到但任务尚未终态: taskId={} taskNo={}", taskId, taskNo);
        }
    }
}

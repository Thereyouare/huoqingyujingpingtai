package plus.ruoyi.business.framestrategy.support;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.framestrategy.domain.FrameTask;
import plus.ruoyi.business.mq.enums.MqBizTypeEnum;
import plus.ruoyi.business.mq.service.IMqMessageService;
import plus.ruoyi.business.mq.service.IMqPipelineService;
import plus.ruoyi.business.mq.support.MqDispatchGateway;
import plus.ruoyi.business.mq.support.MqMessageProducer;

/**
 * 抽帧任务投递器
 * <p>
 * 本项目是**控制面**：只负责决定「哪台设备这一轮该抽」，不自己拉流、不自己调 AI。
 * 真正的执行在节点侧工程（抽帧任务执行 + AI 接口调用），所以投递失败时**只会把任务标失败**，
 * 绝不退回本进程执行——一旦控制面开始跑抽帧，就破坏了控制面/数据面的分界。
 * <p>
 * 投递通道只有一条：经消息中枢投递。队列里只送<b>信封</b>
 * （{@code msgId} + {@code taskId} + {@code taskNo} + {@code deviceCode} + {@code taskType}
 * + 密钥块），任务参数全部留在 {@code b_frame_task} 同一行里由执行端按 {@code taskId} 回库读。
 * 库内只存脱敏副本（密钥替换成 {@code ***}）。
 *
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FrameTaskProducer {

    /** 任务投递失败时写进 {@code b_frame_task.fail_reason} 的前缀，调度侧据此拼完整文案 */
    public static final String FAIL_PREFIX_NO_PIPELINE = "任务投递失败：消息中枢未就绪或不可用";

    /** 任务投递失败：无法组装报文（缺少算法密钥或任务行不完整） */
    public static final String FAIL_PREFIX_BAD_PAYLOAD = "任务投递失败：报文组装失败";

    private final MqMessageProducer mqMessageProducer;
    private final IMqPipelineService mqPipelineService;
    private final IMqMessageService mqMessageService;
    private final MqDispatchGateway mqDispatchGateway;
    private final FrameTaskMessageAssembler assembler;

    /**
     * 启动自检：把「控制面不采集」这条边界在日志里留个痕
     * <p>
     * 运维排查时最容易问的两个问题就是「为什么任务一直失败」和「报文里为什么有密钥」，
     * 启动时打一行能省掉一轮翻配置。
     */
    @PostConstruct
    public void checkBoundary() {
        log.info("抽帧任务投递器就绪：队列只送信封（msgId/taskId/taskNo/deviceCode/taskType/密钥），"
            + "参数由执行端按 taskId 回库读");
    }

    /**
     * 投递一个任务
     * <p>
     * 顺序固定为「判通道可用 → 组装两份报文 → 入库 → 按真实主键生成投递信封并投递 → 回填库里脱敏副本的 msgId」。
     * 投递信封由消息中枢在入库拿到真实主键之后、投递之前生成，首投报文即带真实 msgId，不再依赖补投链路修正；
     * 投递失败不回滚入库，由补投按同一方式重组重投。
     * 任何一步失败都返回 false 而不是抛异常，让调度能把这条任务标失败并继续跑下一台设备。
     *
     * @param task 已落库的任务
     * @return true 表示已投递；false 表示投递失败，调用方需把任务标为失败并写 {@link #failReason()}
     */
    public boolean send(FrameTask task) {
        if (task == null || task.getId() == null) {
            return false;
        }
        if (!messageCenterReady()) {
            // 不降级执行：控制面没有执行抽帧的职责，标失败让调度与告警暴露问题
            log.error("消息中枢未就绪，抽帧任务无法投递: taskNo={}", task.getTaskNo());
            return false;
        }
        try {
            // 入库的是脱敏副本，投递的是含密钥的信封；两者形状相同，补投时重新组装即可
            String masked = assembler.buildMasked(task);
            String envelope = assembler.buildEnvelope(task);
            // 投递信封按「给定 msgId 现场生成」的方式交给消息中枢，替换发生在入库与投递之间
            Long msgId = mqMessageProducer.produce(MqBizTypeEnum.FRAME_TASK,
                task.getTaskNo(), task.getDeviceCode(), masked, id -> assembler.withMsgId(envelope, id));
            // 库里那份脱敏副本的 msgId 占位也回填成真实主键，保证页面排查时库内报文与投递报文一致
            mqMessageService.patchMsgId(msgId, assembler.withMsgId(masked, msgId));
            return true;
        } catch (Exception e) {
            log.error("抽帧任务投递消息中枢失败: taskNo={}", task.getTaskNo(), e);
            return false;
        }
    }

    /**
     * 组装「投递失败」写回任务行的原因文案
     * <p>
     * 调度侧只调 {@link #send(FrameTask)}，由它自己按这里写定文案，避免两处各写一句不一样的话。
     *
     * @param pipelineReady 管道与 Kafka 是否就绪
     * @return 失败原因
     */
    public String failReason(boolean pipelineReady) {
        return pipelineReady ? FAIL_PREFIX_BAD_PAYLOAD : FAIL_PREFIX_NO_PIPELINE;
    }

    /**
     * 消息中枢是否真的可用：Kafka 已接入，且「抽帧任务」管道处于启用状态
     * <p>
     * 管道没启用时 MqMessageProducer 会直接抛异常，提前判掉可以少打一堆堆栈。
     *
     * @return 可用返回 true
     */
    public boolean messageCenterReady() {
        if (!mqDispatchGateway.isAvailable()) {
            return false;
        }
        return mqPipelineService.getEnabledByBizType(MqBizTypeEnum.FRAME_TASK.getCode()) != null;
    }
}

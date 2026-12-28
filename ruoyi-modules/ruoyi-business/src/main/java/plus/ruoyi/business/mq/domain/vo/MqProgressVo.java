package plus.ruoyi.business.mq.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 消费进度视图对象（监控页「消费进度」）。
 * <p>
 * 这里是只读视图：队列里传的是消息 id，调整消费位点并不会改变库里的消息状态，
 * 真正能纠正「卡住」的动作是单条重投/取消，因此不提供位点重置接口。
 *
 */
@Data
public class MqProgressVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 管道ID */
    private Long pipelineId;

    /** 管道名称 */
    private String pipelineName;

    /** 消费者组 */
    private String consumerGroup;

    /** 待消费条数（待消费+消费中+待重试） */
    private Long pendingCount;

    /** 已消费条数 */
    private Long consumedCount;

    /** 最终失败条数 */
    private Long finalFailedCount;

    /** 已取消条数 */
    private Long canceledCount;

    /** 最早一条待消费消息的生产时间（用于判断积压最久多久） */
    private Date earliestPendingTime;

    /** 最近消费时间 */
    private Date lastConsumeTime;
}

package plus.ruoyi.business.mq.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 消息中枢顶部统计视图对象。
 * <p>
 * 所有数字只从 b_mq_message 聚合，不去问 Kafka：这一页的意义是「看库里的真实流转」，
 * 集群抖动时 Kafka 自身指标并不可靠，而库里的状态才是业务真正关心的。
 *
 */
@Data
public class MqStatVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 待消费总条数（待消费+消费中+待重试） */
    private Long pendingCount;

    /** 今日已消费条数（按消费完成时间统计） */
    private Long consumedToday;

    /** 今日最终失败条数 */
    private Long failedToday;

    /** 平均消费耗时（毫秒，按今日已消费消息的「完成-开始」均值） */
    private Long avgConsumeMs;

    /** 阻塞状态的管道数量 */
    private Long blockedPipelineCount;

    /** 按业务类型的积压/速率分布 */
    private List<MqPipelineRatioVo> ratioList = new ArrayList<>();
}

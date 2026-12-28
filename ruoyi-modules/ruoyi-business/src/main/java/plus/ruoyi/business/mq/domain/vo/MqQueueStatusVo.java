package plus.ruoyi.business.mq.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 队列状态视图对象（监控页「队列状态」卡片表格）。
 * <p>
 * consumeRate / lagMinutes 是窗口估算值：速率按「窗口内消费条数 / 窗口秒数」算，
 * 预计追平按「当前积压 / 速率」算，只用来判断要不要扩消费者，不作为精确指标对外承诺。
 *
 */
@Data
@ExcelIgnoreUnannotated
public class MqQueueStatusVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 管道ID */
    private Long pipelineId;

    /** 管道名称 */
    @ExcelProperty("管道名称")
    private String pipelineName;

    /** Kafka Topic 短名 */
    @ExcelProperty("Topic")
    private String topicName;

    /** 消费者组 */
    @ExcelProperty("消费组")
    private String consumerGroup;

    /** 当前待消费条数（含消费中与待重试） */
    @ExcelProperty("待消费条数")
    private Long pendingCount;

    /** 历史已消费总条数 */
    @ExcelProperty("已消费总条数")
    private Long consumedCount;

    /** 窗口内平均消费速率（条/秒，保留 2 位小数） */
    @ExcelProperty("消费速率(条/秒)")
    private BigDecimal ratePerSecond;

    /** 预计追平分钟数（-1 表示窗口内没有消费，无法估算） */
    @ExcelProperty("预计追平(分钟)")
    private Long lagMinutes;

    /** 队列状态(字典 mq_lag_state) */
    @ExcelProperty("队列状态")
    private String lagState;

    /** 最近消费时间 */
    @ExcelProperty("最近消费时间")
    private Date lastConsumeTime;

    /** 最近生产时间 */
    @ExcelProperty("最近生产时间")
    private Date lastProduceTime;
}

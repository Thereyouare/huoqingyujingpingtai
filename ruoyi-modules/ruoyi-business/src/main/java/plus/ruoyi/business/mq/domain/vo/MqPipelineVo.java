package plus.ruoyi.business.mq.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.mq.domain.MqPipeline;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;
import plus.ruoyi.common.excel.convert.ExcelDictConvert;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 消息消费管道视图对象 b_mq_pipeline。
 * <p>
 * bizTypeName/statusName/nodeGroupNames/warnReceiverNames/pendingCount/lagState 都是派生字段：
 * 名称由服务层翻译，积压量按当前读库统计，避免前端为每行再发一次请求。
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = MqPipeline.class)
public class MqPipelineVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @ExcelProperty("管道ID")
    private Long id;

    /** 管道名称 */
    @ExcelProperty("管道名称")
    private String pipelineName;

    /** 业务类型(字典 mq_biz_type) */
    @ExcelProperty(value = "业务类型", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "mq_biz_type")
    private String bizType;

    /** 业务类型名称（派生） */
    private String bizTypeName;

    /** Kafka Topic 短名 */
    @ExcelProperty("Topic")
    private String topicName;

    /** 消费者组 */
    @ExcelProperty("消费组")
    private String consumerGroup;

    /** 消费节点分组ID集合，逗号分隔 */
    private String nodeGroupIds;

    /** 消费节点分组名称（派生，逗号分隔） */
    private String nodeGroupNames;

    /** 最大重试次数 */
    @ExcelProperty("最大重试次数")
    private Integer retryMax;

    /** 重试间隔秒数 */
    @ExcelProperty("重试间隔(秒)")
    private Integer retryIntervalSeconds;

    /** 超限后处理动作(字典 mq_over_limit_action) */
    @ExcelProperty(value = "超限后处理", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "mq_over_limit_action")
    private String overLimitAction;

    /** 积压预警阈值 */
    @ExcelProperty("积压阈值")
    private Long lagWarnThreshold;

    /** 预警抑制间隔（分钟） */
    private Integer lagWarnIntervalMinutes;

    /** 预警接收人用户ID集合，逗号分隔 */
    private String warnReceiverIds;

    /** 预警接收人姓名（派生，逗号分隔） */
    private String warnReceiverNames;

    /** 补投批量大小 */
    @ExcelProperty("补投批量")
    private Integer dispatchBatchSize;

    /** 消息保留天数 */
    @ExcelProperty("保留天数")
    private Integer messageKeepDays;

    /** 启用状态(字典 sys_enable_status) */
    @ExcelProperty(value = "启用状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "sys_enable_status")
    private String status;

    /** 启用状态名称（派生） */
    private String statusName;

    /** 当前待消费条数（派生，读库统计） */
    private Long pendingCount;

    /** 队列状态(字典 mq_lag_state，派生) */
    private String lagState;

    /** 备注 */
    @ExcelProperty("备注")
    private String remark;

    /** 创建时间 */
    @ExcelProperty("创建时间")
    private Date createTime;
}

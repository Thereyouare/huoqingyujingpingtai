package plus.ruoyi.business.mq.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.mq.domain.MqMessage;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;
import plus.ruoyi.common.excel.convert.ExcelDictConvert;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 消息明细视图对象（列表/导出）。
 * <p>
 * 刻意不含 payload 与 payload_preview 之外的全文：列表页一页 10~50 行，
 * 若把 longtext 带出来，单次查询就会把大报文全读进内存，属于典型的「能跑但会崩」写法。
 * 完整报文只在详情接口返回。
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = MqMessage.class)
public class MqMessageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 消息ID */
    @ExcelProperty("消息ID")
    private Long id;

    /** 管道ID */
    private Long pipelineId;

    /** 管道名称 */
    @ExcelProperty("管道名称")
    private String pipelineName;

    /** 业务类型(字典 mq_biz_type) */
    @ExcelProperty(value = "业务类型", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "mq_biz_type")
    private String bizType;

    /** Kafka Topic 短名 */
    @ExcelProperty("Topic")
    private String topicName;

    /** 消费者组 */
    @ExcelProperty("消费组")
    private String consumerGroup;

    /** 业务键 */
    @ExcelProperty("业务键")
    private String msgKey;

    /** 设备编码 */
    @ExcelProperty("设备编码")
    private String deviceCode;

    /** 设备名称（派生，按编码查设备档案，查不到时留空） */
    private String deviceName;

    /** 帧号 */
    @ExcelProperty("帧号")
    private Integer frameNo;

    /** 消息状态(字典 mq_message_status) */
    @ExcelProperty(value = "消息状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = MqMessageVo.STATUS_DICT_TYPE)
    private String msgStatus;

    /** 消费节点主键（关联节点注册表；执行端认领时回填，重试换节点为最后一次认领节点；存量数据为空） */
    private Long consumeNodeId;

    /** 消费节点名称（按主键关联展示，节点已删除展示「-」；存量数据无主键时为空） */
    @ExcelProperty("消费节点")
    private String consumeNodeName;

    /** 报文预览（列表页只读这一列） */
    private String payloadPreview;

    /** 报文字节数 */
    private Integer payloadSize;

    /** 投递次数 */
    @ExcelProperty("投递次数")
    private Integer dispatchCount;

    /** 最近投递时间 */
    private Date lastDispatchTime;

    /** 生产时间 */
    @ExcelProperty("生产时间")
    private Date produceTime;

    /** 消费开始时间 */
    private Date consumeStartTime;

    /** 消费完成时间 */
    @ExcelProperty("消费完成时间")
    private Date consumeTime;

    /** 已重试次数 */
    @ExcelProperty("重试次数")
    private Integer retryCount;

    /** 下次重投时间 */
    private Date nextRetryTime;

    /** 失败原因(字典 mq_fail_reason) */
    @ExcelProperty(value = "失败原因", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "mq_fail_reason")
    private String failReason;

    /** 失败详情 */
    @ExcelProperty("失败详情")
    private String failDetail;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

    /**
     * 状态字典类型：注解里只能写字面量，故在此集中一处，避免页面/导出各处写魔法字符串。
     */
    public static final String STATUS_DICT_TYPE = "mq_message_status";
}

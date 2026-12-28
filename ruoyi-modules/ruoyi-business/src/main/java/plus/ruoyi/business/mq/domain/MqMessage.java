package plus.ruoyi.business.mq.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 消息主表实体 b_mq_message（队列里只传 id，报文留在库里）。
 * <p>
 * 为什么不继承 TenantEntity：本表只保留 create_time/update_time 两列审计字段，
 * 没有 create_by/create_dept/update_by 列。框架的元对象填充器一旦识别到 BaseEntity
 * 就会强制写这几个字段，insert 时会报 Unknown column，因此这里按纯 POJO 建模；
 * tenant_id 由多租户插件在 SQL 层自动补写，不需要实体字段。
 *
 */
@Data
@TableName("b_mq_message")
public class MqMessage implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID（投递到队列的消息体也只有它） */
    @TableId(value = "id")
    private Long id;

    /** 管道ID */
    private Long pipelineId;

    /** 管道名称（冗余快照：管道改名后仍能看出这条消息当初走哪条管道） */
    private String pipelineName;

    /** 业务类型(字典 mq_biz_type) */
    private String bizType;

    /** Kafka Topic（短名） */
    private String topicName;

    /** 消费者组 */
    private String consumerGroup;

    /** 业务键（如 设备编码#帧号），仅用于排查，不参与消费幂等 */
    private String msgKey;

    /** 设备编码 */
    private String deviceCode;

    /** 帧号 */
    private Integer frameNo;

    /** 消息状态(字典 mq_message_status：0待消费 1消费中 2待重试 3已消费 4最终失败 5已取消) */
    private String msgStatus;

    /** 消费节点主键（关联节点注册表；执行端认领时回填，重试换节点覆盖为最后一次认领节点；存量数据为空） */
    private Long consumeNodeId;

    /** 完整报文（longtext，仅详情接口返回） */
    private String payload;

    /** 报文预览（截断到 2048 字符，列表页只读它） */
    private String payloadPreview;

    /** 报文字节数 */
    private Integer payloadSize;

    /** 投递次数（首投 1，每次补投/重投 +1） */
    private Integer dispatchCount;

    /** 最近投递时间 */
    private Date lastDispatchTime;

    /** 生产时间（入库时刻，也是明细查询的时间过滤列） */
    private Date produceTime;

    /** 消费开始时间 */
    private Date consumeStartTime;

    /** 消费完成时间（成功或最终失败都记，用于算消费时长） */
    private Date consumeTime;

    /** 已重试次数（plan 判定用，不是投递次数） */
    private Integer retryCount;

    /** 下次重投时间（仅待重试状态有效） */
    private Date nextRetryTime;

    /** 失败原因(字典 mq_fail_reason) */
    private String failReason;

    /** 失败详情（异常摘要，截断到 500 字符） */
    private String failDetail;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}

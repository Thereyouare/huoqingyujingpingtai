package plus.ruoyi.business.mq.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

import java.util.Date;

/**
 * 消息明细查询对象。
 * <p>
 * 时间范围必须显式传（beginTime/endTime），不走 params Map：
 * 生产时间范围是「必填 + 最大 7 天」的硬约束，放在明确字段上才能做统一校验与 SQL 下推。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MqMessageBo extends BaseEntity {

    /** 消息ID（精确查询） */
    private Long id;

    /** 管道ID */
    private Long pipelineId;

    /** 业务类型(字典 mq_biz_type) */
    private String bizType;

    /** Topic 短名（模糊匹配） */
    @Size(max = 100, message = "Topic 长度不能超过100")
    private String topicName;

    /** 设备编码（模糊匹配） */
    @Size(max = 64, message = "设备编码长度不能超过64")
    private String deviceCode;

    /** 业务键（模糊匹配） */
    @Size(max = 200, message = "业务键长度不能超过200")
    private String msgKey;

    /** 消息状态(字典 mq_message_status) */
    private String msgStatus;

    /** 失败原因(字典 mq_fail_reason) */
    private String failReason;

    /** 生产时间-开始 */
    private Date beginTime;

    /** 生产时间-结束 */
    private Date endTime;
}

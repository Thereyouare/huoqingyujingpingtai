package plus.ruoyi.business.notify.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.notify.domain.NotifyRecord;
import plus.ruoyi.business.notify.domain.vo.NotifyRecordVo;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

import java.util.Date;

/**
 * 通知发送记录业务对象 b_notify_record
 * <p>
 * 记录只查不改（除手动重发）；这里只放查询条件。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = NotifyRecord.class, reverseConvertGenerate = false),
    @AutoMapper(target = NotifyRecordVo.class)
})
public class NotifyRecordBo extends BaseEntity {

    /** 主键id */
    private Long id;

    /** 事件类型(字典 notify_event_type) */
    @Size(max = 20, message = "事件类型长度不能超过20")
    private String eventType;

    /** 业务主键 */
    private Long bizId;

    /** 业务编号（模糊） */
    @Size(max = 64, message = "业务编号长度不能超过64")
    private String bizNo;

    /** 通知渠道id */
    private Long channelId;

    /** 渠道类型 */
    private String channelType;

    /** 发送状态(字典 notify_send_status) */
    private Integer sendStatus;

    /** 发送时间下限 */
    private Date beginSendTime;

    /** 发送时间上限 */
    private Date endSendTime;
}

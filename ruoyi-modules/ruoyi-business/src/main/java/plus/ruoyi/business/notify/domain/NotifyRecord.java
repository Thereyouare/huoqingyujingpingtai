package plus.ruoyi.business.notify.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 通知发送记录对象 b_notify_record
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_notify_record")
public class NotifyRecord extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 关联告警ID。业务对象改由 eventType + bizId 定位，该列只为兼容存量数据保留，代码不读写 */
    private Long ticketId;

    /** 告警编号。与 ticketId 同属旧定位方式，该列只为兼容存量数据保留，代码不读写 */
    private String ticketNo;

    /** 事件类型(字典 notify_event_type：ALARM火情告警 WORK_ORDER工单 NODE_OVERLOAD节点过载 QUEUE_LAG消息积压 TEST测试) */
    private String eventType;

    /** 业务主键(告警id / 工单id / 节点id，按 eventType 解释) */
    private Long bizId;

    /** 业务编号(告警编号 / 工单编号，便于页面直达) */
    private String bizNo;

    /** 通知渠道id */
    private Long channelId;

    /** 渠道名称（冗余） */
    private String channelName;

    /** 渠道类型（冗余） */
    private String channelType;

    /** 接收人信息摘要 */
    private String receiverInfo;

    /** 发送状态(字典 notify_send_status：0已发送 1失败 2已送达 3重发中) */
    private Integer sendStatus;

    /** 失败原因 */
    private String failReason;

    /** 发送次数(手动重发累计) */
    private Integer sendCount;

    /** 最近发送时间 */
    private Date sendTime;

    /** 送达时间(同步调用成功即写，等价已送达) */
    private Date deliverTime;

    /** 最近一次重发时间 */
    private Date resendTime;

    /** 最近一次重发操作人 */
    private String resendUser;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}

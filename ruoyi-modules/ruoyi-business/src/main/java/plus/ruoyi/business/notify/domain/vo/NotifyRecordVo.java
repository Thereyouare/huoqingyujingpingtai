package plus.ruoyi.business.notify.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.notify.domain.NotifyRecord;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 通知发送记录视图对象 b_notify_record
 * <p>
 * 接收人只存摘要（姓名 + 脱敏账号），完整手机号既不落库也不导出。
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = NotifyRecord.class)
public class NotifyRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    private Long id;

    /** 通知编号（页面展示用，取主键后 6 位补零） */
    @ExcelProperty("通知编号")
    private String notifyNo;

    /** 事件类型(字典 notify_event_type) */
    @ExcelProperty("事件类型")
    @ExcelDictFormat(dictType = "notify_event_type")
    private String eventType;

    /** 事件类型中文名 */
    private String eventTypeName;

    /** 业务主键 */
    private Long bizId;

    /** 业务编号 */
    @ExcelProperty("业务编号")
    private String bizNo;

    /** 通知渠道id */
    private Long channelId;

    /** 渠道名称 */
    @ExcelProperty("通知方式")
    private String channelName;

    /** 渠道类型 */
    private String channelType;

    /** 渠道类型中文名 */
    private String channelTypeName;

    /** 接收人摘要 */
    @ExcelProperty("接收人")
    private String receiverInfo;

    /** 发送状态(字典 notify_send_status) */
    @ExcelProperty("发送状态")
    @ExcelDictFormat(dictType = "notify_send_status")
    private Integer sendStatus;

    /** 发送状态中文名 */
    private String sendStatusName;

    /** 失败原因 */
    @ExcelProperty("失败原因")
    private String failReason;

    /** 发送次数 */
    @ExcelProperty("发送次数")
    private Integer sendCount;

    /** 发送时间 */
    @ExcelProperty("发送时间")
    private Date sendTime;

    /** 送达时间 */
    @ExcelProperty("送达时间")
    private Date deliverTime;

    /** 最近重发时间 */
    private Date resendTime;

    /** 最近重发操作人 */
    private String resendUser;

    /** 创建时间 */
    private Date createTime;

    /** 页面按钮用：是否允许重发（只有失败/重发中允许） */
    private Boolean canResend;
}

package plus.ruoyi.business.workorder.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 告警归档对象 b_alarm_archive
 * <p>
 * 告警闭环（status=4）或判定误报（status=2）时，把告警当时的完整快照搬进本表，
 * 与实时表 b_alarm_ticket 物理隔离：归档页只查本表，记录页只查实时表，两边不会出现同一条数据。
 * <p>
 * 抑制记录（suppressed=1）不写入本表：抑制机制对使用者不可见。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_alarm_archive")
public class AlarmArchive extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 来源告警ID（唯一，保证归档幂等） */
    private Long ticketId;

    /** 告警编号 */
    private String ticketNo;

    /** 设备/通道ID */
    private Long channelId;

    /** 设备/通道编码 */
    private String channelCode;

    /** 设备/通道名称 */
    private String channelName;

    /** 所属设备分组ID */
    private Long groupId;

    /** 所属设备分组名称 */
    private String groupName;

    /** 区域名称 */
    private String regionName;

    /** 告警时间 */
    private Date alarmTime;

    /** 识别算法 */
    private String algo;

    /** 识别结果编码 */
    private String alarmType;

    /** 识别结果名称 */
    private String alarmTypeName;

    /** 告警等级(1一般 2重要 3紧急) */
    private String level;

    /** AI置信度 */
    private Double aiConfidence;

    /** 命中帧图片地址 */
    private String imageUrl;

    /** 帧编号 */
    private String frameNo;

    /** 帧时间 */
    private Date frameTime;

    /** 帧存储路径 */
    private String framePath;

    /** 识别框位置 */
    private String bbox;

    /** 命中的规则ID */
    private Long matchRuleId;

    /** 命中的规则名称 */
    private String matchRuleName;

    /** 归档类型(1已闭环 2误报) */
    private String archiveType;

    /** 归档时间 */
    private Date archiveTime;

    /** 复核人ID */
    private Long auditUserId;

    /** 复核人名称 */
    private String auditUserName;

    /** 复核意见 */
    private String auditOpinion;

    /** 误报原因 */
    private String falseReason;

    /** 关联工单ID */
    private Long workOrderId;

    /** 关联工单编号 */
    private String workOrderNo;

    /** 是否删除 */
    @TableLogic
    private String isDeleted;
}

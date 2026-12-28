package plus.ruoyi.business.workorder.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 工单对象 b_work_order（6：派单→接单→处置→关闭，独立生命周期）
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_work_order")
public class WorkOrder extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 工单编号（WO+YYYYMMDD+3位序号）
     */
    private String orderNo;

    /**
     * 工单来源类型：ALARM-火情告警 DEVICE-设备异常 DEVICE_FAULT-设备故障 NODE-节点异常，见 WorkOrderSourceEnum。
     * 四类来源共用同一张工单表，靠该字段区分，不另建工单体系
     */
    private String sourceType;

    /**
     * 来源说明：告警工单存「识别结果一致，人工确认」，设备工单存「连续5次抽帧失败」「离线超时30分钟」
     */
    private String sourceDetail;

    /**
     * 关联告警ID
     */
    private Long alarmTicketId;

    /**
     * 告警编号（冗余）
     */
    private String alarmNo;

    /**
     * 通道ID（冗余自告警）
     */
    private Long channelId;

    /**
     * 通道编码（冗余）
     */
    private String channelCode;

    /**
     * 通道名称（冗余）
     */
    private String channelName;

    /**
     * 所属区域（冗余）
     */
    private String regionName;

    /**
     * 所属设备分组ID（继承自告警，用于按分组统计与追溯派发依据）
     */
    private Long groupId;

    /**
     * 所属设备分组名称（冗余）
     */
    private String groupName;

    /**
     * 紧急程度（继承自告警）：1一般 2重要 3紧急，见 AlarmLevelEnum。
     * 设备异常 / 设备故障 / 节点异常来源的工单该字段为空，不做等级排序
     */
    private String level;

    /**
     * 工单状态：0待处理 1处理中 2待审核 3已完成 4已退回 5已作废，见 WorkOrderStatusEnum
     */
    private String status;

    /**
     * 处置人ID
     */
    private Long assigneeUserId;

    /**
     * 处置人名称
     */
    private String assigneeUserName;

    /**
     * 派单人ID
     */
    private Long dispatchUserId;

    /**
     * 派单人名称
     */
    private String dispatchUserName;

    /**
     * 派单时间
     */
    private Date dispatchTime;

    /**
     * 派单说明
     */
    private String dispatchRemark;

    /**
     * 指定审核人ID：派单时确定并存下来，「待审核工单」列表按此字段过滤。
     * 注意与本类的 auditUserId 区分：本字段是「谁被指定来审」，auditUserId 是「谁真的审了」
     */
    private Long auditorUserId;

    /**
     * 指定审核人姓名
     */
    private String auditorUserName;



    /**
     * 接单时间
     */
    private Date acceptTime;



    /**
     * 处置完成时间（提交处置的时间）
     */
    private Date finishTime;

    /**
     * 签到状态：见 CheckinStatusEnum。只记录，不校验位置，也不作为提交处置的前置条件
     */
    private String checkinStatus;

    /**
     * 签到时间
     */
    private Date checkinTime;

    /**
     * 签到经度
     */
    private BigDecimal checkinLongitude;

    /**
     * 签到纬度
     */
    private BigDecimal checkinLatitude;

    /**
     * 关闭人ID。与 auditUserId 表示同一件事，该列只为兼容存量数据保留，代码不读写
     */
    private Long closeUserId;

    /**
     * 关闭人姓名。与 auditUserName 表示同一件事，该列只为兼容存量数据保留，代码不读写
     */
    private String closeUserName;

    /**
     * 关闭时间。与 auditTime 表示同一件事，该列只为兼容存量数据保留，代码不读写
     */
    private Date closeTime;

    /**
     * 审核人ID（真正点了通过/退回的人，与 auditorUserId 区分）
     */
    private Long auditUserId;

    /**
     * 审核人姓名
     */
    private String auditUserName;

    /**
     * 审核时间
     */
    private Date auditTime;


    /**
     * 被退回次数
     */
    private Integer rejectCount;

    /**
     * 最后一次退回意见（列表直接展示，不必进详情）
     */
    private String lastRejectReason;

    /**
     * 作废人ID
     */
    private Long voidUserId;

    /**
     * 作废人姓名
     */
    private String voidUserName;

    /**
     * 作废时间
     */
    private Date voidTime;

    /**
     * 作废原因
     */
    private String voidReason;

    /**
     * 是否删除(0正常 1已删除)
     */
    @TableLogic
    private String isDeleted;
}

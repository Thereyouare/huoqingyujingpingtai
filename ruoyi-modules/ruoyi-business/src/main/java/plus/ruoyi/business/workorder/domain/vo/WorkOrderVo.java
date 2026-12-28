package plus.ruoyi.business.workorder.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import lombok.Data;
import plus.ruoyi.business.workorder.domain.WorkOrder;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderBo;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;
import plus.ruoyi.common.excel.convert.ExcelDictConvert;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 工单视图对象 b_work_order
 * <p>
 * 末尾的 canAccept / canDispose / canAudit / canTransfer / canVoid 由后端算好，
 * 前端只按布尔值渲染按钮：这些条件涉及「当前用户是谁」，前端复写必然与后端不一致。
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMappers({
    @AutoMapper(target = WorkOrder.class),
    @AutoMapper(target = WorkOrderBo.class)
})
public class WorkOrderVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ExcelProperty(value = "工单ID")
    private Long id;

    /**
     * 工单编号
     */
    @ExcelProperty(value = "工单编号")
    private String orderNo;

    /**
     * 工单来源类型：ALARM火情告警 DEVICE设备异常 DEVICE_FAULT设备故障 NODE节点异常
     */
    @ExcelProperty(value = "来源类型", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "workorder_source_type")
    private String sourceType;

    /**
     * 来源说明
     */
    @ExcelProperty(value = "来源说明")
    private String sourceDetail;

    /**
     * 所属设备分组ID
     */
    private Long groupId;

    /**
     * 所属设备分组名称
     */
    @ExcelProperty(value = "设备分组")
    private String groupName;

    /**
     * 关联告警ID；设备类工单为空
     */
    private Long alarmTicketId;

    /**
     * 告警编号（冗余）；设备类工单为空
     */
    @ExcelProperty(value = "告警编号")
    private String alarmNo;

    /**
     * 告警现场图片URL（关联告警冗余）
     */
    private String imageUrl;

    /**
     * 告警时间（关联告警冗余）
     */
    @ExcelProperty(value = "告警时间")
    private Date alarmTime;

    /**
     * 识别结果中文名（关联告警冗余），如「烟火识别-烟雾」
     */
    @ExcelProperty(value = "告警类型")
    private String algoResultName;

    /**
     * 通道ID
     */
    private Long channelId;

    /**
     * 通道编码
     */
    private String channelCode;

    /**
     * 通道名称
     */
    @ExcelProperty(value = "通道名称")
    private String channelName;

    /**
     * 所属区域
     */
    @ExcelProperty(value = "所属区域")
    private String regionName;

    /**
     * 紧急程度：1一般 2重要 3紧急；设备类工单为空，页面不显示
     */
    @ExcelProperty(value = "紧急程度", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "workorder_alarm_level")
    private String level;

    /**
     * 工单状态：0待处理 1处理中 2待审核 3已完成 4已退回 5已作废
     */
    @ExcelProperty(value = "状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "workorder_status")
    private String status;

    /**
     * 处置人ID
     */
    private Long assigneeUserId;

    /**
     * 处置人名称
     */
    @ExcelProperty(value = "处置人")
    private String assigneeUserName;

    /**
     * 指定审核人ID
     */
    private Long auditorUserId;

    /**
     * 指定审核人姓名
     */
    @ExcelProperty(value = "审核人")
    private String auditorUserName;

    /**
     * 派单人ID
     */
    private Long dispatchUserId;

    /**
     * 派单人名称
     */
    @ExcelProperty(value = "派单人")
    private String dispatchUserName;

    /**
     * 派单时间
     */
    @ExcelProperty(value = "派单时间")
    private Date dispatchTime;

    /**
     * 派单说明
     */
    private String dispatchRemark;





    /**
     * 接单时间
     */
    @ExcelProperty(value = "接单时间")
    private Date acceptTime;

    /**
     * 签到状态：0未签到 1已签到
     */
    @ExcelProperty(value = "签到状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "workorder_checkin_status")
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
     * 最后一次提交处置的时间
     */
    @ExcelProperty(value = "提交处置时间")
    private Date finishTime;

    /**
     * 实际审核人ID
     */
    private Long auditUserId;

    /**
     * 实际审核人姓名
     */
    @ExcelProperty(value = "审核时间")
    private Date auditTime;

    /**
     * 实际审核人姓名
     */
    @ExcelProperty(value = "实际审核人")
    private String auditUserName;

    /**
     * 被退回次数
     */
    @ExcelProperty(value = "退回次数")
    private Integer rejectCount;

    /**
     * 最后一次退回意见
     */
    private String lastRejectReason;

    /**
     * 作废人ID
     */
    private Long voidUserId;

    /**
     * 作废人姓名
     */
    @ExcelProperty(value = "作废人")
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
     * 创建时间
     */
    @ExcelProperty(value = "创建时间")
    private Date createTime;

    // ============ 按钮可用性（后端算好，前端只渲染）============

    /**
     * 是否可接单：状态=待处理 且 处置人=当前用户
     */
    private Boolean canAccept;

    /**
     * 是否可提交处置：状态=处理中或已退回 且 处置人=当前用户
     */
    private Boolean canDispose;

    /**
     * 是否可审核：状态=待审核 且 指定审核人=当前用户 且 当前用户不是处置人
     */
    private Boolean canAudit;

    /**
     * 是否可转派：状态=处理中 且 处置人=当前用户
     */
    private Boolean canTransfer;

    /**
     * 是否可作废：非终态 且 当前用户有作废权限（由 Controller 层权限注解保证，这里只判状态）
     */
    private Boolean canVoid;
}

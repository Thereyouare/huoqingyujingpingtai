package plus.ruoyi.business.workorder.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.workorder.domain.WorkOrder;
import plus.ruoyi.business.workorder.domain.vo.WorkOrderVo;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

import java.util.Date;

/**
 * 工单业务查询对象 b_work_order（列表 / 我的工单 / 待审核工单的查询条件）
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = WorkOrder.class, reverseConvertGenerate = false),
    @AutoMapper(target = WorkOrderVo.class)
})
public class WorkOrderBo extends BaseEntity {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 工单编号（模糊查询）
     */
    private String orderNo;

    /**
     * 工单来源类型：ALARM火情告警 DEVICE设备异常 DEVICE_FAULT设备故障 NODE节点异常，见 WorkOrderSourceEnum
     */
    private String sourceType;

    /**
     * 来源说明（模糊查询）
     */
    private String sourceDetail;

    /**
     * 设备分组ID
     */
    private Long groupId;

    /**
     * 通道/设备名称（模糊查询）
     */
    private String channelName;

    /**
     * 所属区域（模糊查询）
     */
    private String regionName;

    /**
     * 紧急程度：1一般 2重要 3紧急；设备类工单为空
     */
    private String level;

    /**
     * 工单状态：0待处理 1处理中 2待审核 3已完成 4已退回 5已作废，见 WorkOrderStatusEnum
     */
    private String status;

    /**
     * 处置人ID（我的工单查询时服务端强制为当前用户）
     */
    private Long assigneeUserId;

    /**
     * 指定审核人ID（待审核工单查询时服务端强制为当前用户）
     */
    private Long auditorUserId;

    /**
     * 签到状态：0未签到 1已签到，见 CheckinStatusEnum
     */
    private String checkinStatus;



    /**
     * 派单开始时间（含）
     */
    private Date beginDispatchTime;

    /**
     * 派单结束时间（含）
     */
    private Date endDispatchTime;
}

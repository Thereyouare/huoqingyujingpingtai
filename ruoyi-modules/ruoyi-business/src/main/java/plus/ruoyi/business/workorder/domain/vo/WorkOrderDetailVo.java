package plus.ruoyi.business.workorder.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 工单详情视图对象（工单信息 + 关联告警 + 处置记录 + 全环节留痕）
 *
 */
@Data
public class WorkOrderDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 工单信息（含后端算好的按钮可用性 canAccept / canDispose / canAudit ...）
     */
    private WorkOrderVo workOrder;

    /**
     * 关联告警信息（含AI截图/置信度/复核结论）；设备类工单没有告警，此处为 null
     */
    private AlarmTicketVo alarmTicket;

    /**
     * 处置记录列表（退回后重做会有多条，按提交顺序正序）
     */
    private List<TicketDisposalVo> disposals;

    /**
     * 全环节留痕（生成/接单/签到/转派/提交/审核/退回/作废），按时间正序
     */
    private List<WorkOrderLogVo> logs;
}

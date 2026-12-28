package plus.ruoyi.business.workorder.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 告警复核/派单操作对象（确认火情 / 标记误报 / 批量误报 / 派单）
 *
 */
@Data
public class TicketAuditBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 告警ID（单条操作时必填，批量操作用 ticketIds）
     */
    private Long ticketId;

    /**
     * 告警ID列表（批量误报时必填）
     */
    private List<Long> ticketIds;

    /**
     * 复核说明（确认火情时可选）
     */
    @Size(max = 512, message = "复核说明长度不能超过512")
    private String auditOpinion;

    /**
     * 误报原因（标记误报时必填）
     */
    @Size(max = 255, message = "误报原因长度不能超过255")
    private String falseReason;

    /**
     * 处置人ID（派单时必填）
     */
    private Long assigneeUserId;

    /**
     * 处置人名称（派单时必填）
     */
    private String assigneeUserName;

    /**
     * 审核人ID（确认火情时必填，工单处置完成后的审核由该用户负责）
     */
    private Long auditorUserId;

    /**
     * 审核人名称（确认火情时必填）
     */
    private String auditorUserName;

    /**
     * 派单说明（派单时可选）
     */
    @Size(max = 512, message = "派单说明长度不能超过512")
    private String dispatchRemark;

    /**
     * 处置时限（派单时可选，为空则按告警等级默认阈值计算）
     */
    private Date deadline;
}

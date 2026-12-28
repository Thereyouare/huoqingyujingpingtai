package plus.ruoyi.business.workorder.domain.bo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 工单审核通过入参
 *
 */
@Data
public class WorkOrderAuditBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 工单ID
     */
    @NotNull(message = "工单ID不能为空")
    private Long workOrderId;

    /**
     * 审核意见，非必填，但写进留痕后审核人可在详情里看到
     */
    @Size(max = 512, message = "审核意见不能超过512个字符")
    private String auditOpinion;
}

package plus.ruoyi.business.workorder.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 工单作废入参
 * <p>
 * 作废只对管理员开放（权限 workorder:workOrder:void）。
 * 作废后关联告警会退回「待复核」，由值班员重新判断，避免告警永远挂在「已派单」。
 *
 */
@Data
public class WorkOrderVoidBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 工单ID
     */
    @NotNull(message = "工单ID不能为空")
    private Long workOrderId;

    /**
     * 作废原因，不少于 10 个字
     */
    @NotBlank(message = "作废原因不能为空")
    @Size(min = 10, max = 512, message = "作废原因不能少于10个字符且不超过512个字符")
    private String voidReason;
}

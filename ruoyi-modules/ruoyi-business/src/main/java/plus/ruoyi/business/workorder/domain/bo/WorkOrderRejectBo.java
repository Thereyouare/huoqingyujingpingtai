package plus.ruoyi.business.workorder.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 工单审核退回入参
 * <p>
 * 退回原因必填且不少于 10 个字：它会直接显示在处置人的「我的工单」列表里，
 * 太简短等于让处置人猜问题出在哪。
 *
 */
@Data
public class WorkOrderRejectBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 工单ID
     */
    @NotNull(message = "工单ID不能为空")
    private Long workOrderId;

    /**
     * 退回原因，不少于 10 个字
     */
    @NotBlank(message = "退回原因不能为空")
    @Size(min = 10, max = 512, message = "退回原因不能少于10个字符且不超过512个字符")
    private String rejectReason;
}

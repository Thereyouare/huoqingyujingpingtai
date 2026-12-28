package plus.ruoyi.business.workorder.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 工单转派入参
 * <p>
 * 转派只改处置人，不改状态（状态仍是「处理中」），转派本身通过留痕记录前后处置人。
 *
 */
@Data
public class WorkOrderTransferBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 工单ID
     */
    @NotNull(message = "工单ID不能为空")
    private Long workOrderId;

    /**
     * 新处置人ID
     */
    @NotNull(message = "新处置人不能为空")
    private Long assigneeUserId;

    /**
     * 新处置人姓名（后端会按ID再校验一次，这里只是展示用）
     */
    @NotBlank(message = "新处置人姓名不能为空")
    private String assigneeUserName;

    /**
     * 转派原因，不少于 10 个字
     */
    @NotBlank(message = "转派原因不能为空")
    @Size(min = 10, max = 512, message = "转派原因不能少于10个字符且不超过512个字符")
    private String transferReason;
}

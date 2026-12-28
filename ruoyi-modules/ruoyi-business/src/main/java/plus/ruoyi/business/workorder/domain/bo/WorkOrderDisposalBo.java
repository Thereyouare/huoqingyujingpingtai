package plus.ruoyi.business.workorder.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 工单提交处置入参
 * <p>
 * 处置结果拆成「结论 / 火情现状 / 过火面积 / 处置措施 / 是否增援」五个结构化字段，
 * 便于后续按火情现状与处置措施做统计分析；描述文本作为必填补充说明。
 * 现场照片非必填。
 *
 */
@Data
public class WorkOrderDisposalBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 工单ID
     */
    @NotNull(message = "工单ID不能为空")
    private Long workOrderId;

    /**
     * 处置结论：1已扑灭 2已控制 3需支援 4其他，见 DisposeResultEnum
     */
    @NotBlank(message = "处置结论不能为空")
    private String disposeResult;

    /**
     * 火情现状：1已熄灭 2明火 3阴燃 4无火情，见 FireStatusEnum
     */
    @NotBlank(message = "火情现状不能为空")
    private String fireStatus;

    /**
     * 过火面积（亩），可为空
     */
    private BigDecimal burnedArea;

    /**
     * 处置措施：逗号分隔多选，如「1,3」表示直接扑打 + 以水灭火
     */
    @NotBlank(message = "处置措施不能为空")
    private String disposalAction;

    /**
     * 是否需要增援：0否 1是，见 YesNoFlagEnum
     */
    @NotBlank(message = "是否需要增援不能为空")
    private String needSupport;

    /**
     * 处置结果描述，不少于 10 个字
     */
    @NotBlank(message = "处置描述不能为空")
    @Size(min = 10, max = 512, message = "处置描述不能少于10个字符且不超过512个字符")
    private String handlerResult;

    /**
     * 处置后现场照片（逗号分隔多张），非必填
     */
    @Size(max = 2000, message = "处置照片地址总长度不能超过2000个字符")
    private String handlerImages;

    /**
     * 处置耗时（分钟）
     */
    private Integer handlerCost;
}

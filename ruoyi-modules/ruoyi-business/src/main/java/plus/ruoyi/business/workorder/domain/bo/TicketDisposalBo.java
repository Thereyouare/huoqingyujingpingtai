package plus.ruoyi.business.workorder.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import plus.ruoyi.business.workorder.domain.TicketDisposal;
import plus.ruoyi.business.workorder.domain.vo.TicketDisposalVo;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 工单处置记录业务对象 b_ticket_disposal
 * <p>
 * 由「提交处置」写入，不再由关闭工单时写入。
 *
 */
@Data
@AutoMappers({
    @AutoMapper(target = TicketDisposal.class, reverseConvertGenerate = false),
    @AutoMapper(target = TicketDisposalVo.class)
})
public class TicketDisposalBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 工单ID（不是告警ID，注意区分）
     */
    @NotNull(message = "工单ID不能为空")
    private Long workOrderId;

    /**
     * 处置人ID
     */
    private Long handlerUserId;

    /**
     * 处置人名称
     */
    @NotBlank(message = "处置人不能为空")
    private String handlerUserName;

    /**
     * 处置时间
     */
    private Date handlerTime;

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
     * 过火面积（亩）
     */
    private BigDecimal burnedArea;

    /**
     * 处置措施：逗号分隔多选，见处置措施字典
     */
    @NotBlank(message = "处置措施不能为空")
    private String disposalAction;

    /**
     * 是否需要增援：0否 1是，见 YesNoFlagEnum
     */
    @NotBlank(message = "是否需要增援不能为空")
    private String needSupport;

    /**
     * 处置结果描述
     */
    @NotBlank(message = "处置结果不能为空")
    private String handlerResult;

    /**
     * 处置后图片（逗号分隔多张，非必填）
     */
    private String handlerImages;

    /**
     * 处置耗时（分钟）
     */
    private Integer handlerCost;
}

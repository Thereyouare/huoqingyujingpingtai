package plus.ruoyi.business.workorder.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 工单接单 / 签到入参
 * <p>
 * 接单与签到共用本对象：签到是接单之后的可选动作，两者都只需要工单ID，
 * 签到额外带上现场坐标。坐标只做记录，不做位置合法性校验。
 *
 */
@Data
public class WorkOrderAcceptBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 工单ID
     */
    @NotNull(message = "工单ID不能为空")
    private Long workOrderId;

    /**
     * 签到经度，仅签到接口使用，接单时忽略
     */
    private BigDecimal checkinLongitude;

    /**
     * 签到纬度，仅签到接口使用，接单时忽略
     */
    private BigDecimal checkinLatitude;
}

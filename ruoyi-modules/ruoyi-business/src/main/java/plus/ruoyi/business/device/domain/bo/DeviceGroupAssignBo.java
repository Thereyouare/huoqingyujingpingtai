package plus.ruoyi.business.device.domain.bo;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 设备分组分配设备业务对象
 *
 */
@Data
public class DeviceGroupAssignBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 分组id */
    @NotNull(message = "分组id不能为空")
    private Long groupId;

    /** 设备id集合 */
    @NotEmpty(message = "设备id集合不能为空")
    private List<Long> deviceIds;
}

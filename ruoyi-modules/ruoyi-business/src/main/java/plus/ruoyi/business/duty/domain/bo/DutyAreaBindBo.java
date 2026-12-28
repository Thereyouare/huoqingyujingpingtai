package plus.ruoyi.business.duty.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 值班区域绑定设备分组业务对象
 * 绑定为全量替换，groupIds为空表示清空该区域的绑定
 *
 * @author panchuang
 */
@Data
public class DutyAreaBindBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 值班区域id */
    @NotNull(message = "值班区域id不能为空")
    private Long areaId;

    /** 设备分组id集合，可为空列表表示清空绑定 */
    private List<Long> groupIds;
}

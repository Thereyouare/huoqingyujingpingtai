package plus.ruoyi.business.duty.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 复制排班业务对象
 * 将源日期的排班复制到目标日期（覆盖式，同区域同班次已存在则覆盖主备人员）
 *
 * @author panchuang
 */
@Data
public class DutyScheduleCopyBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 源日期 */
    @NotNull(message = "源日期不能为空")
    private LocalDate sourceDate;

    /** 目标日期 */
    @NotNull(message = "目标日期不能为空")
    private LocalDate targetDate;

    /** 值班区域id，为空表示复制全部区域的排班 */
    private Long areaId;
}

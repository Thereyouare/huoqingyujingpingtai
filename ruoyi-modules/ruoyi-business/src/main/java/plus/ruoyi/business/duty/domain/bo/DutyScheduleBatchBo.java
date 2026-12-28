package plus.ruoyi.business.duty.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/**
 * 批量排班业务对象
 * 选择日期范围，按星期几过滤逐日生成/覆盖排班（同区域同班次同日期存在则覆盖主备人员）
 *
 * @author panchuang
 */
@Data
public class DutyScheduleBatchBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 值班区域id */
    @NotNull(message = "值班区域不能为空")
    private Long areaId;

    /** 班次id */
    @NotNull(message = "班次不能为空")
    private Long shiftId;

    /** 主值班人员id */
    @NotNull(message = "主值班人员不能为空")
    private Long primaryUserId;

    /** 备值班人员id */
    private Long backupUserId;

    /** 开始日期(含) */
    @NotNull(message = "开始日期不能为空")
    private LocalDate startDate;

    /** 结束日期(含) */
    @NotNull(message = "结束日期不能为空")
    private LocalDate endDate;

    /** 生效星期(1-7表示周一至周日)，为空表示每天生效 */
    private List<Integer> weekdays;
}

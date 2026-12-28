package plus.ruoyi.business.duty.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDate;

/**
 * 值班排班业务对象 b_duty_schedule
 *
 * @author panchuang
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DutyScheduleBo extends BaseEntity {

    /** 主键id */
    @NotNull(message = "主键id不能为空", groups = EditGroup.class)
    private Long id;

    /** 值班区域id */
    @NotNull(message = "值班区域不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long areaId;

    /** 班次id */
    @NotNull(message = "班次不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long shiftId;

    /** 值班日期 */
    @NotNull(message = "值班日期不能为空", groups = {AddGroup.class, EditGroup.class})
    private LocalDate dutyDate;

    /** 主值班人员id */
    private Long primaryUserId;

    /** 备值班人员id */
    private Long backupUserId;
}

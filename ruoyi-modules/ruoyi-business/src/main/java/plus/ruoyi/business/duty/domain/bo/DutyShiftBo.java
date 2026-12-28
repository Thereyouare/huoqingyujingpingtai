package plus.ruoyi.business.duty.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.duty.domain.DutyShift;
import plus.ruoyi.business.duty.domain.vo.DutyShiftVo;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

/**
 * 值班班次业务对象 b_duty_shift
 *
 * @author panchuang
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = DutyShift.class, reverseConvertGenerate = false),
    @AutoMapper(target = DutyShiftVo.class)
})
public class DutyShiftBo extends BaseEntity {

    /** 主键id */
    @NotNull(message = "主键id不能为空", groups = EditGroup.class)
    private Long id;

    /** 班次名称 */
    @NotBlank(message = "班次名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 50, message = "班次名称长度不能超过50")
    private String shiftName;

    /** 班次开始时间 HH:mm */
    @NotNull(message = "班次开始时间不能为空", groups = {AddGroup.class, EditGroup.class})
    private String startTime;

    /** 班次结束时间 HH:mm */
    @NotNull(message = "班次结束时间不能为空", groups = {AddGroup.class, EditGroup.class})
    private String endTime;

    /** 是否跨天(0否 1是) */
    @Min(value = 0, message = "跨天标识不正确")
    @Max(value = 1, message = "跨天标识不正确")
    private Integer crossDay;

    /** 显示排序 */
    private Integer sortOrder;

    /** 备注 */
    @Size(max = 255, message = "备注长度不能超过255")
    private String remark;
}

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
import plus.ruoyi.business.duty.domain.DutyArea;
import plus.ruoyi.business.duty.domain.vo.DutyAreaVo;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

/**
 * 值班区域业务对象 b_duty_area
 *
 * @author panchuang
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = DutyArea.class, reverseConvertGenerate = false),
    @AutoMapper(target = DutyAreaVo.class)
})
public class DutyAreaBo extends BaseEntity {

    /** 主键id */
    @NotNull(message = "主键id不能为空", groups = EditGroup.class)
    private Long id;

    /** 区域名称 */
    @NotBlank(message = "区域名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 100, message = "区域名称长度不能超过100")
    private String areaName;

    /** 区域状态(0禁用 1启用) */
    @NotNull(message = "区域状态不能为空", groups = {AddGroup.class, EditGroup.class})
    @Min(value = 0, message = "区域状态值不正确")
    @Max(value = 1, message = "区域状态值不正确")
    private Integer areaStatus;

    /** 备注 */
    @Size(max = 255, message = "备注长度不能超过255")
    private String remark;
}

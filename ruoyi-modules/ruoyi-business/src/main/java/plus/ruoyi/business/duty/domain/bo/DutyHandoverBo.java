package plus.ruoyi.business.duty.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.duty.domain.DutyHandover;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

/**
 * 交接班登记业务对象 b_duty_handover
 *
 * @author panchuang
 * @date 2026-09-14
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = DutyHandover.class, reverseConvertGenerate = false)
public class DutyHandoverBo extends BaseEntity {

    /**
     * 排班id（交接对应的值班记录，后端校验当前用户为该排班主/备人员）
     */
    @NotNull(message = "排班id不能为空")
    private Long scheduleId;

    /**
     * 交接说明（待处理事项/注意事项）
     */
    @NotBlank(message = "交接说明不能为空")
    @Size(max = 512, message = "交接说明不能超过512个字符")
    private String handoverRemark;
}

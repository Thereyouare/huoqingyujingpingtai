package plus.ruoyi.business.nodemanage.domain.bo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.nodemanage.domain.NodeGuardPolicy;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;
import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;

/**
 * 过载保护策略 BO
 * <p>
 * 阈值关系由 Service 交叉校验：熔断 &gt; 告警、恢复 &lt; 告警；
 * 这里只做「0~100」这种单字段区间校验，避免两处写同一套业务规则。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = NodeGuardPolicy.class),
    @AutoMapper(target = plus.ruoyi.business.nodemanage.domain.vo.NodeGuardPolicyVo.class)
})
public class NodeGuardPolicyBo extends BaseEntity {

    /** 主键ID */
    @NotNull(message = "策略ID不能为空", groups = {EditGroup.class})
    private Long id;

    /** 策略名称 */
    @NotBlank(message = "策略名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 64, message = "策略名称不能超过 64 个字符")
    private String policyName;

    /** CPU 告警阈值 */
    @NotNull(message = "CPU 告警阈值不能为空", groups = {AddGroup.class, EditGroup.class})
    @Min(value = 0, message = "CPU 告警阈值最小为 0")
    @Max(value = 100, message = "CPU 告警阈值最大为 100")
    private Integer cpuWarn;

    /** CPU 熔断阈值 */
    @NotNull(message = "CPU 熔断阈值不能为空", groups = {AddGroup.class, EditGroup.class})
    @Min(value = 0, message = "CPU 熔断阈值最小为 0")
    @Max(value = 100, message = "CPU 熔断阈值最大为 100")
    private Integer cpuFuse;

    /** 内存告警阈值 */
    @NotNull(message = "内存告警阈值不能为空", groups = {AddGroup.class, EditGroup.class})
    @Min(value = 0, message = "内存告警阈值最小为 0")
    @Max(value = 100, message = "内存告警阈值最大为 100")
    private Integer memWarn;

    /** 内存熔断阈值 */
    @NotNull(message = "内存熔断阈值不能为空", groups = {AddGroup.class, EditGroup.class})
    @Min(value = 0, message = "内存熔断阈值最小为 0")
    @Max(value = 100, message = "内存熔断阈值最大为 100")
    private Integer memFuse;

    /** CPU 恢复阈值 */
    @NotNull(message = "CPU 恢复阈值不能为空", groups = {AddGroup.class, EditGroup.class})
    @Min(value = 0, message = "CPU 恢复阈值最小为 0")
    @Max(value = 100, message = "CPU 恢复阈值最大为 100")
    private Integer cpuRecover;

    /** 内存恢复阈值 */
    @NotNull(message = "内存恢复阈值不能为空", groups = {AddGroup.class, EditGroup.class})
    @Min(value = 0, message = "内存恢复阈值最小为 0")
    @Max(value = 100, message = "内存恢复阈值最大为 100")
    private Integer memRecover;

    /** 持续判定次数 */
    @NotNull(message = "持续判定次数不能为空", groups = {AddGroup.class, EditGroup.class})
    @Min(value = 1, message = "持续判定次数最小为 1")
    @Max(value = 20, message = "持续判定次数最大为 20")
    private Integer continuousCount;

    /** 启用状态：1启用 0停用 */
    @Pattern(regexp = "^[01]$", message = "启用状态只能是 1启用 或 0停用")
    private String status;

    /** 备注 */
    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;
}

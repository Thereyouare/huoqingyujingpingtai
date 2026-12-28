package plus.ruoyi.business.device.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.device.domain.DeviceGroup;
import plus.ruoyi.business.device.domain.vo.DeviceGroupVo;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

/**
 * 设备分组业务对象 b_device_group
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = DeviceGroup.class, reverseConvertGenerate = false),
    @AutoMapper(target = DeviceGroupVo.class)
})
public class DeviceGroupBo extends BaseEntity {

    /** 主键id */
    @NotNull(message = "主键id不能为空", groups = EditGroup.class)
    private Long id;

    /** 分组名称 */
    @NotBlank(message = "分组名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 100, message = "分组名称长度不能超过100")
    private String groupName;

    /** 关联责任人用户ID，逗号分隔 */
    @Size(max = 500, message = "关联责任人长度不能超过500")
    private String ownerUserIds;

    /** 订阅Topic，逗号分隔 */
    @Size(max = 500, message = "订阅Topic长度不能超过500")
    private String topics;

    /** 启用状态(0停用 1启用) */
    @Pattern(regexp = "^[01]$", message = "启用状态只能是0或1")
    private String status;

    /** 关联的巡检策略ID（一个分组只能关联一条策略） */
    private Long inspectPolicyId;

    /** 备注 */
    @Size(max = 255, message = "备注长度不能超过255")
    private String remark;
}

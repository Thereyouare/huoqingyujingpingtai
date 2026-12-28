package plus.ruoyi.business.nodemanage.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.nodemanage.domain.NodeGroup;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;
import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;

/**
 * 节点分组 BO
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = NodeGroup.class),
    @AutoMapper(target = plus.ruoyi.business.nodemanage.domain.vo.NodeGroupVo.class)
})
public class NodeGroupBo extends BaseEntity {

    /** 主键ID */
    @NotNull(message = "分组ID不能为空", groups = {EditGroup.class})
    private Long id;

    /** 父分组，0=顶级 */
    private Long parentId;

    /** 分组名称 */
    @NotBlank(message = "分组名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 64, message = "分组名称不能超过 64 个字符")
    private String groupName;

    /** 排序 */
    private Integer orderNum;

    /** 备注 */
    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;
}

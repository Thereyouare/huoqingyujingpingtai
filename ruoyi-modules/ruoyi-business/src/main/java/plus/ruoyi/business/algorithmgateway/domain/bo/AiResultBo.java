package plus.ruoyi.business.algorithmgateway.domain.bo;

import io.github.linpeilie.annotations.AutoMappers;
import io.github.linpeilie.annotations.AutoMapper;
import plus.ruoyi.business.algorithmgateway.domain.AiResult;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiResultVo;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.*;

/**
 * 算法结果业务对象 b_ai_result
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = AiResult.class, reverseConvertGenerate = false),
    @AutoMapper(target = AiResultVo.class)
})
public class AiResultBo extends BaseEntity {

    /**
     * 主键id
     */
    @NotNull(message = "主键id不能为空", groups = { EditGroup.class })
    private Long id;

    /**
     * 所属算法ID（来自算法目录；编辑态不允许更换）
     */
    @NotNull(message = "所属算法不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long algoId;

    /**
     * 结果编码（算法实际返回码，同一算法下唯一）
     */
    @NotBlank(message = "结果编码不能为空", groups = { AddGroup.class, EditGroup.class })
    @Size(max = 50, message = "结果编码长度不能超过50")
    private String resultCode;

    /**
     * 结果名称
     */
    @NotBlank(message = "结果名称不能为空", groups = { AddGroup.class, EditGroup.class })
    @Size(max = 64, message = "结果名称长度不能超过64")
    private String resultName;

    /**
     * 含义说明
     */
    @Size(max = 255, message = "含义说明长度不能超过255")
    private String meaning;

    /**
     * 结果类型（字典 algo_result_type：1火情类 2烟雾类 3非火情类 4其他）
     */
    @Pattern(regexp = "^[1-4]$", message = "结果类型取值只能是 1火情类 2烟雾类 3非火情类 4其他")
    private String resultType;

    /**
     * 状态（0停用 1启用）
     */
    @Pattern(regexp = "^[01]$", message = "状态取值只能是 0停用 1启用")
    private String status;
}

package plus.ruoyi.business.algorithmgateway.domain.bo;

import io.github.linpeilie.annotations.AutoMappers;
import io.github.linpeilie.annotations.AutoMapper;
import plus.ruoyi.business.algorithmgateway.domain.AiOutput;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiOutputVo;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.*;

/**
 * 算法输出字段读取规则业务对象 b_ai_output
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = AiOutput.class, reverseConvertGenerate = false),
    @AutoMapper(target = AiOutputVo.class)
})
public class AiOutputBo extends BaseEntity {

    /**
     * 主键id
     */
    @NotNull(message = "主键id不能为空", groups = { EditGroup.class })
    private Long id;

    /**
     * 所属算法配置ID
     */
    @NotNull(message = "所属算法配置不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long configId;

    /**
     * 槽位（1告警类型 2置信度 3是否命中 4检测框 9附加字段）
     */
    @NotBlank(message = "输出槽位不能为空", groups = { AddGroup.class, EditGroup.class })
    @Pattern(regexp = "^[1-49]$", message = "输出槽位取值只能是 1告警类型 2置信度 3是否命中 4检测框 9附加字段")
    private String slot;

    /**
     * 中文名
     */
    @Size(max = 64, message = "中文名长度不能超过64")
    private String fieldName;

    /**
     * 首选路径
     */
    @Size(max = 512, message = "首选路径长度不能超过512")
    private String fieldPath;

    /**
     * 候选路径，换行分隔
     */
    private String altPaths;

    /**
     * 值类型（1字符 2布尔 3数字 4置信度 5数组或对象）
     */
    @Pattern(regexp = "^$|^[1-5]$", message = "值类型取值只能是 1字符 2布尔 3数字 4置信度 5数组或对象")
    private String valueType;

    /**
     * 值映射JSON
     */
    private String valueMap;

    /**
     * 比较运算（1大于 2大于等于 3小于 4小于等于 5等于 6不等于 7正则）
     */
    @Pattern(regexp = "^$|^[1-7]$", message = "比较运算取值只能是 1大于 2大于等于 3小于 4小于等于 5等于 6不等于 7正则")
    private String compareOp;

    /**
     * 比较目标值
     */
    @Size(max = 255, message = "比较目标值长度不能超过255")
    private String compareValue;

    /**
     * 文本提取（1直接取值 2从文本里抠JSON 3正则）
     */
    @Pattern(regexp = "^$|^[1-3]$", message = "文本提取取值只能是 1直接取值 2从文本里抠JSON 3正则")
    private String textExtract;

    /**
     * 正则表达式
     */
    @Size(max = 512, message = "正则表达式长度不能超过512")
    private String regexExpr;

    /**
     * 多值聚合（1第一个(默认) 2最大 3最小 4全部拼接 5逐条输出）
     */
    @Pattern(regexp = "^$|^[1-5]$", message = "聚合方式取值只能是 1第一个 2最大 3最小 4全部拼接 5逐条输出")
    private String aggregate;

    /**
     * 取值内容（1字段值(默认) 2对象键名）：配合通配键 * 做「键即告警类型」的返回形态
     */
    @Pattern(regexp = "^$|^[12]$", message = "取值内容取值只能是 1字段值 2对象键名")
    private String valueFrom;

    /**
     * 全部取不到时的默认值
     */
    @Size(max = 255, message = "默认值长度不能超过255")
    private String defaultValue;

    /**
     * 是否必填（0否 1是）
     */
    @Pattern(regexp = "^$|^[01]$", message = "是否必填取值只能是 0否 1是")
    private String required;

    /**
     * 排序号
     */
    private Integer sortNo;
}

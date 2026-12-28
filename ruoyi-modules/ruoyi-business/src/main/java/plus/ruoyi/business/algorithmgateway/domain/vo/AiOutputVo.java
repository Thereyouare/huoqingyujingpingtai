package plus.ruoyi.business.algorithmgateway.domain.vo;

import plus.ruoyi.business.algorithmgateway.domain.AiOutput;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiOutputBo;
import io.github.linpeilie.annotations.AutoMappers;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 算法输出字段读取规则视图对象 b_ai_output
 */
@Data
@AutoMappers({
    @AutoMapper(target = AiOutput.class),
    @AutoMapper(target = AiOutputBo.class)
})
public class AiOutputVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    private Long id;

    /**
     * 所属算法配置ID
     */
    private Long configId;

    /**
     * 槽位
     */
    private String slot;

    /**
     * 槽位中文名
     */
    private String slotName;

    /**
     * 中文名
     */
    private String fieldName;

    /**
     * 首选路径
     */
    private String fieldPath;

    /**
     * 候选路径
     */
    private String altPaths;

    /**
     * 值类型
     */
    private String valueType;

    /**
     * 值类型中文名
     */
    private String valueTypeName;

    /**
     * 值映射JSON
     */
    private String valueMap;

    /**
     * 比较运算
     */
    private String compareOp;

    /**
     * 比较目标值
     */
    private String compareValue;

    /**
     * 文本提取方式
     */
    private String textExtract;

    /**
     * 正则表达式
     */
    private String regexExpr;

    /**
     * 多值聚合（1第一个 2最大 3最小 4全部拼接 5逐条输出）
     */
    private String aggregate;

    /**
     * 取值内容（1字段值 2对象键名）
     */
    private String valueFrom;

    /**
     * 默认值
     */
    private String defaultValue;

    /**
     * 是否必填
     */
    private String required;

    /**
     * 排序号
     */
    private Integer sortNo;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 备注
     */
    private String remark;
}

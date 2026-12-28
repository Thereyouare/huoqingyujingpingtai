package plus.ruoyi.business.algorithmgateway.domain.vo;

import plus.ruoyi.business.algorithmgateway.domain.AiResult;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiResultBo;
import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;
import plus.ruoyi.common.excel.convert.ExcelDictConvert;
import io.github.linpeilie.annotations.AutoMappers;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 算法结果视图对象 b_ai_result
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMappers({
    @AutoMapper(target = AiResult.class),
    @AutoMapper(target = AiResultBo.class)
})
public class AiResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ExcelProperty(value = "主键id")
    private Long id;

    /**
     * 所属算法ID（对应 b_ai_config.id）
     */
    @ExcelProperty(value = "所属算法ID")
    private Long algoId;

    /**
     * 所属算法名称（后端按 ID 回填，列表展示用）
     */
    @ExcelProperty(value = "所属算法")
    private String algoName;

    /**
     * 结果编码
     */
    @ExcelProperty(value = "结果编码")
    private String resultCode;

    /**
     * 结果名称
     */
    @ExcelProperty(value = "结果名称")
    private String resultName;

    /**
     * 含义说明
     */
    @ExcelProperty(value = "含义说明")
    private String meaning;

    /**
     * 结果类型（字典 algo_result_type）
     */
    @ExcelProperty(value = "结果类型", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "algo_result_type")
    private String resultType;

    /**
     * 结果类型中文名（列表直接展示，不依赖前端字典加载顺序）
     */
    private String resultTypeName;

    /**
     * 状态（0停用 1启用）
     */
    @ExcelProperty(value = "状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "sys_enable_status")
    private String status;

    /**
     * 被告警规则引用的条数（只读，实时统计，不落库）
     */
    private Long ruleCount;

    /**
     * 创建人
     */
    private String createBy;

    /**
     * 创建时间
     */
    @ExcelProperty(value = "创建时间")
    private Date createTime;
}

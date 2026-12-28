package plus.ruoyi.business.algorithmgateway.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.algorithmgateway.domain.AiParam;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiParamVo;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

/**
 * 算法输入参数树节点业务对象 b_ai_param
 * <p>
 * 平铺提交，parentId 可以指向本次提交里节点的临时 id（前端生成），由后端映射成雪花 id。
 * configId 由 AiParamTreeBo 统一携带，节点上允许为空。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = AiParam.class, reverseConvertGenerate = false),
    @AutoMapper(target = AiParamVo.class)
})
public class AiParamBo extends BaseEntity {

    /**
     * 主键id；前端新增节点可传临时 id（负数或任意 BIGINT）
     */
    private Long id;

    /**
     * 所属算法配置ID
     */
    private Long configId;

    /**
     * 父节点id；顶层节点为空，新增子节点时指向临时 id 或已存在 id
     */
    private Long parentId;

    /**
     * 本段键名：对象字段名，或数组容器下 0 起下标
     */
    @NotBlank(message = "参数键名不能为空")
    @Size(max = 128, message = "参数键名长度不能超过128")
    private String keySegment;

    /**
     * 派生列：层级，顶层为 1（后端重算，前端传值忽略）
     */
    private Integer nodeLevel;

    /**
     * 派生列：整条路径（后端重算，前端传值忽略）
     */
    private String paramKey;

    /**
     * 节点类型（1字符 2数字 3布尔 4对象 5数组）
     */
    @NotBlank(message = "请选择节点类型")
    private String nodeType;

    /**
     * 数组元素类型（1字符 2数字 3布尔 4对象 5数组=二维）：nodeType=5 时必填，子节点 nodeType 必须与之一致
     */
    private String elementType;

    /**
     * 一级分类（1设备 2图片 3固定 4自定义）；容器节点可空
     */
    private String paramCategory;

    /**
     * 写入位置（1body 2header 3query 4path 5form 6multipart 7cookie）
     */
    private String paramType;

    /**
     * 中文名
     */
    @Size(max = 64, message = "参数中文名长度不能超过64")
    private String paramName;

    /**
     * 取值来源（二级分类）
     */
    private String valueSource;

    /**
     * 表达式
     */
    @Size(max = 512, message = "表达式长度不能超过512")
    private String valueExpr;

    /**
     * 固定值；容器节点禁止填写
     */
    private String fixedValue;

    /**
     * 图片形态（1裸base64 2dataURI 3图片地址 4multipart文件）
     */
    private String imageMode;

    /**
     * 值外壳模板，${v} 表示值本身
     */
    @Size(max = 500, message = "值外壳模板长度不能超过500")
    private String valueWrap;

    /**
     * 是否基础参数（0否 1是）
     */
    private String isBase;

    /**
     * 是否需传值（0否 1是）
     */
    private String needInput;

    /**
     * 变量名，基础参数必填且配置内唯一
     */
    @Size(max = 64, message = "变量名长度不能超过64")
    private String varName;

    /**
     * 依赖的节点，存 param_key，逗号分隔
     */
    @Size(max = 1024, message = "依赖节点长度不能超过1024")
    private String dependsOn;

    /**
     * 是否必填（0否 1是）
     */
    private String required;

    /**
     * 密钥取值键名
     */
    @Size(max = 64, message = "密钥键名长度不能超过64")
    private String secretRef;

    /**
     * 是否需加密后再写（0否 1是）
     */
    private String encryptFlag;

    /**
     * 同级排序号（后端按提交次序重写）
     */
    private Integer sortNo;
}

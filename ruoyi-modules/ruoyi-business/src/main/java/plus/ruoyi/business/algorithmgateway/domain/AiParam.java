package plus.ruoyi.business.algorithmgateway.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 算法输入参数树对象 b_ai_param
 * <p>
 * 父子关系的唯一真相是 parent_id + key_segment：parent_id 指向父行，key_segment 只描述自己这一层。
 * param_key 与 node_level 是保存时按父链算出的派生列，前端只读，执行端按 param_key 取路径。
 * 数组容器下的 key_segment 是 0 起下标，param_key 用方括号路径表示数组下标
 * （如 messages[0].content[0].text），与执行端写 JSON 的路径完全一致。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_ai_param")
public class AiParam extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 所属算法配置ID
     */
    private Long configId;

    /**
     * 父节点id，顶层节点为 NULL
     */
    private Long parentId;

    /**
     * 本段键名：对象字段名，或数组容器下 0 起下标
     */
    private String keySegment;

    /**
     * 派生列：层级，顶层为 1
     */
    private Integer nodeLevel;

    /**
     * 派生列：整条路径，如 messages[0].content[0].text
     */
    private String paramKey;

    /**
     * 节点类型（字典 ai_param_node_type：1字符 2数字 3布尔 4对象 5数组）
     */
    private String nodeType;

    /**
     * 数组元素类型（1字符 2数字 3布尔 4对象 5数组=二维）：node_type = 5 时必填，
     * 子节点 node_type 必须与之一致；执行端按它拼数组元素
     */
    private String elementType;

    /**
     * 一级分类（字典 ai_param_category：1设备 2图片 3固定 4自定义）；容器节点可空
     */
    private String paramCategory;

    /**
     * 写入位置（字典 ai_param_type：1body 2header 3query 4path 5form 6multipart 7cookie）
     */
    private String paramType;

    /**
     * 中文名，仅页面展示
     */
    private String paramName;

    /**
     * 取值来源（字典 ai_param_source）
     */
    private String valueSource;

    /**
     * 表达式：value_source 为自定义时填
     */
    private String valueExpr;

    /**
     * 固定值：param_category = 3 时必填；容器节点禁止填写
     */
    private String fixedValue;

    /**
     * 图片形态（字典 ai_image_mode：1裸base64 2dataURI 3图片地址 4multipart文件）
     */
    private String imageMode;

    /**
     * 值外壳模板，${v} 表示值本身
     */
    private String valueWrap;

    /**
     * 是否基础参数（0否 1是），是则可被其它参数以 ${var_name} 引用
     */
    private String isBase;

    /**
     * 是否需传值（0否 1是），值来自设备或调用方
     */
    private String needInput;

    /**
     * 变量名，英文小写加下划线，一条配置内唯一
     */
    private String varName;

    /**
     * 依赖的节点，存被依赖节点的 param_key，逗号分隔
     */
    private String dependsOn;

    /**
     * 是否必填（0否 1是）
     */
    private String required;

    /**
     * 从密钥容器取值的键名，不落明文
     */
    private String secretRef;

    /**
     * 本参数值是否需加密后再写（0否 1是）
     */
    private String encryptFlag;

    /**
     * 同级排序号，由树展开次序写入
     */
    private Integer sortNo;

    /**
     * 是否删除
     */
    @TableLogic
    private String isDeleted;
}

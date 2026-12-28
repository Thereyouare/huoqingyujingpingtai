package plus.ruoyi.business.algorithmgateway.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import lombok.Data;
import plus.ruoyi.business.algorithmgateway.domain.AiParam;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiParamBo;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 算法输入参数树节点视图对象 b_ai_param
 * <p>
 * 平铺返回，前端按 parentId 组树；paramKey/nodeLevel 为后端派生值，前端只读。
 */
@Data
@AutoMappers({
    @AutoMapper(target = AiParam.class),
    @AutoMapper(target = AiParamBo.class)
})
public class AiParamVo implements Serializable {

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
     * 父节点id，顶层节点为空
     */
    private Long parentId;

    /**
     * 本段键名
     */
    private String keySegment;

    /**
     * 层级
     */
    private Integer nodeLevel;

    /**
     * 整条路径
     */
    private String paramKey;

    /**
     * 节点类型
     */
    private String nodeType;

    /**
     * 节点类型中文名
     */
    private String nodeTypeName;

    /**
     * 数组元素类型（nodeType=5 时必填：1字符 2数字 3布尔 4对象 5数组）
     */
    private String elementType;

    /**
     * 一级分类
     */
    private String paramCategory;

    /**
     * 一级分类中文名
     */
    private String paramCategoryName;

    /**
     * 写入位置
     */
    private String paramType;

    /**
     * 写入位置中文名
     */
    private String paramTypeName;

    /**
     * 中文名
     */
    private String paramName;

    /**
     * 取值来源
     */
    private String valueSource;

    /**
     * 取值来源中文名
     */
    private String valueSourceName;

    /**
     * 表达式
     */
    private String valueExpr;

    /**
     * 固定值
     */
    private String fixedValue;

    /**
     * 图片形态
     */
    private String imageMode;

    /**
     * 图片形态中文名
     */
    private String imageModeName;

    /**
     * 值外壳模板
     */
    private String valueWrap;

    /**
     * 是否基础参数
     */
    private String isBase;

    /**
     * 是否需传值
     */
    private String needInput;

    /**
     * 变量名
     */
    private String varName;

    /**
     * 依赖节点
     */
    private String dependsOn;

    /**
     * 是否必填
     */
    private String required;

    /**
     * 密钥键名
     */
    private String secretRef;

    /**
     * 是否需加密
     */
    private String encryptFlag;

    /**
     * 同级排序号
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

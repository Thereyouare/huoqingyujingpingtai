package plus.ruoyi.business.algorithmgateway.domain.vo;

import plus.ruoyi.business.algorithmgateway.domain.AiAuth;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiAuthBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiHeaderBo;
import io.github.linpeilie.annotations.AutoMappers;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 算法鉴权与传输视图对象 b_ai_auth
 */
@Data
@AutoMappers({
    @AutoMapper(target = AiAuth.class),
    @AutoMapper(target = AiAuthBo.class)
})
public class AiAuthVo implements Serializable {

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
     * 请求方法
     */
    private String httpMethod;

    /**
     * 请求方法名称
     */
    private String httpMethodName;

    /**
     * Content-Type
     */
    private String contentType;

    /**
     * 鉴权类型
     */
    private String authType;

    /**
     * 鉴权类型中文名
     */
    private String authTypeName;

    /**
     * 鉴权信息写入的请求头名
     */
    private String headerName;

    /**
     * 头值前缀
     */
    private String headerPrefix;

    /**
     * 头值表达式
     */
    private String tokenExpr;

    /**
     * 签名算法
     */
    private String signAlg;

    /**
     * 签名算法名称
     */
    private String signAlgName;

    /**
     * 参与签名的要素
     */
    private String signSource;

    /**
     * 签名要素排序
     */
    private String signOrder;

    /**
     * 拼接模板
     */
    private String signTemplate;

    /**
     * 摘要输出
     */
    private String signOutput;

    /**
     * 时间戳单位
     */
    private String tsUnit;

    /**
     * 时间戳偏移秒数
     */
    private Integer tsOffsetSeconds;

    /**
     * 随机串生成方式
     */
    private String nonceMode;

    /**
     * 变量 / 请求头清单（变量行在前；行数据落 b_ai_auth_header 子表）
     */
    private List<AiHeaderBo> headers;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 备注
     */
    private String remark;
}

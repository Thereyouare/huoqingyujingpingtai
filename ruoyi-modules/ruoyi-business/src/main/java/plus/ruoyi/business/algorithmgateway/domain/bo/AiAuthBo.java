package plus.ruoyi.business.algorithmgateway.domain.bo;

import io.github.linpeilie.annotations.AutoMappers;
import io.github.linpeilie.annotations.AutoMapper;
import plus.ruoyi.business.algorithmgateway.domain.AiAuth;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiAuthVo;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.*;

import java.util.List;

/**
 * 算法鉴权与传输业务对象 b_ai_auth
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = AiAuth.class, reverseConvertGenerate = false),
    @AutoMapper(target = AiAuthVo.class)
})
public class AiAuthBo extends BaseEntity {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 所属算法配置ID
     */
    @NotNull(message = "所属算法配置不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long configId;

    /**
     * 请求方法（1GET 2POST 3PUT 4PATCH 5DELETE）
     */
    @NotBlank(message = "请求方法不能为空", groups = { AddGroup.class, EditGroup.class })
    @Pattern(regexp = "^[1-5]$", message = "请求方法取值只能是 1GET 2POST 3PUT 4PATCH 5DELETE")
    private String httpMethod;

    /**
     * Content-Type
     */
    @Size(max = 128, message = "Content-Type 长度不能超过128")
    private String contentType;

    /**
     * 鉴权类型（1无 2明文请求头 3Bearer 4x-api-key 5Basic 6签名）
     */
    @NotBlank(message = "鉴权类型不能为空", groups = { AddGroup.class, EditGroup.class })
    @Pattern(regexp = "^[1-6]$", message = "鉴权类型取值只能是 1无 2明文请求头 3Bearer 4x-api-key 5Basic 6签名")
    private String authType;

    /**
     * 鉴权信息写入的请求头名
     */
    @Size(max = 64, message = "请求头名长度不能超过64")
    private String headerName;

    /**
     * 头值前缀
     */
    @Size(max = 64, message = "头值前缀长度不能超过64")
    private String headerPrefix;

    /**
     * 头值表达式
     */
    @Size(max = 512, message = "头值表达式长度不能超过512")
    private String tokenExpr;

    /**
     * 签名算法（1MD5 2HMAC-SHA256 3HMAC-SHA1 4SHA256 5HMAC-MD5）
     */
    @Pattern(regexp = "^$|^[1-5]$", message = "签名算法取值只能是 1MD5 2HMAC-SHA256 3HMAC-SHA1 4SHA256 5HMAC-MD5")
    private String signAlg;

    /**
     * 参与签名的要素，逗号分隔
     */
    @Size(max = 255, message = "签名要素长度不能超过255")
    private String signSource;

    /**
     * 签名要素排序（1字典序 2指定顺序 3自定义模板）
     */
    @Pattern(regexp = "^$|^[1-3]$", message = "签名排序取值只能是 1字典序 2指定顺序 3自定义模板")
    private String signOrder;

    /**
     * 拼接模板
     */
    @Size(max = 1024, message = "拼接模板长度不能超过1024")
    private String signTemplate;

    /**
     * 摘要输出（1小写十六进制 2大写十六进制 3Base64）
     */
    @Pattern(regexp = "^$|^[1-3]$", message = "摘要输出取值只能是 1小写十六进制 2大写十六进制 3Base64")
    private String signOutput;

    /**
     * 时间戳单位（1秒 2毫秒）
     */
    @Pattern(regexp = "^$|^[12]$", message = "时间戳单位取值只能是 1秒 2毫秒")
    private String tsUnit;

    /**
     * 时间戳偏移秒数
     */
    private Integer tsOffsetSeconds;

    /**
     * 随机串生成方式（1UUID 2三十二位十六进制 3时间戳加随机）
     */
    @Pattern(regexp = "^$|^[1-3]$", message = "随机串方式取值只能是 1UUID 2三十二位十六进制 3时间戳加随机")
    private String nonceMode;

    /**
     * 变量 / 请求头列表（扁平段模型：每行 = 名称 + send 用途 + 段列表，段按 sep 拼成值；
     * 任意段可勾选加密，HMAC 密钥来源可选密钥字段或引用前面的行；落 b_ai_auth_header 子表）
     */
    private List<AiHeaderBo> headers;
}

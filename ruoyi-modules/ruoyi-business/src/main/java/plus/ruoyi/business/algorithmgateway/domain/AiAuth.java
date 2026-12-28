package plus.ruoyi.business.algorithmgateway.domain;

import plus.ruoyi.common.tenant.core.TenantEntity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 算法鉴权与传输配置对象 b_ai_auth
 * <p>
 * 一条算法配置对应一行：请求方法、Content-Type、鉴权方式与签名规则。
 * 请求头参数本身不放在这张表里——统一由 b_ai_param 的 param_type=2 表达，
 * 这样「固定附加请求头」和「需传值的请求头」就只有一套模型。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_ai_auth")
public class AiAuth extends TenantEntity {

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
     * 请求方法（1GET 2POST 3PUT 4PATCH 5DELETE）
     */
    private String httpMethod;

    /**
     * Content-Type
     */
    private String contentType;

    /**
     * 鉴权类型（字典 ai_auth_type：1无 2明文请求头 3Bearer 4x-api-key 5Basic 6签名）
     */
    private String authType;

    /**
     * 鉴权信息写入的请求头名
     */
    private String headerName;

    /**
     * 头值前缀（如 Bearer 后带空格）
     */
    private String headerPrefix;

    /**
     * 头值表达式，支持 ${appId} ${appKey} ${appSecret} ${ts} ${nonce} ${sign}
     */
    private String tokenExpr;

    /**
     * 签名算法（1MD5 2HMAC-SHA256 3HMAC-SHA1 4SHA256 5HMAC-MD5）
     */
    private String signAlg;

    /**
     * 参与签名的要素，逗号分隔：method,path,query,body,appId,appKey,ts,nonce
     */
    private String signSource;

    /**
     * 签名要素排序（1字典序 2指定顺序 3自定义模板）
     */
    private String signOrder;

    /**
     * 拼接模板（sign_order=3 时必填）
     */
    private String signTemplate;

    /**
     * 摘要输出（1小写十六进制 2大写十六进制 3Base64）
     */
    private String signOutput;

    /**
     * 时间戳单位（1秒 2毫秒）
     */
    private String tsUnit;

    /**
     * 时间戳偏移秒数
     */
    private Integer tsOffsetSeconds;

    /**
     * 随机串生成方式（1UUID 2三十二位十六进制 3时间戳加随机）
     */
    private String nonceMode;

    /**
     * 是否删除
     */
    @TableLogic
    private String isDeleted;
}

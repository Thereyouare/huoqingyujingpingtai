package plus.ruoyi.business.algorithmgateway.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 段级加密配置：勾选「加密」后该段内容先求摘要、再按编码输出并参与拼接
 * <p>
 * 与前端 AiSegmentEncrypt 逐字段对齐。算法限 MD5 / SHA / HMAC 系；
 * HMAC 系必须选密钥，密钥来源二选一：密钥字段（appId/appKey/appSecret）或引用前面的行（支持两轮 HMAC）。
 */
@Data
public class AiSegmentEncrypt implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 加密算法：1MD5 2SHA256 3HMAC-SHA256 4HMAC-SHA1 5HMAC-MD5
     */
    private String alg;

    /**
     * 输出编码：1小写 hex 2大写 hex 3Base64
     */
    private String output;

    /**
     * 密钥来源：1 密钥字段（默认） / 2 引用前面的行（变量行或更早的请求头，支持两轮 HMAC）
     */
    private String keySource;

    /**
     * HMAC 类算法需要的密钥字段名（keySource=1，MD5/SHA256 不需要）
     */
    private String secretRef;

    /**
     * 引用哪一行的值作为密钥（keySource=2，只能引用排在它前面的行）
     */
    private String keyRowRef;
}

package plus.ruoyi.business.algorithmgateway.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 请求预演视图对象
 * <p>
 * 只拼装不发送：把最终会发出去的请求原样（脱敏后）展示出来，方便在保存前核对。
 * 字段名与前端 aiParamTypes.ts 的 AiPreviewVo 对齐；密钥一律 ******、图片一律 &lt;image: N bytes&gt;。
 */
@Data
public class AiPreviewVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * HTTP 方法
     */
    private String httpMethod;

    /**
     * 请求路径（不含 query）
     */
    private String path;

    /**
     * 完整请求地址（含 query，密钥已脱敏）
     */
    private String url;

    /**
     * 请求头（已脱敏）
     */
    private Map<String, String> headers = new LinkedHashMap<>();

    /**
     * 请求体文本（图片已占位、密钥已掩码）
     */
    private String bodyText;

    /**
     * 签名原文（非签名鉴权为 null）
     */
    private String signSource;

    /**
     * 签名结果（非签名鉴权为 null）
     */
    private String signResult;

    /**
     * 超时时间（秒）
     */
    private Integer timeoutSeconds;

    /**
     * 图片提示（未上传图片时的说明）
     */
    private String imageHint;

    /**
     * 鉴权方式名称
     */
    private String authMode;

    /**
     * 有键无值的参数名列表
     */
    private List<String> missingParams = new ArrayList<>();
}

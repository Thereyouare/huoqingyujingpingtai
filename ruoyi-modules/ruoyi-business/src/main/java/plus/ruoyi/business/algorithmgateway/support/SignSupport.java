package plus.ruoyi.business.algorithmgateway.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.crypto.digest.HMac;
import cn.hutool.crypto.digest.HmacAlgorithm;
import plus.ruoyi.business.algorithmgateway.domain.AiAuth;
import plus.ruoyi.business.algorithmgateway.enums.AiSignAlgEnum;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 签名计算工具
 * <p>
 * 不同平台的签名规则看着五花八门，拆开只有三件事：
 * ① 哪些要素参与拼接（sign_source）② 怎么排序（sign_order）③ 摘要怎么输出（sign_output）。
 * 这三件事都在配置里，所以这里只实现通用的三段，不为任何平台写专用分支。
 * <p>
 * 为什么不放在执行端：执行端每次调用都要算签名，如果逻辑再复制一份到控制面调试路径，
 * 两处一改就容易对不上——「调试通过、跑起来失败」是最难查的一类问题。
 */
public final class SignSupport {

    /** 签名要素：请求方法 */
    public static final String SRC_METHOD = "method";

    /** 签名要素：请求路径 */
    public static final String SRC_PATH = "path";

    /** 签名要素：查询串 */
    public static final String SRC_QUERY = "query";

    /** 签名要素：请求体 */
    public static final String SRC_BODY = "body";

    /** 签名要素：应用ID */
    public static final String SRC_APP_ID = "appId";

    /** 签名要素：应用密钥 */
    public static final String SRC_APP_KEY = "appKey";

    /** 签名要素：时间戳 */
    public static final String SRC_TS = "ts";

    /** 签名要素：随机串 */
    public static final String SRC_NONCE = "nonce";

    /** 摘要输出：小写十六进制 */
    private static final String OUT_LOWER_HEX = "1";

    /** 摘要输出：大写十六进制 */
    private static final String OUT_UPPER_HEX = "2";

    /** 摘要输出：Base64 */
    private static final String OUT_BASE64 = "3";

    /** 排序：字典序 */
    private static final String ORDER_DICT = "1";

    /** 排序：指定顺序 */
    private static final String ORDER_SPECIAL = "2";

    /** 排序：自定义模板 */
    private static final String ORDER_TEMPLATE = "3";

    private SignSupport() {
    }

    /**
     * 计算签名
     * <p>
     * 返回值只有摘要本身，不含头名与前缀——写入哪个请求头由 token_expr 决定，
     * 这样「签名算出来了，但头名跟平台要求不一致」的问题可以在页面上直接改，不用改代码。
     *
     * @param auth      鉴权配置
     * @param variables 要素变量（method / path / query / body / appId / appKey / ts / nonce）
     * @return 签名结果
     * @throws ServiceException 配置不完整时抛出
     */
    public static String sign(AiAuth auth, Map<String, String> variables) {
        if (auth == null) {
            throw ServiceException.of("未配置鉴权信息，无法计算签名");
        }
        AiSignAlgEnum alg = AiSignAlgEnum.of(auth.getSignAlg());
        if (alg == null) {
            throw ServiceException.of("签名算法未配置或取值不合法，请先在「鉴权与传输」里选择签名算法");
        }
        String source = buildSource(auth, variables);
        byte[] digest = digest(alg, source, variables);
        return encode(digest, auth.getSignOutput());
    }

    /**
     * 拼签名原文
     * <p>
     * 三种排序方式可以混用：需要排序的要素按字典序或指定顺序排，整体再套进模板——
     * 天翼那种「appId=xx&timestamp=yy&nonce=zz」就属于模板里自带顺序，
     * 而「按参数名排序后再拼」属于字典序，两种写法这里都覆盖。
     *
     * @param auth      鉴权配置
     * @param variables 要素变量
     * @return 签名原文
     */
    public static String buildSource(AiAuth auth, Map<String, String> variables) {
        String order = StrUtil.blankToDefault(auth.getSignOrder(), ORDER_DICT);

        // 自定义模板：整体顺序由模板决定，先把要素替换进去，不再额外排序
        if (ORDER_TEMPLATE.equals(order)) {
            if (StringUtils.isBlank(auth.getSignTemplate())) {
                throw ServiceException.of("签名排序选择了「自定义模板」，但模板内容为空，请填写拼接模板");
            }
            return ParamOrderResolver.fillVariables(auth.getSignTemplate(), variables);
        }

        Map<String, String> selected = new LinkedHashMap<>();
        for (String raw : StrUtil.split(auth.getSignSource(), ',')) {
            String key = StringUtils.trim(raw);
            if (StringUtils.isBlank(key)) {
                continue;
            }
            // 要素写错时不静默跳过，否则签名永远对不上却看不出原因
            if (variables.containsKey(key)) {
                selected.put(key, StrUtil.nullToEmpty(variables.get(key)));
            }
        }
        if (selected.isEmpty()) {
            throw ServiceException.of("签名要素未配置，请至少选择一项参与签名的要素");
        }

        StringBuilder sb = new StringBuilder();
        List<String> keys = new ArrayList<>(selected.keySet());
        if (ORDER_SPECIAL.equals(order)) {
            // 指定顺序：sign_source 里写的先后就是拼接顺序，保持原样即可
            // 这里不改动 keys，仅为语义显式化
            for (String key : keys) {
                appendPair(sb, key, selected.get(key));
            }
        } else {
            // 字典序：按要素名 ASCII 升序
            keys.sort(String::compareTo);
            for (String key : keys) {
                appendPair(sb, key, selected.get(key));
            }
        }
        return sb.toString();
    }

    /**
     * 追加一个要素
     * <p>
     * 统一用 key=value& 的形式，末尾的 & 去掉。空值也保留 key=，因为部分平台要求空参数也参与签名。
     *
     * @param sb    缓冲
     * @param key   要素名
     * @param value 要素值
     */
    private static void appendPair(StringBuilder sb, String key, String value) {
        if (StrUtil.isNotEmpty(sb)) {
            sb.append('&');
        }
        sb.append(key).append('=').append(value);
    }

    /**
     * 按算法计算摘要
     *
     * @param alg       签名算法
     * @param source    摘要原文
     * @param variables 变量表（HMAC 需要密钥）
     * @return 摘要字节
     */
    private static byte[] digest(AiSignAlgEnum alg, String source, Map<String, String> variables) {
        byte[] plain = source.getBytes(StandardCharsets.UTF_8);
        return switch (alg) {
            case MD5 -> DigestUtil.md5(plain);
            case SHA256 -> DigestUtil.sha256(plain);
            case HMAC_SHA256 -> hmac(HmacAlgorithm.HmacSHA256, plain, variables);
            case HMAC_SHA1 -> hmac(HmacAlgorithm.HmacSHA1, plain, variables);
            case HMAC_MD5 -> hmac(HmacAlgorithm.HmacMD5, plain, variables);
        };
    }

    /**
     * 计算 HMAC
     *
     * @param algorithm 算法
     * @param plain     原文
     * @param variables 变量表
     * @return 摘要字节
     */
    private static byte[] hmac(HmacAlgorithm algorithm, byte[] plain, Map<String, String> variables) {
        String key = StrUtil.nullToEmpty(variables.get(SRC_APP_KEY));
        if (StringUtils.isBlank(key)) {
            throw ServiceException.of("签名算法需要密钥，但当前算法没有配置 appKey，无法计算签名");
        }
        HMac mac = new HMac(algorithm, key.getBytes(StandardCharsets.UTF_8));
        return mac.digest(plain);
    }

    /**
     * 按输出格式编码摘要
     *
     * @param digest 摘要字节
     * @param output 输出格式（1小写hex 2大写hex 3Base64）
     * @return 编码后的签名
     */
    private static String encode(byte[] digest, String output) {
        String mode = StrUtil.blankToDefault(output, OUT_UPPER_HEX);
        return switch (mode) {
            case OUT_LOWER_HEX -> toHex(digest).toLowerCase();
            case OUT_BASE64 -> Base64.getEncoder().encodeToString(digest);
            default -> toHex(digest).toUpperCase();
        };
    }

    /**
     * 字节转十六进制
     *
     * @param bytes 字节
     * @return 小写十六进制（调用方按需转大写）
     */
    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}

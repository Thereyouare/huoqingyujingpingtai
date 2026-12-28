package plus.ruoyi.business.algorithmgateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 签名算法枚举（对应 b_ai_auth.sign_alg）
 * <p>
 * 天翼、阿里云这类平台都是「把要素拼成原文 → 摘要 → 再编码」，
 * 差别只在摘要算法和输出格式，所以算法与输出格式拆成两个字段，不写成一长串组合枚举。
 */
@Getter
@RequiredArgsConstructor
public enum AiSignAlgEnum {

    /** MD5 */
    MD5("1", "MD5", true),

    /** HMAC-SHA256 */
    HMAC_SHA256("2", "HMAC-SHA256", true),

    /** HMAC-SHA1 */
    HMAC_SHA1("3", "HMAC-SHA1", true),

    /** SHA256 */
    SHA256("4", "SHA256", false),

    /** HMAC-MD5 */
    HMAC_MD5("5", "HMAC-MD5", true);

    /** 算法编码（落库值） */
    private final String code;

    /** 算法名称（与 JCE 一致） */
    private final String label;

    /** 是否需要密钥（HMAC 系需要，纯摘要不需要） */
    private final boolean needSecret;

    /**
     * 按编码取枚举
     *
     * @param code 算法编码
     * @return 对应枚举，未匹配返回 null
     */
    public static AiSignAlgEnum of(String code) {
        for (AiSignAlgEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 算法编码
     * @return true 合法
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取算法名
     *
     * @param code 算法编码
     * @return 算法名，未匹配返回编码本身
     */
    public static String labelOf(String code) {
        AiSignAlgEnum item = of(code);
        return item == null ? code : item.getLabel();
    }
}

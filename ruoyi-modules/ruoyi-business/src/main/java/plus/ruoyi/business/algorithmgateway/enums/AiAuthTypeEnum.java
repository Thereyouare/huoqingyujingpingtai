package plus.ruoyi.business.algorithmgateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 鉴权类型枚举（字典 ai_auth_type，对应 b_ai_auth.auth_type）
 * <p>
 * 前五种是「把一个算好的值放进某个请求头」，实现上是同一段逻辑；
 * 只有 SIGN 才真正需要拼接要素、按算法摘要、再按输出格式编码。
 * 所以不要给前五种各写一套分支，否则将来加一种头鉴权就要改一处代码。
 */
@Getter
@RequiredArgsConstructor
public enum AiAuthTypeEnum {

    /** 无鉴权 */
    NONE("1", "无鉴权"),

    /** 明文请求头：头名与头值都自填 */
    PLAIN_HEADER("2", "明文请求头"),

    /** Authorization: Bearer {token} */
    BEARER("3", "Bearer"),

    /** x-api-key: {token} */
    X_API_KEY("4", "x-api-key"),

    /** Authorization: Basic {base64} */
    BASIC("5", "Basic"),

    /** 签名：按要素拼接后摘要 */
    SIGN("6", "签名");

    /** 类型编码（落库值） */
    private final String code;

    /** 类型中文名 */
    private final String label;

    /**
     * 按编码取枚举
     *
     * @param code 类型编码
     * @return 对应枚举，未匹配返回 null
     */
    public static AiAuthTypeEnum of(String code) {
        for (AiAuthTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 类型编码
     * @return true 合法
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取中文名
     *
     * @param code 类型编码
     * @return 中文名，未匹配返回编码本身
     */
    public static String labelOf(String code) {
        AiAuthTypeEnum item = of(code);
        return item == null ? code : item.getLabel();
    }

    /**
     * 是否需要走签名计算
     *
     * @param code 类型编码
     * @return true 需要
     */
    public static boolean isSign(String code) {
        return SIGN.getCode().equals(code);
    }
}

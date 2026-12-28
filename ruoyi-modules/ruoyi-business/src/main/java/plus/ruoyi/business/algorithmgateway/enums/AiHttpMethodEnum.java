package plus.ruoyi.business.algorithmgateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 请求方法枚举（对应 b_ai_auth.http_method）
 * <p>
 * 执行端不再写死 POST：GET / DELETE 把参数放在 URL，POST / PUT / PATCH 才带请求体。
 * 请求体是否存在直接影响参数落点，所以这里单独给出 {@link #hasBody(String)}。
 */
@Getter
@RequiredArgsConstructor
public enum AiHttpMethodEnum {

    /** GET：参数在 URL */
    GET("1", "GET"),

    /** POST：带请求体 */
    POST("2", "POST"),

    /** PUT：带请求体 */
    PUT("3", "PUT"),

    /** PATCH：带请求体 */
    PATCH("4", "PATCH"),

    /** DELETE：参数在 URL */
    DELETE("5", "DELETE");

    /** 方法编码（落库值） */
    private final String code;

    /** HTTP 方法名 */
    private final String label;

    /**
     * 按编码取枚举
     *
     * @param code 方法编码
     * @return 对应枚举，未匹配返回 null
     */
    public static AiHttpMethodEnum of(String code) {
        for (AiHttpMethodEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 方法编码
     * @return true 合法
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取 HTTP 方法名，未匹配按 POST 处理
     * <p>
     * 默认按 POST 是保守选择：历史数据里只有 POST，读不到值时行为与改动前一致。
     *
     * @param code 方法编码
     * @return HTTP 方法名
     */
    public static String labelOf(String code) {
        AiHttpMethodEnum item = of(code);
        return item == null ? POST.label : item.label;
    }

    /**
     * 该方法是否带请求体
     *
     * @param code 方法编码
     * @return true 带请求体
     */
    public static boolean hasBody(String code) {
        return POST.code.equals(code) || PUT.code.equals(code) || PATCH.code.equals(code);
    }
}

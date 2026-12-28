package plus.ruoyi.business.algorithmgateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * AI 调用失败原因枚举（字典 ai_fail_reason）
 * <p>
 * 失败码分四类（超时 / 服务不可达 / 返回格式异常 / 熔断中）：控制面不做熔断，
 * 第 4 项落地为「其他异常」，承载无法归类的失败。
 * <p>
 * 平台客户端抛出的 errorType 是英文枚举（CONNECT_TIMEOUT、PARSE_ERROR ...），
 * 落库前统一用 {@link #fromErrorType(String)} 收敛成 4 项编码，
 * 避免统计口径被平台私有错误名稀释。
 *
 */
@Getter
@RequiredArgsConstructor
public enum AiFailReasonEnum {

    /** 超时（连接超时、读取超时） */
    TIMEOUT("1", "超时"),

    /** 服务不可达（连接失败、HTTP 非 200） */
    SERVICE_UNREACHABLE("2", "服务不可达"),

    /** 返回格式异常（响应无法解析、业务码异常） */
    FORMAT_ERROR("3", "返回格式异常"),

    /** 其他异常（兜底，不让某个私有错误名单独成类） */
    OTHER_ERROR("4", "其他异常");

    /** 失败原因编码（落库值） */
    private final String code;

    /** 失败原因中文名 */
    private final String label;

    /**
     * 按编码取枚举
     *
     * @param code 失败原因编码
     * @return 对应枚举，未匹配返回 null
     */
    public static AiFailReasonEnum of(String code) {
        for (AiFailReasonEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 失败原因编码
     * @return true 合法
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取中文名
     *
     * @param code 失败原因编码
     * @return 中文名，未匹配返回编码本身
     */
    public static String labelOf(String code) {
        AiFailReasonEnum item = of(code);
        return item == null ? code : item.getLabel();
    }

    /**
     * 把平台客户端的 errorType 收敛成 4 项失败原因
     * <p>
     * 注意 switch 的 case 必须是编译期字面量，所以这里用平台实际产出的字符串常量，
     * 不能写成某个类里的静态常量引用。
     *
     * @param errorType 平台客户端错误类型（如 CONNECT_TIMEOUT / PARSE_ERROR）
     * @return 收敛后的失败原因，null 或未知值返回「其他异常」
     */
    public static AiFailReasonEnum fromErrorType(String errorType) {
        if (errorType == null) {
            return OTHER_ERROR;
        }
        switch (errorType) {
            case "CONNECT_TIMEOUT":
            case "READ_TIMEOUT":
                return TIMEOUT;
            case "CONNECT_ERROR":
            case "HTTP_ERROR":
                return SERVICE_UNREACHABLE;
            case "BUSINESS_ERROR":
            case "PARSE_ERROR":
                return FORMAT_ERROR;
            default:
                return OTHER_ERROR;
        }
    }
}

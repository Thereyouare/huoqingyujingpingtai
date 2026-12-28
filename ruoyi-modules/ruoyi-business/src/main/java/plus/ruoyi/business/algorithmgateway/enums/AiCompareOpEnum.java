package plus.ruoyi.business.algorithmgateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 输出比较运算枚举（对应 b_ai_output.compare_op）
 * <p>
 * 「是否命中」槽位有两种写法：直接用算法返回的布尔值，或者拿某个数值去比阈值。
 * 后者需要一个可配置的比较符，所以单独成枚举，而不是在代码里写死「大于」。
 */
@Getter
@RequiredArgsConstructor
public enum AiCompareOpEnum {

    /** 大于 */
    GREATER("1", "大于", ">"),

    /** 大于等于 */
    GREATER_EQUAL("2", "大于等于", ">="),

    /** 小于 */
    LESS("3", "小于", "<"),

    /** 小于等于 */
    LESS_EQUAL("4", "小于等于", "<="),

    /** 等于 */
    EQUAL("5", "等于", "=="),

    /** 不等于 */
    NOT_EQUAL("6", "不等于", "!="),

    /** 正则匹配 */
    REGEX("7", "正则", "~");

    /** 运算编码（落库值） */
    private final String code;

    /** 运算中文名 */
    private final String label;

    /** 运算符号（提示文案用） */
    private final String symbol;

    /**
     * 按编码取枚举
     *
     * @param code 运算编码
     * @return 对应枚举，未匹配返回 null
     */
    public static AiCompareOpEnum of(String code) {
        for (AiCompareOpEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 运算编码
     * @return true 合法
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取中文名
     *
     * @param code 运算编码
     * @return 中文名，未匹配返回编码本身
     */
    public static String labelOf(String code) {
        AiCompareOpEnum item = of(code);
        return item == null ? code : item.getLabel();
    }
}

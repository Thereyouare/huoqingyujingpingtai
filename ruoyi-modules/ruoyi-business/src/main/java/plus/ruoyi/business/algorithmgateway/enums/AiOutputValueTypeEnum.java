package plus.ruoyi.business.algorithmgateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 输出值类型枚举（对应 b_ai_output.value_type）
 * <p>
 * 「置信度」单独成一类，是因为它需要归一化：算法可能返回 0.95、95、\"95%\" 三种写法，
 * 统一压到 0~1 才能和告警规则里的阈值比较。其余类型只做格式转换，不做量纲推断。
 */
@Getter
@RequiredArgsConstructor
public enum AiOutputValueTypeEnum {

    /** 字符型 */
    TEXT("1", "字符型"),

    /** 布尔型：true/false、1/0、yes/no 都认 */
    BOOLEAN("2", "布尔型"),

    /** 数字型 */
    NUMBER("3", "数字型"),

    /** 置信度型：归一化到 0~1 */
    CONFIDENCE("4", "置信度型"),

    /** 数组或对象：原样保留 JSON 串 */
    JSON("5", "数组或对象");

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
    public static AiOutputValueTypeEnum of(String code) {
        for (AiOutputValueTypeEnum item : values()) {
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
        AiOutputValueTypeEnum item = of(code);
        return item == null ? code : item.getLabel();
    }
}

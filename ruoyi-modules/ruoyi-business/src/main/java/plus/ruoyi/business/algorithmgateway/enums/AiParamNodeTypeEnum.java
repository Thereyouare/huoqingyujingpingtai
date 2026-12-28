package plus.ruoyi.business.algorithmgateway.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 输入参数树节点类型（字典 ai_param_node_type）
 * <p>
 * 对象（4）与数组（5）是容器节点：只承载子节点，自身不产生值，也不允许直接配固定值。
 * 布尔/数字/字符是叶子节点，负责在报文里落一个实际值。
 */
@Getter
@AllArgsConstructor
public enum AiParamNodeTypeEnum {

    /** 字符（含 null，按字符叶子处理） */
    STRING("1", "字符"),

    /** 数字 */
    NUMBER("2", "数字"),

    /** 布尔 */
    BOOLEAN("3", "布尔"),

    /** 对象（容器） */
    OBJECT("4", "对象"),

    /** 数组（容器） */
    ARRAY("5", "数组");

    /** 节点类型编码 */
    private final String code;

    /** 节点类型中文名 */
    private final String label;

    /**
     * 按编码取枚举
     *
     * @param code 节点类型编码
     * @return 匹配的枚举，取不到返回 null
     */
    public static AiParamNodeTypeEnum of(String code) {
        for (AiParamNodeTypeEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 节点类型编码
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 是否为容器节点（对象/数组）
     *
     * @param code 节点类型编码
     * @return 对象或数组返回 true
     */
    public static boolean isContainer(String code) {
        return OBJECT.getCode().equals(code) || ARRAY.getCode().equals(code);
    }

    /**
     * 取中文名，未知编码回落成「字符」
     *
     * @param code 节点类型编码
     * @return 中文名
     */
    public static String labelOf(String code) {
        AiParamNodeTypeEnum value = of(code);
        return value == null ? STRING.label : value.label;
    }
}

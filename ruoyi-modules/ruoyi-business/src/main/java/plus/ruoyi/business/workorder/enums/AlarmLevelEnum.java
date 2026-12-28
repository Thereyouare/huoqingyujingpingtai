package plus.ruoyi.business.workorder.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 告警等级枚举
 * <p>
 * 等级编码与中文名的对应关系<b>固定不变</b>（用户决策 m01928 第 7 条），
 * 禁止在代码里写 {@code "1"}、{@code "2"}、{@code "3"} 这样的字面量。
 *
 */
@Getter
@RequiredArgsConstructor
public enum AlarmLevelEnum {

    /**
     * 一般
     */
    NORMAL("1", "一般"),

    /**
     * 重要
     */
    IMPORTANT("2", "重要"),

    /**
     * 紧急
     */
    URGENT("3", "紧急");

    private final String code;

    private final String label;

    /**
     * 根据编码取枚举。
     *
     * @param code 等级编码
     * @return 对应枚举，编码非法时返回 null
     */
    public static AlarmLevelEnum of(String code) {
        for (AlarmLevelEnum level : values()) {
            if (level.code.equals(code)) {
                return level;
            }
        }
        return null;
    }

    /**
     * 判断编码是否合法。
     *
     * @param code 等级编码
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取等级的展示名，编码非法时原样返回，避免前端出现空白。
     *
     * @param code 等级编码
     * @return 中文名，编码非法时返回入参本身
     */
    public static String labelOf(String code) {
        AlarmLevelEnum level = of(code);
        return level == null ? code : level.label;
    }
}

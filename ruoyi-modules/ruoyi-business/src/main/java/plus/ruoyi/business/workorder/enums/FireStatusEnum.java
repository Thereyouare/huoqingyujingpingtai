package plus.ruoyi.business.workorder.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 火情现状枚举（处置记录字段 fire_status）
 *
 */
@Getter
@RequiredArgsConstructor
public enum FireStatusEnum {

    /**
     * 已熄灭
     */
    OUT("1", "已熄灭"),

    /**
     * 明火
     */
    FLAME("2", "明火"),

    /**
     * 阴燃
     */
    SMOLDERING("3", "阴燃"),

    /**
     * 无火情
     */
    NONE("4", "无火情");

    private final String code;

    private final String label;

    /**
     * 根据编码取枚举。
     *
     * @param code 火情现状编码
     * @return 对应枚举，编码非法时返回 null
     */
    public static FireStatusEnum of(String code) {
        for (FireStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 判断编码是否合法。
     *
     * @param code 火情现状编码
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取火情现状中文名，编码非法时返回空串。
     *
     * @param code 火情现状编码
     * @return 火情现状中文名
     */
    public static String labelOf(String code) {
        FireStatusEnum item = of(code);
        return item == null ? "" : item.label;
    }
}

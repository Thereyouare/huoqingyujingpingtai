package plus.ruoyi.business.workorder.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 是否标志枚举
 * <p>
 * 用于工单的 accept_overdue / close_overdue / need_support 等二值列。
 * 签到状态另有 {@link CheckinStatusEnum}，两者不要混用。
 *
 */
@Getter
@RequiredArgsConstructor
public enum YesNoFlagEnum {

    /**
     * 否
     */
    NO("0", "否"),

    /**
     * 是
     */
    YES("1", "是");

    private final String code;

    private final String label;

    /**
     * 根据编码取枚举。
     *
     * @param code 是否标志编码
     * @return 对应枚举，编码非法时返回 null
     */
    public static YesNoFlagEnum of(String code) {
        for (YesNoFlagEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 判断编码是否合法。
     *
     * @param code 是否标志编码
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取是否中文名，编码非法时返回空串。
     *
     * @param code 是否标志编码
     * @return 是否中文名
     */
    public static String labelOf(String code) {
        YesNoFlagEnum item = of(code);
        return item == null ? "" : item.label;
    }

    /**
     * 条件成立时返回「是」，否则返回「否」。
     *
     * @param flag 布尔条件
     * @return 是否标志编码
     */
    public static String valueOf(boolean flag) {
        return flag ? YES.code : NO.code;
    }
}

package plus.ruoyi.business.workorder.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 工单签到状态枚举
 * <p>
 * 签到只做记录，不做位置合法性校验，也不作为提交处置的前置条件。
 *
 */
@Getter
@RequiredArgsConstructor
public enum CheckinStatusEnum {

    /**
     * 未签到
     */
    NOT_CHECKED("0", "未签到"),

    /**
     * 已签到
     */
    CHECKED("1", "已签到");

    private final String code;

    private final String label;

    /**
     * 根据编码取枚举。
     *
     * @param code 签到状态编码
     * @return 对应枚举，编码非法时返回 null
     */
    public static CheckinStatusEnum of(String code) {
        for (CheckinStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 判断编码是否合法。
     *
     * @param code 签到状态编码
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取签到状态中文名，编码非法时返回空串。
     *
     * @param code 签到状态编码
     * @return 签到状态中文名
     */
    public static String labelOf(String code) {
        CheckinStatusEnum item = of(code);
        return item == null ? "" : item.label;
    }
}

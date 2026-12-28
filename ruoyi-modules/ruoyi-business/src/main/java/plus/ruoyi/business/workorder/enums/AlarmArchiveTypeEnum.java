package plus.ruoyi.business.workorder.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 告警归档类型枚举
 * <p>
 * 归档表 {@code b_alarm_archive} 只收录两类终态：告警闭环与误报。
 * 被抑制的中间命中<b>不写归档表</b>（抑制机制对使用者不可见）。
 *
 */
@Getter
@RequiredArgsConstructor
public enum AlarmArchiveTypeEnum {

    /**
     * 已闭环：关联工单关闭后归档
     */
    CLOSED("1", "已闭环"),

    /**
     * 误报：人工判定误报后归档
     */
    FALSE_ALARM("2", "误报");

    private final String code;

    private final String label;

    /**
     * 根据编码取枚举。
     *
     * @param code 归档类型编码
     * @return 对应枚举，编码非法时返回 null
     */
    public static AlarmArchiveTypeEnum of(String code) {
        for (AlarmArchiveTypeEnum type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }

    /**
     * 判断编码是否合法。
     *
     * @param code 归档类型编码
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }
}

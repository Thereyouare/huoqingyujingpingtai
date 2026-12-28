package plus.ruoyi.business.notify.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 通知发送状态（字典 notify_send_status）
 * <p>
 * 库里是 TINYINT，编码 0~3；枚举只在这里定义一次，页面与派发都引用它。
 *
 */
@Getter
@RequiredArgsConstructor
public enum NotifySendStatusEnum {

    /**
     * 已发送：已提交渠道，尚未确认送达
     */
    SENT("0", "已发送"),

    /**
     * 失败
     */
    FAILED("1", "失败"),

    /**
     * 已送达：同步调用成功即视为送达
     */
    DELIVERED("2", "已送达"),

    /**
     * 重发中
     */
    RESENDING("3", "重发中");

    private final String code;

    private final String label;

    /**
     * 库里存的整数值。
     *
     * @return 整型编码
     */
    public Integer intCode() {
        return Integer.valueOf(code);
    }

    /**
     * 按整型编码取枚举。
     *
     * @param code 整型编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static NotifySendStatusEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (NotifySendStatusEnum item : values()) {
            if (item.code.equals(String.valueOf(code))) {
                return item;
            }
        }
        return null;
    }

    /**
     * 是否「发送成功」口径（已发送 / 已送达 都算成功，失败与重发中不算）。
     *
     * @param code 整型编码
     * @return 成功返回 true
     */
    public static boolean isSuccess(Integer code) {
        NotifySendStatusEnum item = of(code);
        return item == SENT || item == DELIVERED;
    }

    /**
     * 是否可重发（只有失败与重发中允许）。
     *
     * @param code 整型编码
     * @return 可重发返回 true
     */
    public static boolean canResend(Integer code) {
        NotifySendStatusEnum item = of(code);
        return item == FAILED || item == RESENDING;
    }

    /**
     * 按整型编码取中文名。
     *
     * @param code 整型编码
     * @return 中文名，无匹配返回「未知」
     */
    public static String labelOf(Integer code) {
        NotifySendStatusEnum item = of(code);
        return item == null ? "未知" : item.label;
    }
}

package plus.ruoyi.business.device.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 设备巡检命中判定方式枚举
 * <p>
 * 巡检取数顺序：先看设备在线状态；离线设备再按判定方式决定是否算异常。
 *
 */
@Getter
@RequiredArgsConstructor
public enum JudgeModeEnum {

    /**
     * 连续失败次数：抽帧连续失败达到阈值即判异常
     */
    FAIL_COUNT("1", "连续失败次数"),

    /**
     * 离线时长：设备持续离线达到阈值即判异常
     */
    OFFLINE_MINUTES("2", "离线时长"),

    /**
     * 两者满足其一：连续失败达到阈值 或 离线时长达到阈值，任一成立即判异常
     */
    EITHER("3", "两者满足其一");

    private final String code;

    private final String label;

    /**
     * 根据编码取枚举。
     *
     * @param code 判定方式编码
     * @return 对应枚举，编码非法时返回null
     */
    public static JudgeModeEnum of(String code) {
        for (JudgeModeEnum mode : values()) {
            if (mode.code.equals(code)) {
                return mode;
            }
        }
        return null;
    }

    /**
     * 判断编码是否合法。
     *
     * @param code 判定方式编码
     * @return 合法返回true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }
}

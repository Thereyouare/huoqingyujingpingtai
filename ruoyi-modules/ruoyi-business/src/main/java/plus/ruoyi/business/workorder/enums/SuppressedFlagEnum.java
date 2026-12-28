package plus.ruoyi.business.workorder.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 告警抑制标记枚举
 * <p>
 * 连续命中判定时，未达到 {@code consecutive_hits} 的中间命中也要落库
 * （不落库则下次判定查不到上一次命中，计数永远从 0 开始，规则形同失效），
 * 这些记录标记为 {@link #SUPPRESSED}。
 * <p>
 * <b>该标记是纯后端内部字段</b>：任何接口都不返回，抑制记录不出现在告警记录列表、
 * 归档页、统计页的任何位置（用户决策 m01985「不暴露这个机制」）。
 * 因此本枚举只允许在判定、落库、查询过滤的 SQL 条件里使用，
 * <b>严禁</b>把它写进任何 VO 或接口响应。
 *
 */
@Getter
@RequiredArgsConstructor
public enum SuppressedFlagEnum {

    /**
     * 正常：已构成一次正式告警，进入复核流程
     */
    NORMAL(0, "正常"),

    /**
     * 已抑制：仅计入连续命中次数，不构成告警
     */
    SUPPRESSED(1, "已抑制");

    private final Integer code;

    private final String label;

    /**
     * 根据编码取枚举。
     *
     * @param code 抑制标记
     * @return 对应枚举，编码非法时返回 null
     */
    public static SuppressedFlagEnum of(Integer code) {
        for (SuppressedFlagEnum flag : values()) {
            if (flag.code.equals(code)) {
                return flag;
            }
        }
        return null;
    }

    /**
     * 判断是否为抑制记录。
     *
     * @param code 抑制标记
     * @return 抑制返回 true
     */
    public static boolean isSuppressed(Integer code) {
        return SUPPRESSED.code.equals(code);
    }
}

package plus.ruoyi.business.mq.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 处置结果枚举（字典 sys_success_flag）。
 * <p>
 * 复用的是系统级成功/失败字典，不额外造一个只有一处使用的字典类型，
 * 这样留痕表和水印类表在页面上可以用同一套标签配色。
 *
 */
@Getter
@RequiredArgsConstructor
public enum MqOffsetResultEnum {

    /** 处置成功 */
    SUCCESS("1", "成功"),

    /** 处置失败（仍要留痕，便于追查是谁点错了） */
    FAILED("2", "失败");

    /**
     * 字典值（落库口径）
     */
    private final String code;

    /**
     * 字典标签（页面/日志展示口径）
     */
    private final String label;

    /**
     * 取整型字典值。
     *
     * @return 整型字典值
     */
    public Integer intCode() {
        return Integer.valueOf(code);
    }

    /**
     * 按字典值解析枚举。
     *
     * @param code 字典值
     * @return 匹配的枚举，未匹配返回 null
     */
    public static MqOffsetResultEnum of(String code) {
        for (MqOffsetResultEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 判断是否成功。
     *
     * @param code 字典值
     * @return 成功返回 true
     */
    public static boolean isSuccess(String code) {
        return of(code) == SUCCESS;
    }

    /**
     * 取字典标签，未匹配时原样返回字典值。
     *
     * @param code 字典值
     * @return 中文标签
     */
    public static String labelOf(String code) {
        MqOffsetResultEnum item = of(code);
        return item == null ? code : item.getLabel();
    }
}

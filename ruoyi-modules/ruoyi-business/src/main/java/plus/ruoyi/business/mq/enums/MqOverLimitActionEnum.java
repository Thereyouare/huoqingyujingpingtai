package plus.ruoyi.business.mq.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 重试用尽后的处理动作枚举（字典 mq_over_limit_action）。
 * <p>
 * 「告警」指写一条通知记录，而不是在本模块里直发短信：
 * 渠道选择与接收人由通知模块负责，消息中枢只负责把「这条消息彻底失败了」这件事留下来。
 *
 */
@Getter
@RequiredArgsConstructor
public enum MqOverLimitActionEnum {

    /** 标记最终失败，并写一条预警记录 */
    MARK_FAIL_AND_WARN("1", "标记失败并告警"),

    /** 仅标记最终失败，不产生预警 */
    MARK_FAIL_ONLY("2", "仅标记失败");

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
    public static MqOverLimitActionEnum of(String code) {
        for (MqOverLimitActionEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 判断字典值是否合法。
     *
     * @param code 字典值
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取字典标签，未匹配时原样返回字典值。
     *
     * @param code 字典值
     * @return 中文标签
     */
    public static String labelOf(String code) {
        MqOverLimitActionEnum item = of(code);
        return item == null ? code : item.getLabel();
    }

    /**
     * 是否需要写预警记录。
     *
     * @param code 字典值
     * @return 「标记失败并告警」返回 true
     */
    public static boolean needWarn(String code) {
        return of(code) == MARK_FAIL_AND_WARN;
    }
}

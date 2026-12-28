package plus.ruoyi.business.nodemanage.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 订阅健康状态（计算得出，不落库）
 * <p>
 * 判定规则来自功能清单：积压量连续递增=积压增长；最近消费时间长时间不动=消费停滞；
 * 没有订阅记录=未订阅。
 *
 */
@Getter
@RequiredArgsConstructor
public enum NodeTopicStateEnum {

    OK("1", "正常"),
    GROWING("2", "积压增长"),
    STALLED("3", "消费停滞"),
    UNSUBSCRIBED("4", "未订阅");

    private final String code;
    private final String label;

    public static NodeTopicStateEnum of(String code) {
        for (NodeTopicStateEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }

    public static String labelOf(String code) {
        NodeTopicStateEnum item = of(code);
        return item == null ? null : item.getLabel();
    }
}

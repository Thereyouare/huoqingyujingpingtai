package plus.ruoyi.business.mq.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 队列积压状态枚举（字典 mq_lag_state）。
 * <p>
 * 三种状态的区别在于「能不能靠买消费者自己好起来」：
 * 积压是消费速度暂时跟不上，阻塞是根本没有消费者在消费（窗口内零消费）。
 *
 */
@Getter
@RequiredArgsConstructor
public enum MqLagStateEnum {

    /** 正常：积压量低于阈值，且窗口内有消费 */
    NORMAL("1", "正常"),

    /** 积压：有消费但待消费量已达到阈值 */
    LAGGING("2", "积压"),

    /** 阻塞：窗口内一条都没消费，多半是消费者掉了 */
    BLOCKED("3", "阻塞");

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
    public static MqLagStateEnum of(String code) {
        for (MqLagStateEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 取字典标签，未匹配时原样返回字典值。
     *
     * @param code 字典值
     * @return 中文标签
     */
    public static String labelOf(String code) {
        MqLagStateEnum item = of(code);
        return item == null ? code : item.getLabel();
    }
}

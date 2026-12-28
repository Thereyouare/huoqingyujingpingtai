package plus.ruoyi.business.mq.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 消息处置动作类型枚举（字典 mq_message_action）。
 * <p>
 * 只保留「单条重投」一种人工处置。不做「人工取消」的原因：取消需要消费侧配合识别「已取消」状态，
 * 而执行端是独立工程、按库里的 msg_status 自行判定，两边对「取消」的语义容易不一致；
 * 加上任务类消息本身生命周期很短，取消带来的收益低于误用带来的风险。
 * 重投不会立即投递，统一交给下一轮调度任务，避免页面上的操作绕过投递节流。
 *
 */
@Getter
@RequiredArgsConstructor
public enum MqMessageActionEnum {

    /** 单条重投：最终失败 → 待消费 */
    REPLAY("1", "单条重投");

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
    public static MqMessageActionEnum of(String code) {
        for (MqMessageActionEnum item : values()) {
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
        MqMessageActionEnum item = of(code);
        return item == null ? code : item.getLabel();
    }
}

package plus.ruoyi.business.notify.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 通知事件类型（字典 notify_event_type）
 * <p>
 * 一条通知记录必须能回答「这是谁的通知」：告警、工单、节点过载、消息积压、连通性测试。
 * 业务对象统一由 event_type + biz_id 定位，通知记录表不单独冗余告警ID与告警编号。
 *
 */
@Getter
@RequiredArgsConstructor
public enum NotifyEventTypeEnum {

    /**
     * 火情告警（唯一允许导出的类型）
     */
    ALARM("ALARM", "火情告警"),

    /**
     * 工单流转
     */
    WORK_ORDER("WORK_ORDER", "工单"),

    /**
     * 节点过载保护
     */
    NODE_OVERLOAD("NODE_OVERLOAD", "节点过载"),

    /**
     * 消息积压预警
     */
    QUEUE_LAG("QUEUE_LAG", "消息积压"),

    /**
     * 渠道连通性测试
     */
    TEST("TEST", "连通性测试");

    private final String code;

    private final String label;

    /**
     * 按编码取枚举。
     *
     * @param code 编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static NotifyEventTypeEnum of(String code) {
        for (NotifyEventTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法。
     *
     * @param code 编码
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 按编码取中文名。
     *
     * @param code 编码
     * @return 中文名，无匹配返回原编码
     */
    public static String labelOf(String code) {
        NotifyEventTypeEnum item = of(code);
        return item == null ? code : item.label;
    }
}

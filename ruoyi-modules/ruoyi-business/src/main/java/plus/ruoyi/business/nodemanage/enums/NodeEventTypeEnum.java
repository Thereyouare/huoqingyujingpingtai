package plus.ruoyi.business.nodemanage.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 节点事件类型（b_node_event.event_type）
 * <p>
 * 事件只写不改，用于详情页时间轴与问题追溯。
 *
 */
@Getter
@RequiredArgsConstructor
public enum NodeEventTypeEnum {

    REGISTER("REGISTER", "注册"),
    ENABLE("ENABLE", "启用"),
    DISABLE("DISABLE", "停用"),
    ONLINE("ONLINE", "上线"),
    OFFLINE("OFFLINE", "失联"),
    WARN("WARN", "告警"),
    FUSE("FUSE", "熔断"),
    RECOVER("RECOVER", "恢复"),
    SUBSCRIBE_CHANGE("SUBSCRIBE_CHANGE", "订阅变更"),
    /**
     * 任务迁移。
     * <p>
     * 控制面不替节点搬任务，节点被停用或失联时由执行端自己按心跳与订阅指令收敛；
     * 该事件类型不再产生新记录。取值保留是为了历史事件还能翻译成中文。
     */
    MIGRATE("MIGRATE", "任务迁移"),
    COMMAND("COMMAND", "指令下发"),
    COMMAND_FAIL("COMMAND_FAIL", "指令失败"),
    POLICY_HIT("POLICY_HIT", "策略命中");

    private final String code;
    private final String label;

    public static NodeEventTypeEnum of(String code) {
        for (NodeEventTypeEnum item : values()) {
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
        NodeEventTypeEnum item = of(code);
        return item == null ? null : item.getLabel();
    }
}

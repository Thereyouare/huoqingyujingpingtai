package plus.ruoyi.business.nodemanage.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * 节点运行状态（b_frame_node.run_status）
 * <p>
 * 运行时状态与「启用状态」是两件事：本枚举说「机器还行不行」，启用状态说「人让不让它干活」。
 * 在线判定只看心跳时间，不看启用状态，避免出现「明明停用了还显示在线」。
 *
 */
@Getter
@RequiredArgsConstructor
public enum NodeRunStatusEnum {

    /** 正常：指标未超阈值，心跳正常 */
    NORMAL("1", "正常"),
    /** 告警：只提醒不暂停 */
    ALARM("2", "告警"),
    /** 熔断：连续判定次数达标，任务留在队列 */
    FUSE("3", "熔断"),
    /** 失联：心跳超时 */
    OFFLINE("4", "失联"),
    /** 恢复中：指标已回落但仍需观察，并发按一半生效 */
    RECOVERING("5", "恢复中");

    private final String code;
    private final String label;

    /**
     * 按编码取枚举，取不到返回 null（不抛异常，便于页面容错）
     *
     * @param code 状态编码
     * @return 枚举或 null
     */
    public static NodeRunStatusEnum of(String code) {
        for (NodeRunStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 状态编码
     * @return true=合法
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取中文名，取不到返回 null
     *
     * @param code 状态编码
     * @return 中文名或 null
     */
    public static String labelOf(String code) {
        NodeRunStatusEnum item = of(code);
        return item == null ? null : item.getLabel();
    }

    /**
     * 该状态能否被调度取任务：正常、告警、恢复中可调度；熔断、失联不可调度
     *
     * @param code 状态编码
     * @return true=可调度
     */
    public static boolean canSchedule(String code) {
        NodeRunStatusEnum item = of(code);
        if (item == null) {
            return false;
        }
        return item == NORMAL || item == ALARM || item == RECOVERING;
    }

    /**
     * 可调度的状态编码集合，供查询条件使用（避免在 SQL 里写字面量）
     *
     * @return 编码列表
     */
    public static List<String> canScheduleCodes() {
        return List.of(NORMAL.code, ALARM.code, RECOVERING.code);
    }

    /**
     * 是否为异常状态（熔断或失联），列表页统计异常数用
     *
     * @param code 状态编码
     * @return true=异常
     */
    public static boolean isAbnormal(String code) {
        NodeRunStatusEnum item = of(code);
        return item == FUSE || item == OFFLINE;
    }
}

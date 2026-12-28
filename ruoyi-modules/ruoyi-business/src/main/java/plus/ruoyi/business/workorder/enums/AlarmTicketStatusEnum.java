package plus.ruoyi.business.workorder.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;

/**
 * 告警记录状态枚举
 * <p>
 * 告警状态机：待复核(0) → 已派单(3) → 已闭环(4)；待复核(0) → 误报(2，终态)。
 * 状态单向流转，不可回退。原「已确认(1)」在确认即派发后不再使用，
 * 保留编码以兼容存量数据，但不参与任何新流程。
 *
 */
@Getter
@RequiredArgsConstructor
public enum AlarmTicketStatusEnum {

    /**
     * 待复核：AI 识别产生、等待人工确认或标记误报
     */
    PENDING_REVIEW("0", "待复核"),

    /**
     * 已确认：历史状态，确认后立即派发，新流程不再写入该状态
     *
     * @deprecated 确认即派发，见 {@link #DISPATCHED}
     */
    @Deprecated
    CONFIRMED("1", "已确认"),

    /**
     * 误报：人工判定为误报，终态，不派单
     */
    FALSE_ALARM("2", "误报"),

    /**
     * 已派单：确认后已生成工单并派给设备分组负责人
     */
    DISPATCHED("3", "已派单"),

    /**
     * 已闭环：关联工单关闭后自动流转到该状态，终态
     */
    CLOSED("4", "已闭环");

    private final String code;

    private final String label;

    /**
     * 根据编码取枚举。
     *
     * @param code 状态编码
     * @return 对应枚举，编码非法时返回 null（不抛异常，便于入参容错）
     */
    public static AlarmTicketStatusEnum of(String code) {
        for (AlarmTicketStatusEnum status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }

    /**
     * 判断编码是否合法。
     *
     * @param code 状态编码
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 判断是否已经是终态（误报 / 已闭环），终态告警不再参与任何流转。
     *
     * @param code 状态编码
     * @return 终态返回 true；编码非法或非终态返回 false
     */
    public static boolean isFinal(String code) {
        return thisIs(code, FALSE_ALARM) || thisIs(code, CLOSED);
    }

    /**
     * 归档状态集合：已进入归档表的两个终态。
     * <p>
     * 归档页口径必须与这里保持一致，避免页面上多出一个不应该出现的状态。
     *
     * @return 归档状态编码列表
     */
    public static List<String> archivedCodes() {
        return Arrays.asList(FALSE_ALARM.code, CLOSED.code);
    }

    /**
     * 是否为指定状态。
     *
     * @param code   待判断的状态编码
     * @param target 目标枚举
     * @return 相同返回 true
     */
    private static boolean thisIs(String code, AlarmTicketStatusEnum target) {
        return target.code.equals(code);
    }
}

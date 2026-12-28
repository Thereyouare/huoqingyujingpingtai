package plus.ruoyi.business.workorder.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 工单来源类型枚举
 * <p>
 * 工单只有一个生成入口：由系统自动生成（告警确认 / 设备异常 / 设备故障 / 节点异常），
 * 全部共用同一张工单表，用来源类型区分，不另建工单体系。
 * 只有火情告警来源的工单带告警等级，其余三种来源的 level 一律为空。
 *
 */
@Getter
@RequiredArgsConstructor
public enum WorkOrderSourceEnum {

    /**
     * 火情告警：告警确认后自动生成
     */
    ALARM("ALARM", "火情告警"),

    /**
     * 设备异常：设备自动巡检命中后生成
     */
    DEVICE("DEVICE", "设备异常"),

    /**
     * 设备故障：设备故障自检命中后生成
     */
    DEVICE_FAULT("DEVICE_FAULT", "设备故障"),

    /**
     * 节点异常：服务器节点异常后生成
     */
    NODE("NODE", "节点异常");

    private final String code;

    private final String label;

    /**
     * 根据编码取枚举。
     *
     * @param code 来源类型编码
     * @return 对应枚举，编码非法时返回 null
     */
    public static WorkOrderSourceEnum of(String code) {
        for (WorkOrderSourceEnum source : values()) {
            if (source.code.equals(code)) {
                return source;
            }
        }
        return null;
    }

    /**
     * 判断编码是否合法。
     *
     * @param code 来源类型编码
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取来源类型中文名，编码非法时返回空串。
     *
     * @param code 来源类型编码
     * @return 来源类型中文名
     */
    public static String labelOf(String code) {
        WorkOrderSourceEnum source = of(code);
        return source == null ? "" : source.label;
    }

    /**
     * 是否火情告警来源：只有该来源的工单才有告警等级。
     *
     * @param code 来源类型编码
     * @return 火情告警来源返回 true
     */
    public static boolean isAlarmSource(String code) {
        return ALARM.code.equals(code);
    }
}

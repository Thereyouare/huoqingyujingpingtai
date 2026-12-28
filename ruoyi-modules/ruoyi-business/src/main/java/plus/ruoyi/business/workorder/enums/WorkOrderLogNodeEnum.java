package plus.ruoyi.business.workorder.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 工单留痕环节枚举
 * <p>
 * 每一个留痕记录的 node_type 都取自本枚举，页面的时间轴按此渲染节点名称。
 *
 */
@Getter
@RequiredArgsConstructor
public enum WorkOrderLogNodeEnum {

    /**
     * 生成：告警确认或设备巡检命中后系统自动生成工单
     */
    GENERATE("GENERATE", "生成"),

    /**
     * 接单：处置人接受派单
     */
    ACCEPT("ACCEPT", "接单"),

    /**
     * 到场签到：处置人到现场签到（只记录，不校验位置）
     */
    CHECKIN("CHECKIN", "到场签到"),

    /**
     * 转派：处置人将工单转给他人
     */
    TRANSFER("TRANSFER", "转派"),

    /**
     * 提交处置：处置人提交处置结果
     */
    SUBMIT("SUBMIT", "提交处置"),

    /**
     * 审核通过：审核人确认处置结果，工单完成且告警闭环
     */
    AUDIT_PASS("AUDIT_PASS", "审核通过"),

    /**
     * 审核退回：审核人要求重新处置
     */
    AUDIT_REJECT("AUDIT_REJECT", "审核退回"),

    /**
     * 作废：管理员作废工单
     */
    VOID("VOID", "作废");

    private final String code;

    private final String label;

    /**
     * 根据编码取枚举。
     *
     * @param code 环节编码
     * @return 对应枚举，编码非法时返回 null
     */
    public static WorkOrderLogNodeEnum of(String code) {
        for (WorkOrderLogNodeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 判断编码是否合法。
     *
     * @param code 环节编码
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取环节中文名，编码非法时返回空串。
     *
     * @param code 环节编码
     * @return 环节中文名
     */
    public static String labelOf(String code) {
        WorkOrderLogNodeEnum item = of(code);
        return item == null ? "" : item.label;
    }
}

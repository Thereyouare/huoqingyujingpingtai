package plus.ruoyi.business.workorder.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 工单状态枚举
 * <p>
 * 状态机：0待处理 → 1处理中 → 2待审核 → 3已完成
 * 其中 2待审核 被退回后进入 4已退回，处置人继续处置后回到 1处理中；
 * 0待处理 / 1处理中 / 2待审核 / 4已退回 均可被管理员作废为 5已作废。
 *
 */
@Getter
@RequiredArgsConstructor
public enum WorkOrderStatusEnum {

    /**
     * 待处理：工单已生成，等待处置人接单
     */
    PENDING("0", "待处理"),

    /**
     * 处理中：处置人已接单，正在现场处置
     */
    PROCESSING("1", "处理中"),

    /**
     * 待审核：处置人已提交处置结果，等待审核人审核
     */
    PENDING_AUDIT("2", "待审核"),

    /**
     * 已完成：审核通过，终态
     */
    FINISHED("3", "已完成"),

    /**
     * 已退回：审核不通过，处置人需继续处置
     */
    REJECTED("4", "已退回"),

    /**
     * 已作废：管理员作废，终态，不进统计
     */
    VOIDED("5", "已作废");

    private final String code;

    private final String label;

    /**
     * 根据编码取枚举。
     *
     * @param code 状态编码
     * @return 对应枚举，编码非法时返回 null
     */
    public static WorkOrderStatusEnum of(String code) {
        for (WorkOrderStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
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
     * 取状态中文名，编码非法时返回空串。
     *
     * @param code 状态编码
     * @return 状态中文名
     */
    public static String labelOf(String code) {
        WorkOrderStatusEnum item = of(code);
        return item == null ? "" : item.label;
    }

    /**
     * 是否终态：已完成与已作废不可再流转。
     *
     * @param code 状态编码
     * @return 终态返回 true
     */
    public static boolean isFinal(String code) {
        return FINISHED.code.equals(code) || VOIDED.code.equals(code);
    }

    /**
     * 是否允许作废：只有还未走完流程的状态可以作废，终态不可作废。
     *
     * @param code 状态编码
     * @return 允许作废返回 true
     */
    public static boolean canVoid(String code) {
        WorkOrderStatusEnum item = of(code);
        return item != null && !isFinal(item.code);
    }
}

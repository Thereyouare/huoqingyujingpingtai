package plus.ruoyi.business.mq.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 消息状态枚举（字典 mq_message_status）。
 * <p>
 * 状态机只有一条主链路：待消费(0) → 消费中(1) → 已消费(3)；
 * 失败时待消费/消费中 → 待重试(2) → 待消费(0) 或 最终失败(4)；
 * 非终态可被人工取消为已取消(5)。终态（3/4/5）不可再流转，只能对「最终失败」做重投。
 *
 */
@Getter
@RequiredArgsConstructor
public enum MqMessageStatusEnum {

    /** 已入库、已投递队列，等待消费 */
    PENDING("0", "待消费"),

    /** 已被某个消费者领取，正在处理 */
    CONSUMING("1", "消费中"),

    /** 处理失败但未达重试上限，等待下一轮到期重投 */
    RETRY("2", "待重试"),

    /** 处理成功（终态） */
    CONSUMED("3", "已消费"),

    /** 重试次数用尽（终态），只能人工重投 */
    FINAL_FAILED("4", "最终失败"),

    /** 人工取消（终态），不再消费 */
    CANCELED("5", "已取消");

    /**
     * 字典值（落库口径）
     */
    private final String code;

    /**
     * 字典标签（页面/日志展示口径）
     */
    private final String label;

    /**
     * 取整型字典值，供 Integer 字段使用。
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
    public static MqMessageStatusEnum of(String code) {
        for (MqMessageStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 判断字典值是否合法。
     *
     * @param code 字典值
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取字典标签，未匹配时原样返回字典值。
     *
     * @param code 字典值
     * @return 中文标签
     */
    public static String labelOf(String code) {
        MqMessageStatusEnum item = of(code);
        return item == null ? code : item.getLabel();
    }

    /**
     * 是否处于「已入库但还没消费完」的状态。
     *
     * @param code 字典值
     * @return 待消费/消费中/待重试返回 true
     */
    public static boolean isPending(String code) {
        MqMessageStatusEnum item = of(code);
        return item == PENDING || item == CONSUMING || item == RETRY;
    }

    /**
     * 是否为终态（终态消息不再参与消费流转）。
     *
     * @param code 字典值
     * @return 已消费/最终失败/已取消返回 true
     */
    public static boolean isFinal(String code) {
        MqMessageStatusEnum item = of(code);
        return item == CONSUMED || item == FINAL_FAILED || item == CANCELED;
    }

    /**
     * 是否允许被消费者领取。     * <p>
     * 只允许「待消费」被领取：待重试消息必须先由调度任务到期转回待消费，
     * 否则消费者会绕过 next_retry_time 的重投节流。
     *
     * @param code 字典值
     * @return 待消费返回 true
     */
    public static boolean canConsume(String code) {
        return of(code) == PENDING;
    }

    /**
     * 未消费完的状态集合（待消费 + 消费中 + 待重试）。
     * <p>
     * 积压量、消费进度、队列状态都按这三个状态一起算：只看待消费会漏掉正在处理与等待重试的消息，
     * 现场看到的「积压」会明显偏小，从而误判为队列健康。
     *
     * @return 状态字典值集合
     */
    public static List<String> pendingCodes() {
        List<String> codes = new ArrayList<>();
        codes.add(PENDING.getCode());
        codes.add(CONSUMING.getCode());
        codes.add(RETRY.getCode());
        return codes;
    }

    /**
     * 终态集合（已消费 + 最终失败 + 已取消），清理任务只允许删这三类。
     *
     * @return 状态字典值集合
     */
    public static List<String> finalCodes() {
        List<String> codes = new ArrayList<>();
        codes.add(CONSUMED.getCode());
        codes.add(FINAL_FAILED.getCode());
        codes.add(CANCELED.getCode());
        return codes;
    }
}

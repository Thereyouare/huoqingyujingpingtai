package plus.ruoyi.business.framestrategy.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 抽帧任务状态（对应字典 frame_task_status）
 * <p>
 * 0/1/2 属于「未完成」，调度层据此判定「上次任务未完成」而跳过本轮；
 * 3/4/5 属于终态，终态任务才计入失败率分母（跳过不进分母）。
 *
 */
@Getter
@AllArgsConstructor
public enum FrameTaskStatusEnum {

    /** 已生成：已落库，尚未投递 */
    GENERATED(0, "已生成"),
    /** 已投递：已交给队列（或本地线程池） */
    DELIVERED(1, "已投递"),
    /** 执行中：执行端已领取 */
    RUNNING(2, "执行中"),
    /** 已完成 */
    DONE(3, "已完成"),
    /** 已失败：取流/识别/回写任一环节失败 */
    FAILED(4, "已失败"),
    /** 已跳过：本轮不抽，跳过原因见 skip_reason */
    SKIPPED(5, "已跳过");

    private final Integer code;
    private final String label;

    public static FrameTaskStatusEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (FrameTaskStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 未完成：上一轮任务还停在这三个状态，本轮必须跳过，否则同一设备会并发拉流
     */
    public static boolean isUnfinished(Integer code) {
        return GENERATED.code.equals(code) || DELIVERED.code.equals(code) || RUNNING.code.equals(code);
    }

    /**
     * 终态：重复消费/重投时据此做幂等短路
     */
    public static boolean isFinal(Integer code) {
        return DONE.code.equals(code) || FAILED.code.equals(code) || SKIPPED.code.equals(code);
    }

    /**
     * 计入失败率分母的状态：已完成 + 已失败（跳过不进分母）
     */
    public static boolean isCountedInFailRate(Integer code) {
        return DONE.code.equals(code) || FAILED.code.equals(code);
    }

    public static String labelOf(Integer code) {
        FrameTaskStatusEnum item = of(code);
        return item == null ? "未知" : item.getLabel();
    }
}

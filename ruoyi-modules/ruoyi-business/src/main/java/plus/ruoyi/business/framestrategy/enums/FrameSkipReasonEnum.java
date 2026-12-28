package plus.ruoyi.business.framestrategy.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 抽帧任务跳过原因（对应字典 frame_skip_reason）
 * <p>
 * 本枚举即字典 {@code frame_skip_reason} 的唯一来源：增删取值必须与
 * {@code sql/p9_batch4_frame_strategy.sql} 里的字典行同批变更，否则页面筛选与后端判定会对不上。
 * <p>
 * 编码 1~5 与功能清单一致；6（间隔未到）是开发期补的：
 * 策略抽帧间隔可以配到 3600 秒，没有「间隔未到」就无法解释
 * 「上一轮抽过、这一轮为什么没生成取流任务」，观测页会把正常节流显示成「未命中策略」。
 *
 */
@Getter
@AllArgsConstructor
public enum FrameSkipReasonEnum {

    /** 非生效时段（开始时刻起 24 小时之外） */
    WINDOW(1, "非生效时段", "WINDOW"),
    /** 手动停用 */
    MANUAL_STOP(2, "手动停用", "MANUAL_STOP"),
    /** 异常暂停（连续失败达阈值） */
    ABNORMAL_PAUSE(3, "异常暂停", "ABNORMAL_PAUSE"),
    /** 上次任务未完成 */
    LAST_UNFINISHED(4, "上次任务未完成", "LAST_UNFINISHED"),
    /** 未命中策略（含全局默认策略也停用） */
    NO_STRATEGY(5, "未命中策略", "NO_STRATEGY"),
    /** 间隔未到 */
    INTERVAL(6, "间隔未到", "INTERVAL");

    private final Integer code;
    /** 中文名，用于页面与字典 */
    private final String label;
    /** 汇总串里的短码，写进 b_frame_schedule_round.skip_summary，如 WINDOW:12 */
    private final String summaryKey;

    public static FrameSkipReasonEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (FrameSkipReasonEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    public static String labelOf(Integer code) {
        FrameSkipReasonEnum item = of(code);
        return item == null ? "未知" : item.getLabel();
    }
}

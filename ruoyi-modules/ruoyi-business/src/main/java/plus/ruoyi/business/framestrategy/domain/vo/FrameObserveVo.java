package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 抽帧运行总览 VO（观测页顶部统计卡）
 * <p>
 * 统计口径来自 b_frame_task：分母只算 status=3 已完成 与 status=4 已失败，
 * status=5 已跳过 不进分母（跳过不是「跑坏了」，混进去会把成功率拉低）。
 * sampleCount 是「参与统计的任务数」，页面用它判断「样本是否足够」。
 *
 */
@Data
public class FrameObserveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 统计窗口（小时） */
    private Integer hours;

    /** 设备总数 */
    private Integer totalDevices;

    /** 窗口内有抽帧的设备数 */
    private Integer activeDevices;

    /** 任务总数（含跳过） */
    private Integer taskCount;

    /** 已完成数 */
    private Integer doneCount;

    /** 已失败数 */
    private Integer failCount;

    /** 已跳过数 */
    private Integer skipCount;

    /** 成功率（%） */
    private Double successRate;

    /** 失败率（%） */
    private Double failRate;

    /** 平均任务耗时（毫秒） */
    private Long avgCostMs;

    /** 平均取流耗时（毫秒） */
    private Long avgGrabCostMs;

    /**
     * 平均接口耗时（毫秒）
     * <p>
     * 口径是 {@code api_end_time - api_begin_time}：从发出第一个外部请求到收到最后一个响应，
     * 不含节点排队与落库。没有接口时间的任务（执行端尚未回写、或改造前的历史任务）不计入，
     * 此时该字段为 null，页面显示「—」而不是 0——0 会被误读成「接口很快」。
     */
    private Long avgApiCostMs;

    /**
     * 参与接口耗时统计的样本数
     * <p>
     * 单独给出是为了让页面能说明「这个平均值是几条任务算出来的」；
     * 样本太少时平均值没有参考价值。
     */
    private Integer apiSampleCount;

    /** 参与统计的样本数（已完成 + 已失败） */
    private Integer sampleCount;

    /** 失败率告警阈值（%），超过时页面标红 */
    private Integer failRateThreshold;
}

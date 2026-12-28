package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 抽帧阶段耗时 VO（观测页「耗时分析」一行一阶段）
 * <p>
 * 阶段按 FrameStageEnum 固定四条：取流 / 解码 / 编码 / 推送。
 * P95 用窗口函数算（MySQL 8 没有 PERCENTILE_CONT），样本少于 20 条时页面显示「样本不足」，
 * 不要拿 3 条样本的 P95 去下结论。
 *
 */
@Data
public class FrameStageCostVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 阶段码：1取流 2解码 3编码 4推送 */
    private Integer stage;

    /** 阶段名称 */
    private String stageName;

    /** 平均耗时（毫秒） */
    private Long avgMs;

    /** P95 耗时（毫秒） */
    private Long p95Ms;

    /** 最大耗时（毫秒） */
    private Long maxMs;

    /** 样本数 */
    private Integer sampleCount;

    /** 样本是否足够下结论（sampleCount >= 20） */
    private Boolean sampleEnough;
}

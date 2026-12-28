package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 任务按「状态 + 任务类型」分组计数（内部聚合结果，不直接出接口）
 * <p>
 * 观测页要同时给出「总数 / 完成 / 失败 / 跳过 / 复用」，用一条 GROUP BY 取回，
 * 比分别 count 五次更省，也避免多次查询期间数据变化导致数字对不上。
 *
 */
@Data
public class FrameStatusCountVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 任务状态（0已生成 1已投递 2执行中 3已完成 4已失败 5已跳过）
     */
    private Integer status;

    /**
     * 任务类型（1取流抽帧）
     */
    private Integer taskType;

    /**
     * 该组合的任务数
     */
    private Long count;
}

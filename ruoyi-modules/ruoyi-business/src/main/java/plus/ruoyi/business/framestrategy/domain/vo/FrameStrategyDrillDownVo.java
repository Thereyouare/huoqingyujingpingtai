package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * 策略抽帧详情 VO
 * <p>
 * 策略抽帧详情的聚合视图：策略身份上下文 + 名下任务状态分布 + 任务分页列表。
 * 任务归属口径是生成时刻的快照：策略后续被修改或删除都不影响已生成任务的追溯。
 *
 */
@Data
public class FrameStrategyDrillDownVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 策略主键 */
    private Long strategyId;

    /** 策略名称；策略已被删除时为 null，页面呈现"原策略已删除" */
    private String strategyName;

    /** 各状态任务数量分布（key 为任务状态 0~5） */
    private Map<Integer, Long> statusCounts;

    /** 名下抽帧任务分页列表（含任务参数快照与执行信息） */
    private PageResult<FrameTaskVo> tasks;
}

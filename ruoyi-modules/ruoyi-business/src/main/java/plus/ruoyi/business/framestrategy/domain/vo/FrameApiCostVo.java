package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 接口耗时聚合结果（观测页「平均接口耗时」）
 * <p>
 * 只有两个字段，但必须是一个对象：{@code AVG} 与 {@code COUNT} 在同一条 SQL 里出来，
 * 拆成两次查询会出现「分母变了平均没变」的不一致。
 *
 */
@Data
public class FrameApiCostVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 平均接口耗时（毫秒）；无样本时为 null */
    private Long avgApiCostMs;

    /** 参与统计的任务数；无样本时为 0 */
    private Integer apiSampleCount;
}

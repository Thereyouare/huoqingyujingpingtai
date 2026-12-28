package plus.ruoyi.business.workorder.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 告警总体统计视图对象
 * <p>
 * 口径与分组统计保持一致：闭环率与误报率的分母都是「已复核」。
 *
 */
@Data
public class AlarmOverallStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 统计区间天数 */
    private Integer days;

    /** 告警总数 */
    private Long alarmCount;

    /** 待复核数 */
    private Long pendingCount;

    /** 已派单数 */
    private Long dispatchedCount;

    /** 已闭环数 */
    private Long closedCount;

    /** 误报数 */
    private Long falseCount;

    /** 已复核数（已闭环 + 误报） */
    private Long reviewedCount;

    /** 闭环率（百分比，保留两位小数） */
    private Double closeRate;

    /** 误报率（百分比，保留两位小数） */
    private Double falseRate;

    /** 平均复核时长（分钟）：告警时间→复核时间 */
    private Double avgReviewMinutes;

    /** 平均处置时长（分钟）：派单时间→工单关闭时间 */
    private Double avgDisposalMinutes;
}

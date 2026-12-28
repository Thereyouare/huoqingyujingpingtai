package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 抽帧趋势 VO（一个时间点一行）
 * <p>
 * 观测页的趋势折线要与统计卡口径一致，所以每个点都同时给任务数、完成、失败、复用，
 * 让页面自己决定画哪几条线，而不是由后端写死图形。
 *
 */
@Data
public class FrameTrendVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 时间标签：按小时为 09:00，按天为 2026-11-24 */
    private String label;

    /** 任务数 */
    private Integer taskCount;

    /** 已完成数 */
    private Integer doneCount;

    /** 已失败数 */
    private Integer failCount;

}

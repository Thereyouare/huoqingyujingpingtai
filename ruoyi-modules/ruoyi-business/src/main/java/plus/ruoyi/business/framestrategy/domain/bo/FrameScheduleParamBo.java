package plus.ruoyi.business.framestrategy.domain.bo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.framestrategy.domain.FrameScheduleParam;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

/**
 * 抽帧调度参数 BO（调度页参数卡片的保存入口）
 * <p>
 * 这几项存在 b_frame_schedule_param 的第 1 行，不落 sys_config：
 * 「要不要抽、留几天、失败率多少算异常」都是抽帧模块自己的业务决策，
 * 放进系统参数表会让别人改坏这里的行为。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FrameScheduleParamBo extends BaseEntity {

    /** 抽帧总开关：1开 0关 */
    @Pattern(regexp = "^[01]$", message = "抽帧总开关只能是 1开 或 0关")
    private String enabled;

    /** 调度明细保留天数 */
    @Min(value = 1, message = "明细保留天数最小为 1")
    @Max(value = 365, message = "明细保留天数最大为 365")
    private Integer detailKeepDays;

    /** 轮次汇总保留条数 */
    @Min(value = 1, message = "趋势保留轮数最小为 1")
    @Max(value = 240, message = "趋势保留轮数最大为 240")
    private Integer trendKeepRounds;

    /** 失败率告警阈值（%） */
    @Min(value = 1, message = "失败率告警阈值最小为 1")
    @Max(value = 100, message = "失败率告警阈值最大为 100")
    private Integer failRateThreshold;
}

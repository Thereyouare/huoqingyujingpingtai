package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 抽帧调度参数 VO（调度页「调度参数」卡片）
 * <p>
 * 参数落库在一行配置表（b_frame_schedule_param，id=1），不用 sys_config：
 * 这几项是「谁在用抽帧服务、要留多久」这类业务决策，属调度模块自己的字段。
 * cronSeconds 是 SnailJob 控制台配置的真实触发周期，实时读取、只读展示——改调度周期要动 SnailJob 控制台，页面不能改，读不到为空。
 *
 */
@Data
public class FrameScheduleParamVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 抽帧总开关：1开 0关（关掉后每轮只写轮次记录，不产生任务） */
    private String enabled;

    /** 调度周期（秒），取 SnailJob 任务的真实触发周期，只读展示；读不到为空 */
    private Integer cronSeconds;

    /** 明细保留天数 */
    private Integer detailKeepDays;

    /** 轮次汇总保留条数 */
    private Integer trendKeepRounds;

    /** 失败率告警阈值（%） */
    private Integer failRateThreshold;

    /** 上一轮开始时间 */
    private Date lastRoundTime;

    /** 预计下一轮时间（上一轮开始时间 + 真实触发周期推算；周期读不到时不返回） */
    private Date nextRoundTime;

    /** 上一轮汇总（没有轮次时为 null） */
    private FrameScheduleRoundVo lastRound;
}

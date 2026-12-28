package plus.ruoyi.business.framestrategy.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 抽帧调度参数（单行，id=1）
 * <p>
 * 为什么单独一张表：总开关、明细保留天数、趋势保留条数、失败率阈值是调度模块的业务开关，
 * 放进 sys_config 会让任何有系统参数权限的人改掉抽帧行为；放策略表又不属于任何一条策略。
 * 表里只有一行，Get 时不存在则按默认值建（页面首访初始化）。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_frame_schedule_param")
public class FrameScheduleParam extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键（固定 1） */
    @TableId(value = "id")
    private Long id;

    /** 抽帧总开关：1开 0关 */
    private String enabled;

    /** 调度明细保留天数 */
    private Integer detailKeepDays;

    /** 轮次汇总保留条数 */
    private Integer trendKeepRounds;

    /** 失败率告警阈值（%） */
    private Integer failRateThreshold;

    /** 逻辑删除标记（单行表也要，否则跟其它表的分页查询写法不一致） */
    @TableLogic
    private String isDeleted;
}

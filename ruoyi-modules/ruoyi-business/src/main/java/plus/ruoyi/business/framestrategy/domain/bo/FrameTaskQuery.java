package plus.ruoyi.business.framestrategy.domain.bo;

import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

import java.util.Date;

/**
 * 抽帧任务查询 BO（调度明细页）
 * <p>
 * 时间范围直接用字段 beginTime / endTime：往前端塞 params 会被 DAO 静默忽略，
 * 表现为「选了时间没反应」。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FrameTaskQuery extends BaseEntity {

    /** 策略主键（按生成时刻快照精确匹配，用于策略抽帧详情） */
    private Long strategyId;

    /** 轮次号（精确） */
    private String roundNo;

    /** 任务号（模糊） */
    private String taskNo;

    /** 设备编码（模糊） */
    private String deviceCode;

    /** 设备名称（模糊） */
    private String deviceName;

    /** 任务类型：1取流抽帧 */
    @Pattern(regexp = "^1$", message = "任务类型只能是 1取流抽帧")
    private String taskType;

    /** 任务状态：0~5 */
    @Pattern(regexp = "^[0-5]$", message = "任务状态只能是 0~5")
    private String status;

    /** 跳过原因：1~6 */
    private String skipReason;

    /** 抽帧时间起（yyyy-MM-dd HH:mm:ss） */
    private Date beginTime;

    /** 抽帧时间止 */
    private Date endTime;
}

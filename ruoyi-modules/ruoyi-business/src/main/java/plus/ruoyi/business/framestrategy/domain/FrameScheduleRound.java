package plus.ruoyi.business.framestrategy.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 抽帧调度轮次对象 b_frame_schedule_round
 * <p>
 * 一轮一行，既是「调度情况」趋势图的数据源，也是排障时定位「哪一轮出了什么问题」的锚点；
 * 明细任务通过 {@code round_no} 关联。只保留最近若干轮（数量由调度页配置）。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_frame_schedule_round")
public class FrameScheduleRound extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 轮次号：RUN + yyyyMMddHHmmss */
    private String roundNo;

    /** 轮次开始时间 */
    private Date beginTime;

    /** 轮次结束时间 */
    private Date endTime;

    /** 本轮耗时(毫秒) */
    private Long costMs;

    /** 应调度设备数 */
    private Integer totalDevices;

    /** 生成任务数 */
    private Integer generatedCount;

    /** 投递成功数 */
    private Integer deliveredCount;

    /** 投递失败数 */
    private Integer deliverFailCount;

    /** 跳过数 */
    private Integer skipCount;


    /** 跳过原因分布，形如 WINDOW:12,INTERVAL:8,LAST_UNFINISHED:1 */
    private String skipSummary;

    /** 投递失败原因分布，形如 QUEUE:2 */
    private String failSummary;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}

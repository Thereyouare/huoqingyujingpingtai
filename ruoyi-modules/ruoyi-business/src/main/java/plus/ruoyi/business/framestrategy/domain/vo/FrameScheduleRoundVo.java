package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 抽帧调度轮次 VO
 * <p>
 * 一轮一行。skip_summary 形如 WINDOW:12,INTERVAL:8，是「为什么没抽」的分布，
 * 页面把它按「跳过原因:次数」渲染成小标签，比单独一张统计表更省事。
 *
 */
@Data
public class FrameScheduleRoundVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 轮次号 RUN+yyyyMMddHHmmss */
    private String roundNo;

    /** 开始时间 */
    private Date beginTime;

    /** 结束时间 */
    private Date endTime;

    /** 本轮耗时（毫秒） */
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


    /** 跳过原因分布 */
    private String skipSummary;

    /** 投递失败原因分布 */
    private String failSummary;
}

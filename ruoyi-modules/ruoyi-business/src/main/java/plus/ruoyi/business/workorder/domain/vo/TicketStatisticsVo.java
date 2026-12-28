package plus.ruoyi.business.workorder.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 工单统计视图对象（API-M04-02，供大屏 M05 / 管理端展示）
 *
 */
@Data
public class TicketStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 今日告警总数
     */
    private Long todayTotal;

    /**
     * 待审核数
     */
    private Long pendingCount;

    /**
     * 今日确认数
     */
    private Long todayConfirmed;

    /**
     * 今日误报数
     */
    private Long todayFalse;

    /**
     * 确认率(%)：确认数/（确认数+误报数）
     */
    private Double confirmRate;

    /**
     * 误报率(%)：误报数/（确认数+误报数）
     */
    private Double falseRate;

    /**
     * 平均审核时长（秒，告警→审核完成）
     */
    private Double avgAuditTime;

    /**
     * 平均处置时长（分钟，派发→关闭）
     */
    private Double avgDisposalTime;
}

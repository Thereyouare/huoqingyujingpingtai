package plus.ruoyi.business.algorithmgateway.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI调用统计视图对象（API-M03-03，供 M07 运维监控展示）
 *
 */
@Data
public class AiCallStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 统计时间范围（小时） */
    private Integer hours;

    /** 总调用数 */
    private Long totalCount;

    /** 成功调用数 */
    private Long successCount;

    /** 失败调用数 */
    private Long failCount;

    /** 调用成功率（百分比，如 97.8） */
    private Double successRate;

    /** 平均耗时（毫秒） */
    private Double avgCostTime;

    /** 告警次数 */
    private Long alarmCount;
}

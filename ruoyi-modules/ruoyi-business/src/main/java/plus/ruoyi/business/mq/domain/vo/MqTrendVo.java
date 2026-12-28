package plus.ruoyi.business.mq.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 生产/消费趋势点（监控页「近 N 分钟趋势图」）。
 * <p>
 * timePoint 是「HH:mm」格式的时间桶标签：前端直接当横轴，不再做时间格式化，
 * 避免同一份数据在页面与导出里出现两种时间口径。
 *
 */
@Data
public class MqTrendVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 时间桶标签（HH:mm） */
    private String timePoint;

    /** 该时间桶内生产条数 */
    private Long produceCount;

    /** 该时间桶内消费完成条数 */
    private Long consumeCount;
}

package plus.ruoyi.business.mq.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 按业务类型的占比视图对象（监控页顶部统计的右侧分布）。
 * <p>
 * 待消费量按业务类型聚合，而不是按管道聚合：现场关心的是「哪类业务在堆积」，
 * 同业务类型即使误配了两条管道（配置校验会拦住），这里也能合并看。
 *
 */
@Data
public class MqPipelineRatioVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 业务类型名称 */
    private String bizTypeName;

    /** 该业务类型下的待消费条数 */
    private Long pendingCount;

    /**
     * 该业务类型窗口内的消费速率（条/秒，保留 2 位小数）。
     * 用 BigDecimal 而不是 double：页面要直接展示两位小数，double 会出现 0.07000000000001。
     */
    private BigDecimal consumeRate;
}

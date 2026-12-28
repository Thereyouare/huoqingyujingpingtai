package plus.ruoyi.business.nodemanage.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 节点性能曲线 VO
 * <p>
 * 阈值线随曲线一并返回：前端不自己算「哪条线是告警、哪条是熔断」。
 *
 */
@Data
public class NodeMetricVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 节点ID */
    private Long nodeId;

    /** 采集时间 */
    private Date collectTime;

    /** CPU 使用率(%) */
    private BigDecimal cpuUsage;

    /** 内存使用率(%) */
    private BigDecimal memUsage;

    /** 磁盘使用率(%) */
    private BigDecimal diskUsage;

    /** 入站流量(kbps) */
    private BigDecimal netInKbps;

    /** 出站流量(kbps) */
    private BigDecimal netOutKbps;

    /** 运行任务数 */
    private Integer runningTasks;

    /** CPU 告警线（来自生效策略） */
    private Integer cpuWarnLine;

    /** CPU 熔断线（来自生效策略） */
    private Integer cpuFuseLine;

    /** 内存告警线 */
    private Integer memWarnLine;

    /** 内存熔断线 */
    private Integer memFuseLine;
}

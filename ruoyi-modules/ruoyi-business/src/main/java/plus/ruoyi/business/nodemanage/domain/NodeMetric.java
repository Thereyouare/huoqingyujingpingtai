package plus.ruoyi.business.nodemanage.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 节点性能采集 b_node_metric（宽表，一行一个时刻）
 * <p>
 * 宽表而非窄表：曲线按时间连续取，一次 where node_id=? and collect_time between ? 就够。
 * 该表不带租户字段与逻辑删除——指标是纯时序数据，物理删除用于过期清理。
 *
 */
@Data
@TableName("b_node_metric")
public class NodeMetric implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 节点ID */
    private Long nodeId;

    /** 节点编码冗余 */
    private String nodeCode;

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

    /** 采集时间 */
    private Date collectTime;
}

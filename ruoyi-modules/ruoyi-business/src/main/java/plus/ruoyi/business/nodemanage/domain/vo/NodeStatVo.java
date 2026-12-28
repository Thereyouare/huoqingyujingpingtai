package plus.ruoyi.business.nodemanage.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 节点顶部指标卡 VO
 *
 */
@Data
public class NodeStatVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 节点总数 */
    private Long totalCount;

    /** 在线数（有心跳且未失联） */
    private Long onlineCount;

    /** 失联数 */
    private Long offlineCount;

    /** 告警数 */
    private Long alarmCount;

    /** 熔断数 */
    private Long fuseCount;

    /** 运行中任务总数 */
    private Long totalRunningTasks;

    /** 平均 CPU 使用率(%) */
    private BigDecimal avgCpuUsage;

    /** 平均内存使用率(%) */
    private BigDecimal avgMemUsage;
}

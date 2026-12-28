package plus.ruoyi.business.nodemanage.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 心跳应答 VO：告诉节点「本次生效的采集配置」
 * <p>
 * 采集频率与并发上限改了之后不需要重启节点：下一次心跳就带回去。
 *
 */
@Data
public class NodeHeartbeatResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 节点ID */
    private Long nodeId;

    /** 节点编码（首次注册时由服务端分配） */
    private String nodeCode;

    /** 本次生效的采集项 */
    private String metricItems;

    /** 本次生效的采集频率（秒） */
    private Integer metricInterval;

    /** 本次生效的并发上限（恢复中为折半值） */
    private Integer maxConcurrency;

    /** 是否处于熔断态：true 时节点不领取新任务 */
    private Boolean fused;
}

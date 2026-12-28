package plus.ruoyi.business.nodemanage.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 节点详情 VO：一次请求拿全详情页需要的固定几块数据
 * <p>
 * 性能采样点不在这里返回：30 秒一条、24 小时近三千行，全量塞进详情响应既拖慢首屏
 * 也没人一次看得完，改由 {@code GET /node/node/pageNodeMetrics/{nodeId}} 分页取。
 *
 */
@Data
public class NodeDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 节点基本信息 */
    private FrameNodeVo node;

    /** 订阅关系（订阅位点接入后才有数据） */
    private List<NodeTopicSubVo> topics;

    /** 最近事件 */
    private List<NodeEventVo> events;

    /** 命中的过载保护策略（一级来源：节点级 > 分组级 > 内置常量） */
    private NodeGuardPolicyVo policy;

    /** 当前生效并发（恢复中为折半值） */
    private Integer effectiveConcurrency;
}

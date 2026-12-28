package plus.ruoyi.business.nodemanage.service;

import plus.ruoyi.business.nodemanage.domain.FrameNode;
import plus.ruoyi.business.nodemanage.domain.vo.NodeTopicOptionVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeTopicSubVo;

import java.util.List;

/**
 * 节点订阅关系服务
 *
 */
public interface INodeTopicSubService {

    /**
     * 某节点的订阅关系（含算出来的健康状态）
     *
     * @param nodeId 节点ID
     * @return 订阅列表；位点未接入时为空列表（页面显示空态）
     */
    List<NodeTopicSubVo> listByNode(Long nodeId);

    /**
     * 某节点的订阅关系：以节点表上的订阅清单为准，叠加运行态位点
     * <p>
     * 节点表的 {@code subscribe_topics} 是「配置」，{@code b_node_topic_sub} 是「运行态」。
     * 位点采集没落地时运行态永远是空表，只看运行态页面就是一片空白，用户会以为订阅没生效。
     * 所以这里按配置逐条列出，能对上的运行态行把分区数/位点/积压量补齐，对不上的按「正常」展示。
     *
     * @param node 节点
     * @return 订阅列表；节点没有配置订阅时仍会把库里残留的运行态行列出来
     */
    List<NodeTopicSubVo> listWithConfig(FrameNode node);

    /**
     * 节点可订阅的 Topic 选项
     * <p>
     * 只列消息中枢里已启用的抽帧任务管道，订阅值取实际 Kafka Topic（已拼好前缀）：
     * 执行端拿到清单后原样 {@code consumer.subscribe()}，不会自己补前缀，
     * 所以页面不能让人手填短名。
     *
     * @return Topic 选项；没有启用管道时返回空集合
     */
    List<NodeTopicOptionVo> listTopicOptions();

    /**
     * 从队列服务端拉位点并刷新订阅表（订阅位点接入后实现）
     *
     * @return 刷新条数；未实现时返回 0
     */
    int collect();
}

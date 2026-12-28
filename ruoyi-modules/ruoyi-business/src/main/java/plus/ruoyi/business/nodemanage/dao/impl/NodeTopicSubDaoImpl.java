package plus.ruoyi.business.nodemanage.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.nodemanage.dao.INodeTopicSubDao;
import plus.ruoyi.business.nodemanage.domain.NodeTopicSub;
import plus.ruoyi.business.nodemanage.mapper.NodeTopicSubMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 节点订阅关系数据访问实现
 *
 */
@Repository
public class NodeTopicSubDaoImpl extends BaseDaoImpl<NodeTopicSubMapper, NodeTopicSub> implements INodeTopicSubDao {

    @Override
    public List<NodeTopicSub> listByNode(Long nodeId) {
        PlusLambdaQuery<NodeTopicSub> lqw = PlusLambdaQuery.of();
        lqw.eq(NodeTopicSub::getNodeId, nodeId);
        lqw.orderByAsc(NodeTopicSub::getTopicName);
        return list(lqw);
    }
}

package plus.ruoyi.business.nodemanage.dao.impl;

import cn.hutool.core.collection.CollUtil;
import org.springframework.stereotype.Repository;
import plus.ruoyi.business.nodemanage.dao.INodeEventDao;
import plus.ruoyi.business.nodemanage.domain.NodeEvent;
import plus.ruoyi.business.nodemanage.mapper.NodeEventMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 节点事件数据访问实现
 *
 */
@Repository
public class NodeEventDaoImpl extends BaseDaoImpl<NodeEventMapper, NodeEvent> implements INodeEventDao {

    /** 兜底条数：调用方传非法值时不至于把整表拉出来 */
    private static final int FALLBACK_LIMIT = 20;

    @Override
    public List<NodeEvent> listLatest(Long nodeId, int limit) {
        PlusLambdaQuery<NodeEvent> lqw = PlusLambdaQuery.of();
        lqw.eq(NodeEvent::getNodeId, nodeId);
        lqw.orderByDesc(NodeEvent::getCreateTime);
        // 不用 last("limit n")：PlusLambdaQuery 没有该能力，取回后在内存截断（单节点事件量很小）
        List<NodeEvent> list = list(lqw);
        int size = limit <= 0 ? FALLBACK_LIMIT : limit;
        return CollUtil.isEmpty(list) ? list : list.subList(0, Math.min(size, list.size()));
    }
}

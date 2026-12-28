package plus.ruoyi.business.nodemanage.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.nodemanage.dao.INodeGroupDao;
import plus.ruoyi.business.nodemanage.domain.NodeGroup;
import plus.ruoyi.business.nodemanage.domain.bo.NodeGroupBo;
import plus.ruoyi.business.nodemanage.mapper.NodeGroupMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 节点分组数据访问实现
 *
 */
@Repository
public class NodeGroupDaoImpl extends BaseDaoImpl<NodeGroupMapper, NodeGroup> implements INodeGroupDao {

    @Override
    public PlusLambdaQuery<NodeGroup> buildQueryWrapper(NodeGroupBo bo) {
        PlusLambdaQuery<NodeGroup> lqw = PlusLambdaQuery.of();
        lqw.like(NodeGroup::getGroupName, bo.getGroupName());
        lqw.eq(NodeGroup::getParentId, bo.getParentId());
        lqw.orderByAsc(NodeGroup::getOrderNum);
        lqw.orderByAsc(NodeGroup::getId);
        return lqw;
    }

    @Override
    public List<NodeGroup> listAll() {
        PlusLambdaQuery<NodeGroup> lqw = PlusLambdaQuery.of();
        lqw.orderByAsc(NodeGroup::getOrderNum);
        lqw.orderByAsc(NodeGroup::getId);
        return list(lqw);
    }
}

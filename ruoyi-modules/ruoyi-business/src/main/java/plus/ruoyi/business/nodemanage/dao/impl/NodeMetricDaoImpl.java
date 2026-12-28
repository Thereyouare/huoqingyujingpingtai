package plus.ruoyi.business.nodemanage.dao.impl;

import cn.hutool.core.collection.CollUtil;
import org.springframework.stereotype.Repository;
import plus.ruoyi.business.nodemanage.dao.INodeMetricDao;
import plus.ruoyi.business.nodemanage.domain.NodeMetric;
import plus.ruoyi.business.nodemanage.mapper.NodeMetricMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Date;
import java.util.List;

/**
 * 节点性能数据访问实现
 *
 */
@Repository
public class NodeMetricDaoImpl extends BaseDaoImpl<NodeMetricMapper, NodeMetric> implements INodeMetricDao {

    @Override
    public PageResult<NodeMetric> pageByNode(Long nodeId, Date begin, PageQuery pageQuery) {
        PlusLambdaQuery<NodeMetric> lqw = PlusLambdaQuery.of();
        lqw.eq(NodeMetric::getNodeId, nodeId);
        lqw.ge(begin != null, NodeMetric::getCollectTime, begin);
        // 详情页表格按时间倒序看最新采样，分页由 PageQuery 下发，库里只取当前页
        lqw.orderByDesc(NodeMetric::getCollectTime);
        return page(lqw, pageQuery);
    }

    @Override
    public NodeMetric getLatest(Long nodeId) {
        PlusLambdaQuery<NodeMetric> lqw = PlusLambdaQuery.of();
        lqw.eq(NodeMetric::getNodeId, nodeId);
        lqw.orderByDesc(NodeMetric::getCollectTime);
        // 不用 last("limit 1")：PlusLambdaQuery 没有该能力，取回后取首条
        List<NodeMetric> list = list(lqw);
        return CollUtil.isEmpty(list) ? null : list.get(0);
    }
}

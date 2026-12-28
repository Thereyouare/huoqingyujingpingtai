package plus.ruoyi.business.nodemanage.dao;

import plus.ruoyi.business.nodemanage.domain.NodeEvent;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;

import java.util.List;

/**
 * 节点事件数据访问接口
 *
 */
public interface INodeEventDao extends IBaseDao<NodeEvent> {

    /**
     * 某节点最近的事件（详情页时间轴，按时间倒序）
     *
     * @param nodeId 节点ID
     * @param limit  最多取几条
     * @return 事件列表
     */
    List<NodeEvent> listLatest(Long nodeId, int limit);
}

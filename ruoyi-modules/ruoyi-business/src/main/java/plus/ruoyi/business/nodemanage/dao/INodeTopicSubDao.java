package plus.ruoyi.business.nodemanage.dao;

import plus.ruoyi.business.nodemanage.domain.NodeTopicSub;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;

import java.util.List;

/**
 * 节点订阅关系数据访问接口
 *
 */
public interface INodeTopicSubDao extends IBaseDao<NodeTopicSub> {

    /**
     * 某节点的全部订阅关系
     *
     * @param nodeId 节点ID
     * @return 订阅列表
     */
    List<NodeTopicSub> listByNode(Long nodeId);
}

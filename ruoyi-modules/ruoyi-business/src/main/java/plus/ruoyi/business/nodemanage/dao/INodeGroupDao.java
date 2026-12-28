package plus.ruoyi.business.nodemanage.dao;

import plus.ruoyi.business.nodemanage.domain.NodeGroup;
import plus.ruoyi.business.nodemanage.domain.bo.NodeGroupBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 节点分组数据访问接口
 *
 */
public interface INodeGroupDao extends IBaseDao<NodeGroup> {

    /**
     * 构建分组查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    PlusLambdaQuery<NodeGroup> buildQueryWrapper(NodeGroupBo bo);

    /**
     * 全部分组（按 orderNum 升序，页面树用）
     *
     * @return 分组列表
     */
    List<NodeGroup> listAll();
}

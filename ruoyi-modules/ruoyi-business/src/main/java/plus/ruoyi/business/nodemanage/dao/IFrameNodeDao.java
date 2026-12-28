package plus.ruoyi.business.nodemanage.dao;

import plus.ruoyi.business.nodemanage.domain.FrameNode;
import plus.ruoyi.business.nodemanage.domain.bo.FrameNodeBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 节点登记数据访问接口
 *
 */
public interface IFrameNodeDao extends IBaseDao<FrameNode> {

    /**
     * 构建节点查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    PlusLambdaQuery<FrameNode> buildQueryWrapper(FrameNodeBo bo);

    /**
     * 按节点编码查（心跳上报时编码优先）
     *
     * @param nodeCode 节点编码
     * @return 节点或 null
     */
    FrameNode getByCode(String nodeCode);

    /**
     * 按节点名称查（首次注册时编码为空，用名称匹配）
     *
     * @param nodeName 节点名称
     * @return 节点或 null
     */
    FrameNode getByName(String nodeName);

    /**
     * 统计某分组下的节点数（分组删除前校验）
     *
     * @param groupId 分组ID
     * @return 节点数
     */
    Long countByGroup(Long groupId);

    /**
     * 查询启用中的节点（过载判定只判启用节点）
     *
     * @return 节点列表
     */
    List<FrameNode> listEnabled();
}

package plus.ruoyi.business.nodemanage.dao;

import plus.ruoyi.business.nodemanage.domain.NodeGuardPolicy;
import plus.ruoyi.business.nodemanage.domain.bo.NodeGuardPolicyBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 过载保护策略数据访问接口
 *
 */
public interface INodeGuardPolicyDao extends IBaseDao<NodeGuardPolicy> {

    /**
     * 构建策略查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    PlusLambdaQuery<NodeGuardPolicy> buildQueryWrapper(NodeGuardPolicyBo bo);

    /**
     * 查询全部启用策略（判定时在内存里按层级挑，避免三次全表查）
     *
     * @return 策略列表
     */
    List<NodeGuardPolicy> listEnabled();
}

package plus.ruoyi.business.nodemanage.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.nodemanage.dao.INodeGuardPolicyDao;
import plus.ruoyi.business.nodemanage.domain.NodeGuardPolicy;
import plus.ruoyi.business.nodemanage.domain.bo.NodeGuardPolicyBo;
import plus.ruoyi.business.nodemanage.mapper.NodeGuardPolicyMapper;
import plus.ruoyi.common.core.dict.DictEnableStatus;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 过载保护策略数据访问实现
 *
 */
@Repository
public class NodeGuardPolicyDaoImpl extends BaseDaoImpl<NodeGuardPolicyMapper, NodeGuardPolicy>
    implements INodeGuardPolicyDao {

    @Override
    public PlusLambdaQuery<NodeGuardPolicy> buildQueryWrapper(NodeGuardPolicyBo bo) {
        PlusLambdaQuery<NodeGuardPolicy> lqw = PlusLambdaQuery.of();
        lqw.like(NodeGuardPolicy::getPolicyName, bo.getPolicyName());
        // 策略按节点关联，没有生效范围维度，查询条件只有策略名称与启用状态
        lqw.eq(NodeGuardPolicy::getStatus, bo.getStatus());

        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.like(NodeGuardPolicy::getPolicyName, searchValue);
        }
        lqw.orderByDesc(NodeGuardPolicy::getCreateTime);
        return lqw;
    }

    @Override
    public List<NodeGuardPolicy> listEnabled() {
        PlusLambdaQuery<NodeGuardPolicy> lqw = PlusLambdaQuery.of();
        lqw.eq(NodeGuardPolicy::getStatus, DictEnableStatus.ENABLE.getValue());
        lqw.orderByDesc(NodeGuardPolicy::getUpdateTime);
        return list(lqw);
    }
}

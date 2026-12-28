package plus.ruoyi.business.nodemanage.dao.impl;

import cn.hutool.core.collection.CollUtil;
import org.springframework.stereotype.Repository;
import plus.ruoyi.business.nodemanage.dao.IFrameNodeDao;
import plus.ruoyi.business.nodemanage.domain.FrameNode;
import plus.ruoyi.business.nodemanage.domain.bo.FrameNodeBo;
import plus.ruoyi.business.nodemanage.enums.NodeRunStatusEnum;
import plus.ruoyi.business.nodemanage.mapper.FrameNodeMapper;
import plus.ruoyi.common.core.dict.DictEnableStatus;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 节点登记数据访问实现
 * <p>
 * 注意：PlusLambdaQuery.of() 必须赋给带类型的局部变量再链式追加条件。
 * 直接写 list(PlusLambdaQuery.of().eq(FrameNode::getX, v)) 会被推断成 PlusLambdaQuery&lt;Object&gt;，
 * 编译不过（SFunction 的接收者类型对不上）。
 *
 */
@Repository
public class FrameNodeDaoImpl extends BaseDaoImpl<FrameNodeMapper, FrameNode> implements IFrameNodeDao {

    @Override
    public PlusLambdaQuery<FrameNode> buildQueryWrapper(FrameNodeBo bo) {
        PlusLambdaQuery<FrameNode> lqw = PlusLambdaQuery.of();
        lqw.like(FrameNode::getNodeName, bo.getNodeName());
        lqw.eq(FrameNode::getEnableStatus, bo.getEnableStatus());
        lqw.eq(FrameNode::getRunStatus, bo.getRunStatus());
        lqw.eq(FrameNode::getGroupId, bo.getGroupId());
        lqw.in(!CollUtil.isEmpty(bo.getGroupIds()), FrameNode::getGroupId, bo.getGroupIds());
        // 主机IP 支持单独模糊查询：原来只藏在 searchValue 的 or 分支里，单独填不生效
        lqw.like(StringUtils.isNotBlank(bo.getHostIp()), FrameNode::getHostIp, bo.getHostIp());

        // 过载保护策略筛选：「未绑定」用 unboundOnly 表达，与 guardPolicyId 同时传时以 unboundOnly 为准，
        // 避免出现「等于某策略且为空」这种永远查不到的互斥组合
        if (Boolean.TRUE.equals(bo.getUnboundOnly())) {
            lqw.isNull(FrameNode::getGuardPolicyId);
        } else {
            lqw.eq(FrameNode::getGuardPolicyId, bo.getGuardPolicyId());
        }

        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .like(FrameNode::getNodeCode, searchValue)
                .or().like(FrameNode::getNodeName, searchValue)
                .or().like(FrameNode::getHostIp, searchValue)
            );
        }
        lqw.orderByAsc(FrameNode::getNodeCode);
        return lqw;
    }

    @Override
    public FrameNode getByCode(String nodeCode) {
        PlusLambdaQuery<FrameNode> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameNode::getNodeCode, nodeCode);
        return getOne(lqw);
    }

    @Override
    public FrameNode getByName(String nodeName) {
        PlusLambdaQuery<FrameNode> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameNode::getNodeName, nodeName);
        return getOne(lqw);
    }

    @Override
    public Long countByGroup(Long groupId) {
        PlusLambdaQuery<FrameNode> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameNode::getGroupId, groupId);
        return count(lqw);
    }

    @Override
    public List<FrameNode> listEnabled() {
        PlusLambdaQuery<FrameNode> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameNode::getEnableStatus, DictEnableStatus.ENABLE.getValue());
        lqw.orderByAsc(FrameNode::getNodeCode);
        return list(lqw);
    }
}

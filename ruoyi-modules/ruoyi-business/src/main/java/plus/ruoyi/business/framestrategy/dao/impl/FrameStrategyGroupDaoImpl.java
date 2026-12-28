package plus.ruoyi.business.framestrategy.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.framestrategy.dao.IFrameStrategyGroupDao;
import plus.ruoyi.business.framestrategy.domain.FrameStrategyGroup;
import plus.ruoyi.business.framestrategy.mapper.FrameStrategyGroupMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;

/**
 * 抽帧策略-分组关联数据访问实现
 * <p>
 * 注意：PlusLambdaQuery 必须先声明带实体类型的变量再逐条追加条件。
 * 直接写 {@code list(PlusLambdaQuery.of().eq(...))} 会让泛型推断成 Object，方法引用对不上而编译失败。
 *
 */
@Repository
public class FrameStrategyGroupDaoImpl extends BaseDaoImpl<FrameStrategyGroupMapper, FrameStrategyGroup>
    implements IFrameStrategyGroupDao {

    @Override
    public List<FrameStrategyGroup> listByStrategyId(Long strategyId) {
        PlusLambdaQuery<FrameStrategyGroup> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameStrategyGroup::getStrategyId, strategyId);
        return list(lqw);
    }

    @Override
    public List<FrameStrategyGroup> listByGroupIds(Collection<Long> groupIds) {
        if (groupIds == null || groupIds.isEmpty()) {
            return List.of();
        }
        PlusLambdaQuery<FrameStrategyGroup> lqw = PlusLambdaQuery.of();
        lqw.in(FrameStrategyGroup::getGroupId, groupIds);
        return list(lqw);
    }

    @Override
    public int deleteByStrategyId(Long strategyId) {
        // 物理删除：关联行只是「谁覆盖了哪个分组」的当前事实，没有历史价值；
        // 逻辑删会让 uk_group(group_id, is_deleted) 在第二次分配时撞唯一键。
        PlusLambdaQuery<FrameStrategyGroup> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameStrategyGroup::getStrategyId, strategyId);
        return baseMapper.delete(lqw);
    }

    @Override
    public List<FrameStrategyGroup> listAllRelations() {
        return listAll();
    }
}

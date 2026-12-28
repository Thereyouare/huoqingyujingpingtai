package plus.ruoyi.business.framestrategy.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.framestrategy.dao.IFrameStrategyDao;
import plus.ruoyi.business.framestrategy.domain.FrameStrategy;
import plus.ruoyi.business.framestrategy.domain.bo.FrameStrategyBo;
import plus.ruoyi.business.framestrategy.mapper.FrameStrategyMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 抽帧策略数据访问实现
 *
 */
@Repository
public class FrameStrategyDaoImpl extends BaseDaoImpl<FrameStrategyMapper, FrameStrategy> implements IFrameStrategyDao {

    @Override
    public PlusLambdaQuery<FrameStrategy> buildQueryWrapper(FrameStrategyBo bo) {
        PlusLambdaQuery<FrameStrategy> lqw = PlusLambdaQuery.of();
        lqw.ne(FrameStrategy::getIsGlobal, 1);
        lqw.like(FrameStrategy::getStrategyName, bo.getStrategyName());
        lqw.like(FrameStrategy::getGroupNames, bo.getGroupName());
        lqw.like(FrameStrategy::getAlgoIds, bo.getAlgoId());
        lqw.eq(FrameStrategy::getStatus, bo.getStatus());

        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .like(FrameStrategy::getStrategyName, searchValue)
                .or().like(FrameStrategy::getGroupNames, searchValue)
                .or().like(FrameStrategy::getAlgos, searchValue)
            );
        }
        lqw.orderByAsc(FrameStrategy::getId);
        return lqw;
    }

    @Override
    public List<FrameStrategy> listEffective() {
        PlusLambdaQuery<FrameStrategy> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameStrategy::getStatus, 1);
        lqw.orderByAsc(FrameStrategy::getId);
        return list(lqw);
    }

    @Override
    public boolean existsByName(String strategyName, Long excludeId) {
        PlusLambdaQuery<FrameStrategy> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameStrategy::getStrategyName, strategyName);
        if (excludeId != null) {
            lqw.ne(FrameStrategy::getId, excludeId);
        }
        return exists(lqw);
    }

    @Override
    public long countDevicesByStrategy(Long strategyId) {
        Long count = baseMapper.countDevicesByStrategy(strategyId);
        return count == null ? 0L : count;
    }

    @Override
    public List<FrameStrategy> listByStrategyIds(List<Long> strategyIds) {
        if (strategyIds == null || strategyIds.isEmpty()) {
            return List.of();
        }
        PlusLambdaQuery<FrameStrategy> lqw = PlusLambdaQuery.of();
        lqw.in(FrameStrategy::getId, strategyIds);
        return list(lqw);
    }

    @Override
    public long countByAlgoId(Long algoId) {
        Long count = baseMapper.countByAlgoId(algoId);
        return count == null ? 0L : count;
    }
}

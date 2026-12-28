package plus.ruoyi.business.algorithmgateway.dao.impl;

import cn.hutool.core.collection.CollUtil;
import org.springframework.stereotype.Repository;
import plus.ruoyi.business.algorithmgateway.dao.IAiOutputDao;
import plus.ruoyi.business.algorithmgateway.domain.AiOutput;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiOutputBo;
import plus.ruoyi.business.algorithmgateway.mapper.AiOutputMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;

/**
 * 算法输出字段读取规则数据访问实现
 *
 */
@Repository
public class AiOutputDaoImpl extends BaseDaoImpl<AiOutputMapper, AiOutput> implements IAiOutputDao {

    /**
     * 构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    @Override
    public PlusLambdaQuery<AiOutput> buildQueryWrapper(AiOutputBo bo) {
        PlusLambdaQuery<AiOutput> lqw = PlusLambdaQuery.of();
        lqw.eq(AiOutput::getConfigId, bo.getConfigId());
        lqw.eq(AiOutput::getSlot, bo.getSlot());
        lqw.orderByAsc(AiOutput::getSortNo);
        lqw.orderByAsc(AiOutput::getId);
        return lqw;
    }

    /**
     * 按算法配置ID查询全部输出规则
     *
     * @param configId 算法配置ID
     * @return 输出规则列表
     */
    @Override
    public List<AiOutput> listByConfigId(Long configId) {
        if (configId == null) {
            return List.of();
        }
        PlusLambdaQuery<AiOutput> lqw = PlusLambdaQuery.of();
        lqw.eq(AiOutput::getConfigId, configId);
        lqw.orderByAsc(AiOutput::getSortNo);
        lqw.orderByAsc(AiOutput::getId);
        return list(lqw);
    }

    /**
     * 批量查询多个算法配置的输出规则
     *
     * @param configIds 算法配置ID集合
     * @return 输出规则列表
     */
    @Override
    public List<AiOutput> listByConfigIds(Collection<Long> configIds) {
        if (CollUtil.isEmpty(configIds)) {
            return List.of();
        }
        PlusLambdaQuery<AiOutput> lqw = PlusLambdaQuery.of();
        lqw.in(AiOutput::getConfigId, configIds);
        lqw.orderByAsc(AiOutput::getConfigId);
        lqw.orderByAsc(AiOutput::getSortNo);
        return list(lqw);
    }
}

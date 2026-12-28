package plus.ruoyi.business.algorithmgateway.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.algorithmgateway.dao.IAiOutputSampleDao;
import plus.ruoyi.business.algorithmgateway.domain.AiOutputSample;
import plus.ruoyi.business.algorithmgateway.mapper.AiOutputSampleMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

/**
 * 算法出参样例数据访问实现
 */
@Repository
public class AiOutputSampleDaoImpl extends BaseDaoImpl<AiOutputSampleMapper, AiOutputSample>
    implements IAiOutputSampleDao {

    /**
     * 构建查询条件
     *
     * @param configId 算法配置ID
     * @return 查询条件
     */
    @Override
    public PlusLambdaQuery<AiOutputSample> buildQueryWrapper(Long configId) {
        PlusLambdaQuery<AiOutputSample> lqw = PlusLambdaQuery.of();
        lqw.eq(AiOutputSample::getConfigId, configId);
        return lqw;
    }

    /**
     * 按算法配置ID查出参样例
     * <p>
     * config_id 上有唯一约束，正常只会有一行；用 getOne 而不是 list，能尽早暴露脏数据。
     *
     * @param configId 算法配置ID
     * @return 样例行
     */
    @Override
    public AiOutputSample getByConfigId(Long configId) {
        if (configId == null) {
            return null;
        }
        return getOne(buildQueryWrapper(configId), false);
    }

    /**
     * 按算法配置ID逻辑删除样例
     *
     * @param configId 算法配置ID
     * @return 影响行数
     */
    @Override
    public int deleteByConfigId(Long configId) {
        if (configId == null) {
            return 0;
        }
        return delete(buildQueryWrapper(configId));
    }
}

package plus.ruoyi.business.algorithmgateway.dao;

import plus.ruoyi.business.algorithmgateway.domain.AiOutputSample;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

/**
 * 算法出参样例数据访问接口
 */
public interface IAiOutputSampleDao extends IBaseDao<AiOutputSample> {

    /**
     * 构建出参样例查询条件
     *
     * @param configId 算法配置ID
     * @return 查询条件
     */
    PlusLambdaQuery<AiOutputSample> buildQueryWrapper(Long configId);

    /**
     * 按算法配置ID查出参样例
     *
     * @param configId 算法配置ID
     * @return 样例行，无数据返回 null
     */
    AiOutputSample getByConfigId(Long configId);

    /**
     * 按算法配置ID删除样例（逻辑删除）
     *
     * @param configId 算法配置ID
     * @return 影响行数
     */
    int deleteByConfigId(Long configId);
}

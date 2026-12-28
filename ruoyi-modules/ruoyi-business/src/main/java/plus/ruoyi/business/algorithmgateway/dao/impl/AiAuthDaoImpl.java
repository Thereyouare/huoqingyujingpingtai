package plus.ruoyi.business.algorithmgateway.dao.impl;

import cn.hutool.core.collection.CollUtil;
import org.springframework.stereotype.Repository;
import plus.ruoyi.business.algorithmgateway.dao.IAiAuthDao;
import plus.ruoyi.business.algorithmgateway.domain.AiAuth;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiAuthBo;
import plus.ruoyi.business.algorithmgateway.mapper.AiAuthMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;

/**
 * 算法鉴权与传输数据访问实现
 *
 */
@Repository
public class AiAuthDaoImpl extends BaseDaoImpl<AiAuthMapper, AiAuth> implements IAiAuthDao {

    /**
     * 构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    @Override
    public PlusLambdaQuery<AiAuth> buildQueryWrapper(AiAuthBo bo) {
        PlusLambdaQuery<AiAuth> lqw = PlusLambdaQuery.of();
        lqw.eq(AiAuth::getConfigId, bo.getConfigId());
        lqw.eq(AiAuth::getHttpMethod, bo.getHttpMethod());
        lqw.eq(AiAuth::getAuthType, bo.getAuthType());
        return lqw;
    }

    /**
     * 按算法配置ID查询鉴权配置
     *
     * @param configId 算法配置ID
     * @return 鉴权配置，无数据返回 null
     */
    @Override
    public AiAuth getByConfigId(Long configId) {
        if (configId == null) {
            return null;
        }
        PlusLambdaQuery<AiAuth> lqw = PlusLambdaQuery.of();
        lqw.eq(AiAuth::getConfigId, configId);
        List<AiAuth> list = list(lqw);
        return CollUtil.isEmpty(list) ? null : list.get(0);
    }

    /**
     * 批量查询多个算法配置的鉴权配置
     *
     * @param configIds 算法配置ID集合
     * @return 鉴权配置列表
     */
    @Override
    public List<AiAuth> listByConfigIds(Collection<Long> configIds) {
        if (CollUtil.isEmpty(configIds)) {
            return List.of();
        }
        PlusLambdaQuery<AiAuth> lqw = PlusLambdaQuery.of();
        lqw.in(AiAuth::getConfigId, configIds);
        return list(lqw);
    }
}

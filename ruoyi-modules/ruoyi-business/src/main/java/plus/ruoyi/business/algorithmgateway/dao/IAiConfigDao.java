package plus.ruoyi.business.algorithmgateway.dao;

import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiConfigBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

/**
 * AI接口配置 DAO接口
 *
 */
public interface IAiConfigDao extends IBaseDao<AiConfig> {

    /**
     * 根据业务对象构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    PlusLambdaQuery<AiConfig> buildQueryWrapper(AiConfigBo bo);
}

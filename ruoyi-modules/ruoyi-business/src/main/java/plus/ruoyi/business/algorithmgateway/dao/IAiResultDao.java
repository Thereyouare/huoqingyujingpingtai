package plus.ruoyi.business.algorithmgateway.dao;

import plus.ruoyi.business.algorithmgateway.domain.AiResult;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiResultBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

/**
 * 算法结果数据访问接口
 *
 */
public interface IAiResultDao extends IBaseDao<AiResult> {

    /**
     * 构建算法结果查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    PlusLambdaQuery<AiResult> buildQueryWrapper(AiResultBo bo);
}

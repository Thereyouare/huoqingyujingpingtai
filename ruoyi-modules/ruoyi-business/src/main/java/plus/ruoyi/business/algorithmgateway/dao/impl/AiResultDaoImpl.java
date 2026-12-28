package plus.ruoyi.business.algorithmgateway.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.algorithmgateway.dao.IAiResultDao;
import plus.ruoyi.business.algorithmgateway.domain.AiResult;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiResultBo;
import plus.ruoyi.business.algorithmgateway.mapper.AiResultMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

/**
 * 算法结果数据访问实现
 *
 */
@Repository
public class AiResultDaoImpl extends BaseDaoImpl<AiResultMapper, AiResult> implements IAiResultDao {

    /**
     * 构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    @Override
    public PlusLambdaQuery<AiResult> buildQueryWrapper(AiResultBo bo) {
        PlusLambdaQuery<AiResult> lqw = PlusLambdaQuery.of();

        // 精确匹配：所属算法、结果类型、状态
        lqw.eq(AiResult::getId, bo.getId());
        lqw.eq(AiResult::getAlgoId, bo.getAlgoId());
        lqw.eq(AiResult::getResultType, bo.getResultType());
        lqw.eq(AiResult::getStatus, bo.getStatus());

        // 关键词模糊：结果编码 / 结果名称 / 含义说明
        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .like(AiResult::getResultCode, searchValue)
                .or().like(AiResult::getResultName, searchValue)
                .or().like(AiResult::getMeaning, searchValue)
            );
        }
        return lqw;
    }
}

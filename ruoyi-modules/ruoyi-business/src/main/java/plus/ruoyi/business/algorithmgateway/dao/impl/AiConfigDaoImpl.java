package plus.ruoyi.business.algorithmgateway.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.algorithmgateway.dao.IAiConfigDao;
import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiConfigBo;
import plus.ruoyi.business.algorithmgateway.mapper.AiConfigMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Map;

/**
 * AI接口配置数据访问实现
 *
 */
@Repository
public class AiConfigDaoImpl extends BaseDaoImpl<AiConfigMapper, AiConfig> implements IAiConfigDao {

    /**
     * 构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    @Override
    public PlusLambdaQuery<AiConfig> buildQueryWrapper(AiConfigBo bo) {
        Map<String, Object> params = bo.getParams();
        PlusLambdaQuery<AiConfig> lqw = PlusLambdaQuery.of();

        // 精确匹配查询条件
        lqw.eq(AiConfig::getId, bo.getId());
        lqw.eq(AiConfig::getPlatform, bo.getPlatform());
        lqw.like(AiConfig::getConfigName, bo.getConfigName());
        lqw.eq(AiConfig::getApiUrl, bo.getApiUrl());
        lqw.eq(AiConfig::getAppId, bo.getAppId());
        lqw.eq(AiConfig::getRegion, bo.getRegion());
        lqw.eq(AiConfig::getStatus, bo.getStatus());
        lqw.between(AiConfig::getCreateTime, params.get("beginCreateTime"), params.get("endCreateTime"));

        // 模糊搜索（对非字符串字段使用 likeCast 确保跨数据库兼容）
        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .likeCast(AiConfig::getId, searchValue)              // Long 类型
                .or().like(AiConfig::getConfigName, searchValue)     // String 类型
                .or().like(AiConfig::getApiUrl, searchValue)         // String 类型
                .or().like(AiConfig::getAppId, searchValue)          // String 类型
                .or().like(AiConfig::getRegion, searchValue)         // String 类型
            );
        }
        return lqw;
    }
}

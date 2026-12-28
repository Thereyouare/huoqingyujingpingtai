package plus.ruoyi.business.algorithmgateway.dao;

import plus.ruoyi.business.algorithmgateway.domain.AiAuth;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiAuthBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;

/**
 * 算法鉴权与传输数据访问接口
 *
 */
public interface IAiAuthDao extends IBaseDao<AiAuth> {

    /**
     * 构建算法鉴权查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    PlusLambdaQuery<AiAuth> buildQueryWrapper(AiAuthBo bo);

    /**
     * 按算法配置ID查询鉴权配置
     * <p>
     * 一条配置只有一行鉴权；没有配置时返回 null，由调用方决定用默认值还是提示未配置。
     *
     * @param configId 算法配置ID
     * @return 鉴权配置，无数据返回 null
     */
    AiAuth getByConfigId(Long configId);

    /**
     * 批量查询多个算法配置的鉴权配置
     *
     * @param configIds 算法配置ID集合
     * @return 鉴权配置列表，无数据返回空列表
     */
    List<AiAuth> listByConfigIds(Collection<Long> configIds);
}

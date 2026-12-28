package plus.ruoyi.business.algorithmgateway.dao;

import plus.ruoyi.business.algorithmgateway.domain.AiOutput;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiOutputBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;

/**
 * 算法输出字段读取规则数据访问接口
 *
 */
public interface IAiOutputDao extends IBaseDao<AiOutput> {

    /**
     * 构建输出字段查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    PlusLambdaQuery<AiOutput> buildQueryWrapper(AiOutputBo bo);

    /**
     * 按算法配置ID查询全部输出规则（按排序号升序）
     *
     * @param configId 算法配置ID
     * @return 输出规则列表，无数据返回空列表
     */
    List<AiOutput> listByConfigId(Long configId);

    /**
     * 批量查询多个算法配置的输出规则
     *
     * @param configIds 算法配置ID集合
     * @return 输出规则列表，无数据返回空列表
     */
    List<AiOutput> listByConfigIds(Collection<Long> configIds);
}

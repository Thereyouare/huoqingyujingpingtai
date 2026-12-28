package plus.ruoyi.business.algorithmgateway.dao;

import plus.ruoyi.business.algorithmgateway.domain.AiParam;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiParamBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;

/**
 * 算法输入参数数据访问接口
 */
public interface IAiParamDao extends IBaseDao<AiParam> {

    /**
     * 构建算法输入参数查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    PlusLambdaQuery<AiParam> buildQueryWrapper(AiParamBo bo);

    /**
     * 按算法配置ID查询全部参数（按写入顺序升序）
     * <p>
     * 参数面板、快照组装、调试都从这里取，保证三处看到的是同一份数据、同一个顺序。
     *
     * @param configId 算法配置ID
     * @return 参数列表，无数据返回空列表
     */
    List<AiParam> listByConfigId(Long configId);

    /**
     * 批量查询多个算法配置的参数
     * <p>
     * 快照组装时需要一次取多份配置的参数，避免在循环里逐条查库。
     *
     * @param configIds 算法配置ID集合
     * @return 参数列表，无数据返回空列表
     */
    List<AiParam> listByConfigIds(Collection<Long> configIds);

    /**
     * 查询某配置某位置的参数树（平铺返回，按 parent_id + sort_no 排序）
     * <p>
     * 前端按 parentId 组树，所以这里不做树构建；排序按「父、子、同层次序」physical 顺序，
     * 保证同一父节点下的节点按界面提交次序排列。
     *
     * @param configId  算法配置ID
     * @param paramType 写入位置（1 body / 2 header / 3 query / 4 path / 5 form / 6 multipart / 7 cookie）
     * @return 平铺节点列表
     */
    List<AiParam> listTreeByConfigId(Long configId, String paramType);

    /**
     * 整树替换前物理删除某配置某位置下的全部节点
     * <p>
     * 参数树是配置数据，不做逻辑删除留痕；物理清空后唯一键不会与历史墓碑行冲突。
     *
     * @param configId  算法配置ID
     * @param paramType 写入位置
     * @return 影响行数
     */
    int deleteByConfigIdAndParamType(Long configId, String paramType);

    /**
     * 统计某算法配置下的参数条数
     *
     * @param configId 算法配置ID
     * @return 条数
     */
    long countByConfigId(Long configId);

    /**
     * 统计某算法配置下指定分类的参数条数
     *
     * @param configId      算法配置ID
     * @param paramCategory 参数分类
     * @return 条数
     */
    long countByCategory(Long configId, String paramCategory);
}

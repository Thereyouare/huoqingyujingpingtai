package plus.ruoyi.business.algorithmgateway.dao.impl;

import cn.hutool.core.collection.CollUtil;
import org.springframework.stereotype.Repository;
import plus.ruoyi.business.algorithmgateway.dao.IAiParamDao;
import plus.ruoyi.business.algorithmgateway.domain.AiParam;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiParamBo;
import plus.ruoyi.business.algorithmgateway.mapper.AiParamMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;

/**
 * 算法输入参数数据访问实现
 */
@Repository
public class AiParamDaoImpl extends BaseDaoImpl<AiParamMapper, AiParam> implements IAiParamDao {

    /**
     * 构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    @Override
    public PlusLambdaQuery<AiParam> buildQueryWrapper(AiParamBo bo) {
        PlusLambdaQuery<AiParam> lqw = PlusLambdaQuery.of();

        // 精确匹配：所属配置、分类、位置
        lqw.eq(AiParam::getConfigId, bo.getConfigId());
        lqw.eq(AiParam::getParamCategory, bo.getParamCategory());
        lqw.eq(AiParam::getParamType, bo.getParamType());

        // 关键词模糊：键名 / 中文名 / 变量名
        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .like(AiParam::getParamKey, searchValue)
                .or().like(AiParam::getParamName, searchValue)
                .or().like(AiParam::getVarName, searchValue)
            );
        }

        // 写入顺序是派生列，界面按它展示才能和执行顺序一致
        lqw.orderByAsc(AiParam::getSortNo);
        lqw.orderByAsc(AiParam::getId);
        return lqw;
    }

    /**
     * 按算法配置ID查询全部参数
     *
     * @param configId 算法配置ID
     * @return 参数列表
     */
    @Override
    public List<AiParam> listByConfigId(Long configId) {
        if (configId == null) {
            return List.of();
        }
        PlusLambdaQuery<AiParam> lqw = PlusLambdaQuery.of();
        lqw.eq(AiParam::getConfigId, configId);
        lqw.orderByAsc(AiParam::getSortNo);
        lqw.orderByAsc(AiParam::getId);
        return list(lqw);
    }

    /**
     * 批量查询多个算法配置的参数
     *
     * @param configIds 算法配置ID集合
     * @return 参数列表
     */
    @Override
    public List<AiParam> listByConfigIds(Collection<Long> configIds) {
        if (CollUtil.isEmpty(configIds)) {
            return List.of();
        }
        PlusLambdaQuery<AiParam> lqw = PlusLambdaQuery.of();
        lqw.in(AiParam::getConfigId, configIds);
        lqw.orderByAsc(AiParam::getConfigId);
        lqw.orderByAsc(AiParam::getSortNo);
        return list(lqw);
    }

    /**
     * 查询某配置某位置的参数树（平铺返回）
     * <p>
     * 先按 parent_id 再按 sort_no，同父子节点自然按提交次序排列；
     * node_level 作为兜底，防止历史数据 parent_id 为空时乱序。
     *
     * @param configId  算法配置ID
     * @param paramType 写入位置
     * @return 平铺节点列表
     */
    @Override
    public List<AiParam> listTreeByConfigId(Long configId, String paramType) {
        if (configId == null) {
            return List.of();
        }
        PlusLambdaQuery<AiParam> lqw = PlusLambdaQuery.of();
        lqw.eq(AiParam::getConfigId, configId);
        lqw.eq(AiParam::getParamType, StringUtils.blankToDefault(paramType, "1"));
        lqw.orderByAsc(AiParam::getParentId);
        lqw.orderByAsc(AiParam::getSortNo);
        lqw.orderByAsc(AiParam::getId);
        return list(lqw);
    }

    /**
     * 整树替换前清空指定算法配置、参数位置下的全部参数行（物理删除）
     * <p>
     * 参数树是配置数据，语义是「整表替换」，旧行不需要留痕；物理删除后
     * 唯一键 (config_id, param_type, param_key, is_deleted) 只会有 is_deleted=0
     * 一档，同一 param_key 反复保存也不会撞墓碑行。
     *
     * @param configId  算法配置ID
     * @param paramType 写入位置
     * @return 影响行数
     */
    @Override
    public int deleteByConfigIdAndParamType(Long configId, String paramType) {
        if (configId == null) {
            return 0;
        }
        String normalizedType = StringUtils.blankToDefault(paramType, "1");
        return baseMapper.deletePhysicalByConfigIdAndParamType(configId, normalizedType);
    }

    /**
     * 统计某算法配置下的参数条数
     *
     * @param configId 算法配置ID
     * @return 条数
     */
    @Override
    public long countByConfigId(Long configId) {
        if (configId == null) {
            return 0L;
        }
        PlusLambdaQuery<AiParam> lqw = PlusLambdaQuery.of();
        lqw.eq(AiParam::getConfigId, configId);
        Long count = count(lqw);
        return count == null ? 0L : count;
    }

    /**
     * 统计某算法配置下指定分类的参数条数
     *
     * @param configId      算法配置ID
     * @param paramCategory 参数分类
     * @return 条数
     */
    @Override
    public long countByCategory(Long configId, String paramCategory) {
        if (configId == null || StringUtils.isBlank(paramCategory)) {
            return 0L;
        }
        PlusLambdaQuery<AiParam> lqw = PlusLambdaQuery.of();
        lqw.eq(AiParam::getConfigId, configId);
        lqw.eq(AiParam::getParamCategory, paramCategory);
        Long count = count(lqw);
        return count == null ? 0L : count;
    }
}

package plus.ruoyi.business.duty.dao.impl;

import cn.hutool.core.collection.CollUtil;
import org.springframework.stereotype.Repository;
import plus.ruoyi.business.duty.dao.IDutyAreaGroupDao;
import plus.ruoyi.business.duty.domain.DutyAreaGroup;
import plus.ruoyi.business.duty.mapper.DutyAreaGroupMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;

/**
 * 值班区域设备分组关联数据访问实现
 *
 * @author panchuang
 */
@Repository
public class DutyAreaGroupDaoImpl extends BaseDaoImpl<DutyAreaGroupMapper, DutyAreaGroup> implements IDutyAreaGroupDao {

    /**
     * 查询多个区域的全部分组关联。
     *
     * @param areaIds 区域id集合
     * @return 关联列表
     */
    @Override
    public List<DutyAreaGroup> listByAreaIds(Collection<Long> areaIds) {
        if (CollUtil.isEmpty(areaIds)) {
            return List.of();
        }
        return list(PlusLambdaQuery.of(DutyAreaGroup.class)
            .in(DutyAreaGroup::getAreaId, areaIds));
    }

    /**
     * 查询单个区域的全部分组关联。
     *
     * @param areaId 区域id
     * @return 关联列表
     */
    @Override
    public List<DutyAreaGroup> listByAreaId(Long areaId) {
        return list(PlusLambdaQuery.of(DutyAreaGroup.class)
            .eq(DutyAreaGroup::getAreaId, areaId));
    }

    /**
     * 查询多个设备分组当前被哪些区域占用（排除指定区域）。
     *
     * @param groupIds      设备分组id集合
     * @param excludeAreaId 需要排除的区域id，允许为null
     * @return 占用记录列表
     */
    @Override
    public List<DutyAreaGroup> listByGroupIdsExcludeArea(Collection<Long> groupIds, Long excludeAreaId) {
        if (CollUtil.isEmpty(groupIds)) {
            return List.of();
        }
        PlusLambdaQuery<DutyAreaGroup> lqw = PlusLambdaQuery.of(DutyAreaGroup.class)
            .in(DutyAreaGroup::getGroupId, groupIds);
        if (excludeAreaId != null) {
            lqw.ne(DutyAreaGroup::getAreaId, excludeAreaId);
        }
        return list(lqw);
    }

    /**
     * 查询指定分组集合的全部关联。
     *
     * @param groupIds 设备分组id集合
     * @return 关联列表
     */
    @Override
    public List<DutyAreaGroup> listByGroupIds(Collection<Long> groupIds) {
        if (CollUtil.isEmpty(groupIds)) {
            return List.of();
        }
        return list(PlusLambdaQuery.of(DutyAreaGroup.class)
            .in(DutyAreaGroup::getGroupId, groupIds));
    }

    /**
     * 删除区域的全部分组关联。
     *
     * @param areaIds 区域id集合
     * @return 影响行数
     */
    @Override
    public int deleteByAreaIds(Collection<Long> areaIds) {
        if (CollUtil.isEmpty(areaIds)) {
            return 0;
        }
        return delete(PlusLambdaQuery.of(DutyAreaGroup.class)
            .in(DutyAreaGroup::getAreaId, areaIds));
    }
}

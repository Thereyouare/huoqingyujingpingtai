package plus.ruoyi.business.duty.dao;

import plus.ruoyi.business.duty.domain.DutyAreaGroup;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;

/**
 * 值班区域设备分组关联DAO接口
 *
 * @author panchuang
 */
public interface IDutyAreaGroupDao extends IBaseDao<DutyAreaGroup> {

    /**
     * 查询多个区域的全部分组关联。
     *
     * @param areaIds 区域id集合
     * @return 关联列表
     */
    List<DutyAreaGroup> listByAreaIds(Collection<Long> areaIds);

    /**
     * 查询单个区域的全部分组关联。
     *
     * @param areaId 区域id
     * @return 关联列表
     */
    List<DutyAreaGroup> listByAreaId(Long areaId);

    /**
     * 查询多个设备分组当前被哪些区域占用（排除指定区域）。
     *
     * @param groupIds  设备分组id集合
     * @param excludeAreaId 需要排除的区域id，允许为null
     * @return 占用记录列表
     */
    List<DutyAreaGroup> listByGroupIdsExcludeArea(Collection<Long> groupIds, Long excludeAreaId);

    /**
     * 查询指定分组集合的全部关联。
     *
     * @param groupIds 设备分组id集合
     * @return 关联列表
     */
    List<DutyAreaGroup> listByGroupIds(Collection<Long> groupIds);

    /**
     * 删除区域的全部分组关联。
     *
     * @param areaIds 区域id集合
     * @return 影响行数
     */
    int deleteByAreaIds(Collection<Long> areaIds);
}

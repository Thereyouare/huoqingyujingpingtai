package plus.ruoyi.business.duty.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.duty.dao.IDutyShiftDao;
import plus.ruoyi.business.duty.domain.DutyShift;
import plus.ruoyi.business.duty.domain.bo.DutyShiftBo;
import plus.ruoyi.business.duty.mapper.DutyShiftMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 值班班次数据访问实现
 *
 * @author panchuang
 */
@Repository
public class DutyShiftDaoImpl extends BaseDaoImpl<DutyShiftMapper, DutyShift> implements IDutyShiftDao {

    /**
     * 判断班次名称是否已经存在。
     *
     * @param shiftName 班次名称
     * @param excludeId 修改时需要排除的主键，新增时传null
     * @return 存在返回true，否则返回false
     */
    @Override
    public boolean existsByShiftName(String shiftName, Long excludeId) {
        PlusLambdaQuery<DutyShift> lqw = PlusLambdaQuery.of(DutyShift.class)
            .eq(DutyShift::getShiftName, shiftName);
        if (excludeId != null) {
            lqw.ne(DutyShift::getId, excludeId);
        }
        return exists(lqw);
    }

    /**
     * 构建班次查询条件。
     *
     * @param bo 查询参数
     * @return 班次查询条件
     */
    @Override
    public PlusLambdaQuery<DutyShift> buildQueryWrapper(DutyShiftBo bo) {
        PlusLambdaQuery<DutyShift> lqw = PlusLambdaQuery.of();
        lqw.eq(DutyShift::getId, bo.getId());
        lqw.like(DutyShift::getShiftName, bo.getShiftName());
        return lqw;
    }

    /**
     * 查询全部班次并按排序字段升序排列。
     *
     * @return 班次列表
     */
    @Override
    public List<DutyShift> listAllOrderBySort() {
        return list(PlusLambdaQuery.of(DutyShift.class)
            .orderByAsc(DutyShift::getSortOrder));
    }
}

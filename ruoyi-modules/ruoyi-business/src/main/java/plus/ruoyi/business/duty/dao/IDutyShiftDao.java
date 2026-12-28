package plus.ruoyi.business.duty.dao;

import plus.ruoyi.business.duty.domain.DutyShift;
import plus.ruoyi.business.duty.domain.bo.DutyShiftBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 值班班次DAO接口
 *
 * @author panchuang
 */
public interface IDutyShiftDao extends IBaseDao<DutyShift> {

    /**
     * 判断班次名称是否已经存在。
     *
     * @param shiftName 班次名称
     * @param excludeId 修改时需要排除的主键，新增时传null
     * @return 存在返回true，否则返回false
     */
    boolean existsByShiftName(String shiftName, Long excludeId);

    /**
     * 构建班次查询条件。
     *
     * @param bo 查询参数
     * @return 班次查询条件
     */
    PlusLambdaQuery<DutyShift> buildQueryWrapper(DutyShiftBo bo);

    /**
     * 查询全部班次并按排序字段升序排列。
     *
     * @return 班次列表
     */
    List<DutyShift> listAllOrderBySort();
}

package plus.ruoyi.business.duty.service;

import plus.ruoyi.business.duty.domain.bo.DutyShiftBo;
import plus.ruoyi.business.duty.domain.vo.DutyShiftVo;

import java.util.Collection;
import java.util.List;

/**
 * 值班班次服务接口
 *
 * @author panchuang
 */
public interface IDutyShiftService {

    /**
     * 查询全部班次（按显示排序升序）。
     *
     * @return 班次列表
     */
    List<DutyShiftVo> list();

    /**
     * 新增班次。
     *
     * @param bo 班次信息
     * @return 新增班次主键，名称重复时返回业务错误
     */
    Long add(DutyShiftBo bo);

    /**
     * 修改班次。
     *
     * @param bo 班次信息，主键不能为空
     * @return 修改状态，班次不存在或名称重复时返回业务错误
     */
    int update(DutyShiftBo bo);

    /**
     * 批量删除班次，已有排班引用的班次不允许删除。
     *
     * @param ids 班次主键集合
     * @return 影响行数
     */
    int batchDelete(Collection<Long> ids);
}

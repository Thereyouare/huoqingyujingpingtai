package plus.ruoyi.business.duty.dao;

import plus.ruoyi.business.duty.domain.DutySchedule;
import plus.ruoyi.business.duty.domain.bo.DutyScheduleBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/**
 * 值班排班DAO接口
 *
 * @author panchuang
 */
public interface IDutyScheduleDao extends IBaseDao<DutySchedule> {

    /**
     * 构建排班查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 排班查询条件
     */
    PlusLambdaQuery<DutySchedule> buildQueryWrapper(DutyScheduleBo bo);

    /**
     * 查询日期范围内的排班。
     *
     * @param startDate 开始日期(含)
     * @param endDate   结束日期(含)
     * @param areaId    值班区域id，允许为null表示全部区域
     * @return 排班列表
     */
    List<DutySchedule> listByDateRange(LocalDate startDate, LocalDate endDate, Long areaId);

    /**
     * 查询某日期的全部排班（冲突检测用）。
     *
     * @param dutyDate 值班日期
     * @return 排班列表
     */
    List<DutySchedule> listByDate(LocalDate dutyDate);

    /**
     * 查询某日期某区域某班次的排班（upsert 定位用）。
     *
     * @param areaId   值班区域id
     * @param shiftId  班次id
     * @param dutyDate 值班日期
     * @return 排班记录，不存在时返回null
     */
    DutySchedule getByAreaShiftDate(Long areaId, Long shiftId, LocalDate dutyDate);

    /**
     * 查询引用了指定班次集合的排班。
     *
     * @param shiftIds 班次id集合
     * @return 排班列表
     */
    List<DutySchedule> listByShiftIds(Collection<Long> shiftIds);
}

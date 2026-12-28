package plus.ruoyi.business.duty.dao.impl;

import cn.hutool.core.collection.CollUtil;
import org.springframework.stereotype.Repository;
import plus.ruoyi.business.duty.dao.IDutyScheduleDao;
import plus.ruoyi.business.duty.domain.DutySchedule;
import plus.ruoyi.business.duty.domain.bo.DutyScheduleBo;
import plus.ruoyi.business.duty.mapper.DutyScheduleMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/**
 * 值班排班数据访问实现
 *
 * @author panchuang
 */
@Repository
public class DutyScheduleDaoImpl extends BaseDaoImpl<DutyScheduleMapper, DutySchedule> implements IDutyScheduleDao {

    /**
     * 构建排班查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 排班查询条件
     */
    @Override
    public PlusLambdaQuery<DutySchedule> buildQueryWrapper(DutyScheduleBo bo) {
        PlusLambdaQuery<DutySchedule> lqw = PlusLambdaQuery.of();
        lqw.eq(DutySchedule::getId, bo.getId());
        lqw.eq(DutySchedule::getAreaId, bo.getAreaId());
        lqw.eq(DutySchedule::getShiftId, bo.getShiftId());
        lqw.eq(DutySchedule::getDutyDate, bo.getDutyDate());
        lqw.eq(DutySchedule::getPrimaryUserId, bo.getPrimaryUserId());
        lqw.eq(DutySchedule::getBackupUserId, bo.getBackupUserId());
        return lqw;
    }

    /**
     * 查询日期范围内的排班。
     *
     * @param startDate 开始日期(含)
     * @param endDate   结束日期(含)
     * @param areaId    值班区域id，允许为null表示全部区域
     * @return 排班列表
     */
    @Override
    public List<DutySchedule> listByDateRange(LocalDate startDate, LocalDate endDate, Long areaId) {
        PlusLambdaQuery<DutySchedule> lqw = PlusLambdaQuery.of(DutySchedule.class)
            .ge(DutySchedule::getDutyDate, startDate)
            .le(DutySchedule::getDutyDate, endDate);
        if (areaId != null) {
            lqw.eq(DutySchedule::getAreaId, areaId);
        }
        return list(lqw);
    }

    /**
     * 查询某日期的全部排班（冲突检测用）。
     *
     * @param dutyDate 值班日期
     * @return 排班列表
     */
    @Override
    public List<DutySchedule> listByDate(LocalDate dutyDate) {
        return list(PlusLambdaQuery.of(DutySchedule.class)
            .eq(DutySchedule::getDutyDate, dutyDate));
    }

    /**
     * 查询某日期某区域某班次的排班（upsert 定位用）。
     *
     * @param areaId   值班区域id
     * @param shiftId  班次id
     * @param dutyDate 值班日期
     * @return 排班记录，不存在时返回null
     */
    @Override
    public DutySchedule getByAreaShiftDate(Long areaId, Long shiftId, LocalDate dutyDate) {
        return list(PlusLambdaQuery.of(DutySchedule.class)
            .eq(DutySchedule::getAreaId, areaId)
            .eq(DutySchedule::getShiftId, shiftId)
            .eq(DutySchedule::getDutyDate, dutyDate)).stream()
            .findFirst()
            .orElse(null);
    }

    /**
     * 查询引用了指定班次集合的排班。
     *
     * @param shiftIds 班次id集合
     * @return 排班列表
     */
    @Override
    public List<DutySchedule> listByShiftIds(Collection<Long> shiftIds) {
        if (CollUtil.isEmpty(shiftIds)) {
            return List.of();
        }
        return list(PlusLambdaQuery.of(DutySchedule.class)
            .in(DutySchedule::getShiftId, shiftIds));
    }
}

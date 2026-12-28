package plus.ruoyi.business.duty.dao.impl;

import cn.hutool.core.collection.CollUtil;
import org.springframework.stereotype.Repository;
import plus.ruoyi.business.duty.dao.IDutyHandoverDao;
import plus.ruoyi.business.duty.domain.DutyHandover;
import plus.ruoyi.business.duty.mapper.DutyHandoverMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;

/**
 * 交接班记录数据访问实现
 *
 * @author panchuang
 */
@Repository
public class DutyHandoverDaoImpl extends BaseDaoImpl<DutyHandoverMapper, DutyHandover> implements IDutyHandoverDao {

    /**
     * 查询多个排班的交接记录。
     *
     * @param scheduleIds 排班id集合
     * @return 交接记录列表（交接时间倒序）
     */
    @Override
    public List<DutyHandover> listByScheduleIds(Collection<Long> scheduleIds) {
        if (CollUtil.isEmpty(scheduleIds)) {
            return List.of();
        }
        return list(PlusLambdaQuery.of(DutyHandover.class)
            .in(DutyHandover::getScheduleId, scheduleIds)
            .orderByDesc(DutyHandover::getCreateTime));
    }

    /**
     * 查询单个排班的交接记录。
     *
     * @param scheduleId 排班id
     * @return 交接记录列表（交接时间倒序）
     */
    @Override
    public List<DutyHandover> listByScheduleId(Long scheduleId) {
        if (scheduleId == null) {
            return List.of();
        }
        return list(PlusLambdaQuery.of(DutyHandover.class)
            .eq(DutyHandover::getScheduleId, scheduleId)
            .orderByDesc(DutyHandover::getCreateTime));
    }
}

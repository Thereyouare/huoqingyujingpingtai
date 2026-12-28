package plus.ruoyi.business.duty.dao;

import plus.ruoyi.business.duty.domain.DutyHandover;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;

import java.util.Collection;
import java.util.List;

/**
 * 交接班记录DAO接口
 *
 * @author panchuang
 */
public interface IDutyHandoverDao extends IBaseDao<DutyHandover> {

    /**
     * 查询多个排班的交接记录。
     *
     * @param scheduleIds 排班id集合
     * @return 交接记录列表（交接时间倒序）
     */
    List<DutyHandover> listByScheduleIds(Collection<Long> scheduleIds);

    /**
     * 查询单个排班的交接记录。
     *
     * @param scheduleId 排班id
     * @return 交接记录列表（交接时间倒序）
     */
    List<DutyHandover> listByScheduleId(Long scheduleId);
}

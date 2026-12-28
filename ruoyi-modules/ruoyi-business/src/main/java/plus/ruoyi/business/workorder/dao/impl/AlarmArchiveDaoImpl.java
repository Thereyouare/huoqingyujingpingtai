package plus.ruoyi.business.workorder.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.workorder.dao.IAlarmArchiveDao;
import plus.ruoyi.business.workorder.domain.AlarmArchive;
import plus.ruoyi.business.workorder.domain.bo.AlarmArchiveBo;
import plus.ruoyi.business.workorder.mapper.AlarmArchiveMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Map;

/**
 * 告警归档数据访问实现
 *
 */
@Repository
public class AlarmArchiveDaoImpl extends BaseDaoImpl<AlarmArchiveMapper, AlarmArchive> implements IAlarmArchiveDao {

    /**
     * 构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    @Override
    public PlusLambdaQuery<AlarmArchive> buildQueryWrapper(AlarmArchiveBo bo) {
        Map<String, Object> params = bo.getParams();
        PlusLambdaQuery<AlarmArchive> lqw = PlusLambdaQuery.of();

        lqw.eq(AlarmArchive::getId, bo.getId());
        lqw.like(AlarmArchive::getTicketNo, bo.getTicketNo());
        lqw.like(AlarmArchive::getChannelName, bo.getChannelName());
        lqw.eq(AlarmArchive::getGroupId, bo.getGroupId());
        lqw.eq(AlarmArchive::getLevel, bo.getLevel());
        lqw.eq(AlarmArchive::getArchiveType, bo.getArchiveType());
        lqw.eq(AlarmArchive::getAlgo, bo.getAlgo());
        lqw.between(AlarmArchive::getAlarmTime, bo.getBeginTime(), bo.getEndTime());
        lqw.orderByDesc(AlarmArchive::getArchiveTime);
        return lqw;
    }

    /**
     * 按告警ID判断是否已归档
     *
     * @param ticketId 告警ID
     * @return 已归档返回 true
     */
    @Override
    public boolean existsByTicketId(Long ticketId) {
        if (ticketId == null) {
            return false;
        }
        PlusLambdaQuery<AlarmArchive> lqw = PlusLambdaQuery.of();
        lqw.eq(AlarmArchive::getTicketId, ticketId);
        return this.exists(lqw);
    }
}

package plus.ruoyi.business.workorder.dao;

import plus.ruoyi.business.workorder.domain.AlarmArchive;
import plus.ruoyi.business.workorder.domain.bo.AlarmArchiveBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

/**
 * 告警归档 DAO接口
 *
 */
public interface IAlarmArchiveDao extends IBaseDao<AlarmArchive> {

    /**
     * 根据业务对象构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    PlusLambdaQuery<AlarmArchive> buildQueryWrapper(AlarmArchiveBo bo);

    /**
     * 按告警ID判断是否已归档
     * <p>
     * 归档是幂等操作：同一张告警重复触发归档（例如重复点关闭）时直接跳过，
     * 靠 ticket_id 唯一索引 + 这里的预检查双保险。
     *
     * @param ticketId 告警ID
     * @return 已归档返回 true
     */
    boolean existsByTicketId(Long ticketId);
}

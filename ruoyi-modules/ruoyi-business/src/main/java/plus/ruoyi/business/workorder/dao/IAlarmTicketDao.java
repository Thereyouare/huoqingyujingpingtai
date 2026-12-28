package plus.ruoyi.business.workorder.dao;

import plus.ruoyi.business.workorder.domain.AlarmTicket;
import plus.ruoyi.business.workorder.domain.bo.AlarmTicketBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

/**
 * 告警工单 DAO接口
 *
 */
public interface IAlarmTicketDao extends IBaseDao<AlarmTicket> {

    /**
     * 根据业务对象构建查询条件
     */
    PlusLambdaQuery<AlarmTicket> buildQueryWrapper(AlarmTicketBo bo);
}

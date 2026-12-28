package plus.ruoyi.business.workorder.dao;

import plus.ruoyi.business.workorder.domain.TicketDisposal;
import plus.ruoyi.business.workorder.domain.bo.TicketDisposalBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

/**
 * 工单处置记录 DAO接口
 *
 */
public interface ITicketDisposalDao extends IBaseDao<TicketDisposal> {

    /**
     * 根据业务对象构建查询条件
     */
    PlusLambdaQuery<TicketDisposal> buildQueryWrapper(TicketDisposalBo bo);
}

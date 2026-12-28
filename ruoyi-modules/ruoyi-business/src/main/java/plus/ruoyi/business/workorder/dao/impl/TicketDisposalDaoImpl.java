package plus.ruoyi.business.workorder.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.workorder.dao.ITicketDisposalDao;
import plus.ruoyi.business.workorder.domain.TicketDisposal;
import plus.ruoyi.business.workorder.domain.bo.TicketDisposalBo;
import plus.ruoyi.business.workorder.mapper.TicketDisposalMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

/**
 * 工单处置记录数据访问实现
 *
 */
@Repository
public class TicketDisposalDaoImpl extends BaseDaoImpl<TicketDisposalMapper, TicketDisposal> implements ITicketDisposalDao {

    /**
     * 构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    @Override
    public PlusLambdaQuery<TicketDisposal> buildQueryWrapper(TicketDisposalBo bo) {
        PlusLambdaQuery<TicketDisposal> lqw = PlusLambdaQuery.of();

        lqw.eq(TicketDisposal::getWorkOrderId, bo.getWorkOrderId());
        lqw.like(TicketDisposal::getHandlerUserName, bo.getHandlerUserName());
        lqw.orderByDesc(TicketDisposal::getId);

        return lqw;
    }
}

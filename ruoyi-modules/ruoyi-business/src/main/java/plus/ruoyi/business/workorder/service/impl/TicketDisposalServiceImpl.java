package plus.ruoyi.business.workorder.service.impl;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.workorder.dao.ITicketDisposalDao;
import plus.ruoyi.business.workorder.domain.TicketDisposal;
import plus.ruoyi.business.workorder.domain.bo.TicketDisposalBo;
import plus.ruoyi.business.workorder.domain.vo.TicketDisposalVo;
import plus.ruoyi.business.workorder.service.ITicketDisposalService;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 工单处置记录服务实现
 * <p>
 * 处置记录是「现场怎么处理的」这一层信息的载体：到场情况、处置措施、处置结果、照片，
 * 与只记状态流转的工单留痕互补——留痕回答「谁在什么时候把单子推到了哪一步」，
 * 处置记录回答「火是怎么处理的」。
 * <p>
 * 只负责落库与查询，不参与工单状态判定：能否关闭工单由工单服务决定，处置记录在关闭动作里被顺带写入。
 */
@Service
@RequiredArgsConstructor
public class TicketDisposalServiceImpl implements ITicketDisposalService {

    private final ITicketDisposalDao ticketDisposalDao;

    /**
     * 记录处置结果（关闭工单时调用）
     * <p>
     * 处置时间允许调用方显式传入（如补录昨天的现场记录），未传时才取服务端当前时间，
     * 保证统计「平均处置时长」时用的是真实处置时刻而不是录入时刻。
     *
     * @param bo 处置信息（工单ID、处置人、措施、结果等）
     * @return 新记录的处置记录ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long record(TicketDisposalBo bo) {
        TicketDisposal entity = MapstructUtils.convert(bo, TicketDisposal.class);
        if (entity.getHandlerTime() == null) {
            entity.setHandlerTime(DateUtils.getNowDate());
        }
        ticketDisposalDao.insert(entity);
        return entity.getId();
    }

    /**
     * 查询工单的处置记录列表
     * <p>
     * 按主键正序返回，即处置发生的先后顺序；一张工单可能被转派多次而产生多条处置记录，
     * 详情页按这个顺序铺开就是完整的处置经过。
     *
     * @param workOrderId 工单ID
     * @return 处置记录列表，无记录时返回空列表
     */
    @Override
    public List<TicketDisposalVo> listByWorkOrderId(Long workOrderId) {
        PlusLambdaQuery<TicketDisposal> wrapper = PlusLambdaQuery.of();
        wrapper.eq(TicketDisposal::getWorkOrderId, workOrderId);
        wrapper.orderByAsc(TicketDisposal::getId);
        List<TicketDisposal> entities = ticketDisposalDao.list(wrapper);
        return MapstructUtils.convert(entities, TicketDisposalVo.class);
    }
}

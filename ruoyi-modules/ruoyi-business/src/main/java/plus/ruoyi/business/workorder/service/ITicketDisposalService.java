package plus.ruoyi.business.workorder.service;

import plus.ruoyi.business.workorder.domain.bo.TicketDisposalBo;
import plus.ruoyi.business.workorder.domain.vo.TicketDisposalVo;

import java.util.List;

/**
 * 工单处置记录服务接口
 *
 */
public interface ITicketDisposalService {

    /**
     * 记录处置结果（每次「提交处置」写一条，退回后重做会有多条）
     *
     * @param bo 处置记录
     * @return 主键ID
     */
    Long record(TicketDisposalBo bo);

    /**
     * 查询工单的处置记录列表
     *
     * @param workOrderId 工单ID
     * @return 处置记录列表
     */
    List<TicketDisposalVo> listByWorkOrderId(Long workOrderId);
}

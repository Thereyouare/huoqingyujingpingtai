package plus.ruoyi.business.workorder.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.workorder.dao.IWorkOrderDao;
import plus.ruoyi.business.workorder.domain.WorkOrder;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderBo;
import plus.ruoyi.business.workorder.enums.WorkOrderStatusEnum;
import plus.ruoyi.business.workorder.mapper.WorkOrderMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 工单数据访问实现
 *
 */
@Repository
public class WorkOrderDaoImpl extends BaseDaoImpl<WorkOrderMapper, WorkOrder> implements IWorkOrderDao {

    /**
     * 在办状态集合：待处理 / 处理中 / 待审核 / 已退回
     */
    private static final List<String> OPEN_STATUSES = List.of(
        WorkOrderStatusEnum.PENDING.getCode(),
        WorkOrderStatusEnum.PROCESSING.getCode(),
        WorkOrderStatusEnum.PENDING_AUDIT.getCode(),
        WorkOrderStatusEnum.REJECTED.getCode()
    );

    /**
     * 构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    @Override
    public PlusLambdaQuery<WorkOrder> buildQueryWrapper(WorkOrderBo bo) {
        PlusLambdaQuery<WorkOrder> lqw = PlusLambdaQuery.of();

        // 编号与说明用模糊查，用户通常只记得片段
        lqw.like(WorkOrder::getOrderNo, bo.getOrderNo());
        lqw.like(WorkOrder::getSourceDetail, bo.getSourceDetail());
        lqw.eq(WorkOrder::getSourceType, bo.getSourceType());
        lqw.eq(WorkOrder::getGroupId, bo.getGroupId());
        lqw.like(WorkOrder::getChannelName, bo.getChannelName());
        lqw.like(WorkOrder::getRegionName, bo.getRegionName());
        lqw.eq(WorkOrder::getLevel, bo.getLevel());
        lqw.eq(WorkOrder::getStatus, bo.getStatus());
        lqw.eq(WorkOrder::getCheckinStatus, bo.getCheckinStatus());
        // 我的工单 / 待审核工单：由 Service 强制覆盖成当前用户
        lqw.eq(WorkOrder::getAssigneeUserId, bo.getAssigneeUserId());
        lqw.eq(WorkOrder::getAuditorUserId, bo.getAuditorUserId());
        // 派单时间范围
        lqw.between(WorkOrder::getDispatchTime, bo.getBeginDispatchTime(), bo.getEndDispatchTime());

        return lqw;
    }

    /**
     * 统计某处置人的在办工单数
     *
     * @param assigneeUserId 处置人ID
     * @return 在办工单数
     */
    @Override
    public Long countTodoByAssignee(Long assigneeUserId) {
        PlusLambdaQuery<WorkOrder> lqw = PlusLambdaQuery.of();
        lqw.eq(WorkOrder::getAssigneeUserId, assigneeUserId);
        lqw.in(WorkOrder::getStatus, OPEN_STATUSES);
        return count(lqw);
    }

    /**
     * 统计某审核人的待审核工单数
     *
     * @param auditorUserId 审核人ID
     * @return 待审核工单数
     */
    @Override
    public Long countPendingAuditByAuditor(Long auditorUserId) {
        PlusLambdaQuery<WorkOrder> lqw = PlusLambdaQuery.of();
        lqw.eq(WorkOrder::getAuditorUserId, auditorUserId);
        lqw.eq(WorkOrder::getStatus, WorkOrderStatusEnum.PENDING_AUDIT.getCode());
        return count(lqw);
    }
}

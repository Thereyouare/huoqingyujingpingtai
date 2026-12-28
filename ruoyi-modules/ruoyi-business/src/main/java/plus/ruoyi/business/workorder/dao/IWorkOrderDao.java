package plus.ruoyi.business.workorder.dao;

import plus.ruoyi.business.workorder.domain.WorkOrder;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

/**
 * 工单 DAO接口
 *
 */
public interface IWorkOrderDao extends IBaseDao<WorkOrder> {

    /**
     * 根据业务对象构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    PlusLambdaQuery<WorkOrder> buildQueryWrapper(WorkOrderBo bo);

    /**
     * 统计某处置人的在办工单数（待处理/处理中/待审核/已退回），用于菜单角标
     *
     * @param assigneeUserId 处置人ID
     * @return 在办工单数，无数据返回 0
     */
    Long countTodoByAssignee(Long assigneeUserId);

    /**
     * 统计某审核人的待审核工单数，用于菜单角标
     *
     * @param auditorUserId 审核人ID
     * @return 待审核工单数，无数据返回 0
     */
    Long countPendingAuditByAuditor(Long auditorUserId);
}

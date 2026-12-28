package plus.ruoyi.business.workorder.service;

import plus.ruoyi.business.workorder.domain.WorkOrder;
import plus.ruoyi.business.workorder.domain.vo.WorkOrderLogVo;
import plus.ruoyi.business.workorder.enums.WorkOrderLogNodeEnum;

import java.util.List;

/**
 * 工单留痕服务接口
 * <p>
 * 所有状态流转与环节动作都必须通过本服务写留痕，不允许直接操作 b_work_order_log。
 *
 */
public interface IWorkOrderLogService {

    /**
     * 写一条留痕（转派以外的环节都走这个）
     *
     * @param order        工单，须为流转后的最新状态（用于取工单ID与编号）
     * @param node         环节枚举
     * @param beforeStatus 变更前状态；无状态变化的动作（签到）传当前状态
     * @param afterStatus  变更后状态
     * @param content      留痕内容（派单说明 / 处置说明 / 审核意见 / 退回原因 / 作废原因），可为空
     */
    void record(WorkOrder order, WorkOrderLogNodeEnum node, String beforeStatus, String afterStatus, String content);

    /**
     * 写系统动作留痕：操作人固定为「系统」，用于工单生成
     *
     * @param order       工单
     * @param node        环节枚举，固定为生成
     * @param afterStatus 生成后的状态
     * @param content     生成说明
     */
    void recordSystem(WorkOrder order, WorkOrderLogNodeEnum node, String afterStatus, String content);

    /**
     * 写转派留痕（额外记录转派前后处置人）
     *
     * @param order          工单，已更新为新处置人
     * @param fromAssignee   转派前处置人姓名
     * @param toAssignee     转派后处置人姓名
     * @param transferReason 转派原因
     */
    void recordTransfer(WorkOrder order, String fromAssignee, String toAssignee, String transferReason);

    /**
     * 查询工单的全部留痕，按时间正序
     *
     * @param workOrderId 工单ID
     * @return 留痕列表，无记录时返回空列表
     */
    List<WorkOrderLogVo> listByWorkOrderId(Long workOrderId);
}

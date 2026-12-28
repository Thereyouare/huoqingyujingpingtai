package plus.ruoyi.business.workorder.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.workorder.dao.IWorkOrderLogDao;
import plus.ruoyi.business.workorder.domain.WorkOrder;
import plus.ruoyi.business.workorder.domain.WorkOrderLog;
import plus.ruoyi.business.workorder.domain.vo.WorkOrderLogVo;
import plus.ruoyi.business.workorder.enums.WorkOrderLogNodeEnum;
import plus.ruoyi.business.workorder.service.IWorkOrderLogService;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.satoken.utils.LoginHelper;

import java.util.List;

/**
 * 工单留痕服务实现
 * <p>
 * 留痕是工单的「操作流水」：谁、在哪个环节、把状态从什么改成了什么、写了什么说明。
 * 只追加不修改，工单详情的处理过程时间线就是这张表按时间正序读出来的结果。
 * <p>
 * 操作人分两类：人工操作取当前登录用户；定时任务或告警确认触发的动作没有登录用户，
 * 统一记作「系统」并让操作人ID留空，不去冒用某个人名。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkOrderLogServiceImpl implements IWorkOrderLogService {

    /**
     * 系统动作的操作人名称：由定时任务或告警确认触发，没有真实登录用户
     */
    private static final String SYSTEM_OPERATOR_NAME = "系统";

    private final IWorkOrderLogDao workOrderLogDao;

    /**
     * 写一条人工操作留痕
     * <p>
     * 传入的工单必须是「流转之后」的最新状态：留痕里的变更后状态直接取工单当前状态，
     * 这里不重新查库，避免在事务里读到旧值、让留痕与工单实际状态对不上。
     *
     * @param order        工单，须为流转后的最新状态
     * @param node         环节枚举
     * @param beforeStatus 变更前状态
     * @param afterStatus  变更后状态
     * @param content      留痕内容，可为空
     */
    @Override
    public void record(WorkOrder order, WorkOrderLogNodeEnum node,
                       String beforeStatus, String afterStatus, String content) {
        WorkOrderLog entity = buildBase(order, node, beforeStatus, afterStatus, content);
        entity.setOperatorId(LoginHelper.getUserId());
        entity.setOperatorName(displayName());
        workOrderLogDao.insert(entity);
    }

    /**
     * 写系统动作留痕
     * <p>
     * 用于创建工单、超时催办这类由程序触发的动作：变更前状态统一留空，
     * 因为这类动作没有「上一状态」的概念（工单从无到有、或只是提醒而不改状态）。
     *
     * @param order       工单
     * @param node        环节枚举
     * @param afterStatus 生成后的状态
     * @param content     生成说明
     */
    @Override
    public void recordSystem(WorkOrder order, WorkOrderLogNodeEnum node, String afterStatus, String content) {
        WorkOrderLog entity = buildBase(order, node, null, afterStatus, content);
        // 系统动作没有登录用户，operatorId 留空，只体现为「系统」
        entity.setOperatorId(null);
        entity.setOperatorName(SYSTEM_OPERATOR_NAME);
        workOrderLogDao.insert(entity);
    }

    /**
     * 写转派留痕
     * <p>
     * 转派不改工单状态，所以变更前后都是当前状态；操作人记为「转出方」，
     * 这样工单时间线上能看出是谁把活交给了谁，而不是只剩一个新人名。
     *
     * @param order          工单，已更新为新处置人
     * @param fromAssignee   转派前处置人姓名
     * @param toAssignee     转派后处置人姓名
     * @param transferReason 转派原因
     */
    @Override
    public void recordTransfer(WorkOrder order, String fromAssignee, String toAssignee, String transferReason) {
        // 转派不改变工单状态，变更前后都是「处理中」
        WorkOrderLog entity = buildBase(order, WorkOrderLogNodeEnum.TRANSFER,
            order.getStatus(), order.getStatus(), transferReason);
        entity.setOperatorId(LoginHelper.getUserId());
        entity.setOperatorName(fromAssignee);
        entity.setFromAssignee(fromAssignee);
        entity.setToAssignee(toAssignee);
        workOrderLogDao.insert(entity);
    }

    /**
     * 查询工单的全部留痕，按时间正序
     *
     * @param workOrderId 工单ID
     * @return 留痕列表，无记录时返回空列表
     */
    @Override
    public List<WorkOrderLogVo> listByWorkOrderId(Long workOrderId) {
        return MapstructUtils.convert(workOrderLogDao.listByWorkOrderId(workOrderId), WorkOrderLogVo.class);
    }

    /**
     * 组装留痕公共字段
     *
     * @param order        工单
     * @param node         环节枚举
     * @param beforeStatus 变更前状态
     * @param afterStatus  变更后状态
     * @param content      留痕内容
     * @return 待落库的留痕实体
     */
    private WorkOrderLog buildBase(WorkOrder order, WorkOrderLogNodeEnum node,
                                   String beforeStatus, String afterStatus, String content) {
        WorkOrderLog entity = new WorkOrderLog();
        entity.setWorkOrderId(order.getId());
        entity.setWorkOrderNo(order.getOrderNo());
        entity.setNodeType(node.getCode());
        entity.setNodeName(node.getLabel());
        entity.setBeforeStatus(beforeStatus);
        entity.setAfterStatus(afterStatus);
        entity.setLogContent(content);
        return entity;
    }

    /**
     * 取当前登录用户的展示名
     * <p>
     * 取不到时返回空串而不是抛异常：留痕是辅助信息，
     * 不能因为拿不到用户名就让正在进行的工单流转失败。
     *
     * @return 展示名，未登录时为空串
     */
    private String displayName() {
        String userName = LoginHelper.getUserName();
        return userName == null ? "" : userName;
    }
}

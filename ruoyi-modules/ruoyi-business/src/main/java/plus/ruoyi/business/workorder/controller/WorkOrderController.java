package plus.ruoyi.business.workorder.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderAcceptBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderAuditBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderDisposalBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderRejectBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderTransferBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderVoidBo;
import plus.ruoyi.business.workorder.domain.vo.WorkOrderDetailVo;
import plus.ruoyi.business.workorder.domain.vo.WorkOrderLogVo;
import plus.ruoyi.business.workorder.domain.vo.WorkOrderStatisticsVo;
import plus.ruoyi.business.workorder.domain.vo.WorkOrderVo;
import plus.ruoyi.business.workorder.service.IWorkOrderService;
import plus.ruoyi.common.core.constant.I18nKeys;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.excel.utils.ExcelUtil;
import plus.ruoyi.common.idempotent.annotation.RepeatSubmit;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 工单管理（工单列表 / 我的工单 / 待审核工单 / 处置流转 / 导出）
 * <p>
 * 工单没有手工新建与删除接口：唯一来源是告警确认与设备侧异常自动生成。
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/workorder/workOrder")
public class WorkOrderController {

    private final IWorkOrderService workOrderService;

    // ============================ 查询 ============================

    /**
     * 分页查询工单列表（工单列表页，全状态）
     */
    @SaCheckPermission("workorder:workOrder:query")
    @GetMapping("/pageWorkOrders")
    public R<PageResult<WorkOrderVo>> pageWorkOrders(WorkOrderBo bo, PageQuery pageQuery) {
        return R.ok(workOrderService.page(bo, pageQuery));
    }

    /**
     * 获取工单详情（工单信息 + 关联告警 + 处置记录 + 全环节留痕）
     *
     * @param id 工单ID
     */
    @SaCheckPermission("workorder:workOrder:query")
    @GetMapping("/getWorkOrder/{id}")
    public R<WorkOrderDetailVo> getWorkOrder(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(workOrderService.getDetail(id));
    }

    /**
     * 查询工单的全环节留痕
     *
     * @param workOrderId 工单ID
     */
    @SaCheckPermission("workorder:workOrder:query")
    @GetMapping("/listWorkOrderLogs/{workOrderId}")
    public R<List<WorkOrderLogVo>> listWorkOrderLogs(@NotNull(message = "工单ID不能为空") @PathVariable Long workOrderId) {
        return R.ok(workOrderService.listLogs(workOrderId));
    }

    /**
     * 我的工单分页（在办状态，服务端强制处置人=当前用户）
     */
    @SaCheckPermission("workorder:workOrder:dispose")
    @GetMapping("/pageMyTodoWorkOrders")
    public R<PageResult<WorkOrderVo>> pageMyTodoWorkOrders(WorkOrderBo bo, PageQuery pageQuery) {
        return R.ok(workOrderService.pageMyTodo(bo, pageQuery));
    }

    /**
     * 我的已办工单分页（已完成/已作废，服务端强制处置人=当前用户）
     */
    @SaCheckPermission("workorder:workOrder:dispose")
    @GetMapping("/pageMyDoneWorkOrders")
    public R<PageResult<WorkOrderVo>> pageMyDoneWorkOrders(WorkOrderBo bo, PageQuery pageQuery) {
        return R.ok(workOrderService.pageMyDone(bo, pageQuery));
    }

    /**
     * 待审核工单分页（服务端强制审核人=当前用户）
     */
    @SaCheckPermission("workorder:workOrder:audit")
    @GetMapping("/pagePendingAuditWorkOrders")
    public R<PageResult<WorkOrderVo>> pagePendingAuditWorkOrders(WorkOrderBo bo, PageQuery pageQuery) {
        return R.ok(workOrderService.pagePendingAudit(bo, pageQuery));
    }

    /**
     * 工单统计（按状态计数、按处置人计数、平均处置时长、超时数）
     *
     * @param days 统计最近天数，不传取默认 30 天
     */
    @SaCheckPermission("workorder:workOrder:query")
    @GetMapping("/getWorkOrderStatistics")
    public R<WorkOrderStatisticsVo> getWorkOrderStatistics(@RequestParam(required = false) Integer days) {
        return R.ok(workOrderService.getStatistics(days));
    }

    // ============================ 处置流转 ============================

    /**
     * 接单（待处理 → 处理中）
     */
    @SaCheckPermission("workorder:workOrder:dispose")
    @Log(title = "工单-接单", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/acceptWorkOrder")
    public R<Void> acceptWorkOrder(@Validated @RequestBody WorkOrderAcceptBo bo) {
        return R.status(workOrderService.accept(bo));
    }

    /**
     * 到场签到（只记录位置与时间，不改状态）
     */
    @SaCheckPermission("workorder:workOrder:dispose")
    @Log(title = "工单-签到", operType = DictOperType.UPDATE)
    @PutMapping("/checkinWorkOrder")
    public R<Void> checkinWorkOrder(@Validated @RequestBody WorkOrderAcceptBo bo) {
        return R.status(workOrderService.checkin(bo));
    }

    /**
     * 提交处置（处理中/已退回 → 待审核，同时写处置记录）
     */
    @SaCheckPermission("workorder:workOrder:dispose")
    @Log(title = "工单-提交处置", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/submitDisposal")
    public R<Void> submitDisposal(@Validated @RequestBody WorkOrderDisposalBo bo) {
        return R.status(workOrderService.submitDisposal(bo));
    }

    /**
     * 转派（仅处理中且处置人本人可操作）
     */
    @SaCheckPermission("workorder:workOrder:dispose")
    @Log(title = "工单-转派", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/transferWorkOrder")
    public R<Void> transferWorkOrder(@Validated @RequestBody WorkOrderTransferBo bo) {
        return R.status(workOrderService.transfer(bo));
    }

    /**
     * 审核通过（待审核 → 已完成，同事务联动告警闭环与归档）
     */
    @SaCheckPermission("workorder:workOrder:audit")
    @Log(title = "工单-审核通过", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/auditPassWorkOrder")
    public R<Void> auditPassWorkOrder(@Validated @RequestBody WorkOrderAuditBo bo) {
        return R.status(workOrderService.auditPass(bo));
    }

    /**
     * 审核退回（待审核 → 已退回，不改告警状态）
     */
    @SaCheckPermission("workorder:workOrder:audit")
    @Log(title = "工单-审核退回", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/auditRejectWorkOrder")
    public R<Void> auditRejectWorkOrder(@Validated @RequestBody WorkOrderRejectBo bo) {
        return R.status(workOrderService.auditReject(bo));
    }

    /**
     * 作废工单（非终态 → 已作废，关联告警退回待复核）
     */
    @SaCheckPermission("workorder:workOrder:void")
    @Log(title = "工单-作废", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/voidWorkOrder")
    public R<Void> voidWorkOrder(@Validated @RequestBody WorkOrderVoidBo bo) {
        return R.status(workOrderService.voidOrder(bo));
    }

    // ============================ 导出 ============================

    /**
     * 导出工单列表
     */
    @SaCheckPermission("workorder:workOrder:export")
    @Log(title = "工单", operType = DictOperType.EXPORT)
    @PostMapping("/exportWorkOrders")
    public void exportWorkOrders(WorkOrderBo bo, PageQuery pageQuery, HttpServletResponse response) {
        PageResult<WorkOrderVo> pageResult = workOrderService.page(bo, pageQuery);
        ExcelUtil.exportExcel(pageResult.getRecords(), "工单", WorkOrderVo.class, response);
    }
}

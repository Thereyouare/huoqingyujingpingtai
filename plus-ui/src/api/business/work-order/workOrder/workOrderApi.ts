// 工单 API（连续处置 + 指定审核人复核）
import type {
  WorkOrderQuery,
  WorkOrderVo,
  WorkOrderDetailVo,
  WorkOrderLogVo,
  WorkOrderStatisticsVo,
  WorkOrderAcceptBo,
  WorkOrderDisposalBo,
  WorkOrderAuditBo,
  WorkOrderRejectBo,
  WorkOrderTransferBo,
  WorkOrderVoidBo
} from './workOrderTypes'

/**
 * 分页查询工单列表
 * 说明：状态筛选取值 0待处理/1处理中/2待审核/3已完成/4已退回/5已作废
 * @param query 查询参数
 * @returns {Result<PageResult<WorkOrderVo>>} 结果
 */
export const pageWorkOrders = (query?: WorkOrderQuery): Result<PageResult<WorkOrderVo>> => {
  return http.get<PageResult<WorkOrderVo>>('/workorder/workOrder/pageWorkOrders', query)
}

/**
 * 查询工单详情（含关联告警、处置记录、流转留痕）
 * @param id 工单ID
 * @returns {Result<WorkOrderDetailVo>} 结果
 */
export const getWorkOrder = (id: string | number): Result<WorkOrderDetailVo> => {
  return http.get<WorkOrderDetailVo>(`/workorder/workOrder/getWorkOrder/${id}`)
}

/**
 * 查询工单留痕记录（按时间正序）
 * @param workOrderId 工单ID
 * @returns {Result<WorkOrderLogVo[]>} 结果
 */
export const listWorkOrderLogs = (workOrderId: string | number): Result<WorkOrderLogVo[]> => {
  return http.get<WorkOrderLogVo[]>(`/workorder/workOrder/listWorkOrderLogs/${workOrderId}`)
}

/**
 * 我的工单分页（待处理/处理中/已退回，服务端强制处置人=当前用户）
 * @param query 查询参数
 * @returns {Result<PageResult<WorkOrderVo>>} 结果
 */
export const pageMyTodoWorkOrders = (query?: WorkOrderQuery): Result<PageResult<WorkOrderVo>> => {
  return http.get<PageResult<WorkOrderVo>>('/workorder/workOrder/pageMyTodoWorkOrders', query)
}

/**
 * 我的已办工单分页（已完成/已作废，服务端强制处置人=当前用户）
 * @param query 查询参数
 * @returns {Result<PageResult<WorkOrderVo>>} 结果
 */
export const pageMyDoneWorkOrders = (query?: WorkOrderQuery): Result<PageResult<WorkOrderVo>> => {
  return http.get<PageResult<WorkOrderVo>>('/workorder/workOrder/pageMyDoneWorkOrders', query)
}

/**
 * 待审核工单分页（服务端强制审核人=当前用户）
 * @param query 查询参数
 * @returns {Result<PageResult<WorkOrderVo>>} 结果
 */
export const pagePendingAuditWorkOrders = (query?: WorkOrderQuery): Result<PageResult<WorkOrderVo>> => {
  return http.get<PageResult<WorkOrderVo>>('/workorder/workOrder/pagePendingAuditWorkOrders', query)
}

/**
 * 工单统计
 * @param days 统计天数，不传后端按 30 天
 * @returns {Result<WorkOrderStatisticsVo>} 结果
 */
export const getWorkOrderStatistics = (days?: number): Result<WorkOrderStatisticsVo> => {
  return http.get<WorkOrderStatisticsVo>('/workorder/workOrder/getWorkOrderStatistics', { days })
}

/**
 * 接单（待处理→处理中，同时固化接单超时标记）
 * @param data 入参
 * @returns {Result<void>} 结果
 */
export const acceptWorkOrder = (data: WorkOrderAcceptBo): Result<void> => {
  return http.put<void>('/workorder/workOrder/acceptWorkOrder', data)
}

/**
 * 到场签到（只记录，不做位置校验，也不阻断后续提交）
 * @param data 入参（可带经纬度）
 * @returns {Result<void>} 结果
 */
export const checkinWorkOrder = (data: WorkOrderAcceptBo): Result<void> => {
  return http.put<void>('/workorder/workOrder/checkinWorkOrder', data)
}

/**
 * 提交处置（处理中/已退回→待审核，可多次提交）
 * @param data 入参（处置结论、火情现状等必填，照片非必填）
 * @returns {Result<void>} 结果
 */
export const submitDisposal = (data: WorkOrderDisposalBo): Result<void> => {
  return http.put<void>('/workorder/workOrder/submitDisposal', data)
}

/**
 * 转派（仅处理中状态且处置人为当前用户，不改工单状态）
 * @param data 入参（新处置人必填）
 * @returns {Result<void>} 结果
 */
export const transferWorkOrder = (data: WorkOrderTransferBo): Result<void> => {
  return http.put<void>('/workorder/workOrder/transferWorkOrder', data)
}

/**
 * 审核通过（待审核→已完成，同事务联动告警闭环并归档）
 * @param data 入参
 * @returns {Result<void>} 结果
 */
export const auditPassWorkOrder = (data: WorkOrderAuditBo): Result<void> => {
  return http.put<void>('/workorder/workOrder/auditPassWorkOrder', data)
}

/**
 * 审核退回（待审核→已退回，处置人可重新提交，告警不动）
 * @param data 入参（退回原因必填）
 * @returns {Result<void>} 结果
 */
export const auditRejectWorkOrder = (data: WorkOrderRejectBo): Result<void> => {
  return http.put<void>('/workorder/workOrder/auditRejectWorkOrder', data)
}

/**
 * 作废工单（仅管理员；作废后关联告警退回待复核）
 * @param data 入参（作废原因必填）
 * @returns {Result<void>} 结果
 */
export const voidWorkOrder = (data: WorkOrderVoidBo): Result<void> => {
  return http.put<void>('/workorder/workOrder/voidWorkOrder', data)
}

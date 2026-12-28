// 告警记录 API（生成→复核→确认即派单→闭环）
import type {
  AlarmTicketQuery,
  TicketAuditBo,
  AlarmTicketVo,
  TicketStatisticsVo,
  AlarmConfirmDefaultVo
} from './alarmTicketTypes'

/**
 * 分页查询告警列表
 * @param query 查询参数（status：0待复核/2误报/3已派单/4已闭环）
 * @returns {Result<PageResult<AlarmTicketVo>>} 结果
 */
export const pageAlarmTickets = (query?: AlarmTicketQuery): Result<PageResult<AlarmTicketVo>> => {
  return http.get<PageResult<AlarmTicketVo>>('/workorder/alarmTicket/pageAlarmTickets', query)
}

/**
 * 查询告警详细
 * @param id 告警ID
 * @returns {Result<AlarmTicketVo>} 结果
 */
export const getAlarmTicket = (id: string | number): Result<AlarmTicketVo> => {
  return http.get<AlarmTicketVo>(`/workorder/alarmTicket/getAlarmTicket/${id}`)
}

/**
 * 取「确认火情」弹窗的默认处置人（1207 R2）
 * @param ticketId 告警ID
 * @returns {Result<AlarmConfirmDefaultVo>} 默认值（分组缺失/无负责人时返回带提示语的对象，不报错）
 */
export const getConfirmDefault = (ticketId: string | number): Result<AlarmConfirmDefaultVo> => {
  return http.get<AlarmConfirmDefaultVo>(`/workorder/alarmTicket/getConfirmDefault/${ticketId}`)
}

/**
 * 确认火情（确认即派发：同时生成工单并指定处置人与审核人）
 * @param data 复核操作数据（auditOpinion、auditorUserId 必填）
 * @returns {Result<number>} 生成的工单ID
 */
export const confirmAlarmTicket = (data: TicketAuditBo): Result<number> => {
  return http.put<number>('/workorder/alarmTicket/confirmAlarmTicket', data)
}

/**
 * 标记误报（误报原因必填，不派单直接归档）
 * @param data 复核操作数据
 * @returns {Result<void>} 结果
 */
export const markFalseAlarmTicket = (data: TicketAuditBo): Result<void> => {
  return http.put<void>('/workorder/alarmTicket/markFalseAlarmTicket', data)
}

/**
 * 批量标记误报（非待复核状态自动跳过）
 * @param data 批量操作数据（ticketIds + falseReason）
 * @returns {Result<number>} 实际标记误报的条数
 */
export const batchMarkFalseAlarmTicket = (data: TicketAuditBo): Result<number> => {
  return http.put<number>('/workorder/alarmTicket/batchMarkFalseAlarmTicket', data)
}

/**
 * 认领公共池告警（复核超时转公共池后，在岗值班人员认领并复核）
 * @param ticketId 告警ID
 * @returns {Result<void>} 结果
 */
export const claimPoolAlarmTicket = (ticketId: string | number): Result<void> => {
  return http.put<void>(`/workorder/alarmTicket/claimPoolAlarmTicket/${ticketId}`)
}

/**
 * 获取告警/工单统计
 * @returns {Result<TicketStatisticsVo>} 统计结果
 */
export const getTicketStatistics = (): Result<TicketStatisticsVo> => {
  return http.get<TicketStatisticsVo>('/workorder/alarmTicket/getTicketStatistics')
}

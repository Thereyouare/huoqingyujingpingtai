// 对接日志 API（FR-10）
import type { IntegrationLogQuery, IntegrationLogVo, IntegrationTrendVo, IntegrationTypeStatVo } from './integrationLogTypes'

/**
 * 分页查询对接日志
 * @param query 查询参数
 * @returns 日志分页数据
 */
export const pageIntegrationLogs = (query?: IntegrationLogQuery): Result<PageResult<IntegrationLogVo>> => {
  return http.get<PageResult<IntegrationLogVo>>('/integration/integrationLog/pageIntegrationLogs', query)
}

/**
 * 获取对接日志详细信息
 * @param id 记录主键
 * @returns 日志详情
 */
export const getIntegrationLog = (id: string | number): Result<IntegrationLogVo> => {
  return http.get<IntegrationLogVo>(`/integration/integrationLog/getIntegrationLog/${id}`)
}

/**
 * 接口状态监控-按类型聚合（近7天窗口，FR-10.2）
 * @returns 每类型一行统计
 */
export const getIntegrationMonitor = (): Result<IntegrationTypeStatVo[]> => {
  return http.get<IntegrationTypeStatVo[]>('/integration/integrationLog/monitor')
}

/**
 * 接口状态监控-近N天按天按类型趋势（FR-10.2）
 * @param days 统计天数（1-90，默认7）
 * @returns 天×类型聚合行
 */
export const getIntegrationTrend = (days?: number): Result<IntegrationTrendVo[]> => {
  return http.get<IntegrationTrendVo[]>('/integration/integrationLog/trend', { days })
}

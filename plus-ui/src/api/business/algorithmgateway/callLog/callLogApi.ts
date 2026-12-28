// 算法网关 - 算法调用记录 API
import type { CallLogQuery, CallLogVo, CallStatisticsVo, FailReasonStatVo } from './callLogTypes'

/**
 * 查询调用记录分页列表
 * @param query 查询参数
 * @returns {Result<PageResult<CallLogVo>>} 结果
 */
export const pageCallLogs = (query?: CallLogQuery): Result<PageResult<CallLogVo>> => {
  return http.get<PageResult<CallLogVo>>('/fire/aiCallLog/pageAiCallLogs', query)
}

/**
 * 查询调用记录详情
 * @param id 记录ID
 * @returns {Result<CallLogVo>} 结果
 */
export const getCallLog = (id: string | number): Result<CallLogVo> => {
  return http.get<CallLogVo>(`/fire/aiCallLog/getAiCallLog/${id}`)
}

/**
 * 删除调用记录（页面不提供，仅留接口供运维按需清理）
 * @param ids 记录ID
 * @returns {Result<void>} 结果
 */
export const deleteCallLogs = (ids: string | number | Array<string | number>): Result<void> => {
  return http.del<void>(`/fire/aiCallLog/deleteAiCallLogs/${ids}`)
}

/**
 * 查询调用统计（近 N 小时）
 * @param hours 小时数，默认 24
 * @returns {Result<CallStatisticsVo>} 统计结果
 */
export const getCallStatistics = (hours?: number): Result<CallStatisticsVo> => {
  return http.get<CallStatisticsVo>('/fire/aiCallLog/getAiCallStatistics', { hours })
}

/**
 * 查询失败原因分布（近 N 小时）
 * @param hours 小时数，默认 24
 * @returns {Result<FailReasonStatVo[]>} 分布列表
 */
export const getFailReasonStatistics = (hours?: number): Result<FailReasonStatVo[]> => {
  return http.get<FailReasonStatVo[]>('/fire/aiCallLog/getFailReasonStatistics', { hours })
}

/**
 * 查询每日调用统计（趋势图用）
 * @param days 天数，默认 7
 * @returns {Result<Array<Record<string, any>>>} 按天统计
 */
export const getDailyCallStatistics = (days?: number): Result<Array<Record<string, any>>> => {
  return http.get<Array<Record<string, any>>>('/fire/aiCallLog/getDailyAiCallStatistics', { days })
}

// 抽帧策略管理 API（FR-12 抽帧服务管理）
import type { ChannelHealthVo, FrameMonitorVo, FrameStrategyQuery, FrameStrategyVo, FrameTrendVo, PlatformStatRow } from './frameStrategyTypes'

const BASE = '/frame/frameStrategy'

/**
 * 获取全局默认策略
 * @returns 全局策略
 */
export const getGlobalStrategy = (): Result<FrameStrategyVo> => {
  return http.get<FrameStrategyVo>(`${BASE}/getGlobalStrategy`)
}

/**
 * 修改全局默认策略（改完即生效）
 * @param data 全局策略参数
 */
export const updateGlobalStrategy = (data: Partial<FrameStrategyVo>): Result<void> => {
  return http.put<void>(`${BASE}/updateGlobalStrategy`, data)
}

/**
 * 分页查询通道级策略
 * @param query 查询参数
 * @returns 通道策略分页
 */
export const pageChannelStrategies = (query?: FrameStrategyQuery): Result<PageResult<FrameStrategyVo>> => {
  return http.get<PageResult<FrameStrategyVo>>(`${BASE}/pageChannelStrategies`, query)
}

/**
 * 修改通道级策略（启用/间隔/生效时段）
 * @param data 通道策略参数（id必填）
 */
export const updateChannelStrategy = (data: Partial<FrameStrategyVo>): Result<void> => {
  return http.put<void>(`${BASE}/updateChannelStrategy`, data)
}

/**
 * 批量启停通道
 * @param ids 通道策略主键集合
 * @param action 1启用(恢复) 2停用
 * @returns 操作结果
 */
export const changeChannelStatus = (ids: Array<string | number>, action: number): Result<boolean> => {
  return http.put<boolean>(`${BASE}/changeChannelStatus`, null, { params: { ids: ids.join(','), action } })
}

/**
 * 从设备表同步通道策略清单
 * @returns 新增通道数
 */
export const syncFromDevices = (): Result<number> => {
  return http.post<number>(`${BASE}/syncFromDevices`)
}

/**
 * 运行看板统计（指标卡）
 */
export const getMonitorStats = (): Result<FrameMonitorVo> => {
  return http.get<FrameMonitorVo>(`${BASE}/monitor/getStats`)
}

/**
 * 抽帧/AI调用趋势
 * @param type hour=近24小时按小时 / day=近7天按天
 */
export const getMonitorTrend = (type: 'hour' | 'day'): Result<FrameTrendVo[]> => {
  return http.get<FrameTrendVo[]>(`${BASE}/monitor/getTrend`, { type })
}

/**
 * 通道健康列表
 */
export const getChannelHealth = (): Result<ChannelHealthVo[]> => {
  return http.get<ChannelHealthVo[]>(`${BASE}/monitor/getChannelHealth`)
}

/**
 * 按AI平台分布统计（近7天）
 */
export const getPlatformStats = (): Result<PlatformStatRow[]> => {
  return http.get<PlatformStatRow[]>(`${BASE}/monitor/getPlatformStats`)
}

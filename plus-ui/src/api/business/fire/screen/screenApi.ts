// 大屏设备可视化平台 API
import type {
  DeviceOverviewVo,
  DeviceDistributionVo,
  DeviceBindQuantityVo,
  TodayAlarmCountVo,
  AlarmInfoVo,
  AlarmTotalCountVo,
  CityAlarmCountVo,
  WeekAlarmCountVo,
  NewThreeAlarmInfoVo,
  AlarmInfoPageResult
} from './screenTypes'

/**
 * 查询设备总览
 * @returns {Result<DeviceOverviewVo>}
 */
export const getDeviceOverview = (): Result<DeviceOverviewVo> => {
  return http.get<DeviceOverviewVo>('/index/deviceInfo')
}

/**
 * 查询设备分布情况
 * @returns {Result<DeviceDistributionVo[]>}
 */
export const getDeviceDistribution = (): Result<DeviceDistributionVo[]> => {
  return http.get<DeviceDistributionVo[]>('/index/deviceCity')
}

/**
 * 查询绑定数量（近半年）
 * @returns {Result<DeviceBindQuantityVo[]>}
 */
export const getDeviceBindQuantity = (): Result<DeviceBindQuantityVo[]> => {
  return http.get<DeviceBindQuantityVo[]>('/index/deviceBind')
}

/**
 * 查询今日的各地市报警数量
 * @returns {Result<TodayAlarmCountVo[]>}
 */
export const getTodayAlarmCount = (): Result<TodayAlarmCountVo[]> => {
  return http.get<TodayAlarmCountVo[]>('/statistics/todayAlert')
}

/**
 * 根据城市名称查询报警信息
 * @param query 查询参数（含 cityName、分页参数）
 * @returns {Result<AlarmInfoPageResult>}
 */
export const getAlarmInfoByCityName = (query?: Record<string, any>): Result<AlarmInfoPageResult> => {
  return http.get<AlarmInfoPageResult>('/index/cityAlarm', query)
}

/**
 * 查询三方接口调用次数
 * @returns {Result<number>}
 */
export const getThreePartyInterfaceCount = (): Result<number> => {
  return http.get<number>('/index/interfaceCalls')
}

/**
 * 查询报警总数量
 * @returns {Result<AlarmTotalCountVo>}
 */
export const getAlarmTotalCount = (): Result<AlarmTotalCountVo> => {
  return http.get<AlarmTotalCountVo>('/statistics/count')
}

/**
 * 查询各地市报警数量
 * @returns {Result<CityAlarmCountVo[]>}
 */
export const getCityAlarmCount = (): Result<CityAlarmCountVo[]> => {
  return http.get<CityAlarmCountVo[]>('/statistics/address')
}

/**
 * 查询近一周报警数量
 * @returns {Result<WeekAlarmCountVo[]>}
 */
export const getWeekAlarmCount = (): Result<WeekAlarmCountVo[]> => {
  return http.get<WeekAlarmCountVo[]>('/statistics/trend')
}

/**
 * 查询最新3条报警数据
 * @returns {Result<NewThreeAlarmInfoVo[]>}
 */
export const getNewThreeAlarmInfo = (): Result<NewThreeAlarmInfoVo[]> => {
  return http.get<NewThreeAlarmInfoVo[]>('/statistics/allAlert')
}

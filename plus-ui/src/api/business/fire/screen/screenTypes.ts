// 大屏设备可视化平台 - 类型定义

/** 设备总览 VO */
export interface DeviceOverviewVo {
  newDeviceSum: number
  oldDeviceSum: number
  deviceWeekRatio: string
  deviceMonthRatio: string
  businessIdSum: number
  businessIdWeekRatio: string
  businessIdMonthRatio: string
}

/** 设备分布情况 VO */
export interface DeviceDistributionVo {
  city: string
  count: number
}

/** 绑定数量 VO */
export interface DeviceBindQuantityVo {
  month: string
  count: number
}

/** 今日报警数量 VO */
export interface TodayAlarmCountVo {
  city: string
  count: number
}

/** 报警信息 VO */
export interface AlarmInfoVo {
  businessId: string
  location: string
  createTime: string
  phone?: string
  deviceType?: string
  address?: string
  deviceId?: string
}

/** 报警总数 VO */
export interface AlarmTotalCountVo {
  count: number
}

/** 各地市报警数量 VO */
export interface CityAlarmCountVo {
  city: string
  count: number
}

/** 近一周报警数量 VO */
export interface WeekAlarmCountVo {
  weekday: string
  count: number
}

/** 最新报警数据 VO */
export interface NewThreeAlarmInfoVo {
  phone: string
  deviceType: string
  address: string
  createTime: string
  businessId?: string
  deviceId?: string
}

/** 报警信息分页结果 */
export interface AlarmInfoPageResult {
  rows: AlarmInfoVo[]
  total: number
}

/** 实时播放地址请求 BO */
export interface NewMediaPlayBo {
  deviceId: string
  businessId: string
}

/** 实时播放地址响应 VO */
export interface NewMediaPlayVo {
  flvuri: string
  remark: string
}

/** 根据城市名称查询报警信息 - 查询参数 */
export interface AlarmInfoByCityNameParams {
  pageNum: number
  pageSize: number
  cityName: string
}

/** 根据城市名称查询报警信息 - 结果 */
export interface AlarmInfoByCityNameResult extends AlarmInfoPageResult {
  rows: AlarmInfoVo[]
  total: number
}

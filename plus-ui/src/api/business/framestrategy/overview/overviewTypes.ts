// 抽帧策略总览（设备级生效策略视图）类型定义
// 字段对齐后端 FrameOverviewVo / FrameOverviewSummaryVo；关键字用 PageQuery 自带的 searchValue。

/** 策略总览分页查询条件 */
export interface FrameOverviewQuery extends PageQuery {
  /** 策略名称（模糊匹配） */
  strategyName?: string
  /** 设备分组名称（模糊匹配） */
  groupName?: string
}

/** 设备级策略总览行（后端 FrameOverviewVo） */
export interface FrameOverviewVo {
  /** 设备ID */
  deviceId: string | number
  /** 设备编码 */
  deviceCode?: string
  /** 设备名称 */
  deviceName?: string
  /** 所属分组名称 */
  groupNames?: string
  /** 生效策略ID */
  strategyId?: string | number
  /** 生效策略名称 */
  strategyName?: string
  /** 策略来源：GROUP 分组策略 / GLOBAL 全局默认 */
  strategySource?: string
  /** 策略来源名称 */
  strategySourceName?: string
  /** 抽帧间隔（秒） */
  intervalSeconds?: number
  /** 运行状态：1正常 2手动停用 3异常暂停 */
  runStatus?: number
  /** 运行状态名称 */
  runStatusName?: string
  /** 最近抽帧时间 */
  lastGrabTime?: string
  /** 最近抽帧结果 */
  lastResult?: string
}

/** 总览统计卡片（后端 FrameOverviewSummaryVo） */
export interface FrameOverviewSummaryVo {
  /** 设备总数 */
  totalDevices?: number
  /** 已配置分组策略的设备数 */
  configuredCount?: number
  /** 未配置、回落全局默认的设备数 */
  globalCount?: number
  /** 异常暂停的设备数 */
  pausedCount?: number
}

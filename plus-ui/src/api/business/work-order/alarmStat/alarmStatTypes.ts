// 告警统计类型定义
/**
 * 统计查询参数
 * <p>
 * `days` 是后端的 `@RequestParam`，不属于通用分页参数，
 * 单独声明一个查询类型，避免传对象字面量时触发多余属性检查。
 */
export interface AlarmStatQuery extends PageQuery {
  /** 统计最近多少天，不传后端默认 30 */
  days?: number
}

/**
 * 分组统计行
 * <p>
 * 统计口径固定：已复核 = 已闭环 + 误报；闭环率 = 已闭环 ÷ 已复核；
 * 误报率 = 误报 ÷ 已复核。分母不含待复核与已派单。
 */
export interface AlarmGroupStatisticsVo {
  groupId: string | number
  /** 设备分组名称 */
  groupName: string
  /** 分组负责人（多个用顿号连接） */
  ownerNames: string
  /** 分组下设备数 */
  deviceCount: number
  /** 告警数（只含正式告警，不含抑制记录） */
  alarmCount: number
  /** 已复核数 = 已闭环 + 误报 */
  reviewedCount: number
  closedCount: number
  falseCount: number
  pendingCount: number
  dispatchedCount: number
  /** 闭环率（百分比） */
  closeRate: number
  /** 误报率（百分比） */
  falseRate: number
  /** 是否为「未归属分组」的汇总行，页面据此单独提示，导出不含该行 */
  excluded?: boolean
}

/** 总体统计（顶部指标卡） */
export interface AlarmOverallStatisticsVo {
  /** 统计区间天数 */
  days: number
  alarmCount: number
  pendingCount: number
  dispatchedCount: number
  closedCount: number
  falseCount: number
  /** 已复核数 = 已闭环 + 误报 */
  reviewedCount: number
  closeRate: number
  falseRate: number
  /** 平均复核时长（分钟）：告警时间 → 复核时间 */
  avgReviewMinutes: number
  /** 平均处置时长（分钟）：派单时间 → 工单关闭时间 */
  avgDisposalMinutes: number
}

/** 按天聚合的告警趋势 */
export interface AlarmTrendVo {
  /** 日期 yyyy-MM-dd */
  statDate: string
  alarmCount: number
  closedCount: number
  falseCount: number
}

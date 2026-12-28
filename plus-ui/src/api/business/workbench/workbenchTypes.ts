// 工作台看板类型定义（FR-3：核心指标卡片 / 趋势图表 / 待办事项 / 超时高亮）

/** 核心指标卡片数据 */
export interface WorkbenchIndicators {
  /** 今日告警总数 */
  todayAlarmTotal: number
  /** 今日紧急告警数 */
  urgentCount: number
  /** 今日重要告警数 */
  importantCount: number
  /** 今日一般告警数 */
  normalCount: number
  /** 今日提示告警数 */
  noticeCount: number
  /** 待处理工单数（待接单+处理中） */
  pendingWorkOrderCount: number
  /** 设备总数 */
  deviceTotalCount: number
  /** 在线设备数（启用且在线） */
  deviceOnlineCount: number
  /** 设备在线率（百分比） */
  deviceOnlineRate: number
  /** AI识别调用次数（今日） */
  aiCallCount: number
}

/** 图表系列 */
export interface WorkbenchChartSeries {
  /** 系列名称 */
  name: string
  /** 系列数据（与 dates 下标对应） */
  data: number[]
}

/** 近7天告警趋势（按级别分线） */
export interface WorkbenchAlarmTrend {
  /** X轴日期（MM-dd） */
  dates: string[]
  /** 各级别折线系列（紧急/重要/一般/提示） */
  series: WorkbenchChartSeries[]
}

/** 近7天工单处置效率 */
export interface WorkbenchOrderTrend {
  /** X轴日期（MM-dd） */
  dates: string[]
  /** 每日已处置工单数 */
  finishedCounts: number[]
  /** 每日平均处置时长（分钟） */
  avgDisposalMinutes: number[]
}

/** 名称数值项（设备状态分布饼图） */
export interface WorkbenchNameValue {
  /** 名称 */
  name: string
  /** 数量 */
  value: number
}

/** 待复核告警项 */
export interface WorkbenchTodoReview {
  /** 告警ID */
  ticketId: string | number
  /** 告警编号 */
  ticketNo: string
  /** 通道名称 */
  channelName: string
  /** 告警等级：0提示 1一般 2重要 3紧急 */
  level: string
  /** 告警时间 */
  alarmTime: string
  /** 路由值班区域名称 */
  routeAreaName?: string
  /** 公共池标识（0否 1是） */
  poolFlag: number
}

/** 待处理工单项 */
export interface WorkbenchTodoOrder {
  /** 工单ID */
  orderId: string | number
  /** 工单编号 */
  orderNo: string
  /** 通道名称 */
  channelName: string
  /** 告警等级：0提示 1一般 2重要 3紧急 */
  level: string
  /** 状态：0待接单 1处理中 */
  status: string
  /** 派单时间 */
  dispatchTime: string
}

/** 工作台看板数据 */
export interface WorkbenchVo {
  /** 核心指标卡片 */
  indicators: WorkbenchIndicators
  /** 近7天告警趋势 */
  alarmTrend: WorkbenchAlarmTrend
  /** 近7天工单处置效率 */
  orderTrend: WorkbenchOrderTrend
  /** 设备状态分布（在线/离线/禁用） */
  deviceStatusPie: WorkbenchNameValue[]
  /** 待复核告警列表（最新5条） */
  todoReviews: WorkbenchTodoReview[]
  /** 待处理工单列表（最新5条） */
  todoWorkOrders: WorkbenchTodoOrder[]
}

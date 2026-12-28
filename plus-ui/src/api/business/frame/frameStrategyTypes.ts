// 抽帧策略管理类型定义（FR-12 抽帧服务管理）

/** 抽帧策略行（全局默认/通道级通用，NULL 字段表示继承全局） */
export interface FrameStrategyVo {
  /** 主键id（全局默认行固定为1） */
  id: number | string
  /** 策略范围：1全局默认 2通道级 */
  strategyScope?: number
  /** 设备主键 */
  channelId?: number | string
  /** 设备编码 */
  channelCode?: string
  /** 设备名称 */
  channelName?: string
  /** 视频云设备标识 */
  memberKey?: string
  /** 流类型：flv/rtmp/rtsp，NULL继承全局(默认flv) */
  streamType?: string
  /** 是否启用抽帧：0停用 1启用（全局行=抽帧服务总开关） */
  grabEnabled?: number
  /** 抽帧间隔(秒) */
  intervalSeconds?: number
  /** 每次执行抽帧张数(0=持续抽帧)，NULL继承全局 */
  grabCount?: number
  /** 持续抽帧单次会话上限(秒)，NULL继承全局 */
  sessionMaxSeconds?: number
  /** 生效时段开始 HH:mm */
  timeStart?: string
  /** 生效时段结束 HH:mm */
  timeEnd?: string
  /** 抽帧图片宽度(像素) */
  imageWidth?: number
  /** 抽帧图片高度(像素) */
  imageHeight?: number
  /** 图片质量(1-100) */
  imageQuality?: number
  /** 烟火置信度阈值(0-1) */
  confidenceThreshold?: number
  /** 告警冷却时间(秒) */
  cooldownSeconds?: number
  /** 拉流连接超时(毫秒) */
  connectTimeout?: number
  /** 拉流读取超时(毫秒) */
  readTimeout?: number
  /** 拉流失败重试次数 */
  retryCount?: number
  /** 重试退避间隔(秒) */
  retryBackoffSeconds?: number
  /** 连续失败N次自动暂停通道 */
  maxContinuousFail?: number
  /** 最小AI调用间隔(秒) */
  aiMinIntervalSeconds?: number
  /** AI识别并发上限 */
  aiConcurrency?: number
  /** AI连续失败N次触发退避 */
  backoffThreshold?: number
  /** AI失败退避时长(秒) */
  backoffSeconds?: number
  /** 最近抽帧时间 */
  lastGrabTime?: string
  /** 最近一次结果摘要 */
  lastResult?: string
  /** 连续失败次数 */
  continuousFail?: number
  /** 运行状态：1正常 2手动停用 3异常暂停 */
  runStatus?: number
}

/** 通道策略查询参数 */
export interface FrameStrategyQuery {
  pageNum?: number
  pageSize?: number
  /** 模糊搜索（设备名称/编码） */
  searchValue?: string
  /** 启用状态 */
  grabEnabled?: number | null
  /** 运行状态：1正常 2手动停用 3异常暂停 */
  runStatus?: number | null
}

/** 运行看板统计（FR-12.4 指标卡，含原FR-8.3指标） */
export interface FrameMonitorVo {
  /** 通道总数 */
  totalChannels: number
  /** 启用抽帧的通道数 */
  enabledChannels: number
  /** 异常暂停的通道数 */
  abnormalChannels: number
  /** 今日抽帧次数 */
  todayGrabCount: number
  /** 今日抽帧失败次数 */
  todayGrabFail: number
  /** 今日AI调用次数 */
  todayAiCount: number
  /** 今日AI调用成功率(%) */
  aiSuccessRate?: number
  /** 今日AI平均响应耗时(毫秒) */
  avgCostTime?: number
}

/** 抽帧/AI调用趋势点 */
export interface FrameTrendVo {
  /** 时间段（小时: yyyy-MM-dd HH:00:00 / 天: yyyy-MM-dd） */
  period: string
  /** 抽帧次数 */
  grabCount: number
  /** 抽帧失败次数 */
  grabFail: number
  /** AI调用次数 */
  aiCount: number
  /** AI调用失败次数 */
  aiFail: number
  /** AI平均响应耗时(毫秒) */
  avgCostTime?: number
}

/** 通道健康行 */
export interface ChannelHealthVo {
  /** 策略行主键 */
  id: number | string
  /** 设备主键 */
  channelId?: number | string
  /** 设备编码 */
  channelCode?: string
  /** 设备名称 */
  channelName?: string
  /** 是否启用抽帧：0停用 1启用 */
  grabEnabled?: number
  /** 抽帧间隔(秒) */
  intervalSeconds?: number
  /** 生效时段开始 */
  timeStart?: string
  /** 生效时段结束 */
  timeEnd?: string
  /** 运行状态：1正常 2手动停用 3异常暂停 */
  runStatus?: number
  /** 最近抽帧时间 */
  lastGrabTime?: string
  /** 最近一次结果摘要 */
  lastResult?: string
  /** 连续失败次数 */
  continuousFail?: number
  /** 今日抽帧次数 */
  todayGrabCount?: number
  /** 今日抽帧失败次数 */
  todayGrabFail?: number
  /** 今日AI调用次数 */
  todayAiCount?: number
  /** 今日AI调用失败次数 */
  todayAiFail?: number
  /** 今日AI平均响应耗时(毫秒) */
  todayAvgCostTime?: number
}

/** AI平台分布行（后端原始结构） */
export interface PlatformStatRow {
  /** 平台名称 */
  platform: string
  /** 调用次数 */
  cnt: number
  /** 成功次数 */
  succCnt: number
}

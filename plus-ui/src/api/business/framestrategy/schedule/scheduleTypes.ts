// 抽帧定时任务调度类型定义
// 字段对齐后端 FrameScheduleParamVo / FrameScheduleParamBo / FrameScheduleRoundVo / FrameTaskQuery / FrameTaskVo。

/** 调度参数（后端 FrameScheduleParamVo） */
export interface FrameScheduleParamVo {
  /** 抽帧总开关：1开启 0关闭 */
  enabled?: string
  /** 调度周期（秒） */
  cronSeconds?: number
  /** 调度明细保留天数 */
  detailKeepDays?: number
  /** 趋势保留轮数 */
  trendKeepRounds?: number
  /** 失败率告警阈值（百分比数值） */
  failRateThreshold?: number
  /** 上一轮执行时间 */
  lastRoundTime?: string
  /** 下一轮执行时间 */
  nextRoundTime?: string
  /** 最近一轮统计 */
  lastRound?: FrameScheduleRoundVo
}

/** 调度参数保存入参（后端 FrameScheduleParamBo） */
export interface FrameScheduleParamBo {
  /** 抽帧总开关：1开启 0关闭 */
  enabled?: string
  /** 调度明细保留天数，1~365 */
  detailKeepDays?: number
  /** 趋势保留轮数，1~240 */
  trendKeepRounds?: number
  /** 失败率告警阈值（百分比数值），1~100 */
  failRateThreshold?: number
}

/** 调度轮次（后端 FrameScheduleRoundVo） */
export interface FrameScheduleRoundVo {
  id?: string | number
  /** 轮次号 */
  roundNo?: string
  /** 开始时间 */
  beginTime?: string
  /** 结束时间 */
  endTime?: string
  /** 本轮耗时（毫秒） */
  costMs?: number
  /** 参与设备总数 */
  totalDevices?: number
  /** 生成任务数 */
  generatedCount?: number
  /** 成功投递数 */
  deliveredCount?: number
  /** 投递失败数 */
  deliverFailCount?: number
  /** 跳过数 */
  skipCount?: number
  /** 跳过摘要，形如 WINDOW:12,INTERVAL:8 */
  skipSummary?: string
  /** 失败摘要 */
  failSummary?: string
}

/** 调度明细查询条件（后端 FrameTaskQuery） */
export interface FrameTaskQuery extends PageQuery {
  /** 策略ID（策略抽帧详情按生成时刻快照归属精确匹配） */
  strategyId?: number | string
  /** 轮次号 */
  roundNo?: string
  /** 任务号 */
  taskNo?: string
  /** 设备编码 */
  deviceCode?: string
  /** 设备名称 */
  deviceName?: string
  /** 任务类型：1取流抽帧 */
  taskType?: string
  /** 任务状态：0已生成 1已投递 2执行中 3已完成 4已失败 5已跳过 */
  status?: string
  /** 跳过原因编码 */
  skipReason?: string
  /** 开始时间（yyyy-MM-dd HH:mm:ss，直接拼字段，不用 params） */
  beginTime?: string
  /** 结束时间（yyyy-MM-dd HH:mm:ss，直接拼字段，不用 params） */
  endTime?: string
}

/** 调度任务明细（后端 FrameTaskVo） */
export interface FrameTaskVo {
  id: string | number
  /** 任务号 */
  taskNo?: string
  /** 轮次号 */
  roundNo?: string
  /** 设备ID */
  deviceId?: string | number
  /** 设备编码 */
  deviceCode?: string
  /** 设备名称 */
  deviceName?: string
  /** 所属分组名称 */
  groupNames?: string
  /** 生效策略名称 */
  strategyName?: string
  /** 识别算法名称集合 */
  algoNames?: string[]
  /** 任务类型：1取流抽帧 */
  taskType?: string
  /** 任务类型名称 */
  taskTypeName?: string
  /** 任务状态：0已生成 1已投递 2执行中 3已完成 4已失败 5已跳过 */
  status?: string
  /** 任务状态名称 */
  statusName?: string
  /** 跳过原因编码 */
  skipReason?: string
  /** 跳过原因名称 */
  skipReasonName?: string
  /** 投递失败原因编码 */
  deliverFailReason?: string
  /** 投递失败原因名称 */
  deliverFailReasonName?: string
  /** 执行失败原因 */
  failReason?: string
  /** 抽帧时间 */
  grabTime?: string
  /** 开始时间 */
  beginTime?: string
  /** 结束时间 */
  endTime?: string
  /** 耗时（毫秒） */
  costMs?: number
  /** 执行节点主键（关联节点注册表；旧数据或节点已删除时可能为空） */
  nodeId?: number
  /** 执行节点名称（按主键关联展示，节点已删除展示「-」；历史数据无主键时为空） */
  nodeName?: string
  /** 复用图帧数（该任务已回写的帧中 reuse_hit=1 的数量；帧记录未回写时为 null） */
  reuseFrames?: number
  /** 本次取流帧数（该任务已回写的帧中 reuse_hit=0 的数量） */
  grabbedFrames?: number
}

/** 任务 AI 调用记录（后端 AiCallLogVo，每帧 × 每算法一条） */
export interface TaskAiLogVo {
  id?: string | number
  /** 调用编号 */
  callNo?: string
  /** 抽帧任务号 */
  taskNo?: string
  /** 帧编号 */
  frameNo?: string
  /** 抽帧记录ID（回溯帧图片） */
  grabRecordId?: number
  /** 设备编号 */
  deviceCode?: string
  /** 算法名称 */
  algoName?: string
  /** 算法版本 */
  algoVersion?: string
  /** AI平台编码 */
  aiPlatform?: string
  /** 请求数据JSON（BASE64 图片按配置截断保存） */
  requestData?: string
  /** 响应数据原文 */
  responseData?: string
  /** HTTP状态码 */
  httpStatus?: number
  /** 是否告警(0-否 1-是) */
  hasAlarm?: string
  /** 告警类型(fire/smoke/light) */
  alarmType?: string
  /** 置信度(0-1) */
  confidence?: number
  /** 是否成功(0-失败 1-成功) */
  success?: string
  /** 失败原因编码 */
  failReason?: string
  /** 失败原因中文名 */
  failReasonName?: string
  /** 错误信息 */
  errorMsg?: string
  /** 耗时(毫秒) */
  costTime?: number
  /** 重试次数 */
  retryCount?: number
  /** 调用时间 */
  createTime?: string
  /** 识别图片BASE64（按 grabRecordId 回溯） */
  imageBase64?: string
}
/** 策略抽帧详情视图（聚合策略身份上下文 + 各状态任务数量 + 任务分页） */
export interface StrategyDrillDownVo {
  /** 策略ID */
  strategyId?: number | string
  /** 策略名称；策略已被删除时为空，页面呈现「原策略已删除」 */
  strategyName?: string
  /** 各状态任务数量分布（key 为任务状态 0~5） */
  statusCounts?: Record<string, number>
  /** 名下任务分页 */
  tasks?: PageResult<FrameTaskVo>
}

/** 任务类型选项（与后端 FrameTaskTypeEnum 完全一致） */
export const frameTaskTypeOptions: DictItem[] = [
  { label: '取流抽帧', value: '1', elTagType: 'primary' },
  // 1222：策略「是否复用」=开时生成的是复用取图任务，历史任务也可能有 2，故选项与展示都保留
  { label: '复用取图', value: '2', elTagType: 'warning' }
]

/** 任务状态选项（与后端 FrameTaskStatusEnum 完全一致） */
export const frameTaskStatusOptions: DictItem[] = [
  { label: '已生成', value: '0', elTagType: 'info' },
  { label: '已投递', value: '1', elTagType: 'primary' },
  { label: '执行中', value: '2', elTagType: 'warning' },
  { label: '已完成', value: '3', elTagType: 'success' },
  { label: '已失败', value: '4', elTagType: 'danger' },
  { label: '已跳过', value: '5', elTagType: 'info' }
]

/** 跳过原因选项（与后端 FrameSkipReasonEnum 完全一致） */
export const frameSkipReasonOptions: DictItem[] = [
  { label: '非生效时段', value: '1', elTagType: 'info' },
  { label: '手动停用', value: '2', elTagType: 'info' },
  { label: '异常暂停', value: '3', elTagType: 'danger' },
  { label: '上次任务未完成', value: '4', elTagType: 'warning' },
  { label: '未命中策略', value: '5', elTagType: 'info' },
  { label: '间隔未到', value: '6', elTagType: 'info' }
]

/** 投递失败原因选项（与后端 FrameDeliverFailReasonEnum 完全一致） */
export const frameDeliverFailReasonOptions: DictItem[] = [
  { label: '队列不可用', value: '1', elTagType: 'danger' },
  { label: '消息体积超限', value: '2', elTagType: 'warning' }
]

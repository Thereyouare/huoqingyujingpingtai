// 通道抽帧策略（策略配置页）类型定义
// 字段严格对齐后端 FrameStrategyVo / FrameStrategyBo / FrameChannelStateVo / AlgoReferenceVo / EffectiveStrategyVo。
// 旧接口 api/business/frame/frameStrategyTypes.ts 中的废弃字段（策略范围、是否启用抽帧、持续抽帧会话上限、生效时段结束、
// 烟火置信度阈值、告警冷却时间、连续失败自动暂停开关、复用图是否参与告警）一律不出现，避免前端再维护第二套口径。

/** 策略分页查询条件（关键字用 PageQuery 自带的 searchValue 传递） */
export interface FrameStrategyQuery extends PageQuery {
  /** 策略名称（模糊匹配） */
  strategyName?: string
  /** 覆盖分组名称（模糊匹配） */
  groupName?: string
  /** 识别算法ID */
  algoId?: string | number
  /** 策略状态：0草稿 1生效 2停用 */
  status?: string
}

/**
 * 策略新增/修改入参
 * <p>
 * 只提交后端 FrameStrategyBo 声明且校验通过允许修改的字段：
 * 分组、抽帧参数、生效开始时刻、图片规格、识别算法与告警规则、拉流重试与复用参数。
 */
export interface FrameStrategyBo {
  /** 策略ID（新增时不传） */
  id?: string | number
  /** 策略名称 */
  strategyName?: string
  /** 是否全局策略：1是 0否（全局策略由后端预置，前端仅回传） */
  isGlobal?: number
  /** 覆盖分组ID集合；全局策略固定传 null */
  groupIds?: Array<string | number> | null
  /** 识别算法ID串（英文逗号分隔，b_ai_config.id） */
  algoIds?: string
  /** 绑定告警规则ID串（英文逗号分隔） */
  ruleIds?: string
  /** 流类型：flv / rtmp / rtsp */
  streamType?: string
  /** 抽帧间隔（秒），5~3600 */
  intervalSeconds?: number
  /** 单次抽帧张数，1~10 */
  grabCount?: number
  /** 生效时段开始时刻 HH:mm，留空表示全天 */
  timeStart?: string
  /** 图片宽度（像素），0 表示原始宽度 */
  imageWidth?: number
  /** 图片高度（像素），0 表示原始高度 */
  imageHeight?: number
  /** 图片质量 1~100 */
  imageQuality?: number
  /** 图片本地保留天数 1~365 */
  imageKeepDays?: number
  /** 连接超时（毫秒），1000~60000 */
  connectTimeout?: number
  /** 读取超时（毫秒），1000~60000 */
  readTimeout?: number
  /** 算法建连超时（秒），1~60，生成任务时快照进 b_frame_task.ai_connect_timeout_seconds */
  aiConnectTimeoutSeconds?: number
  /** 失败重试次数，0~10 */
  retryCount?: number
  /** 重试退避秒数，1~600 */
  retryBackoffSeconds?: number
  /** AI 调用最小间隔（秒），0~3600 */
  aiMinIntervalSeconds?: number
  /** AI 并发数，1~100 */
  aiConcurrency?: number
  /** 连续失败触发退避的阈值，1~100 */
  backoffThreshold?: number
  /** AI 退避秒数，10~3600 */
  backoffSeconds?: number
  /** 连续失败自动暂停阈值（次数），1~100 */
  pauseAfterFail?: number
  /** 是否复用：1 开（本策略任务复用取图、不拉流）/ 0 关（取流抽帧）；只决定任务类型 */
  reuseEnabled?: string
  /**
   * 复用时间（小时），0 表示不复用，随任务下发采集端（复用窗口时长）
   */
  reuseWindowHours?: number
  /** 策略状态：0草稿 1生效 2停用（仅回传，状态变更走专用接口） */
  status?: string
  /** 备注 */
  remark?: string
}

/** 策略展示对象（后端 FrameStrategyVo） */
export interface FrameStrategyVo {
  /** 策略ID */
  id: string | number
  /** 策略名称 */
  strategyName: string
  /** 是否全局策略：1是 0否 */
  isGlobal?: number
  /** 覆盖分组ID集合 */
  groupIds?: Array<string | number>
  /** 覆盖分组名称，后端以逗号串返回 */
  groupNames?: string
  /** 识别算法ID串（英文逗号分隔，b_ai_config.id） */
  algoIds?: string
  /** 识别算法名称集合（后端按 algoIds 回填） */
  algoNames?: string[]
  /** 绑定告警规则ID串（英文逗号分隔） */
  ruleIds?: string
  /** 绑定告警规则名称集合 */
  ruleNames?: string[]
  /** 绑定告警规则数量 */
  ruleCount?: number
  /** 命中设备数 */
  deviceCount?: number
  /** 流类型：flv / rtmp / rtsp */
  streamType?: string
  /** 抽帧间隔（秒） */
  intervalSeconds?: number
  /** 单次抽帧张数 */
  grabCount?: number
  /** 生效时段开始时刻 HH:mm，空表示全天 */
  timeStart?: string
  /** 图片宽度，0 表示原始宽度 */
  imageWidth?: number
  /** 图片高度，0 表示原始高度 */
  imageHeight?: number
  /** 图片质量 1~100 */
  imageQuality?: number
  /** 图片本地保留天数 1~365 */
  imageKeepDays?: number
  /** 连接超时（毫秒） */
  connectTimeout?: number
  /** 读取超时（毫秒） */
  readTimeout?: number
  /** 算法建连超时（秒）：调算法网关的建连等待上限 */
  aiConnectTimeoutSeconds?: number
  /** 失败重试次数 */
  retryCount?: number
  /** 重试退避秒数 */
  retryBackoffSeconds?: number
  /** AI 调用最小间隔（秒） */
  aiMinIntervalSeconds?: number
  /** AI 并发数 */
  aiConcurrency?: number
  /** 连续失败触发退避的阈值 */
  backoffThreshold?: number
  /** AI 退避秒数 */
  backoffSeconds?: number
  /** 连续失败自动暂停阈值（次数） */
  pauseAfterFail?: number
  /** 是否复用：1 开（复用取图）/ 0 关（取流抽帧） */
  reuseEnabled?: string
  /** 复用时间（小时），0 表示不复用，随任务下发采集端 */
  reuseWindowHours?: number
  /** 策略状态：0草稿 1生效 2停用 */
  status?: string
  /** 状态名称 */
  statusName?: string
  /** 运行状态摘要 */
  runStatusSummary?: string
  /** 备注 */
  remark?: string
  /** 创建时间 */
  createTime?: string
  /** 更新时间 */
  updateTime?: string
}

/** 设备最终生效策略（后端 EffectiveStrategyVo，供通道状态/详情联动） */
export interface EffectiveStrategyVo {
  strategyId?: string | number
  strategyName?: string
  isGlobal?: number
  /** 策略来源：GROUP 分组策略 / GLOBAL 全局默认 */
  source?: string
  /** 命中的分组名称 */
  matchedGroupNames?: string
  status?: string
  pauseAfterFail?: number
  intervalSeconds?: number
  grabCount?: number
  timeStart?: string
  streamType?: string
  imageWidth?: number
  imageHeight?: number
  imageQuality?: number
  imageKeepDays?: number
  connectTimeout?: number
  readTimeout?: number
  /** 算法建连超时（秒） */
  aiConnectTimeoutSeconds?: number
  retryCount?: number
  retryBackoffSeconds?: number
  aiMinIntervalSeconds?: number
  aiConcurrency?: number
  backoffThreshold?: number
  backoffSeconds?: number
  reuseWindowHours?: number
  /** 识别算法名称（逗号分隔，展示冗余） */
  algos?: string
  /** 识别算法ID串（逗号分隔，b_ai_config.id） */
  algoIds?: string
  ruleIds?: string
}

/** 设备通道状态查询条件 */
export interface FrameChannelStateQuery extends PageQuery {
  /** 设备编码 */
  deviceCode?: string
  /** 设备名称 */
  deviceName?: string
  /** 所属分组名称 */
  groupName?: string
  /** 运行状态：1正常 2手动停用 3异常暂停 */
  runStatus?: string
}

/** 设备通道状态（后端 FrameChannelStateVo） */
export interface FrameChannelStateVo {
  id: string | number
  deviceId: string | number
  deviceCode?: string
  deviceName?: string
  groupNames?: string
  strategyName?: string
  runStatus?: string
  runStatusName?: string
  lastGrabTime?: string
  lastTaskNo?: string
  lastResult?: string
  /** 连续失败次数 */
  continuousFail?: number
  /** 暂停原因 */
  pauseReason?: string
  /** 在线状态：1在线 0离线 */
  onlineStatus?: string
}

/** 算法引用情况（后端 AlgoReferenceVo） */
export interface AlgoReferenceVo {
  /** 算法ID */
  algoId?: string | number
  algoName?: string
  /** 引用该算法的策略数量 */
  strategyCount?: number
  /** 引用该算法的策略名称集合 */
  strategyNames?: string[]
}

/** 按策略手动抽帧结果（后端 FrameManualGrabVo） */
export interface FrameManualGrabVo {
  strategyId?: string | number
  strategyName?: string
  /** 生成任务数（= 覆盖设备数，人工停用不计入） */
  generatedCount?: number
  /** 投递成功数 */
  deliveredCount?: number
  /** 投递失败数（非运行中通道 + 消息投递失败） */
  failCount?: number
  /** 投递失败原因汇总，形如 QUEUE:2,STATE:1；无失败为空串 */
  failSummary?: string
  /** 业务提示（如人工停用跳过数、无覆盖设备）；正常触发为空 */
  message?: string
}

/** 批量停用通道入参 */
export interface FrameChannelBatchStopBo {
  deviceIds: Array<string | number>
  reason: string
}

/** 批量恢复通道入参 */
export interface FrameChannelBatchResumeBo {
  deviceIds: Array<string | number>
}

/** 策略状态选项（与后端 FrameStrategyStatusEnum 完全一致） */
export const frameStrategyStatusOptions: DictItem[] = [
  { label: '草稿', value: '0', elTagType: 'info' },
  { label: '生效', value: '1', elTagType: 'success' },
  { label: '停用', value: '2', elTagType: 'danger' }
]

/** 运行状态选项（与后端 FrameRunStatusEnum 完全一致） */
export const frameRunStatusOptions: DictItem[] = [
  { label: '正常', value: '1', elTagType: 'success' },
  { label: '手动停用', value: '2', elTagType: 'info' },
  { label: '异常暂停', value: '3', elTagType: 'danger' }
]

/** 流类型选项（后端 streamType 正则限定 flv/rtmp/rtsp） */
export const frameStreamTypeOptions: DictItem[] = [
  { label: 'FLV', value: 'flv', elTagType: 'primary' },
  { label: 'RTMP', value: 'rtmp', elTagType: 'primary' },
  { label: 'RTSP', value: 'rtsp', elTagType: 'primary' }
]

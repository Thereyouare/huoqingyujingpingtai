// 抽帧运行观测类型定义
// 字段对齐后端 FrameObserveVo / FrameTrendVo / FrameChannelHealthVo / FrameStageCostVo / FrameFailReasonStatVo。

/** 观测查询窗口：hours 对三个页签统一生效 */
export interface FrameObserveQuery {
  /** 统计窗口（小时）：1 / 6 / 24 / 72 */
  hours?: number
}

/** 趋势查询条件 */
export interface FrameTrendQuery extends FrameObserveQuery {
  /** 统计粒度：hour 按小时 / day 按天 */
  type?: string
}

/** 运行总览（后端 FrameObserveVo） */
export interface FrameObserveVo {
  /** 统计窗口（小时） */
  hours?: number
  /** 设备总数 */
  totalDevices?: number
  /** 活跃设备数 */
  activeDevices?: number
  /** 任务总数 */
  taskCount?: number
  /** 成功数 */
  doneCount?: number
  /** 失败数 */
  failCount?: number
  /** 跳过数 */
  skipCount?: number
  /** 成功率（百分比数值） */
  successRate?: number
  /** 失败率（百分比数值） */
  failRate?: number
  /** 平均总耗时（毫秒） */
  avgCostMs?: number
  /** 平均取流耗时（毫秒） */
  avgGrabCostMs?: number
  /** 样本数 */
  sampleCount?: number
  /** 失败率告警阈值（百分比数值） */
  failRateThreshold?: number
  /**
   * 平均接口耗时（毫秒）
   * <p>
   * 取 b_frame_task.api_begin_time → api_end_time 的均值，由执行端上报；
   * 样本为 0 时后端返回 null，页面显示「—」。
   */
  avgApiCostMs?: number | null
  /** 接口耗时样本数（api_begin_time 与 api_end_time 都有的任务数） */
  apiSampleCount?: number
}

/** 趋势点（后端 FrameTrendVo） */
export interface FrameTrendVo {
  /** 时间标签，按小时如 13:00，按天如 11-24 */
  label?: string
  /** 任务数 */
  taskCount?: number
  /** 成功数 */
  doneCount?: number
  /** 失败数 */
  failCount?: number
}

/** 通道健康度行（后端 FrameChannelHealthVo） */
export interface FrameChannelHealthVo {
  deviceId: string | number
  deviceCode?: string
  deviceName?: string
  /** 所属分组名称 */
  groupNames?: string
  /** 生效策略名称 */
  strategyName?: string
  /** 运行状态：1正常 2手动停用 3异常暂停 */
  runStatus?: string
  /** 运行状态名称 */
  runStatusName?: string
  /** 成功率（百分比数值） */
  successRate?: number
  /** 平均取流耗时（毫秒） */
  avgGrabCostMs?: number
  /** 失败次数 */
  failCount?: number
  /** 最近抽帧时间 */
  lastGrabTime?: string
  /** 健康度：1正常 2亚健康 3异常 */
  healthStatus?: string
  /** 健康度名称 */
  healthStatusName?: string
  /** 主要失败原因 */
  mainFailReason?: string
  /** 暂停原因 */
  pauseReason?: string
}

/** 阶段耗时行（后端 FrameStageCostVo） */
export interface FrameStageCostVo {
  /** 阶段编码：1取流 2解码 3编码 4推送 */
  stage?: string
  /** 阶段名称 */
  stageName?: string
  /** 平均耗时（毫秒） */
  avgMs?: number
  /** P95 耗时（毫秒） */
  p95Ms?: number
  /** 最大耗时（毫秒） */
  maxMs?: number
  /** 样本数 */
  sampleCount?: number
  /** 样本是否充足：false 时 P95 无参考意义，页面显示「样本不足」 */
  sampleEnough?: boolean
}

/** 失败原因统计（后端 FrameFailReasonStatVo） */
export interface FrameFailReasonStatVo {
  /** 失败原因文案 */
  reason?: string
  /** 次数 */
  count?: number
  /** 占比（百分比数值） */
  ratio?: number
  /** 调用类型编码（VIDEO_CLOUD/STREAM/GRAB/FILE/AI），来自 b_frame_call_log */
  callType?: string
  /** 调用类型中文名（后端已翻译） */
  callTypeName?: string
  /** 最近一次错误详情（同一条原因可能由不同异常触发，取最新一条） */
  lastError?: string
}

/** 健康度选项（与后端 FrameChannelHealthEnum 完全一致） */
export const frameHealthStatusOptions: DictItem[] = [
  { label: '正常', value: '1', elTagType: 'success' },
  { label: '亚健康', value: '2', elTagType: 'warning' },
  { label: '异常', value: '3', elTagType: 'danger' }
]

/** 阶段选项（与后端 FrameStageEnum 完全一致，后端已返回 stageName 时以返回值为准） */
export const frameStageOptions: DictItem[] = [
  { label: '取流', value: '1', elTagType: 'info' },
  { label: '解码', value: '2', elTagType: 'info' },
  { label: '编码', value: '3', elTagType: 'info' },
  { label: '推送', value: '4', elTagType: 'info' }
]

/** 观测窗口选项（三个页签共用） */
export const frameObserveWindowOptions: DictItem[] = [
  { label: '近 1 小时', value: '1' },
  { label: '近 6 小时', value: '6' },
  { label: '近 24 小时', value: '24' },
  { label: '近 72 小时', value: '72' }
]

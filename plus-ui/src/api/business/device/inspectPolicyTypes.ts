// 设备自动巡检类型定义

/** 判定方式：1 连续失败次数 / 2 离线时长 / 3 两者满足其一 */
export type InspectJudgeMode = '1' | '2' | '3'

/** 巡检策略查询参数 */
export interface DeviceInspectPolicyQuery extends PageQuery {
  /** 模糊搜索 */
  searchValue?: string

  /** 策略名称 */
  policyName?: string

  /** 判定方式 */
  judgeMode?: string

  /** 启用状态(0停用 1启用) */
  status?: string
}

/** 巡检策略表单数据 */
export interface DeviceInspectPolicyBo {
  /** 主键id */
  id?: string | number

  /** 策略名称 */
  policyName?: string

  /** 判定方式(1连续失败次数 2离线时长 3两者满足其一) */
  judgeMode?: string

  /** 连续失败次数阈值 */
  failThreshold?: number

  /** 离线时长阈值（分钟） */
  offlineMinutes?: number

  /** 巡检开始时间，格式 HH:mm:ss */
  inspectStartTime?: string

  /** 巡检间隔（分钟） */
  inspectIntervalMinutes?: number

  /** 巡检次数 */
  inspectTimes?: number

  /** 重复抑制窗口（小时） */
  suppressHours?: number

  /** 设备恢复在线时自动关闭工单(0否 1是) */
  autoClose?: string

  /** 启用状态(0停用 1启用) */
  status?: string

  /** 备注 */
  remark?: string

  /** 关联分组ID集合（一个分组只能关联一条策略） */
  groupIds?: Array<string | number>
}

/** 巡检策略视图数据 */
export interface DeviceInspectPolicyVo {
  /** 主键id */
  id: string | number

  /** 策略名称 */
  policyName: string

  /** 判定方式 */
  judgeMode: string

  /** 判定方式中文名 */
  judgeModeName: string

  /** 连续失败次数阈值 */
  failThreshold: number

  /** 离线时长阈值（分钟） */
  offlineMinutes: number

  /** 巡检开始时间，格式 HH:mm:ss */
  inspectStartTime: string

  /** 巡检间隔（分钟） */
  inspectIntervalMinutes: number

  /** 巡检次数 */
  inspectTimes: number

  /** 重复抑制窗口（小时） */
  suppressHours: number

  /** 设备恢复在线时自动关闭工单(0否 1是) */
  autoClose: string

  /** 启用状态(0停用 1启用) */
  status: string

  /** 最近一次执行时间 */
  lastRunTime?: string

  /** 备注 */
  remark?: string

  /** 关联分组ID集合 */
  groupIds?: Array<string | number>

  /** 关联分组名称集合 */
  groupNames?: string[]

  /** 关联分组数量 */
  groupCount?: number

  /** 覆盖设备总数 */
  deviceCount?: number

  /** 巡检时段描述，如 08:00 / 09:00 / 10:00 */
  scheduleDesc?: string

  /** 创建时间 */
  createTime?: string

  /** 更新时间 */
  updateTime?: string
}

/** 巡检策略执行汇总（策略详情页顶部统计卡与最近一次执行信息） */
export interface DeviceInspectPolicySummaryVo {
  /** 策略ID */
  policyId: string | number

  /** 关联分组数量 */
  groupCount: number

  /** 覆盖设备数量 */
  deviceCount: number

  /** 最近一次执行的异常设备数，从未执行时为 null */
  abnormalCount?: number | null

  /** 最近一次执行的记录ID */
  latestRecordId?: string | number | null

  /** 最近一次执行开始时间 */
  latestStartTime?: string | null

  /** 最近一次执行结束时间 */
  latestEndTime?: string | null

  /** 最近一次执行耗时（毫秒） */
  latestCostMs?: number | null

  /** 最近一次执行生成的工单数 */
  latestHitCount?: number | null

  /** 最近一次执行因抑制窗口跳过的设备数 */
  latestSuppressCount?: number | null

  /** 最近一次执行结果(0失败 1成功) */
  latestResult?: string | null

  /** 最近一次执行的失败原因 */
  latestFailReason?: string | null
}

/** 巡检执行记录 */
export interface DeviceInspectRecordVo {
  /** 主键id */
  id: string | number

  /** 巡检策略ID */
  policyId?: string | number

  /** 策略名称 */
  policyName?: string

  /** 本轮序号（当天第几次巡检） */
  roundNo?: number

  /** 巡检开始时间 */
  startTime?: string

  /** 巡检结束时间，执行中为空 */
  endTime?: string

  /** 巡检耗时（毫秒），执行中为空 */
  costMs?: number | null

  /** 巡检设备总数 */
  totalCount?: number

  /** 异常设备数 */
  abnormalCount?: number

  /** 实际生成工单数 */
  hitCount?: number

  /** 因抑制窗口跳过数 */
  suppressCount?: number

  /** 执行结果(0失败 1成功) */
  result?: string

  /** 失败原因 */
  failReason?: string
}

/** 巡检设备级明细 */
export interface DeviceInspectDetailVo {
  /** 主键id */
  id: string | number

  /** 巡检记录ID */
  recordId?: string | number

  /** 设备ID */
  deviceId?: string | number

  /** 设备名称 */
  deviceName?: string

  /** 设备接入编码 */
  deviceCode?: string

  /** 所属分组ID */
  groupId?: string | number

  /** 所属分组名称 */
  groupName?: string

  /** 巡检时在线状态(1在线 2离线 3异常) */
  onlineStatus?: number

  /** 巡检时连续失败次数 */
  continuousFail?: number

  /** 巡检时已离线分钟数 */
  offlineMinutes?: number

  /** 是否异常(0正常 1异常) */
  abnormal?: string

  /** 命中原因描述 */
  hitReason?: string

  /** 是否因抑制窗口跳过(0否 1是) */
  suppressed?: string

  /** 生成的工单ID */
  workOrderId?: string | number | null

  /** 生成的工单编号 */
  workOrderNo?: string | null
}

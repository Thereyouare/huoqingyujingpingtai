// 对接日志类型定义（FR-10）

/** 日志类型选项（与后端 IntegrationLogHelper.LOG_TYPE_ORDER 一致） */
export const logTypeOptions = [
  { label: '视频平台同步', value: 'video_sync', elTagType: 'info' },
  { label: '视频拉流', value: 'video_stream', elTagType: 'primary' },
  { label: 'AI识别', value: 'ai_recognize', elTagType: 'warning' },
  { label: '告警推送', value: 'alarm_push', elTagType: 'danger' },
  { label: '通知发送', value: 'notify_send', elTagType: 'success' }
]

/** 请求方向选项 */
export const directionOptions = [
  { label: '调用方(出站)', value: 'outbound', elTagType: 'primary' },
  { label: '被调用方(入站)', value: 'inbound', elTagType: 'info' }
]

/** 成功失败选项 */
export const successOptions = [
  { label: '成功', value: '1', elTagType: 'success' },
  { label: '失败', value: '0', elTagType: 'danger' }
]

/** 健康状态选项（接口状态监控看板，FR-10.2） */
export const healthStatusOptions = [
  { label: '正常', value: 'normal', elTagType: 'success' },
  { label: '异常', value: 'abnormal', elTagType: 'danger' },
  { label: '未调用', value: 'silent', elTagType: 'info' }
]

/** 对接日志查询参数 */
export interface IntegrationLogQuery extends PageQuery {
  /** 模糊搜索（接口名称/请求摘要/业务键/失败原因） */
  searchValue?: string

  /** 日志类型 */
  logType?: string

  /** 请求方向 */
  direction?: string

  /** 成功失败标识(0失败 1成功) */
  success?: string

  /** 业务关联键 */
  bizKey?: string
}

/** 对接日志视图数据 */
export interface IntegrationLogVo {
  /** 主键id */
  id: string | number

  /** 日志类型 */
  logType: string

  /** 接口名称 */
  apiName?: string

  /** 接口地址(完整请求URL) */
  apiUrl?: string

  /** 请求方向(outbound调用方出站 inbound被调用方入站) */
  direction?: string

  /** 请求参数摘要 */
  reqSummary?: string

  /** 响应状态码 */
  respCode?: string

  /** 返回参数摘要(响应体截断) */
  respSummary?: string

  /** 响应耗时(毫秒) */
  costMs?: number

  /** 成功失败标识(0失败 1成功) */
  success: string

  /** 失败原因 */
  failReason?: string

  /** 业务关联键 */
  bizKey?: string

  /** 调用时间 */
  callTime?: string

  /** 创建时间 */
  createTime?: string
}

/** 接口状态监控-按类型聚合行（FR-10.2） */
export interface IntegrationTypeStatVo {
  /** 日志类型 */
  logType: string

  /** 调用总次数 */
  total?: number

  /** 成功次数 */
  successCount?: number

  /** 平均耗时(毫秒) */
  avgCostMs?: number

  /** 最近调用时间 */
  lastCallTime?: string

  /** 连续失败次数 */
  consecutiveFails?: number

  /** 健康状态(normal正常 abnormal异常 silent未调用) */
  healthStatus: string
}

/** 接口状态监控-按天按类型趋势行（FR-10.2） */
export interface IntegrationTrendVo {
  /** 时间段（yyyy-MM-dd） */
  period: string

  /** 日志类型 */
  logType: string

  /** 调用次数 */
  total: number

  /** 成功次数 */
  successCount: number
}

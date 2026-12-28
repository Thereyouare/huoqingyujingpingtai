// 算法网关 - 算法调用记录类型定义
/**
 * 说明：调用记录由系统写入，页面只读（不提供新增、修改、删除）。
 * 失败原因收敛为 4 项：超时 / 服务不可达 / 返回格式异常 / 其他异常（字典 ai_fail_reason）。
 */

/** 查询参数 */
export interface CallLogQuery extends PageQuery {
  /** 调用编号（模糊） */
  callNo?: string
  /** 设备编号 = 设备编码 b_device_info.device_id（模糊） */
  deviceCode?: string
  /** 算法名称 */
  algoName?: string
  /** 是否成功：0失败 1成功 */
  success?: string
  /** 失败原因编码：1超时 2服务不可达 3返回格式异常 4其他异常 */
  failReason?: string
  /** 调用时间范围（开始，yyyy-MM-dd HH:mm:ss） */
  beginTime?: string
  /** 调用时间范围（结束，yyyy-MM-dd HH:mm:ss） */
  endTime?: string
}

/** 视图数据 */
export interface CallLogVo {
  id: string | number
  /** 调用编号，形如 AI202611200001 */
  callNo: string
  /** 设备编号（设备编码，不是通道编号） */
  deviceCode: string
  /** 设备名称（页面冗余展示，放详情用） */
  deviceName: string
  /** 帧编号，来自抽帧任务 */
  frameNo: string
  /** 算法名称 */
  algoName: string
  /** 算法版本 */
  algoVersion: string
  /** AI平台编码（字典 fire_ai_platform） */
  aiPlatform: string
  /** AI任务traceId */
  taskId: string
  requestData: string
  responseData: string
  httpStatus: number
  hasAlarm: string
  alarmType: string
  confidence: number
  bbox: string
  success: string
  /** 失败原因编码 */
  failReason: string
  failReasonName: string
  /** 失败原因自由文本（详细报错，供排查） */
  errorMsg: string
  costTime: number
  retryCount: number
  createTime: string
}

/** 调用统计（近 N 小时） */
export interface CallStatisticsVo {
  hours: number
  totalCount: number
  successCount: number
  failCount: number
  successRate: number
  avgCostTime: number
  alarmCount: number
}

/** 失败原因分布 */
export interface FailReasonStatVo {
  failReason: string
  failReasonName: string
  count: number
  /** 占失败总数的百分比 */
  ratio: number
}

/** 失败原因兜底选项（字典 ai_fail_reason 初始化前使用） */
export const AI_FAIL_REASON_FALLBACK: DictItem[] = [
  { label: '超时', value: '1', elTagType: 'warning', elTagClass: '' },
  { label: '服务不可达', value: '2', elTagType: 'danger', elTagClass: '' },
  { label: '返回格式异常', value: '3', elTagType: 'warning', elTagClass: '' },
  { label: '其他异常', value: '4', elTagType: 'info', elTagClass: '' }
]

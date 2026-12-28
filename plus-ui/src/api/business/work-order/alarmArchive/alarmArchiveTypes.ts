// 告警归档类型定义
/**
 * 查询参数
 * <p>
 * 归档记录由「工单关闭」和「告警标记误报」两个业务动作自动产生，
 * 页面只读，没有新增/修改/删除。
 */
export interface AlarmArchiveQuery extends PageQuery {
  /** 告警编号（模糊） */
  ticketNo?: string
  /** 设备名称（模糊） */
  channelName?: string
  /** 设备分组ID */
  groupId?: string | number
  /** 识别算法 */
  algo?: string
  /** 告警等级：1一般 2重要 3紧急 */
  level?: string
  /** 归档类型：1已闭环 2误报 */
  archiveType?: string
  /** 告警发生时间范围-开始 */
  beginTime?: string
  /** 告警发生时间范围-结束 */
  endTime?: string
  searchValue?: string
}

/**
 * 归档记录视图
 * <p>
 * 所有字段都是从告警表快照过来的：归档之后告警表再变动也不影响历史数据。
 */
export interface AlarmArchiveVo {
  id: string | number
  /** 来源告警ID */
  ticketId: string | number
  /** 告警编号 */
  ticketNo: string
  /** 设备ID */
  channelId: string | number
  /** 设备编码 */
  channelCode: string
  /** 设备名称 */
  channelName: string
  /** 设备分组ID */
  groupId: string | number
  /** 设备分组名称 */
  groupName: string
  /** 区域名称 */
  regionName: string
  /** 告警时间 */
  alarmTime: string
  /** 识别算法 */
  algo: string
  /** 识别结果编码 */
  alarmType: string
  /** 识别结果名称 */
  alarmTypeName: string
  /** 告警等级：1一般 2重要 3紧急 */
  level: string
  /** AI置信度 */
  aiConfidence: number
  /** 命中帧图片地址 */
  imageUrl: string
  /** 帧编号 */
  frameNo: string
  /** 帧时间 */
  frameTime: string
  /** 帧存储路径 */
  framePath: string
  /** 识别框位置 */
  bbox: string
  /** 命中的规则ID */
  matchRuleId: string | number
  /** 命中的规则名称 */
  matchRuleName: string
  /** 归档类型：1已闭环 2误报 */
  archiveType: string
  /** 归档时间 */
  archiveTime: string
  /** 复核人ID */
  auditUserId: string | number
  /** 复核人名称 */
  auditUserName: string
  /** 复核意见 */
  auditOpinion: string
  /** 误报原因 */
  falseReason: string
  /** 关联工单ID */
  workOrderId: string | number
  /** 关联工单编号 */
  workOrderNo: string
}

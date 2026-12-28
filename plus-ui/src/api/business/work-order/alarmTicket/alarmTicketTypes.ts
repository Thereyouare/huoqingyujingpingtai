// 告警记录类型定义
/** 查询参数 */
export interface AlarmTicketQuery extends PageQuery {
  ticketNo?: string
  channelName?: string
  regionName?: string
  /** 识别算法名称 */
  algo?: string
  /** 识别结果编码（fire / smoke 等），列表展示走 alarmTypeName */
  alarmType?: string
  level?: string
  /** 状态：0待复核 2误报 3已派单 4已闭环 */
  status?: string
  /** 复核范围：mine=我的待复核 pool=公共池 空=不过滤 */
  reviewScope?: string
  searchValue?: string
}

/** 告警复核操作数据（确认火情 / 标记误报 / 批量误报共用） */
export interface TicketAuditBo {
  /** 告警ID（单条操作） */
  ticketId?: string | number
  /** 告警ID列表（批量误报） */
  ticketIds?: (string | number)[]
  /** 复核说明（确认火情时必填） */
  auditOpinion?: string
  /** 误报原因（标记误报时必填） */
  falseReason?: string
  /** 处置人ID（确认火情时可选，不填则派给设备分组负责人） */
  assigneeUserId?: string | number
  /** 处置人名称 */
  assigneeUserName?: string
  /** 审核人ID（确认火情时必填） */
  auditorUserId?: string | number
  /** 审核人名称 */
  auditorUserName?: string
  /** 派单说明（可选） */
  dispatchRemark?: string
  /** 处置时限（可选，为空按告警等级默认阈值） */
  deadline?: string
}

/** 告警视图数据 */
export interface AlarmTicketVo {
  id: string | number
  /** 告警编号 */
  ticketNo: string
  channelId: string | number
  channelCode: string
  channelName: string
  regionName: string
  /** 告警时间 */
  alarmTime: string
  /** 识别算法名称 */
  algo: string
  /** 识别结果编码（fire / smoke），不直接展示给用户 */
  alarmType: string
  /** 识别结果中文名，列表页展示这个 */
  algoResultName: string
  /** 设备分组ID */
  groupId: string | number
  /** 设备分组名称 */
  groupName: string
  /** 命中帧编号 */
  frameNo: string
  /** 命中帧抽帧时间 */
  frameTime: string
  /** 命中帧存储路径 */
  framePath: string
  /** 命中规则名称 */
  matchRuleName: string
  /** 现场图片URL */
  imageUrl: string
  /** AI目标框坐标JSON */
  bbox: string
  /** AI置信度（0-1） */
  aiConfidence: number
  aiResponse: string
  /** 告警等级：1一般 2重要 3紧急 */
  level: string
  /** 状态：0待复核 2误报 3已派单 4已闭环 */
  status: string
  /** 复核人 */
  auditUserId: string | number
  auditUserName: string
  auditTime: string
  auditOpinion: string
  falseReason: string
  /** 关联工单ID（派单后回填） */
  workOrderId: string | number
  /** 关联工单编号，列表页可直接跳转工单 */
  workOrderNo: string
  /** 处置人（派单后冗余） */
  assigneeUserId: string | number
  assigneeUserName: string
  assignTime: string
  closeTime: string
  /** 路由目标值班区域名称 */
  routeAreaName: string
  /** 初始路由值班人员id */
  routeUserId: string | number
  /** 初始路由值班人员姓名 */
  routeUserName: string
  routeTime: string
  /** 公共池认领人id */
  claimUserId: string | number
  /** 公共池标识：0否 1是（查询时实时计算） */
  poolFlag: number
  /** 公共池认领人 */
  claimUserName: string
  claimTime: string
  /** 设备分组未配置负责人标记：1缺失 0正常 */
  groupOwnerMissingFlag: number
  createTime: string
  updateTime: string
}

/** 处置记录 */
export interface TicketDisposalVo {
  id: string | number
  /** 工单ID（字段名为兼容历史保留） */
  ticketId: string | number
  handlerUserId: string | number
  handlerUserName: string
  handlerTime: string
  /** 处置结果：1已扑灭 2误报 3需支援 4其他 */
  disposeResult: string
  handlerResult: string
  handlerImages: string
  handlerCost: number
  createTime: string
}

/** 告警/工单统计 */
export interface TicketStatisticsVo {
  todayTotal: number
  pendingCount: number
  todayConfirmed: number
  todayFalse: number
  confirmRate: number
  falseRate: number
  avgAuditTime: number
  avgDisposalTime: number
}

/** 确认火情弹窗的默认处置人（1207 R2） */
export interface AlarmConfirmDefaultVo {
  ticketId: string | number
  /** 派发对象所在设备分组ID，定位不到为 null */
  groupId: string | number | null
  groupName: string | null
  /** 分组是否配置了负责人ID串 */
  ownerConfigured: boolean
  /** 分组负责人数量（含已停用/已删除账号） */
  ownerCount: number
  /** 默认处置人（第一位存在且启用的负责人），取不到为 null */
  defaultAssigneeUserId: string | number | null
  defaultAssigneeUserName: string | null
  /** 是否多位负责人 */
  multipleOwner: boolean
  /** 直接给页面展示的提示语 */
  tip: string
}

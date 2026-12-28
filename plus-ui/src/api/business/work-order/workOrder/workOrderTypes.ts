// 工单类型定义（连续处置 + 指定审核人复核）
/**
 * 工单查询参数
 * 说明：status 是工单状态机（0待处理/1处理中/2待审核/3已完成/4已退回/5已作废），与告警状态是两套
 */
export interface WorkOrderQuery extends PageQuery {
  orderNo?: string
  sourceType?: string
  sourceDetail?: string
  groupId?: string | number
  channelName?: string
  regionName?: string
  level?: string
  status?: string
  assigneeUserId?: string | number
  auditorUserId?: string | number
  checkinStatus?: string
  /** 派单时间起（yyyy-MM-dd HH:mm:ss），后端 Date 类型直传 */
  beginDispatchTime?: string
  /** 派单时间止 */
  endDispatchTime?: string
}

/** 接单 / 签到入参（同一结构，签到时才带经纬度） */
export interface WorkOrderAcceptBo {
  workOrderId: string | number
  checkinLongitude?: number
  checkinLatitude?: number
}

/** 提交处置入参 */
export interface WorkOrderDisposalBo {
  workOrderId: string | number
  /** 处置结论：1已扑灭 2已控制 3需支援 4其他 */
  disposeResult?: string
  /** 火情现状：1已熄灭 2明火 3阴燃 4无火情 */
  fireStatus?: string
  /** 过火面积（亩） */
  burnedArea?: number
  /** 处置措施（多选，逗号分隔） */
  disposalAction?: string
  /** 是否需要支援：0否 1是 */
  needSupport?: string
  /** 处置说明（不少于10字符） */
  handlerResult?: string
  /** 现场照片（逗号分隔，非必填） */
  handlerImages?: string
  /** 处置耗时（分钟） */
  handlerCost?: number
}

/** 审核通过入参 */
export interface WorkOrderAuditBo {
  workOrderId: string | number
  auditOpinion?: string
}

/** 审核退回入参 */
export interface WorkOrderRejectBo {
  workOrderId: string | number
  rejectReason?: string
}

/** 转派入参 */
export interface WorkOrderTransferBo {
  workOrderId: string | number
  assigneeUserId?: string | number
  assigneeUserName?: string
  transferReason?: string
}

/** 作废入参（仅管理员） */
export interface WorkOrderVoidBo {
  workOrderId: string | number
  voidReason?: string
}

/** 工单列表视图数据 */
export interface WorkOrderVo {
  id: string | number
  /** 工单编号（WO+日期+序号） */
  orderNo: string
  /** 工单来源：ALARM火情告警 DEVICE设备异常 DEVICE_FAULT设备故障 NODE节点异常 */
  sourceType: string
  /** 来源说明（设备类工单记录设备名称/节点名称） */
  sourceDetail?: string
  groupId?: string | number
  groupName?: string
  alarmTicketId?: string | number
  /** 关联告警编号（设备类工单为空） */
  alarmNo?: string
  /** 告警现场图片 */
  imageUrl?: string
  alarmTime?: string
  /** 识别算法+结果名称（如 烟火识别-v2/有火） */
  algoResultName?: string
  channelId?: string | number
  channelCode?: string
  channelName?: string
  regionName?: string
  /** 紧急程度：1一般 2重要 3紧急；设备类工单为空 */
  level?: string
  /** 工单状态：0待处理 1处理中 2待审核 3已完成 4已退回 5已作废 */
  status: string
  assigneeUserId?: string | number
  assigneeUserName?: string
  /** 派单时指定的审核人 */
  auditorUserId?: string | number
  auditorUserName?: string
  dispatchUserId?: string | number
  dispatchUserName?: string
  dispatchTime?: string
  dispatchRemark?: string
  acceptTime?: string
  /** 签到状态：0未签到 1已签到 */
  checkinStatus?: string
  checkinTime?: string
  checkinLongitude?: number
  checkinLatitude?: number
  /** 最后一次提交处置时间 */
  finishTime?: string
  auditUserId?: string | number
  auditUserName?: string
  auditTime?: string
  /** 退回次数 */
  rejectCount?: number
  /** 最后一次退回原因 */
  lastRejectReason?: string
  voidUserId?: string | number
  voidUserName?: string
  voidTime?: string
  voidReason?: string
  createTime: string
  /** 操作按钮可见性（后端按当前登录人算好，前端不再自行判断） */
  canAccept?: boolean
  canDispose?: boolean
  canAudit?: boolean
  canTransfer?: boolean
  canVoid?: boolean
}

/** 工单留痕记录（全环节不可编辑、不可删除） */
export interface WorkOrderLogVo {
  id: string | number
  workOrderId: string | number
  workOrderNo: string
  /** 节点类型：GENERATE/ACCEPT/CHECKIN/TRANSFER/SUBMIT/AUDIT_PASS/AUDIT_REJECT/VOID */
  nodeType: string
  nodeName: string
  operatorId?: string | number
  operatorName: string
  beforeStatus?: string
  afterStatus?: string
  logContent?: string
  /** 转派时的原处置人 */
  fromAssignee?: string
  /** 转派后的新处置人 */
  toAssignee?: string
  createTime: string
}

/** 处置记录（一次提交一条，可多次） */
export interface TicketDisposalVo {
  id: string | number
  workOrderId: string | number
  handlerUserId: string | number
  handlerUserName: string
  handlerTime: string
  /** 处置结论：1已扑灭 2已控制 3需支援 4其他 */
  disposeResult: string
  /** 火情现状：1已熄灭 2明火 3阴燃 4无火情 */
  fireStatus?: string
  /** 过火面积（亩） */
  burnedArea?: number
  /** 处置措施（多选，逗号分隔） */
  disposalAction?: string
  /** 是否需要支援：0否 1是 */
  needSupport?: string
  handlerResult: string
  handlerImages?: string
  handlerCost?: number
  createTime: string
}

/** 工单详情（含关联告警、处置记录、流转留痕） */
export interface WorkOrderDetailVo {
  workOrder: WorkOrderVo
  alarmTicket?: import('../alarmTicket/alarmTicketTypes').AlarmTicketVo
  disposals: TicketDisposalVo[]
  logs: WorkOrderLogVo[]
}

/** 按处置人统计项 */
export interface WorkOrderAssigneeStat {
  assigneeUserName: string
  totalCount: number
  avgDisposalMinutes?: number
}

/** 工单统计 */
export interface WorkOrderStatisticsVo {
  /** 按状态统计数量：key=状态(0待处理/1处理中/2待审核/3已完成/4已退回/5已作废) */
  statusCounts: Record<string, number>
  /** 按处置人统计（已完成的工单） */
  assigneeStats: WorkOrderAssigneeStat[]
  /** 平均处置时长（分钟，派单→审核通过） */
  avgDisposalMinutes?: number
}

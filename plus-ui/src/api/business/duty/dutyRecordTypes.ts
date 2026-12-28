// 值班记录类型定义（FR-7.4）
/** 值班记录查询参数 */
export interface DutyRecordQuery extends PageQuery {
  /** 值班日期-开始(含) YYYY-MM-DD */
  beginDutyDate?: string
  /** 值班日期-结束(含) YYYY-MM-DD */
  endDutyDate?: string
  /** 值班区域id */
  areaId?: string | number
  /** 值班人员姓名（模糊匹配主/备） */
  userName?: string
}

/** 交接班登记参数 */
export interface DutyHandoverBo {
  /** 排班id */
  scheduleId: string | number
  /** 交接说明（待处理事项/注意事项） */
  handoverRemark: string
}

/** 值班记录视图数据（排班投影 + 复核统计，实时聚合） */
export interface DutyRecordVo {
  /** 排班id */
  scheduleId: string | number
  areaId: string | number
  /** 值班区域名称 */
  areaName: string
  /** 值班日期 YYYY-MM-DD */
  dutyDate: string
  shiftId: string | number
  /** 班次名称 */
  shiftName: string
  /** 班次开始时间 HH:mm */
  startTime: string
  /** 班次结束时间 HH:mm */
  endTime: string
  /** 是否跨天(0否 1是) */
  crossDay: number
  /** 主值班人员 */
  primaryUserName: string
  /** 备值班人员 */
  backupUserName: string
  /** 值班期间确认告警数 */
  confirmedCount: number
  /** 值班期间误报数 */
  falseCount: number
  /** 平均复核响应时长（分钟） */
  avgResponseMinutes: number
  /** 交接班记录数 */
  handoverCount: number
  /** 交接班记录（详情用） */
  handovers?: DutyHandoverVo[]
}

/** 交接班记录视图数据 */
export interface DutyHandoverVo {
  id: string | number
  scheduleId: string | number
  areaName: string
  dutyDate: string
  shiftName: string
  /** 交班人 */
  fromUserName: string
  /** 交接说明 */
  handoverRemark: string
  /** 交接时间 */
  createTime: string
}

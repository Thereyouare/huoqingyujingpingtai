// 值班班次类型定义

/** 班次表单数据 */
export interface DutyShiftBo {
  /** 主键id */
  id?: string | number

  /** 班次名称(白班/夜班等) */
  shiftName?: string

  /** 班次开始时间 HH:mm */
  startTime?: string

  /** 班次结束时间 HH:mm */
  endTime?: string

  /** 是否跨天(0否 1是)，为空时后端按结束时间小于开始时间自动判断 */
  crossDay?: number

  /** 显示排序 */
  sortOrder?: number

  /** 备注 */
  remark?: string
}

/** 班次视图数据 */
export interface DutyShiftVo {
  /** 主键id */
  id: string | number

  /** 班次名称 */
  shiftName: string

  /** 班次开始时间 HH:mm */
  startTime: string

  /** 班次结束时间 HH:mm */
  endTime: string

  /** 是否跨天(0否 1是) */
  crossDay: number

  /** 显示排序 */
  sortOrder: number

  /** 创建时间 */
  createTime?: string

  /** 备注 */
  remark?: string
}

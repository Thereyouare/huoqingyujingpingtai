// 值班排班类型定义
import type { DutyShiftBo, DutyShiftVo } from './dutyShiftTypes'

export type { DutyShiftBo, DutyShiftVo }

/** 排班分页查询参数 */
export interface DutyScheduleQuery extends PageQuery {
  /** 模糊搜索 */
  searchValue?: string

  /** 值班区域id */
  areaId?: string | number

  /** 班次id */
  shiftId?: string | number

  /** 值班日期 */
  dutyDate?: string

  /** 主值班人员id */
  primaryUserId?: string | number

  /** 备值班人员id */
  backupUserId?: string | number
}

/** 排班表单数据 */
export interface DutyScheduleBo {
  /** 主键id */
  id?: string | number

  /** 值班区域id */
  areaId?: string | number

  /** 班次id */
  shiftId?: string | number

  /** 值班日期 yyyy-MM-dd */
  dutyDate?: string

  /** 主值班人员id */
  primaryUserId?: string | number

  /** 备值班人员id */
  backupUserId?: string | number
}

/** 排班视图数据 */
export interface DutyScheduleVo {
  /** 主键id */
  id: string | number

  /** 值班区域id */
  areaId: string | number

  /** 值班区域名称 */
  areaName: string

  /** 班次id */
  shiftId: string | number

  /** 班次名称 */
  shiftName: string

  /** 班次开始时间 HH:mm */
  startTime?: string

  /** 班次结束时间 HH:mm */
  endTime?: string

  /** 是否跨天(0否 1是) */
  crossDay?: number

  /** 值班日期 yyyy-MM-dd */
  dutyDate: string

  /** 主值班人员id */
  primaryUserId?: string | number

  /** 主值班人员姓名 */
  primaryUserName?: string

  /** 备值班人员id */
  backupUserId?: string | number

  /** 备值班人员姓名 */
  backupUserName?: string
}

/** 批量排班参数 */
export interface DutyScheduleBatchBo {
  /** 值班区域id */
  areaId: string | number

  /** 班次id */
  shiftId: string | number

  /** 主值班人员id */
  primaryUserId: string | number

  /** 备值班人员id */
  backupUserId?: string | number

  /** 开始日期(含) yyyy-MM-dd */
  startDate: string

  /** 结束日期(含) yyyy-MM-dd */
  endDate: string

  /** 生效星期(1-7表示周一至周日)，为空表示每天生效 */
  weekdays?: number[]
}

/** 复制排班参数 */
export interface DutyScheduleCopyBo {
  /** 源日期 yyyy-MM-dd */
  sourceDate: string

  /** 目标日期 yyyy-MM-dd */
  targetDate: string

  /** 值班区域id，为空表示复制全部区域的排班 */
  areaId?: string | number
}

/** 当前在岗值班信息 */
export interface CurrentDutyVo {
  /** 值班区域id */
  areaId: string | number

  /** 值班区域名称 */
  areaName: string

  /** 班次id */
  shiftId: string | number

  /** 班次名称 */
  shiftName: string

  /** 班次开始时间 */
  startTime?: string

  /** 班次结束时间 */
  endTime?: string

  /** 是否跨天(0否 1是) */
  crossDay?: number

  /** 主值班人员id */
  primaryUserId?: string | number

  /** 主值班人员姓名 */
  primaryUserName?: string

  /** 备值班人员id */
  backupUserId?: string | number

  /** 备值班人员姓名 */
  backupUserName?: string

  /** 在岗人员姓名列表 */
  dutyUserNames?: string[]
}

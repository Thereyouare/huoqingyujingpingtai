// 值班班次 API
import type { DutyShiftBo, DutyShiftVo } from './dutyShiftTypes'

/**
 * 查询全部班次（按显示排序升序）
 * @returns 班次列表
 */
export const listDutyShifts = (): Result<DutyShiftVo[]> => {
  return http.get<DutyShiftVo[]>('/duty/dutyShift/listDutyShifts')
}

/**
 * 新增班次
 * @param data 班次表单数据
 * @returns 新增班次主键
 */
export const addDutyShift = (data: DutyShiftBo): Result<string | number> => {
  return http.post<string | number>('/duty/dutyShift/addDutyShift', data)
}

/**
 * 修改班次
 * @param data 班次表单数据
 * @returns 修改结果
 */
export const updateDutyShift = (data: DutyShiftBo): Result<void> => {
  return http.put<void>('/duty/dutyShift/updateDutyShift', data)
}

/**
 * 批量删除班次（已有排班引用的班次不允许删除）
 * @param ids 班次主键或主键数组
 * @returns 删除结果
 */
export const deleteDutyShifts = (ids: string | number | Array<string | number>): Result<void> => {
  return http.del<void>(`/duty/dutyShift/deleteDutyShifts/${ids}`)
}

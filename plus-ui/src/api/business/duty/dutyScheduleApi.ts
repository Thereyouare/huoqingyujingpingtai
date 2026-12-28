// 值班排班 API
import type { CurrentDutyVo, DutyScheduleBatchBo, DutyScheduleBo, DutyScheduleCopyBo, DutyScheduleQuery, DutyScheduleVo } from './dutyScheduleTypes'

/**
 * 分页查询排班
 * @param query 查询参数
 * @returns 排班分页数据
 */
export const pageDutySchedules = (query?: DutyScheduleQuery): Result<PageResult<DutyScheduleVo>> => {
  return http.get<PageResult<DutyScheduleVo>>('/duty/dutySchedule/pageDutySchedules', query)
}

/**
 * 查询日期范围内的排班（日历视图用）
 * @param startDate 开始日期(含) yyyy-MM-dd
 * @param endDate 结束日期(含) yyyy-MM-dd
 * @param areaId 值班区域id，可空表示全部区域
 * @returns 排班列表
 */
export const listDutySchedules = (startDate: string, endDate: string, areaId?: string | number): Result<DutyScheduleVo[]> => {
  return http.get<DutyScheduleVo[]>('/duty/dutySchedule/listDutySchedules', { startDate, endDate, areaId })
}

/**
 * 获取排班详细信息
 * @param id 排班主键
 * @returns 排班详情
 */
export const getDutySchedule = (id: string | number): Result<DutyScheduleVo> => {
  return http.get<DutyScheduleVo>(`/duty/dutySchedule/getDutySchedule/${id}`)
}

/**
 * 新增排班（主备人员至少一人，进行跨区域时间冲突检测）
 * @param data 排班表单数据
 * @returns 新增排班主键
 */
export const addDutySchedule = (data: DutyScheduleBo): Result<string | number> => {
  return http.post<string | number>('/duty/dutySchedule/addDutySchedule', data)
}

/**
 * 修改排班（进行跨区域时间冲突检测）
 * @param data 排班表单数据
 * @returns 修改结果
 */
export const updateDutySchedule = (data: DutyScheduleBo): Result<void> => {
  return http.put<void>('/duty/dutySchedule/updateDutySchedule', data)
}

/**
 * 批量删除排班
 * @param ids 排班主键或主键数组
 * @returns 删除结果
 */
export const deleteDutySchedules = (ids: string | number | Array<string | number>): Result<void> => {
  return http.del<void>(`/duty/dutySchedule/deleteDutySchedules/${ids}`)
}

/**
 * 批量排班：日期范围内按星期过滤逐日生成/覆盖排班
 * @param data 批量排班参数
 * @returns 实际生成的排班天数
 */
export const batchAddDutySchedules = (data: DutyScheduleBatchBo): Result<number> => {
  return http.post<number>('/duty/dutySchedule/batchAddDutySchedules', data)
}

/**
 * 复制排班：将源日期的排班复制到目标日期（覆盖式）
 * @param data 复制排班参数
 * @returns 复制的排班条数
 */
export const copyDutySchedule = (data: DutyScheduleCopyBo): Result<number> => {
  return http.post<number>('/duty/dutySchedule/copyDutySchedule', data)
}

/**
 * 当前在岗查询：根据当前时间匹配各区域班次（含跨天班次）
 * @param areaId 值班区域id，可空表示全部区域
 * @returns 在岗值班信息列表
 */
export const getCurrentDutyUsers = (areaId?: string | number): Result<CurrentDutyVo[]> => {
  return http.get<CurrentDutyVo[]>('/duty/dutySchedule/getCurrentDutyUsers', { areaId })
}

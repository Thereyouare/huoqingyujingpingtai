// 值班记录 API（FR-7.4：排班投影自动生成 + 复核统计 + 导出 + 交接班）
import type { DutyHandoverBo, DutyRecordQuery, DutyRecordVo } from './dutyRecordTypes'

/**
 * 分页查询值班记录（按日期倒序，含复核统计与交接次数）
 * @param query 查询参数
 * @returns {Result<PageResult<DutyRecordVo>>} 结果
 */
export const pageDutyRecords = (query?: DutyRecordQuery): Result<PageResult<DutyRecordVo>> => {
  return http.get<PageResult<DutyRecordVo>>('/duty/dutyRecord/pageDutyRecords', query)
}

/**
 * 查询值班记录详情（含交接班记录列表）
 * @param scheduleId 排班id
 * @returns {Result<DutyRecordVo>} 结果
 */
export const getDutyRecord = (scheduleId: string | number): Result<DutyRecordVo> => {
  return http.get<DutyRecordVo>(`/duty/dutyRecord/getDutyRecord/${scheduleId}`)
}

/**
 * 导出值班记录（按查询条件导出，不分页）
 * @param query 查询参数
 * @returns {Result<Blob>} Excel 文件流
 */
export const exportDutyRecords = (query?: DutyRecordQuery): Result<Blob> => {
  return http.post<Blob>('/duty/dutyRecord/exportDutyRecords', query, { responseType: 'blob' })
}

/**
 * 登记交接班（仅该班次主/备值班人员可登记，交接说明必填）
 * @param data 交接班数据
 * @returns {Result<string | number>} 交接记录主键
 */
export const addDutyHandover = (data: DutyHandoverBo): Result<string | number> => {
  return http.post<string | number>('/duty/dutyRecord/addDutyHandover', data)
}

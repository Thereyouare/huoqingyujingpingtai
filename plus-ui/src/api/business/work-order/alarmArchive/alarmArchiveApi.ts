// 告警归档 API
import type { AlarmArchiveQuery, AlarmArchiveVo } from './alarmArchiveTypes'

/**
 * 分页查询归档记录
 * @param query 查询参数
 * @returns {Result<PageResult<AlarmArchiveVo>>} 结果
 */
export const pageArchivedAlarmTickets = (query?: AlarmArchiveQuery): Result<PageResult<AlarmArchiveVo>> => {
  return http.get<PageResult<AlarmArchiveVo>>('/workorder/alarmArchive/pageArchivedAlarmTickets', query)
}

/**
 * 查询归档详情
 * @param id 归档记录ID
 * @returns {Result<AlarmArchiveVo>} 结果
 */
export const getArchivedAlarm = (id: string | number): Result<AlarmArchiveVo> => {
  return http.get<AlarmArchiveVo>(`/workorder/alarmArchive/getArchivedAlarm/${id}`)
}

/**
 * 导出归档记录
 * <p>
 * 导出走 `useDownload().exportExcel(...)` 直接触发浏览器下载，
 * 这里只提供路径，页面自行拼接查询条件。
 */
export const EXPORT_ARCHIVED_ALARM_URL = '/workorder/alarmArchive/exportArchivedAlarmTickets'

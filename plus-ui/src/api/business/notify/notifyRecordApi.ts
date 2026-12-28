// 通知记录 API（FR-11.3）
import type { NotifyRecordQuery, NotifyRecordVo } from './notifyRecordTypes'

/**
 * 分页查询通知记录
 * @param query 查询参数
 * @returns 记录分页数据
 */
export const pageNotifyRecords = (query?: NotifyRecordQuery): Result<PageResult<NotifyRecordVo>> => {
  return http.get<PageResult<NotifyRecordVo>>('/notify/notifyRecord/pageNotifyRecords', query)
}

/**
 * 获取通知记录详情
 * @param id 记录主键
 * @returns 记录详情
 */
export const getNotifyRecord = (id: string | number): Result<NotifyRecordVo> => {
  return http.get<NotifyRecordVo>(`/notify/notifyRecord/getNotifyRecord/${id}`)
}

/**
 * 手动重发通知（仅失败/重发中的记录可用，绕过去重窗口）
 * @param id 记录主键
 * @returns 重发结果说明
 */
export const resendNotifyRecord = (id: string | number): Result<string> => {
  return http.post<string>(`/notify/notifyRecord/resendNotifyRecord/${id}`)
}

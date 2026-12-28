// 通知渠道配置 API（FR-11.1）
import type { NotifyChannelBo, NotifyChannelQuery, NotifyChannelVo } from './notifyChannelTypes'

/**
 * 分页查询通知渠道
 * @param query 查询参数
 * @returns 渠道分页数据
 */
export const pageNotifyChannels = (query?: NotifyChannelQuery): Result<PageResult<NotifyChannelVo>> => {
  return http.get<PageResult<NotifyChannelVo>>('/notify/notifyChannel/pageNotifyChannels', query)
}

/**
 * 查询全部启用渠道列表（历史接口，兼容旧页面）
 * @returns 启用渠道列表
 */
export const listEnabledChannels = (): Result<NotifyChannelVo[]> => {
  return http.get<NotifyChannelVo[]>('/notify/notifyChannel/listEnabledChannels')
}

/**
 * 查询「启用且参数齐全」的渠道，供告警规则的触达方式下拉使用
 * @returns 可用渠道列表
 */
export const listAvailableChannels = (): Result<NotifyChannelVo[]> => {
  return http.get<NotifyChannelVo[]>('/notify/notifyChannel/listAvailableChannels')
}

/**
 * 获取通知渠道详细信息
 * @param id 渠道主键
 * @returns 渠道详情
 */
export const getNotifyChannel = (id: string | number): Result<NotifyChannelVo> => {
  return http.get<NotifyChannelVo>(`/notify/notifyChannel/getNotifyChannel/${id}`)
}

/**
 * 新增通知渠道
 * @param data 渠道表单数据（含凭证明文）
 * @returns 新增渠道主键
 */
export const addNotifyChannel = (data: NotifyChannelBo): Result<number> => {
  return http.post<number>('/notify/notifyChannel/addNotifyChannel', data)
}

/**
 * 修改通知渠道
 * @param data 渠道表单数据（凭证为空表示沿用原密文）
 * @returns 修改结果
 */
export const updateNotifyChannel = (data: NotifyChannelBo): Result<void> => {
  return http.put<void>('/notify/notifyChannel/updateNotifyChannel', data)
}

/**
 * 批量删除通知渠道
 * @param ids 渠道主键或主键数组
 * @returns 删除结果
 */
export const deleteNotifyChannels = (ids: string | number | Array<string | number>): Result<void> => {
  return http.del<void>(`/notify/notifyChannel/deleteNotifyChannels/${ids}`)
}

/**
 * 修改渠道状态（启用/停用）
 * @param id 渠道主键
 * @param channelStatus 目标状态(0停用 1启用)
 * @returns 修改结果
 */
export const changeNotifyChannelStatus = (id: string | number, channelStatus: number): Result<void> => {
  return http.put<void>(`/notify/notifyChannel/changeNotifyChannelStatus/${id}/${channelStatus}`)
}

/**
 * 渠道连通性测试（向当前操作人真实发一条测试通知）
 * @param id 渠道主键
 * @returns 测试结果说明
 */
export const testNotifyChannel = (id: string | number): Result<string> => {
  return http.post<string>(`/notify/notifyChannel/testNotifyChannel/${id}`)
}

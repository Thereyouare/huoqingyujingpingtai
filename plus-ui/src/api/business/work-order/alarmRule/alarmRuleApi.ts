// 告警规则 API
import type { AlarmRuleQuery, AlarmRuleBo, AlarmRuleVo, NotifyChannelOption } from './alarmRuleTypes'

/**
 * 查询告警规则列表
 * @param query 查询参数
 * @returns {Result<PageResult<AlarmRuleVo>>} 结果
 */
export const pageAlarmRules = (query?: AlarmRuleQuery): Result<PageResult<AlarmRuleVo>> => {
  return http.get<PageResult<AlarmRuleVo>>('/workorder/alarmRule/pageAlarmRules', query)
}

/**
 * 查询告警规则详细
 * @param id 告警规则ID
 * @returns {Result<AlarmRuleVo>} 结果
 */
export const getAlarmRule = (id: string | number): Result<AlarmRuleVo> => {
  return http.get<AlarmRuleVo>(`/workorder/alarmRule/getAlarmRule/${id}`)
}

/**
 * 新增告警规则
 * @param data 告警规则数据
 * @returns {Result<number>} 新增的规则ID
 */
export const addAlarmRule = (data: AlarmRuleBo): Result<number> => {
  return http.post<number>('/workorder/alarmRule/addAlarmRule', data)
}

/**
 * 修改告警规则
 * @param data 告警规则数据
 * @returns {Result<void>} 结果
 */
export const updateAlarmRule = (data: AlarmRuleBo): Result<void> => {
  return http.put<void>('/workorder/alarmRule/updateAlarmRule', data)
}

/**
 * 删除告警规则
 * @param ids 告警规则ID
 * @returns {Result<void>} 结果
 */
export const deleteAlarmRules = (ids: string | number | Array<string | number>): Result<void> => {
  return http.del<void>(`/workorder/alarmRule/deleteAlarmRules/${ids}`)
}

/**
 * 查询某算法下已被其他规则占用的识别结果编码
 * <p>
 * 前端拿到算法结果目录后，把这些编码排除掉，剩下的才是可选项。
 * @param algoId 识别算法ID
 * @param excludeRuleId 排除的规则ID（编辑时传自身ID）
 * @returns {Result<string[]>} 已占用的识别结果编码列表
 */
export const listOccupiedResults = (algoId: string | number, excludeRuleId?: string | number): Result<string[]> => {
  return http.get<string[]>('/workorder/alarmRule/listOccupiedResults', { algoId, excludeRuleId })
}

/**
 * 查询占用指定「算法 + 识别结果」的规则
 * <p>
 * 保存前先查一次，能给用户一句「已被规则 X 占用」，而不是抛数据库异常。
 * @param algoId 识别算法ID
 * @param alarmType 识别结果编码
 * @param excludeRuleId 排除的规则ID
 * @returns {Result<AlarmRuleVo | null>} 占用规则，没有占用时 data 为 null
 */
export const getResultOccupant = (algoId: string | number, alarmType: string, excludeRuleId?: string | number): Result<AlarmRuleVo | null> => {
  return http.get<AlarmRuleVo | null>('/workorder/alarmRule/getResultOccupant', { algoId, alarmType, excludeRuleId })
}

/**
 * 查询可用触达方式（启用的通知渠道）
 * @returns {Result<NotifyChannelOption[]>} 启用的通知渠道列表
 */
export const listEnabledChannels = (): Result<NotifyChannelOption[]> => {
  return http.get<NotifyChannelOption[]>('/workorder/alarmRule/listEnabledChannels')
}

/**
 * 修改规则启用状态
 * <p>
 * 启用前后端会再校验一次「算法 + 识别结果」是否被其他规则占用，
 * 所以这里不能直接复用 updateAlarmRule。
 * @param id 规则ID
 * @param status 目标状态 0停用 1启用
 * @returns {Result<void>} 结果
 */
export const updateRuleStatus = (id: string | number, status: string): Result<void> => {
  return http.put<void>(`/workorder/alarmRule/updateRuleStatus/${id}/${status}`)
}

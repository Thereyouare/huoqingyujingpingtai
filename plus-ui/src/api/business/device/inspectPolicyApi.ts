// 设备自动巡检 API
import type { DeviceGroupVo } from './deviceGroupTypes'
import type {
  DeviceInspectDetailVo,
  DeviceInspectPolicyBo,
  DeviceInspectPolicyQuery,
  DeviceInspectPolicySummaryVo,
  DeviceInspectPolicyVo,
  DeviceInspectRecordVo
} from './inspectPolicyTypes'

/**
 * 分页查询巡检策略
 * @param query 查询参数
 * @returns 巡检策略分页数据
 */
export const pageInspectPolicies = (query?: DeviceInspectPolicyQuery): Result<PageResult<DeviceInspectPolicyVo>> => {
  return http.get<PageResult<DeviceInspectPolicyVo>>('/device/inspectPolicy/pageInspectPolicies', query)
}

/**
 * 获取巡检策略详细信息
 * @param id 策略主键
 * @returns 策略详情
 */
export const getInspectPolicy = (id: string | number): Result<DeviceInspectPolicyVo> => {
  return http.get<DeviceInspectPolicyVo>(`/device/inspectPolicy/getInspectPolicy/${id}`)
}

/**
 * 新增巡检策略
 * @param data 策略表单数据
 * @returns 新增策略主键
 */
export const addInspectPolicy = (data: DeviceInspectPolicyBo): Result<string | number> => {
  return http.post<string | number>('/device/inspectPolicy/addInspectPolicy', data)
}

/**
 * 修改巡检策略
 * @param data 策略表单数据
 * @returns 修改结果
 */
export const updateInspectPolicy = (data: DeviceInspectPolicyBo): Result<void> => {
  return http.put<void>('/device/inspectPolicy/updateInspectPolicy', data)
}

/**
 * 批量删除巡检策略
 * @param ids 策略主键或主键数组
 * @returns 删除结果
 */
export const deleteInspectPolicies = (ids: string | number | Array<string | number>): Result<void> => {
  return http.del<void>(`/device/inspectPolicy/deleteInspectPolicies/${ids}`)
}

/**
 * 查询可被当前策略关联的分组（已被其他策略占用的分组不会返回）
 * @param policyId 当前策略主键，新增时不传
 * @returns 可用分组列表
 */
export const listInspectAvailableGroups = (policyId?: string | number): Result<DeviceGroupVo[]> => {
  return http.get<DeviceGroupVo[]>('/device/inspectPolicy/listAvailableGroups', policyId ? { policyId } : undefined)
}

/**
 * 查询巡检策略已关联的分组
 * @param policyId 策略主键
 * @returns 关联分组列表
 */
export const listInspectPolicyGroups = (policyId: string | number): Result<DeviceGroupVo[]> => {
  return http.get<DeviceGroupVo[]>(`/device/inspectPolicy/listPolicyGroups/${policyId}`)
}

/**
 * 查询策略最近若干天的执行记录
 * @param policyId 策略主键
 * @param days 回溯天数，默认 1（当天），上限 31
 * @returns 执行记录列表
 */
export const listInspectRecords = (policyId: string | number, days = 1): Result<DeviceInspectRecordVo[]> => {
  return http.get<DeviceInspectRecordVo[]>(`/device/inspectRecord/listInspectRecords/${policyId}`, { days })
}

/**
 * 查询某台设备最近若干天被巡检过的轮次（设备维度，与当前绑定策略无关）
 * @param deviceId 设备主键
 * @param days 回溯天数，默认 3，上限 31
 * @returns 执行记录列表
 */
export const listInspectRecordsByDevice = (deviceId: string | number, days = 3): Result<DeviceInspectRecordVo[]> => {
  return http.get<DeviceInspectRecordVo[]>(`/device/inspectRecord/listInspectRecordsByDevice/${deviceId}`, { days })
}

/**
 * 查询某一条巡检记录下的设备级明细
 * @param recordId 巡检记录主键
 * @returns 明细列表
 */
export const listInspectDetails = (recordId: string | number): Result<DeviceInspectDetailVo[]> => {
  return http.get<DeviceInspectDetailVo[]>(`/device/inspectRecord/listInspectDetails/${recordId}`)
}

/**
 * 查询策略执行汇总（统计卡与最近一次执行信息）
 * @param policyId 策略主键
 * @returns 汇总数据
 */
export const getInspectSummary = (policyId: string | number): Result<DeviceInspectPolicySummaryVo> => {
  return http.get<DeviceInspectPolicySummaryVo>(`/device/inspectRecord/getInspectSummary/${policyId}`)
}

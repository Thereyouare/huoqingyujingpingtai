// 设备分组管理 API
import type {
  DeviceGroupAssignBo,
  DeviceGroupBo,
  DeviceGroupQuery,
  DeviceGroupVo,
  GroupFrameStrategyVo
} from './deviceGroupTypes'
import type { DeviceInfoVo } from './deviceInfoTypes'

/**
 * 分页查询设备分组
 * @param query 查询参数
 * @returns 设备分组分页数据
 */
export const pageDeviceGroups = (query?: DeviceGroupQuery): Result<PageResult<DeviceGroupVo>> => {
  return http.get<PageResult<DeviceGroupVo>>('/device/deviceGroup/pageDeviceGroups', query)
}

/**
 * 查询全部分组列表（下拉选择用）
 * @returns 全部分组列表
 */
export const listDeviceGroups = (): Result<DeviceGroupVo[]> => {
  return http.get<DeviceGroupVo[]>('/device/deviceGroup/listDeviceGroups')
}

/**
 * 获取设备分组详细信息
 * @param id 分组主键
 * @returns 分组详情
 */
export const getDeviceGroup = (id: string | number): Result<DeviceGroupVo> => {
  return http.get<DeviceGroupVo>(`/device/deviceGroup/getDeviceGroup/${id}`)
}

/**
 * 查询分组下的设备列表
 * @param groupId 分组主键
 * @returns 分组内设备列表（含生效抽帧策略与来源，供详情页「成员设备」Tab 展示）
 */
export const listGroupDevices = (groupId: string | number): Result<DeviceInfoVo[]> => {
  return http.get<DeviceInfoVo[]>(`/device/deviceGroup/listGroupDevices/${groupId}`)
}

/**
 * 查询覆盖某分组的抽帧策略
 * @param groupId 分组主键
 * @returns 覆盖情况；未被覆盖时 covered=false
 */
export const getGroupFrameStrategy = (groupId: string | number): Result<GroupFrameStrategyVo> => {
  return http.get<GroupFrameStrategyVo>(`/device/deviceGroup/getGroupFrameStrategy/${groupId}`)
}

/**
 * 新增设备分组
 * @param data 分组表单数据
 * @returns 新增分组主键
 */
export const addDeviceGroup = (data: DeviceGroupBo): Result<string | number> => {
  return http.post<string | number>('/device/deviceGroup/addDeviceGroup', data)
}

/**
 * 修改设备分组
 * @param data 分组表单数据
 * @returns 修改结果
 */
export const updateDeviceGroup = (data: DeviceGroupBo): Result<void> => {
  return http.put<void>('/device/deviceGroup/updateDeviceGroup', data)
}

/**
 * 批量删除设备分组
 * @param ids 分组主键或主键数组
 * @returns 删除结果
 */
export const deleteDeviceGroups = (ids: string | number | Array<string | number>): Result<void> => {
  return http.del<void>(`/device/deviceGroup/deleteDeviceGroups/${ids}`)
}

/**
 * 批量添加设备到分组
 * @param data 分组id和设备id集合
 * @returns 实际新增关联数量
 */
export const addGroupDevices = (data: DeviceGroupAssignBo): Result<number> => {
  return http.post<number>('/device/deviceGroup/addGroupDevices', data)
}

/**
 * 从分组批量移除设备
 * @param data 分组id和设备id集合
 * @returns 实际移除关联数量
 */
export const removeGroupDevices = (data: DeviceGroupAssignBo): Result<number> => {
  return http.post<number>('/device/deviceGroup/removeGroupDevices', data)
}

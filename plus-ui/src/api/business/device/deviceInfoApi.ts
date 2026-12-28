// 设备信息管理 API
import type { DeviceInfoBo, DeviceInfoQuery, DeviceInfoVo, DeviceMediaPlayQuery, DeviceMediaPlayVo } from './deviceInfoTypes'

/**
 * 分页查询设备信息
 * @param query 查询参数
 * @returns 设备分页数据
 */
export const pageDeviceInfos = (query?: DeviceInfoQuery): Result<PageResult<DeviceInfoVo>> => {
  return http.get<PageResult<DeviceInfoVo>>('/device/deviceInfo/pageDeviceInfos', query)
}

/**
 * 获取设备详细信息
 * @param id 设备主键
 * @returns 设备详情
 */
export const getDeviceInfo = (id: string | number): Result<DeviceInfoVo> => {
  return http.get<DeviceInfoVo>(`/device/deviceInfo/getDeviceInfo/${id}`)
}

/**
 * 新增设备信息
 * @param data 设备表单数据
 * @returns 新增设备主键
 */
export const addDeviceInfo = (data: DeviceInfoBo): Result<string | number> => {
  return http.post<string | number>('/device/deviceInfo/addDeviceInfo', data)
}

/**
 * 修改设备信息
 * @param data 设备表单数据
 * @returns 修改结果
 */
export const updateDeviceInfo = (data: DeviceInfoBo): Result<void> => {
  return http.put<void>('/device/deviceInfo/updateDeviceInfo', data)
}

/**
 * 批量删除设备信息
 * @param ids 设备主键或主键数组
 * @returns 删除结果
 */
export const deleteDeviceInfos = (ids: string | number | Array<string | number>): Result<void> => {
  return http.del<void>(`/device/deviceInfo/deleteDeviceInfos/${ids}`)
}

/**
 * 获取设备实时播放地址
 * @param query memberKey和设备编码
 * @returns 设备实时播放地址
 */
export const getDeviceMediaPlay = (query: DeviceMediaPlayQuery): Result<DeviceMediaPlayVo> => {
  return http.get<DeviceMediaPlayVo>('/tyDeviceMedia/mediaPlay', query)
}

/**
 * 获取设备实时播放地址（FR-4.2：按设备主键，自动带设备租户标识）
 * @param id 设备主键
 * @returns flvUrl/rtmpUrl/rtspUrl
 */
export const getDevicePlayUrl = (id: string | number): Result<Record<string, string>> => {
  return http.get<Record<string, string>>(`/device/deviceInfo/getDevicePlayUrl/${id}`)
}

/**
 * 批量启用/禁用设备（FR-4.1 批量操作）
 * @param ids 设备主键集合
 * @param deviceStatus 设备状态：0禁用 1启用
 */
export const batchChangeDeviceStatus = (ids: Array<string | number>, deviceStatus: number): Result<void> => {
  return http.put<void>('/device/deviceInfo/batchChangeDeviceStatus', null, { params: { ids: ids.join(','), deviceStatus } })
}

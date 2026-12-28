// 值班区域管理 API
import type { DutyAreaBindBo, DutyAreaBo, DutyAreaQuery, DutyAreaVo } from './dutyAreaTypes'

/**
 * 分页查询值班区域
 * @param query 查询参数
 * @returns 值班区域分页数据
 */
export const pageDutyAreas = (query?: DutyAreaQuery): Result<PageResult<DutyAreaVo>> => {
  return http.get<PageResult<DutyAreaVo>>('/duty/dutyArea/pageDutyAreas', query)
}

/**
 * 查询全部值班区域列表（下拉选择用）
 * @returns 全部区域列表
 */
export const listDutyAreas = (): Result<DutyAreaVo[]> => {
  return http.get<DutyAreaVo[]>('/duty/dutyArea/listDutyAreas')
}

/**
 * 获取值班区域详细信息
 * @param id 区域主键
 * @returns 区域详情（含绑定分组id集合）
 */
export const getDutyArea = (id: string | number): Result<DutyAreaVo> => {
  return http.get<DutyAreaVo>(`/duty/dutyArea/getDutyArea/${id}`)
}

/**
 * 新增值班区域
 * @param data 区域表单数据
 * @returns 新增区域主键
 */
export const addDutyArea = (data: DutyAreaBo): Result<string | number> => {
  return http.post<string | number>('/duty/dutyArea/addDutyArea', data)
}

/**
 * 修改值班区域
 * @param data 区域表单数据
 * @returns 修改结果
 */
export const updateDutyArea = (data: DutyAreaBo): Result<void> => {
  return http.put<void>('/duty/dutyArea/updateDutyArea', data)
}

/**
 * 批量删除值班区域
 * @param ids 区域主键或主键数组
 * @returns 删除结果
 */
export const deleteDutyAreas = (ids: string | number | Array<string | number>): Result<void> => {
  return http.del<void>(`/duty/dutyArea/deleteDutyAreas/${ids}`)
}

/**
 * 绑定设备分组（全量替换）
 * @param data 区域id和分组id集合
 * @returns 实际绑定分组数量
 */
export const bindDeviceGroups = (data: DutyAreaBindBo): Result<number> => {
  return http.post<number>('/duty/dutyArea/bindDeviceGroups', data)
}

/**
 * 修改区域状态（启用/禁用）
 * @param id 区域主键
 * @param areaStatus 目标状态(0禁用 1启用)
 * @returns 修改结果
 */
export const changeDutyAreaStatus = (id: string | number, areaStatus: number): Result<void> => {
  return http.put<void>(`/duty/dutyArea/changeDutyAreaStatus/${id}/${areaStatus}`)
}

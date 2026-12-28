// 算法网关 - 算法结果 API
import type { AlgoResultQuery, AlgoResultBo, AlgoResultVo } from './algoResultTypes'

/**
 * 查询算法结果分页列表
 * @param query 查询参数
 * @returns {Result<PageResult<AlgoResultVo>>} 结果
 */
export const pageAlgoResults = (query?: AlgoResultQuery): Result<PageResult<AlgoResultVo>> => {
  return http.get<PageResult<AlgoResultVo>>('/fire/algoResult/pageAlgoResults', query)
}

/**
 * 查询算法结果详情
 * @param id 结果ID
 * @returns {Result<AlgoResultVo>} 结果
 */
export const getAlgoResult = (id: string | number): Result<AlgoResultVo> => {
  return http.get<AlgoResultVo>(`/fire/algoResult/getAlgoResult/${id}`)
}

/**
 * 新增算法结果（同一算法下结果编码唯一，后端校验）
 * @param data 结果数据
 * @returns {Result<string | number>} 新增ID
 */
export const addAlgoResult = (data: AlgoResultBo): Result<string | number> => {
  return http.post<string | number>('/fire/algoResult/addAlgoResult', data)
}

/**
 * 修改算法结果（所属算法编辑态不允许改）
 * @param data 结果数据
 * @returns {Result<void>} 结果
 */
export const updateAlgoResult = (data: AlgoResultBo): Result<void> => {
  return http.put<void>('/fire/algoResult/updateAlgoResult', data)
}

/**
 * 删除算法结果（被告警规则引用时后端会拒绝）
 * @param ids 结果ID
 * @returns {Result<void>} 结果
 */
export const deleteAlgoResults = (ids: string | number | Array<string | number>): Result<void> => {
  return http.del<void>(`/fire/algoResult/deleteAlgoResults/${ids}`)
}

/**
 * 启用/停用算法结果
 * <p>
 * 停用后不再出现在告警规则的结果下拉里，但已关联的规则保留（不断链）。
 * @param id 结果ID
 * @param status 0停用 1启用
 * @returns {Result<void>} 结果
 */
export const changeAlgoResultStatus = (id: string | number, status: string): Result<void> => {
  return http.put<void>(`/fire/algoResult/changeAlgoResultStatus/${id}/${status}`)
}

/**
 * 查询某算法下已启用的结果选项（告警规则「识别结果」下拉用）
 * @param algoId 算法ID
 * @returns {Result<AlgoResultVo[]>} 结果列表
 */
export const listEnabledResultsByAlgoId = (algoId: string | number): Result<AlgoResultVo[]> => {
  return http.get<AlgoResultVo[]>('/fire/algoResult/listEnabledResultsByAlgoId', { algoId })
}

/**
 * 统计某条结果被告警规则引用的次数
 * @param id 结果ID
 * @returns {Result<number>} 引用次数
 */
export const countResultReferences = (id: string | number): Result<number> => {
  return http.get<number>(`/fire/algoResult/countResultReferences/${id}`)
}

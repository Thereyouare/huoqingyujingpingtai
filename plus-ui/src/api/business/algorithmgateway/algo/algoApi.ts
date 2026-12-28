// 算法网关 - 算法目录 API
import type { AlgoQuery, AlgoBo, AlgoVo, AlgoOption } from './algoTypes'

/**
 * 查询算法目录分页列表
 * @param query 查询参数
 * @returns {Result<PageResult<AlgoVo>>} 结果
 */
export const pageAlgos = (query?: AlgoQuery): Result<PageResult<AlgoVo>> => {
  return http.get<PageResult<AlgoVo>>('/fire/aiConfig/pageAiConfigs', query)
}

/**
 * 查询算法详情
 * @param id 算法ID
 * @returns {Result<AlgoVo>} 结果
 */
export const getAlgo = (id: string | number): Result<AlgoVo> => {
  return http.get<AlgoVo>(`/fire/aiConfig/getAiConfig/${id}`)
}

/**
 * 新增算法（名称+版本唯一，后端校验）
 * @param data 算法数据
 * @returns {Result<string | number>} 新增ID
 */
export const addAlgo = (data: AlgoBo): Result<string | number> => {
  return http.post<string | number>('/fire/aiConfig/addAiConfig', data)
}

/**
 * 修改算法
 * @param data 算法数据
 * @returns {Result<void>} 结果
 */
export const updateAlgo = (data: AlgoBo): Result<void> => {
  return http.put<void>('/fire/aiConfig/updateAiConfig', data)
}

/**
 * 删除算法（被抽帧策略引用或有结果时后端会拒绝，前端不做预校验）
 * @param ids 算法ID
 * @returns {Result<void>} 结果
 */
export const deleteAlgos = (ids: string | number | Array<string | number>): Result<void> => {
  return http.del<void>(`/fire/aiConfig/deleteAiConfigs/${ids}`)
}

/**
 * 启用算法（同一算法名称下自动停用其它版本）
 * @param id 算法ID
 * @returns {Result<void>} 结果
 */
export const enableAlgo = (id: string | number): Result<void> => {
  return http.put<void>(`/fire/aiConfig/enableAiConfig/${id}`)
}

/**
 * 停用算法（被抽帧策略引用时后端会拒绝）
 * @param id 算法ID
 * @returns {Result<void>} 结果
 */
export const disableAlgo = (id: string | number): Result<void> => {
  return http.put<void>(`/fire/aiConfig/disableAiConfig/${id}`)
}

/**
 * 测试算法接口连接（按 id 指定算法，不用「当前启用」那一条）
 * @param id 算法ID
 * @returns {Result<string>} 测试结果描述
 */
export const testAlgo = (id: string | number): Result<string> => {
  return http.get<string>(`/fire/aiConfig/testAiConfig/${id}`)
}

/**
 * 查询算法下拉选项（含未启用项，调用方按 status 自行过滤）
 * <p>
 * 告警规则的「识别算法」下拉用它：算法名就是这里的 configName。
 * @returns {Result<AlgoVo[]>} 算法列表
 */
export const optionAlgos = (): Result<AlgoVo[]> => {
  return http.get<AlgoVo[]>('/fire/aiConfig/optionAiConfigs')
}

/**
 * 查询可用算法下拉选项（已排除草稿与停用，供抽帧策略、告警规则选择）
 * @returns {Result<AlgoOption[]>} 算法选项
 */
export const listAlgoOptions = (): Result<AlgoOption[]> => {
  return http.get<AlgoOption[]>('/fire/aiConfig/listAlgoOptions')
}

/**
 * 统计算法被抽帧策略引用的次数（只读，供详情与表格展示）
 * @param id 算法ID
 * @returns {Result<number>} 引用次数
 */
export const countAlgoReferences = (id: string | number): Result<number> => {
  return http.get<number>(`/fire/aiConfig/countAlgoReferences/${id}`)
}

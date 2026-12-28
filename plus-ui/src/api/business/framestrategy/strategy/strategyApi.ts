// 通道抽帧策略（策略配置页）接口定义
// 所有接口前缀 /frame/frameStrategy；http / Result / PageResult / PageQuery 由全局自动导入，无需 import。
import type {
  AlgoReferenceVo,
  FrameChannelBatchResumeBo,
  FrameManualGrabVo,
  FrameChannelBatchStopBo,
  FrameChannelStateQuery,
  FrameChannelStateVo,
  FrameStrategyBo,
  FrameStrategyQuery,
  FrameStrategyVo
} from './strategyTypes'

/**
 * 分页查询抽帧策略
 * @param query 策略名称 / 覆盖分组 / 识别算法 / 状态 / 关键字
 * @returns 策略分页结果
 */
export const pageStrategies = (query?: FrameStrategyQuery): Result<PageResult<FrameStrategyVo>> => {
  return http.get<PageResult<FrameStrategyVo>>('/frame/frameStrategy/pageStrategies', query)
}

/**
 * 查询策略详情
 * @param id 策略ID
 * @returns 策略详情
 */
export const getStrategy = (id: string | number): Result<FrameStrategyVo> => {
  return http.get<FrameStrategyVo>(`/frame/frameStrategy/getStrategy/${id}`)
}

/**
 * 新增策略
 * @param data 策略表单
 * @returns 新增后的策略ID
 */
export const addStrategy = (data: FrameStrategyBo): Result<string | number> => {
  return http.post<string | number>('/frame/frameStrategy/addStrategy', data)
}

/**
 * 修改策略
 * @param data 策略表单
 * @returns 无返回数据
 */
export const updateStrategy = (data: FrameStrategyBo): Result<void> => {
  return http.put<void>('/frame/frameStrategy/updateStrategy', data)
}

/**
 * 删除策略
 * <p>
 * 后端在策略仍被设备通道或任务引用时会返回失败原因，这里关闭默认错误提示，
 * 由页面用后端返回的原文展示拦截原因（不自行编造文案）。
 * @param id 策略ID
 * @returns 无返回数据
 */
export const deleteStrategy = (id: string | number): Result<void> => {
  return http.noMsgError().del<void>(`/frame/frameStrategy/deleteStrategy/${id}`)
}

/**
 * 按策略手动抽帧（「抽帧」按钮）
 * <p>
 * 仅生效中的策略可发起：覆盖设备按当前绑定实时展开，每台设备生成一条快照任务并投递采集端；
 * 绕过调度总开关、不写轮次汇总，生成/投递/失败计数同步返回。
 * @param id 策略ID
 * @returns 生成/投递/失败计数与失败原因摘要
 */
export const manualGrabStrategy = (id: string | number): Result<FrameManualGrabVo> => {
  return http.post<FrameManualGrabVo>(`/frame/frameStrategy/manualGrab/${id}`)
}

/**
 * 修改策略状态
 * @param id 策略ID
 * @param status 目标状态：0草稿 1生效 2停用（数字）
 * @param reason 原因，停用（2）时后端要求不少于 5 个字
 * @returns 无返回数据
 */
export const changeStrategyStatus = (id: string | number, status: number, reason?: string): Result<void> => {
  const query = reason ? `?reason=${encodeURIComponent(reason)}` : ''
  return http.put<void>(`/frame/frameStrategy/changeStrategyStatus/${id}/${status}${query}`)
}

/**
 * 查询启用中的策略选项（下拉用）
 * @returns 只含生效中状态的策略集合
 */
export const listStrategyOptions = (): Result<FrameStrategyVo[]> => {
  return http.get<FrameStrategyVo[]>('/frame/frameStrategy/listStrategyOptions')
}

/**
 * 查询算法引用情况
 * @param algoId 算法ID
 * @returns 引用该算法的策略数量与名称集合
 */
export const listAlgoReferences = (algoId: string | number): Result<AlgoReferenceVo> => {
  return http.get<AlgoReferenceVo>('/frame/frameStrategy/listAlgoReferences', { algoId })
}

/**
 * 分页查询设备通道运行状态
 * @param query 设备编码 / 名称 / 分组 / 运行状态
 * @returns 通道状态分页结果
 */
export const pageChannelStates = (query?: FrameChannelStateQuery): Result<PageResult<FrameChannelStateVo>> => {
  return http.get<PageResult<FrameChannelStateVo>>('/frame/frameStrategy/pageChannelStates', query)
}

/**
 * 停用单个通道
 * @param deviceId 设备ID
 * @param reason 停用原因（不少于 5 个字）
 * @returns 无返回数据
 */
export const stopChannel = (deviceId: string | number, reason: string): Result<void> => {
  return http.put<void>(`/frame/frameStrategy/stopChannel/${deviceId}?reason=${encodeURIComponent(reason)}`)
}

/**
 * 恢复单个通道
 * @param deviceId 设备ID
 * @returns 无返回数据
 */
export const resumeChannel = (deviceId: string | number): Result<void> => {
  return http.put<void>(`/frame/frameStrategy/resumeChannel/${deviceId}`)
}

/**
 * 批量停用通道
 * @param data 设备ID集合与统一停用原因
 * @returns 实际停用的通道数量
 */
export const batchStopChannels = (data: FrameChannelBatchStopBo): Result<number> => {
  return http.put<number>('/frame/frameStrategy/batchStopChannels', data)
}

/**
 * 批量恢复通道
 * @param data 设备ID集合
 * @returns 实际恢复的通道数量
 */
export const batchResumeChannels = (data: FrameChannelBatchResumeBo): Result<number> => {
  return http.put<number>('/frame/frameStrategy/batchResumeChannels', data)
}

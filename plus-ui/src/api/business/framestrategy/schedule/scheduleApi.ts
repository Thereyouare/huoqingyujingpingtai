// 抽帧定时任务调度接口定义
// 前缀 /frame/frameSchedule；导出接口由 useDownload().exportExcel 以 POST 方式调用。
import type {
  FrameScheduleParamBo,
  FrameScheduleParamVo,
  FrameScheduleRoundVo,
  FrameTaskQuery,
  FrameTaskVo,
  StrategyDrillDownVo,
  TaskAiLogVo
} from './scheduleTypes'
import type { FrameGrabRecordVo } from '@/api/business/fire/frameGrab/frameGrabTypes'

/** 调度明细导出地址（POST，导出全部/本页由 useDownload 弹窗选择） */
export const EXPORT_TASKS_URL = '/frame/frameSchedule/exportTasks'

/**
 * 查询调度参数
 * @returns 总开关、保留策略、失败率阈值与最近一轮
 */
export const getScheduleParam = (): Result<FrameScheduleParamVo> => {
  return http.get<FrameScheduleParamVo>('/frame/frameSchedule/getScheduleParam')
}

/**
 * 保存调度参数
 * @param data 总开关/明细保留天数/趋势保留轮数/失败率告警阈值
 * @returns 无返回数据
 */
export const updateScheduleParam = (data: FrameScheduleParamBo): Result<void> => {
  return http.put<void>('/frame/frameSchedule/updateScheduleParam', data)
}

/**
 * 手动执行一轮调度
 * <p>
 * 上一轮仍在执行时后端返回失败（message：上一轮调度还在执行中，请稍后重试），
 * 这里关闭默认错误提示，由页面把后端 message 原样 toast 出来。
 * @returns 本轮执行统计
 */
export const runRound = (): Result<FrameScheduleRoundVo> => {
  return http.noMsgError().put<FrameScheduleRoundVo>('/frame/frameSchedule/runRound')
}

/**
 * 分页查询调度轮次
 * @param query 分页参数
 * @returns 轮次分页结果
 */
export const pageRounds = (query?: PageQuery): Result<PageResult<FrameScheduleRoundVo>> => {
  return http.get<PageResult<FrameScheduleRoundVo>>('/frame/frameSchedule/pageRounds', query)
}

/**
 * 查询最近若干轮调度（趋势图用）
 * @param count 轮数，默认 24
 * @returns 按时间正序的轮次集合
 */
export const listRecentRounds = (count = 24): Result<FrameScheduleRoundVo[]> => {
  return http.get<FrameScheduleRoundVo[]>('/frame/frameSchedule/listRecentRounds', { count })
}

/**
 * 分页查询调度任务明细
 * @param query 轮次号/任务号/设备/类型/状态/跳过原因/时间范围（时间直接传 beginTime、endTime 字段）
 * @returns 任务明细分页结果
 */
export const pageTasks = (query?: FrameTaskQuery): Result<PageResult<FrameTaskVo>> => {
  return http.get<PageResult<FrameTaskVo>>('/frame/frameSchedule/pageTasks', query)
}

/**
 * 查询任务详情
 * @param id 任务ID
 * @returns 任务详情
 */
export const getTask = (id: string | number): Result<FrameTaskVo> => {
  return http.get<FrameTaskVo>(`/frame/frameSchedule/getTask/${id}`)
}

/**
 * 策略抽帧详情
 * @param strategyId 策略ID（归属按任务生成时刻快照精确匹配）
 * @param taskQuery 名下任务过滤条件（状态、任务号等；status 为空串表示全部）
 * @returns 策略身份上下文 + 各状态任务数量 + 名下任务分页
 */
export const getStrategyDrillDown = (strategyId: string | number, taskQuery?: FrameTaskQuery): Result<StrategyDrillDownVo> => {
  return http.get<StrategyDrillDownVo>('/frame/frameSchedule/getStrategyDrillDown', { strategyId, ...(taskQuery ?? {}) })
}

/**
 * 任务帧内容
 * @param id 任务ID
 * @returns 该任务按任务号聚合的帧记录（含图片、AI 结论与图片来源标记）
 */
export const getTaskFrames = (id: string | number): Result<FrameGrabRecordVo[]> => {
  return http.get<FrameGrabRecordVo[]>(`/frame/frameSchedule/getTaskFrames/${id}`)
}

/**
 * 任务 AI 调用记录
 * @param id 任务ID
 * @returns 该任务的 AI 调用记录（每帧 × 每算法一条，含图片、入参、出参）
 */
export const getTaskAiLogs = (id: string | number): Result<TaskAiLogVo[]> => {
  return http.get<TaskAiLogVo[]>(`/frame/frameSchedule/getTaskAiLogs/${id}`)
}

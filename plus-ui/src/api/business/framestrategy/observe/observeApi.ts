// 抽帧运行观测接口定义
// 前缀 /frame/frameObserve；除导出外全部为 GET，hours 默认 24。
import type { FrameChannelHealthVo, FrameFailReasonStatVo, FrameObserveVo, FrameStageCostVo, FrameTrendVo } from './observeTypes'

/** 观测数据导出地址（POST，导出全部/本页由 useDownload 弹窗选择） */
export const EXPORT_OBSERVE_URL = '/frame/frameObserve/exportObserve'

/**
 * 查询运行总览
 * @param hours 统计窗口（小时）
 * @returns 总览指标
 */
export const getObserve = (hours = 24): Result<FrameObserveVo> => {
  return http.get<FrameObserveVo>('/frame/frameObserve/getObserve', { hours })
}

/**
 * 查询任务趋势
 * @param hours 统计窗口（小时）
 * @param type 统计粒度：hour 按小时 / day 按天
 * @returns 趋势点集合
 */
export const getTrend = (hours = 24, type = 'hour'): Result<FrameTrendVo[]> => {
  return http.get<FrameTrendVo[]>('/frame/frameObserve/getTrend', { hours, type })
}

/**
 * 查询通道健康度
 * <p>
 * 后端返回数组（非分页），且已按异常优先排序，前端不再二次排序。
 * @param hours 统计窗口（小时）
 * @returns 通道健康度集合
 */
export const listChannelHealth = (hours = 24): Result<FrameChannelHealthVo[]> => {
  return http.get<FrameChannelHealthVo[]>('/frame/frameObserve/pageChannelHealth', { hours })
}

/**
 * 查询阶段耗时
 * @param hours 统计窗口（小时）
 * @returns 取流/解码/编码/推送四行耗时
 */
export const listStageCost = (hours = 24): Result<FrameStageCostVo[]> => {
  return http.get<FrameStageCostVo[]>('/frame/frameObserve/listStageCost', { hours })
}

/**
 * 查询失败原因统计
 * @param hours 统计窗口（小时）
 * @returns 失败原因占比集合
 */
export const listFailReasonStats = (hours = 24): Result<FrameFailReasonStatVo[]> => {
  return http.get<FrameFailReasonStatVo[]>('/frame/frameObserve/listFailReasonStats', { hours })
}

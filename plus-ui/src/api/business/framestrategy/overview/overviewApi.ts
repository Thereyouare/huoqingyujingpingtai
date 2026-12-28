// 抽帧策略总览接口定义
// 前缀 /frame/frameOverview；导出接口由 useDownload().exportExcel 以 POST 方式调用。
import type { FrameOverviewQuery, FrameOverviewSummaryVo, FrameOverviewVo } from './overviewTypes'

/** 策略总览导出地址（POST，导出全部/本页由 useDownload 弹窗选择） */
export const EXPORT_OVERVIEW_URL = '/frame/frameOverview/exportOverview'

/**
 * 分页查询设备级策略总览
 * @param query 关键字（设备编码/名称） / 策略名称 / 设备分组
 * @returns 总览分页结果
 */
export const pageOverview = (query?: FrameOverviewQuery): Result<PageResult<FrameOverviewVo>> => {
  return http.get<PageResult<FrameOverviewVo>>('/frame/frameOverview/pageOverview', query)
}

/**
 * 查询总览统计
 * @returns 设备总数/已配置/未配置/异常暂停
 */
export const getSummary = (): Result<FrameOverviewSummaryVo> => {
  return http.get<FrameOverviewSummaryVo>('/frame/frameOverview/getSummary')
}

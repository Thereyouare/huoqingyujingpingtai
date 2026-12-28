// 告警统计 API
import type { AlarmGroupStatisticsVo, AlarmOverallStatisticsVo, AlarmTrendVo } from './alarmStatTypes'

/**
 * 按设备分组统计告警处理情况
 * @param days 统计最近多少天，不传默认 30
 * @returns {Result<AlarmGroupStatisticsVo[]>} 每个分组一行；未归属分组的告警以 excluded=true 的单行返回
 */
export const getGroupStatistics = (days?: number): Result<AlarmGroupStatisticsVo[]> => {
  return http.get<AlarmGroupStatisticsVo[]>('/workorder/alarmStat/getGroupStatistics', { days })
}

/**
 * 总体统计（顶部指标卡）
 * @param days 统计最近多少天，不传默认 30
 * @returns {Result<AlarmOverallStatisticsVo>} 总体统计结果
 */
export const getOverallStatistics = (days?: number): Result<AlarmOverallStatisticsVo> => {
  return http.get<AlarmOverallStatisticsVo>('/workorder/alarmStat/getOverallStatistics', { days })
}

/**
 * 按天统计告警趋势
 * @param days 统计最近多少天，不传默认 30
 * @returns {Result<AlarmTrendVo[]>} 每天一行，按日期升序
 */
export const getAlarmTrend = (days?: number): Result<AlarmTrendVo[]> => {
  return http.get<AlarmTrendVo[]>('/workorder/alarmStat/getAlarmTrend', { days })
}

/**
 * 导出分组统计数据
 * <p>
 * 导出走 `useDownload().exportExcel(...)` 直接触发浏览器下载，
 * 所以这里不定义 http 方法，页面拿到路径即可。
 * 后端已排除「未归属分组」的汇总行，导出文件里只有真实分组。
 */
export const EXPORT_GROUP_STATISTICS_URL = '/workorder/alarmStat/exportGroupStatistics'

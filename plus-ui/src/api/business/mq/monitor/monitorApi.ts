// 消息中枢 - 队列与消费监控 API
import type { MqProgressVo, MqQueueStatusVo, MqStatVo, MqTrendVo } from './monitorTypes'

/** 队列状态导出地址（按 minutes 统计窗口导出当前快照） */
export const MQ_MONITOR_EXPORT_URL = '/mq/monitor/exportQueueStatus'

/**
 * 查询监控统计卡数据
 * @returns 待消费总量、今日消费/失败、平均耗时、阻塞管道数、业务类型分布
 */
export const getMqStatistics = (): Result<MqStatVo> => {
  return http.get<MqStatVo>('/mq/monitor/getMqStatistics')
}

/**
 * 查询队列状态快照
 * @param minutes 统计窗口（分钟，后端默认 5、上限 1440）
 * @returns 每个启用管道一行
 */
export const listQueueStatus = (minutes?: number): Result<MqQueueStatusVo[]> => {
  return http.get<MqQueueStatusVo[]>('/mq/monitor/listQueueStatus', { minutes })
}

/**
 * 查询生产 / 消费趋势
 * <p>
 * 后端只有分钟窗口聚合（60 分钟以内桶宽 1 分钟，以上 5 分钟），没有小时/天参数。
 * @param pipelineId 管道id（不传表示全部管道）
 * @param minutes 统计窗口（分钟，后端默认 60）
 * @returns 时间桶序列
 */
export const getQueueTrend = (pipelineId?: string | number, minutes?: number): Result<MqTrendVo[]> => {
  return http.get<MqTrendVo[]>('/mq/monitor/getQueueTrend', { pipelineId, minutes })
}

/**
 * 查询消费进度
 * @returns 每个启用管道的待消费 / 已消费 / 最终失败 / 已取消条数
 */
export const listProgress = (): Result<MqProgressVo[]> => {
  return http.get<MqProgressVo[]>('/mq/monitor/listProgress')
}

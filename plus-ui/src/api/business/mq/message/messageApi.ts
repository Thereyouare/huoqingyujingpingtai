// 消息中枢 - 消息明细与处置 API
import type {
  MqActionLogQuery,
  MqActionLogVo,
  MqMessageActionBo,
  MqMessageDetailVo,
  MqMessageQuery,
  MqMessageVo
} from './messageTypes'

/** 导出地址（表单导出，参数与分页查询一致，含 beginTime / endTime） */
export const MQ_MESSAGE_EXPORT_URL = '/mq/message/exportMqMessages'

/**
 * 分页查询消息明细
 * <p>
 * 后端强制要求 beginTime / endTime 且跨度不超过 7 天，调用前必须拼好时间字段。
 * @param query 查询条件
 * @returns 消息分页数据
 */
export const pageMqMessages = (query?: MqMessageQuery): Result<PageResult<MqMessageVo>> => {
  return http.get<PageResult<MqMessageVo>>('/mq/message/pageMqMessages', query)
}

/**
 * 查询消息详情
 * @param id 消息id
 * @returns 消息主体 + 完整报文 + 处置留痕
 */
export const getMqMessage = (id: string | number): Result<MqMessageDetailVo> => {
  return http.get<MqMessageDetailVo>(`/mq/message/getMqMessage/${id}`)
}

/**
 * 重投单条消息
 * <p>
 * 仅「最终失败」的消息允许重投；后端不会立即投递，而是在下一轮调度补投。
 * @param data 消息id + 处置原因（10~512 字）
 * @returns 无返回内容
 */
export const replayMqMessage = (data: MqMessageActionBo): Result<void> => {
  return http.post<void>('/mq/message/replayMqMessage', data)
}



/**
 * 分页查询消息处置留痕
 * @param query 消息id + 分页参数
 * @returns 留痕分页数据（时间倒序）
 */
export const pageMqActionLogs = (query?: MqActionLogQuery): Result<PageResult<MqActionLogVo>> => {
  return http.get<PageResult<MqActionLogVo>>('/mq/message/pageMqActionLogs', query)
}

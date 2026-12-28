// 消息中枢 - 消费管道与重投配置 API
import type { MqPipelineBo, MqPipelineQuery, MqPipelineVo } from './pipelineTypes'

/** 导出地址（表单导出，参数与分页查询一致） */
export const MQ_PIPELINE_EXPORT_URL = '/mq/pipeline/exportMqPipelines'

/**
 * 分页查询消费管道
 * @param query 查询条件（业务类型 / 启用状态 / searchValue 关键字）
 * @returns 管道分页数据
 */
export const pageMqPipelines = (query?: MqPipelineQuery): Result<PageResult<MqPipelineVo>> => {
  return http.get<PageResult<MqPipelineVo>>('/mq/pipeline/pageMqPipelines', query)
}

/**
 * 查询管道详情（编辑回显）
 * @param id 管道id
 * @returns 管道详情
 */
export const getMqPipeline = (id: string | number): Result<MqPipelineVo> => {
  return http.get<MqPipelineVo>(`/mq/pipeline/getMqPipeline/${id}`)
}

/**
 * 新增消费管道
 * @param data 管道表单（后端默认落为停用状态）
 * @returns 新增的管道id
 */
export const addMqPipeline = (data: MqPipelineBo): Result<string | number> => {
  return http.post<string | number>('/mq/pipeline/addMqPipeline', data)
}

/**
 * 修改消费管道
 * @param data 管道表单（必须带 id）
 * @returns 无返回内容
 */
export const updateMqPipeline = (data: MqPipelineBo): Result<void> => {
  return http.put<void>('/mq/pipeline/updateMqPipeline', data)
}

/**
 * 批量删除消费管道
 * @param ids 管道id，多个用英文逗号分隔
 * @returns 无返回内容
 */
export const deleteMqPipelines = (ids: string | number | Array<string | number>): Result<void> => {
  return http.del<void>(`/mq/pipeline/deleteMqPipelines/${ids}`)
}

/**
 * 启用 / 停用管道
 * <p>
 * 启用前必须先确认 Kafka 侧 Topic 与消费组已建好，否则消息会投到没人消费的主题里。
 * @param id 管道id
 * @param status 目标状态（'0' 停用 / '1' 启用）
 * @returns 无返回内容
 */
export const changeMqPipelineStatus = (id: string | number, status: string): Result<void> => {
  return http.put<void>(`/mq/pipeline/changeMqPipelineStatus/${id}/${status}`)
}

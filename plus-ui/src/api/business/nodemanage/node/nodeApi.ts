// 节点管理接口：节点登记与启停、节点分组、性能曲线、订阅关系、过载保护

import type {
  NodeBo,
  NodeDetailVo,
  NodeGroupBo,
  NodeGroupVo,
  NodeGuardPolicyBo,
  NodeGuardPolicyVo,
  NodeGuardQuery,
  NodeMetricVo,
  NodeQuery,
  NodeStatVo,
  NodeTopicOptionVo,
  NodeVo
} from './nodeTypes'

/**
 * 节点域主键类型
 * <p>
 * 雪花 ID 为 19 位，超出 JavaScript 安全整数范围，
 * 后端已统一序列化为字符串，前端全程按字符串传递，切勿转 Number。
 */
export type NodeId = string | number

// ===== 节点 =====

export const pageNodes = (query?: NodeQuery): Result<PageResult<NodeVo>> => {
  return http.get('/node/node/pageNodes', query)
}

export const getNode = (id: NodeId): Result<NodeVo> => {
  return http.get(`/node/node/getNode/${id}`)
}

export const getNodeDetail = (id: NodeId): Result<NodeDetailVo> => {
  return http.get(`/node/node/getNodeDetail/${id}`)
}

/**
 * 分页查询节点性能采样点
 * <p>
 * 采集间隔常见 30 秒，24 小时近三千行，详情页表格必须分页，不做全量查询。
 * hours 为时间窗口（1/6/24/72），后端按采集时间倒序返回。
 */
export const pageNodeMetrics = (
  id: NodeId,
  query: { hours?: number; pageNum?: number; pageSize?: number } = {}
): Result<PageResult<NodeMetricVo>> => {
  return http.get(`/node/node/pageNodeMetrics/${id}`, { hours: 24, pageNum: 1, pageSize: 20, ...query })
}

/**
 * 节点可订阅的 Topic 选项
 * <p>
 * 取值来自消息中枢里启用中的抽帧任务管道，topicName 已是带前缀的实际 Kafka Topic。
 * 页面上不再让运维手填：执行端拿到清单后原样订阅，手填短名会订到不存在的主题。
 */
export const listTopicOptions = (): Result<NodeTopicOptionVo[]> => {
  return http.get('/node/node/listTopicOptions')
}

export const addNode = (data: NodeBo): Result<number> => {
  return http.post('/node/node/addNode', data)
}

export const updateNode = (data: NodeBo): Result<void> => {
  return http.put('/node/node/updateNode', data)
}

export const deleteNodes = (ids: NodeId | NodeId[]): Result<void> => {
  return http.del(`/node/node/deleteNodes/${ids}`)
}

export const changeNodeStatus = (id: NodeId, enableStatus: string): Result<void> => {
  return http.put(`/node/node/changeNodeStatus/${id}/${enableStatus}`)
}

export const getNodeStatistics = (): Result<NodeStatVo> => {
  return http.get('/node/node/getNodeStatistics')
}

/**
 * 下发订阅清单
 * <p>
 * 替代原来的「任务迁移」：节点之间不再搬任务，控制面只负责告诉执行端该订阅哪些 Topic。
 * topics 传完整清单（不是增量），留空表示停止订阅。
 */
export const pushNodeSubscribe = (nodeId: NodeId, topics: string, reason?: string): Result<boolean> => {
  return http.put(`/node/node/pushSubscribe/${nodeId}`, null, { params: { topics, reason } })
}

// ===== 节点分组 =====

export const listNodeGroups = (): Result<NodeGroupVo[]> => {
  return http.get('/node/node/listNodeGroups')
}

export const addNodeGroup = (data: NodeGroupBo): Result<number> => {
  return http.post('/node/node/addNodeGroup', data)
}

export const updateNodeGroup = (data: NodeGroupBo): Result<void> => {
  return http.put('/node/node/updateNodeGroup', data)
}

export const deleteNodeGroups = (ids: NodeId | NodeId[]): Result<void> => {
  return http.del(`/node/node/deleteNodeGroups/${ids}`)
}

// ===== 过载保护 =====

export const pageNodeGuardPolicies = (query?: NodeGuardQuery): Result<PageResult<NodeGuardPolicyVo>> => {
  return http.get('/node/guard/pageNodeGuardPolicies', query)
}

export const getNodeGuardPolicy = (id: NodeId): Result<NodeGuardPolicyVo> => {
  return http.get(`/node/guard/getNodeGuardPolicy/${id}`)
}

/** 可关联的策略选项（只含启用中的策略，节点登记页的下拉用） */
export const listNodeGuardOptions = (): Result<NodeGuardPolicyVo[]> => {
  return http.get('/node/guard/listNodeGuardOptions')
}

export const addNodeGuardPolicy = (data: NodeGuardPolicyBo): Result<number> => {
  return http.post('/node/guard/addNodeGuardPolicy', data)
}

export const updateNodeGuardPolicy = (data: NodeGuardPolicyBo): Result<void> => {
  return http.put('/node/guard/updateNodeGuardPolicy', data)
}

export const deleteNodeGuardPolicies = (ids: NodeId | NodeId[]): Result<void> => {
  return http.del(`/node/guard/deleteNodeGuardPolicies/${ids}`)
}

export const changeNodeGuardStatus = (id: NodeId, status: string): Result<void> => {
  return http.put(`/node/guard/changeNodeGuardStatus/${id}/${status}`)
}

export const triggerNodeGuardJudge = (): Result<number> => {
  return http.put('/node/guard/triggerNodeGuardJudge')
}

// 节点管理类型定义

/**
 * 节点域主键类型
 * <p>
 * 雪花 ID 为 19 位，超出 JavaScript 安全整数范围（Number.MAX_SAFE_INTEGER = 9007199254740991），
 * 后端已统一序列化为字符串返回，前端全程按字符串传递和比较，切勿转换 Number。
 */
export type NodeId = string | number

/** 节点查询参数 */
export interface NodeQuery extends PageQuery {
  nodeCode?: string
  nodeName?: string
  hostIp?: string
  groupIds?: NodeId[]
  groupId?: NodeId
  enableStatus?: string
  runStatus?: string
  searchValue?: string
  /** 按关联的过载保护策略筛选（1207 R1） */
  guardPolicyId?: NodeId
  /** 只看未绑定过载保护策略的节点（1207 R1），与 guardPolicyId 互斥，同时传时以后者为准的是本字段 */
  unboundOnly?: boolean
}

/** 节点新增/修改参数 */
export interface NodeBo {
  id?: NodeId
  nodeCode?: string
  nodeName?: string
  hostIp?: string
  hostPort?: number
  groupId?: NodeId
  subscribeTopics?: string
  /** 消费组：由系统按节点编码派生，页面不再维护，提交时留空即可 */
  consumerGroup?: string
  maxConcurrency?: number
  metricItems?: string
  metricInterval?: number
  metricKeepDays?: number
  /** 关联的过载保护策略，空=不做 CPU / 内存过载判定（内置兜底策略已在 1207 R3 下线） */
  guardPolicyId?: NodeId
  enableStatus?: string
  remark?: string
}

/** 节点分组 */
export interface NodeGroupVo {
  id: NodeId
  parentId?: NodeId
  groupName: string
  groupPath?: string
  orderNum?: number
  remark?: string
  nodeCount?: number
  children?: NodeGroupVo[]
}

/** 节点分组参数 */
export interface NodeGroupBo {
  id?: NodeId
  parentId?: NodeId
  groupName: string
  orderNum?: number
  remark?: string
}

/** 节点列表行 */
export interface NodeVo {
  id: NodeId
  nodeCode: string
  nodeName: string
  hostIp?: string
  hostPort?: number
  groupId?: NodeId
  groupName?: string
  subscribeTopics?: string
  subscribeTopicsName?: string
  consumerGroup?: string
  maxConcurrency?: number
  metricInterval?: number
  metricItems?: string
  metricItemsName?: string
  metricKeepDays?: number
  /** 关联的过载保护策略，空=不做 CPU / 内存过载判定（内置兜底策略已在 1207 R3 下线） */
  guardPolicyId?: NodeId
  /** 关联策略名称（后端回填，未选时为默认策略名） */
  guardPolicyName?: string
  enableStatus?: string
  runStatus?: string
  runningTasks?: number
  cpuUsage?: number
  memUsage?: number
  diskUsage?: number
  lastHeartbeatTime?: string
  offlineSeconds?: number
  /** 执行端上报的 CPU 核数与内存总量 */
  cpuCores?: number
  memTotal?: number
  /** 磁盘剩余(GB)：低于水位执行端会自己拒收新任务 */
  diskFree?: number
  /** 执行端版本号 */
  agentVersion?: string
  /** 图片本地根目录 */
  imageRootDir?: string
  /** 执行端实际生效的订阅清单，与 subscribeTopics 不一致时控制面补发指令 */
  actualTopics?: string
  canDisable?: boolean
  remark?: string
  createTime?: string
}

/** 性能采样点 */
export interface NodeMetricVo {
  nodeId?: NodeId
  collectTime?: string
  cpuUsage?: number
  memUsage?: number
  diskUsage?: number
  netInKbps?: number
  netOutKbps?: number
  runningTasks?: number
  cpuWarnLine?: number
  cpuFuseLine?: number
  memWarnLine?: number
  memFuseLine?: number
}

/** 订阅关系 */
export interface NodeTopicSubVo {
  id?: NodeId
  nodeId?: NodeId
  topicName: string
  consumerGroup?: string
  partitionCount?: number
  currentOffset?: number
  latestOffset?: number
  /** 积压量（原字段名 lag 与 MySQL 保留字冲突，已更名 backlog_count） */
  backlogCount?: number
  lastConsumeTime?: string
  topicState?: string
  topicStateName?: string
}

/** 节点事件 */
export interface NodeEventVo {
  id?: NodeId
  nodeId?: NodeId
  nodeCode?: string
  eventType?: string
  eventLevel?: string
  eventContent?: string
  operatorName?: string
  createTime?: string
}

/** 过载保护策略（2026-11-30 起不再自带生效范围，由节点登记时选定） */
export interface NodeGuardPolicyVo {
  id?: NodeId
  policyName: string
  /** 关联到本策略的节点名，逗号串由后端拼好 */
  boundNodeNames?: string
  cpuWarn?: number
  cpuFuse?: number
  memWarn?: number
  memFuse?: number
  cpuRecover?: number
  memRecover?: number
  continuousCount?: number
  status?: string
  hitNodeCount?: number
  hasFusingNode?: boolean
  remark?: string
  createTime?: string
}

/** 过载保护策略参数 */
export interface NodeGuardPolicyBo {
  id?: NodeId
  policyName: string
  cpuWarn?: number
  cpuFuse?: number
  memWarn?: number
  memFuse?: number
  cpuRecover?: number
  memRecover?: number
  continuousCount?: number
  status?: string
  remark?: string
}

/** 过载保护策略查询参数 */
export interface NodeGuardQuery extends PageQuery {
  policyName?: string
  status?: string
  searchValue?: string
}

/**
 * 节点可订阅的 Topic 选项（对应后端 NodeTopicOptionVo）
 * <p>
 * topicName 是带前缀的实际 Kafka Topic，订阅清单里存的就是它。
 */
export interface NodeTopicOptionVo {
  /** 实际 Kafka Topic（含前缀），提交订阅清单时用它 */
  topicName?: string
  /** 短名，仅用于展示 */
  shortName?: string
  /** 来源管道名称 */
  pipelineName?: string
  /** 业务类型码值 */
  bizType?: string
  /** 业务类型名称 */
  bizTypeName?: string
  /** 消费组 */
  consumerGroup?: string
}

/**
 * 节点详情
 * <p>
 * 性能采样点不在这里返回：30 秒一条、24 小时近三千行，
 * 改由 pageNodeMetrics 分页拉取，避免首屏一次拖全量。
 */
export interface NodeDetailVo {
  node: NodeVo
  topics: NodeTopicSubVo[]
  events: NodeEventVo[]
  policy?: NodeGuardPolicyVo
  effectiveConcurrency?: number
}

/** 顶部指标卡 */
export interface NodeStatVo {
  totalCount?: number
  onlineCount?: number
  offlineCount?: number
  alarmCount?: number
  fuseCount?: number
  totalRunningTasks?: number
  avgCpuUsage?: number
  avgMemUsage?: number
}

/** 兜底字典：节点运行状态（1正常 2告警 3熔断 4失联 5恢复中） */
export const NODE_RUN_STATUS_FALLBACK = [
  { value: '1', label: '正常', elTagType: 'success' as const },
  { value: '2', label: '告警', elTagType: 'warning' as const },
  { value: '3', label: '熔断', elTagType: 'danger' as const },
  { value: '4', label: '失联', elTagType: 'info' as const },
  { value: '5', label: '恢复中', elTagType: 'primary' as const }
]

/** 兜底字典：采集项 */
export const METRIC_ITEM_FALLBACK = [
  { value: '1', label: 'CPU' },
  { value: '2', label: '内存' },
  { value: '3', label: '磁盘' },
  { value: '4', label: '网络' },
  { value: '5', label: '运行任务数' }
]

/** 兜底字典：生效范围 */
export const GUARD_SCOPE_FALLBACK = [
  { value: '1', label: '节点分组' },
  { value: '2', label: '单节点' }
]

/** 兜底字典：订阅状态 */
export const TOPIC_STATE_FALLBACK = [
  { value: '1', label: '正常', elTagType: 'success' as const },
  { value: '2', label: '积压增长', elTagType: 'warning' as const },
  { value: '3', label: '消费停滞', elTagType: 'danger' as const },
  { value: '4', label: '未订阅', elTagType: 'info' as const }
]

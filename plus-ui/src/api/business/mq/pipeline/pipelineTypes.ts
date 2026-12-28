// 消息中枢 - 消费管道与重投配置类型定义（对应 MqPipelineBo / MqPipelineQueryBo / MqPipelineVo）

/**
 * 业务类型选项（字典 mq_biz_type，码值与标签取自后端 MqBizTypeEnum）
 * <p>
 * 业务类型是生产方与管道之间的唯一约定：一个业务类型只允许一条启用管道。
 * 2026-11-30 起「图片识别」并入「抽帧任务」：抽帧与识别由采集面同一个消费者一次完成，
 * 不再单独下发识别任务，所以页面上只保留这两个可选类型。
 */
export const mqBizTypeOptions: DictItem[] = [
  { label: '抽帧任务（含图片识别）', value: '1', elTagType: 'primary' },
  // 抽帧回写：数据采集面执行完任务后回报，控制面消费
  { label: '抽帧回写', value: '5', elTagType: 'info' }
]

/**
 * 业务类型回显选项（仅用于 DictTag 翻译历史数据，不参与下拉选择）
 * <p>
 * 停用与已并入的码值必须保留，否则老数据（b_mq_message.biz_type=2/3/4）只能显示裸码值。
 */
export const mqBizTypeTagOptions: DictItem[] = [
  { label: '抽帧任务', value: '1', elTagType: 'primary' },
  { label: '图片识别（已并入抽帧任务）', value: '2', elTagType: 'success' },
  { label: '告警通知（已停用）', value: '3', elTagType: 'danger' },
  { label: '外部推送（已停用）', value: '4', elTagType: 'warning' },
  { label: '抽帧回写', value: '5', elTagType: 'info' }
]

/**
 * 重试用尽后的处理动作选项（字典 mq_over_limit_action，取自 MqOverLimitActionEnum）
 * <p>
 * 「告警」只是写一条通知记录，真正的渠道与接收人由通知模块负责。
 */
export const mqOverLimitActionOptions: DictItem[] = [
  { label: '标记失败并告警', value: '1', elTagType: 'danger' },
  { label: '仅标记失败', value: '2', elTagType: 'info' }
]

/**
 * 管道启用状态码值（字典 sys_enable_status，1 启用 / 0 停用）
 * <p>
 * 单独抽出常量是为了让「默认停用」这类业务口径只写一次，页面里不再出现裸字符串。
 */
export const MQ_PIPELINE_STATUS = {
  /** 停用：管道默认状态，此时不会被调度任务补投 */
  DISABLED: '0',
  /** 启用：要求 Topic 与消费组已在 Kafka 侧建好 */
  ENABLED: '1'
} as const

/**
 * 消费管道查询参数（对应 MqPipelineQueryBo）
 * <p>
 * 后端查询对象只有「业务类型」「启用状态」两个显式条件，
 * 其余筛选统一走 BaseEntity 的 searchValue（DAO 会对管道名称 / Topic / 消费组做 like）。
 */
export interface MqPipelineQuery extends PageQuery {
  /** 业务类型(字典 mq_biz_type) */
  bizType?: string

  /** 启用状态(字典 sys_enable_status) */
  status?: string
}

/** 消费管道表单对象（对应 MqPipelineBo） */
export interface MqPipelineBo {
  /** 主键id（修改时必填） */
  id?: string | number

  /** 管道名称（唯一，最长 100） */
  pipelineName?: string

  /** 业务类型(字典 mq_biz_type) */
  bizType?: string

  /** Kafka Topic 短名 */
  topicName?: string

  /** 消费者组 */
  consumerGroup?: string

  /** 消费节点分组ID集合，逗号分隔 */
  nodeGroupIds?: string

  /** 最大重试次数（0 表示不重试，首次失败即最终失败，上限 10） */
  retryMax?: number

  /** 重试间隔秒数（5~3600） */
  retryIntervalSeconds?: number

  /** 超限后处理动作(字典 mq_over_limit_action) */
  overLimitAction?: string

  /** 积压预警阈值（待消费条数，最小 1） */
  lagWarnThreshold?: number

  /** 积压预警抑制间隔（分钟，1~1440） */
  lagWarnIntervalMinutes?: number

  /** 预警接收人用户ID集合，逗号分隔 */
  warnReceiverIds?: string

  /** 补投批量大小（每轮每个管道最多补投/重投条数，1~2000） */
  dispatchBatchSize?: number

  /** 消息保留天数（终态消息超过该天数被清理，1~90） */
  messageKeepDays?: number

  /** 启用状态(字典 sys_enable_status) */
  status?: string

  /** 备注（最长 255） */
  remark?: string
}

/** 消费管道视图对象（对应 MqPipelineVo） */
export interface MqPipelineVo {
  /** 主键id */
  id: string | number

  /** 管道名称 */
  pipelineName?: string

  /** 业务类型(字典 mq_biz_type) */
  bizType?: string

  /** 业务类型名称（后端派生） */
  bizTypeName?: string

  /** Kafka Topic 短名 */
  topicName?: string

  /** 消费者组 */
  consumerGroup?: string

  /** 消费节点分组ID集合，逗号分隔 */
  nodeGroupIds?: string

  /** 消费节点分组名称（后端派生，逗号分隔） */
  nodeGroupNames?: string

  /** 最大重试次数 */
  retryMax?: number

  /** 重试间隔秒数 */
  retryIntervalSeconds?: number

  /** 超限后处理动作(字典 mq_over_limit_action) */
  overLimitAction?: string

  /** 积压预警阈值 */
  lagWarnThreshold?: number

  /** 预警抑制间隔（分钟） */
  lagWarnIntervalMinutes?: number

  /** 预警接收人用户ID集合，逗号分隔 */
  warnReceiverIds?: string

  /** 预警接收人姓名（后端派生，逗号分隔） */
  warnReceiverNames?: string

  /** 补投批量大小 */
  dispatchBatchSize?: number

  /** 消息保留天数 */
  messageKeepDays?: number

  /** 启用状态(字典 sys_enable_status) */
  status?: string

  /** 启用状态名称（后端派生） */
  statusName?: string

  /** 当前待消费条数（后端读库统计） */
  pendingCount?: number

  /** 队列状态(字典 mq_lag_state，后端派生) */
  lagState?: string

  /** 备注 */
  remark?: string

  /** 创建时间 */
  createTime?: string
}

/** 按业务类型的积压/速率分布（对应 MqPipelineRatioVo，监控页统计卡右侧分布） */
export interface MqPipelineRatioVo {
  /** 业务类型名称 */
  bizTypeName?: string

  /** 该业务类型下的待消费条数 */
  pendingCount?: number

  /** 该业务类型窗口内的消费速率（条/秒，后端保留 2 位小数） */
  consumeRate?: number
}

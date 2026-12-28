// 消息中枢 - 消息明细与处置类型定义（对应 MqMessageBo / MqMessageActionBo / MqMessageVo / MqMessageDetailVo / MqActionLogVo）
// 下拉筛选用「在用业务类型」，列表回显用「含历史码值的翻译选项」，两者不能混用
export { mqBizTypeOptions, mqBizTypeTagOptions } from '../pipeline/pipelineTypes'

/**
 * 消息状态码值（字典 mq_message_status，取自 MqMessageStatusEnum）
 * <p>
 * 是否允许重投 / 取消都由这些码值推导，页面里不出现裸的 '0'~'5'。
 */
export const MQ_MESSAGE_STATUS = {
  /** 待消费：等待调度补投 */
  PENDING: '0',
  /** 消费中：已投递，等待消费结果 */
  CONSUMING: '1',
  /** 待重试：消费失败但未达到最大重试次数 */
  WAIT_RETRY: '2',
  /** 已消费：终态 */
  CONSUMED: '3',
  /** 最终失败：重试耗尽，终态，唯一允许重投的状态 */
  FINAL_FAILED: '4',
  /** 已取消：人工取消，终态 */
  CANCELED: '5'
} as const

/** 消息状态选项（字典 mq_message_status） */
export const mqMessageStatusOptions: DictItem[] = [
  { label: '待消费', value: '0', elTagType: 'info' },
  { label: '消费中', value: '1', elTagType: 'primary' },
  { label: '待重试', value: '2', elTagType: 'warning' },
  { label: '已消费', value: '3', elTagType: 'success' },
  { label: '最终失败', value: '4', elTagType: 'danger' },
  { label: '已取消', value: '5', elTagType: 'info' }
]

/**
 * 失败原因选项（字典 mq_fail_reason，取自 MqFailReasonEnum）
 * <p>
 * 失败原因只由消费侧回写，页面只用于筛选和展示，不参与编辑。
 */
export const mqFailReasonOptions: DictItem[] = [
  { label: '拉流超时', value: '1', elTagType: 'warning' },
  { label: '地址失效', value: '2', elTagType: 'warning' },
  { label: '设备离线', value: '3', elTagType: 'danger' },
  { label: '消息体积超限', value: '4', elTagType: 'danger' },
  { label: '反序列化失败', value: '5', elTagType: 'danger' },
  { label: '处理异常', value: '6', elTagType: 'danger' }
]

/** 终态消息状态集合（已消费 / 最终失败 / 已取消），终态消息不能再取消 */
export const MQ_FINAL_MESSAGE_STATUSES: string[] = [MQ_MESSAGE_STATUS.CONSUMED, MQ_MESSAGE_STATUS.FINAL_FAILED, MQ_MESSAGE_STATUS.CANCELED]

/**
 * 是否允许重投
 * <p>
 * 与后端 MqMessageServiceImpl#replay 一致：只有「最终失败」的消息才允许重投，
 * 其余状态重投会造成重复消费或覆盖正在消费的记录。
 * @param status 消息状态
 * @returns 允许重投返回 true
 */
export const canReplayMessage = (status?: string): boolean => {
  return status === MQ_MESSAGE_STATUS.FINAL_FAILED
}

/**
 * 消息明细查询参数（对应 MqMessageBo）
 * <p>
 * 注意：后端只读 beginTime / endTime 两个时间字段，且二者必填、跨度不超过 7 天；
 * 把时间塞进 params 后端的 DAO 读不到，表现为「选了时间没反应」。
 */
export interface MqMessageQuery extends PageQuery {
  /** 管道id */
  pipelineId?: string | number

  /** 业务类型(字典 mq_biz_type) */
  bizType?: string

  /** 业务键（消息业务号，模糊匹配） */
  msgKey?: string

  /** 消息状态(字典 mq_message_status) */
  msgStatus?: string

  /** 失败原因(字典 mq_fail_reason) */
  failReason?: string

  /** 生产时间范围起（yyyy-MM-dd HH:mm:ss） */
  beginTime?: string

  /** 生产时间范围止（yyyy-MM-dd HH:mm:ss） */
  endTime?: string
}

/** 重投 / 取消参数（对应 MqMessageActionBo） */
export interface MqMessageActionBo {
  /** 消息id */
  msgId: string | number

  /** 处置原因（后端要求 10~512 字，写清处置依据） */
  reason: string
}

/** 处置留痕查询参数（对应 pageMqActionLogs 的 query） */
export interface MqActionLogQuery extends PageQuery {
  /** 消息id */
  msgId?: string | number
}

/** 消息列表视图对象（对应 MqMessageVo，不含完整报文） */
export interface MqMessageVo {
  /** 主键id（消息号） */
  id: string | number

  /** 管道id */
  pipelineId?: string | number

  /** 管道名称 */
  pipelineName?: string

  /** 业务类型(字典 mq_biz_type) */
  bizType?: string

  /** Topic 短名 */
  topicName?: string

  /** 消费者组 */
  consumerGroup?: string

  /** 业务键（业务单号） */
  msgKey?: string

  /** 设备编码 */
  deviceCode?: string

  /** 设备名称（后端派生） */
  deviceName?: string

  /** 帧号 */
  frameNo?: number

  /** 消息状态(字典 mq_message_status) */
  msgStatus?: string

  /** 消费节点主键（关联节点注册表；执行端认领时回填，重试换节点为最后一次认领节点；存量数据为空） */
  consumeNodeId?: number

  /** 消费节点名称（后端派生：按主键关联展示，节点已删除展示「-」；存量数据无主键时为空） */
  consumeNodeName?: string

  /** 报文预览（截断后的片段） */
  payloadPreview?: string

  /** 报文字节数 */
  payloadSize?: number

  /** 已投递次数 */
  dispatchCount?: number

  /** 最近投递时间 */
  lastDispatchTime?: string

  /** 生产时间（查询条件也是这个时间） */
  produceTime?: string

  /** 开始消费时间 */
  consumeStartTime?: string

  /** 消费完成时间（列表里的「最近消费时间」） */
  consumeTime?: string

  /** 已重试次数 */
  retryCount?: number

  /** 下次重试时间 */
  nextRetryTime?: string

  /** 失败原因(字典 mq_fail_reason) */
  failReason?: string

  /** 失败详情 */
  failDetail?: string

  /** 备注 */
  remark?: string

  /** 创建时间 */
  createTime?: string

  /** 更新时间 */
  updateTime?: string
}

/** 处置留痕视图对象（对应 MqActionLogVo） */
export interface MqActionLogVo {
  /** 主键id */
  id: string | number

  /** 动作类型(字典 mq_message_action) */
  actionType?: string

  /** 动作名称（后端派生） */
  actionName?: string

  /** 状态流转描述（如「最终失败 → 待消费」） */
  transitionDesc?: string

  /** 处置原因 */
  reason?: string

  /** 处置结果码值（'1' 成功 / '2' 失败） */
  resultStatus?: string

  /** 处置结果名称（后端派生） */
  resultName?: string

  /** 失败详情 */
  failDetail?: string

  /** 操作人 */
  applyUserName?: string

  /** 处置时间 */
  createTime?: string
}

/** 消息详情视图对象（对应 MqMessageDetailVo） */
export interface MqMessageDetailVo {
  /** 消息主体 */
  message?: MqMessageVo

  /** 完整报文（列表不返回，详情才返回） */
  payload?: string

  /** 处置留痕（时间倒序） */
  actions?: MqActionLogVo[]
}

/** 管道下拉项（消息页筛选用，只取 pageMqPipelines 的必要字段） */
export interface MqPipelineOption {
  /** 管道id */
  id: string | number

  /** 管道名称 */
  pipelineName?: string
}

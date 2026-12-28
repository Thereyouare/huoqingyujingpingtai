// 消息中枢 - 队列与消费监控类型定义（对应 MqStatVo / MqQueueStatusVo / MqProgressVo / MqTrendVo / MqPipelineRatioVo）

/**
 * 积压状态选项（字典 mq_lag_state，取自 MqLagStateEnum）
 * <p>
 * 阻塞 = 统计窗口内一条都没消费且有历史积压，通常意味着消费节点掉线，
 * 与「积压」的区别在于后者只是消费速度跟不上生产速度。
 */
export const mqLagStateOptions: DictItem[] = [
  { label: '正常', value: '1', elTagType: 'success' },
  { label: '积压', value: '2', elTagType: 'warning' },
  { label: '阻塞', value: '3', elTagType: 'danger' }
]

/** 队列统计窗口选项（分钟，后端默认 5、上限 1440） */
export const queueWindowOptions = [
  { label: '近 5 分钟', value: 5 },
  { label: '近 15 分钟', value: 15 },
  { label: '近 60 分钟', value: 60 }
]

/** 趋势窗口选项（分钟；后端按分钟分桶，60 分钟以上桶宽 5 分钟，没有小时/天参数） */
export const trendWindowOptions = [
  { label: '近 1 小时', value: 60 },
  { label: '近 6 小时', value: 360 },
  { label: '近 24 小时', value: 1440 }
]

/** 按业务类型的积压/速率分布（对应 MqPipelineRatioVo） */
export interface MqStatRatioVo {
  /** 业务类型名称 */
  bizTypeName?: string

  /** 待消费条数 */
  pendingCount?: number

  /** 窗口内消费速率（条/秒） */
  consumeRate?: number
}

/** 监控统计对象（对应 MqStatVo） */
export interface MqStatVo {
  /** 待消费总量（全部未终态） */
  pendingCount?: number

  /** 今日已消费条数（今日 0 点起） */
  consumedToday?: number

  /** 今日最终失败条数（今日 0 点起） */
  failedToday?: number

  /** 今日平均消费耗时（毫秒，无样本为 0） */
  avgConsumeMs?: number

  /** 阻塞管道数（启用管道中判定为阻塞的数量） */
  blockedPipelineCount?: number

  /** 按业务类型的积压/速率分布 */
  ratioList?: MqStatRatioVo[]
}

/** 队列状态对象（对应 MqQueueStatusVo，按管道一行） */
export interface MqQueueStatusVo {
  /** 管道id */
  pipelineId?: string | number

  /** 管道名称 */
  pipelineName?: string

  /** Topic 短名 */
  topicName?: string

  /** 消费者组 */
  consumerGroup?: string

  /** 待消费条数 */
  pendingCount?: number

  /** 窗口内消费条数 */
  consumedCount?: number

  /** 消费速率（条/秒） */
  ratePerSecond?: number

  /** 预计追平耗时（分钟；-1 表示窗口内没有消费，无法估算） */
  lagMinutes?: number

  /** 积压状态(字典 mq_lag_state) */
  lagState?: string

  /** 最近消费时间 */
  lastConsumeTime?: string

  /** 最近生产时间 */
  lastProduceTime?: string
}

/** 消费进度对象（对应 MqProgressVo，按管道一行） */
export interface MqProgressVo {
  /** 管道id */
  pipelineId?: string | number

  /** 管道名称 */
  pipelineName?: string

  /** 消费者组 */
  consumerGroup?: string

  /** 待消费条数 */
  pendingCount?: number

  /** 已消费条数 */
  consumedCount?: number

  /** 最终失败条数 */
  finalFailedCount?: number

  /** 已取消条数 */
  canceledCount?: number

  /** 最早待消费消息的生产时间（积压时长参考） */
  earliestPendingTime?: string

  /** 最近消费时间 */
  lastConsumeTime?: string
}

/** 趋势数据点（对应 MqTrendVo，横轴标签由后端格式化为 HH:mm） */
export interface MqTrendVo {
  /** 时间桶标签（HH:mm） */
  timePoint?: string

  /** 桶内生产量 */
  produceCount?: number

  /** 桶内消费量 */
  consumeCount?: number
}

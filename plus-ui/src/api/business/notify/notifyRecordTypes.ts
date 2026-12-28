// 通知记录类型定义（FR-11.3）

/** 事件类型选项（字典 notify_event_type） */
export const eventTypeOptions = [
  { label: '火情告警', value: 'ALARM', elTagType: 'danger' },
  { label: '工单', value: 'WORK_ORDER', elTagType: 'warning' },
  { label: '节点过载', value: 'NODE_OVERLOAD', elTagType: 'info' },
  { label: '消息积压', value: 'QUEUE_LAG', elTagType: 'info' },
  { label: '连通性测试', value: 'TEST', elTagType: 'success' }
]

/** 通知方式选项（字典 notify_channel_type） */
export const recordChannelTypeOptions = [
  { label: '站内消息', value: 'in_site', elTagType: 'primary' },
  { label: '短信', value: 'sms', elTagType: 'warning' },
  { label: '外呼', value: 'voice', elTagType: 'danger' },
  { label: '对讲', value: 'intercom', elTagType: 'success' },
  { label: 'APP推送', value: 'push', elTagType: 'info' }
]

/** 发送状态选项（字典 notify_send_status） */
export const sendStatusOptions = [
  { label: '已发送', value: 0, elTagType: 'primary' },
  { label: '失败', value: 1, elTagType: 'danger' },
  { label: '已送达', value: 2, elTagType: 'success' },
  { label: '重发中', value: 3, elTagType: 'warning' }
]

/** 通知记录查询参数 */
export interface NotifyRecordQuery extends PageQuery {
  /** 模糊搜索（通知编号/业务编号/接收人/渠道名称） */
  searchValue?: string

  /** 关联事件类型 */
  eventType?: string

  /** 关联业务主键（告警ID/工单ID） */
  bizId?: string | number

  /** 关联业务编号 */
  bizNo?: string

  /** 渠道主键 */
  channelId?: string | number

  /** 渠道类型 */
  channelType?: string

  /** 发送状态(0已发送 1失败 2已送达 3重发中) */
  sendStatus?: number

  /** 发送时间起（yyyy-MM-dd HH:mm:ss） */
  beginSendTime?: string

  /** 发送时间止（yyyy-MM-dd HH:mm:ss） */
  endSendTime?: string
}

/** 通知记录视图数据 */
export interface NotifyRecordVo {
  /** 主键id */
  id: string | number

  /** 关联事件类型 */
  eventType?: string

  /** 事件类型中文名 */
  eventTypeName?: string

  /** 关联业务主键 */
  bizId?: string | number

  /** 关联业务编号 */
  bizNo?: string

  /** 渠道主键 */
  channelId?: string | number

  /** 渠道名称（导出时作为「通知方式」） */
  channelName?: string

  /** 渠道类型 */
  channelType?: string

  /** 渠道类型中文名 */
  channelTypeName?: string

  /** 接收人描述 */
  receiverInfo?: string

  /** 发送状态(0已发送 1失败 2已送达 3重发中) */
  sendStatus?: number

  /** 发送状态中文名 */
  sendStatusName?: string

  /** 失败原因 */
  failReason?: string

  /** 发送次数 */
  sendCount?: number

  /** 发送时间 */
  sendTime?: string

  /** 送达时间 */
  deliverTime?: string

  /** 重发时间 */
  resendTime?: string

  /** 重发人 */
  resendUser?: string

  /** 是否可重发（失败或重发中） */
  canResend?: boolean
}

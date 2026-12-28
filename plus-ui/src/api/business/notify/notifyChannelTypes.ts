// 通知渠道配置类型定义（FR-11.1）

/** 渠道类型选项 */
export const channelTypeOptions = [
  { label: '站内消息', value: 'in_site', elTagType: 'primary' },
  { label: '短信', value: 'sms', elTagType: 'warning' },
  { label: '外呼', value: 'voice', elTagType: 'danger' },
  { label: '对讲', value: 'intercom', elTagType: 'success' },
  { label: 'APP推送', value: 'push', elTagType: 'info' }
]

/** 渠道状态选项 */
export const channelStatusOptions = [
  { label: '启用', value: 1, elTagType: 'success' },
  { label: '停用', value: 0, elTagType: 'info' }
]

/** 连通性测试状态选项 */
export const testStatusOptions = [
  { label: '未测试', value: undefined, elTagType: 'info' },
  { label: '成功', value: 1, elTagType: 'success' },
  { label: '失败', value: 0, elTagType: 'danger' }
]

/**
 * 各渠道类型需要的参数（对应 api_config 的 JSON 字段）。
 * 与后端 INotifySender.requiredConfigKeys() 保持一致：
 * 缺任何一项，该渠道就不会出现在告警规则的触达方式下拉里。
 */
export interface ChannelConfigField {
  /** JSON 字段名 */
  key: string
  /** 中文标签 */
  label: string
  /** 占位提示 */
  placeholder?: string
}

/** 各渠道类型的参数定义 */
export const CHANNEL_CONFIG_FIELDS: Record<string, ChannelConfigField[]> = {
  in_site: [],
  sms: [
    { key: 'apiUrl', label: '发送地址', placeholder: 'https://…' },
    { key: 'sign', label: '短信签名', placeholder: '如 火情预警' },
    { key: 'templateId', label: '模板ID', placeholder: '服务商侧的模板编号' }
  ],
  voice: [
    { key: 'apiUrl', label: '网关地址', placeholder: 'https://…' },
    { key: 'templateId', label: '外呼模板ID', placeholder: '语音模板编号' },
    { key: 'fromNumber', label: '主叫号码', placeholder: '如 01012345678' }
  ],
  intercom: [
    { key: 'apiUrl', label: '对接地址', placeholder: 'https://…' },
    { key: 'channelCode', label: '频道号', placeholder: '对讲频道编码' }
  ],
  push: [
    { key: 'apiUrl', label: '服务地址', placeholder: 'https://…' },
    { key: 'appId', label: '应用标识', placeholder: '服务商侧的应用 ID' }
  ]
}

/** 各渠道类型是否需要凭证（账号密钥/证书） */
export const CHANNEL_CREDENTIAL_REQUIRED: Record<string, boolean> = {
  in_site: false,
  sms: true,
  voice: true,
  intercom: false,
  push: true
}

/** 通知渠道查询参数 */
export interface NotifyChannelQuery extends PageQuery {
  /** 模糊搜索 */
  searchValue?: string

  /** 渠道名称 */
  channelName?: string

  /** 渠道类型 */
  channelType?: string

  /** 渠道状态(0停用 1启用) */
  channelStatus?: number
}

/** 通知渠道表单数据 */
export interface NotifyChannelBo {
  /** 主键id */
  id?: string | number

  /** 渠道名称 */
  channelName?: string

  /** 渠道类型(in_site站内消息 sms短信 voice外呼 intercom对讲 pushAPP推送) */
  channelType?: string

  /** 渠道状态(0停用 1启用) */
  channelStatus?: number

  /** 降级顺序，数字小的先尝试 */
  degradeOrder?: number

  /** 非密参数(JSON 字符串) */
  apiConfig?: string

  /** 凭证明文；新增必填（需凭证的渠道），修改时为空或 ****** 表示沿用原密文 */
  appKey?: string

  /** 备注 */
  remark?: string
}

/** 通知渠道视图数据 */
export interface NotifyChannelVo {
  /** 主键id */
  id: string | number

  /** 渠道名称 */
  channelName: string

  /** 渠道类型 */
  channelType: string

  /** 渠道类型中文名 */
  channelTypeName?: string

  /** 渠道状态(0停用 1启用) */
  channelStatus: number

  /** 降级顺序 */
  degradeOrder?: number

  /** 非密参数(JSON 字符串) */
  apiConfig?: string

  /** 凭证掩码（有凭证时回显 ******，没有为空串） */
  appKeyMasked?: string

  /** 参数是否齐全（后端算好，页面不重算） */
  configComplete?: boolean

  /** 缺失项说明 */
  missingConfig?: string

  /** 最近连通性测试状态(null未测试 0失败 1成功) */
  testStatus?: number

  /** 最近测试时间 */
  testTime?: string

  /** 最近测试结果说明 */
  testMessage?: string

  /** 创建时间 */
  createTime?: string

  /** 备注 */
  remark?: string
}

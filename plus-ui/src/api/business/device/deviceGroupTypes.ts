// 设备分组管理类型定义

/** 设备分组查询参数 */
export interface DeviceGroupQuery extends PageQuery {
  /** 模糊搜索 */
  searchValue?: string

  /** 分组名称 */
  groupName?: string

  /** 启用状态(0停用 1启用) */
  status?: string
}

/** 设备分组表单数据 */
export interface DeviceGroupBo {
  /** 主键id */
  id?: string | number

  /** 分组名称 */
  groupName?: string

  /** 关联责任人用户ID，逗号分隔 */
  ownerUserIds?: string

  /** 订阅Topic，逗号分隔 */
  topics?: string

  /** 启用状态(0停用 1启用) */
  status?: string

  /** 关联的巡检策略ID（一个分组只能关联一条策略） */
  inspectPolicyId?: string | number | null

  /** 备注 */
  remark?: string
}

/** 设备分组视图数据 */
export interface DeviceGroupVo {
  /** 主键id */
  id: string | number

  /** 分组名称 */
  groupName: string

  /** 关联责任人用户ID，逗号分隔 */
  ownerUserIds?: string

  /** 关联责任人名称，逗号分隔（服务层填充） */
  ownerUserNames?: string

  /** 订阅Topic，逗号分隔 */
  topics?: string

  /** 启用状态(0停用 1启用) */
  status?: string

  /** 关联的巡检策略ID */
  inspectPolicyId?: string | number

  /** 关联的巡检策略名称（服务层填充） */
  inspectPolicyName?: string

  /** 设备数量 */
  deviceCount: number

  /** 在线设备数 */
  onlineCount: number

  /** 离线设备数 */
  offlineCount: number

  /** 禁用设备数 */
  disabledCount: number

  /** 创建时间 */
  createTime: string

  /** 更新时间 */
  updateTime: string

  /** 备注 */
  remark?: string
}

/** 分组分配设备参数 */
export interface DeviceGroupAssignBo {
  /** 分组id */
  groupId: string | number

  /** 设备id集合 */
  deviceIds: Array<string | number>
}

/** 分组详情页的「抽帧策略」Tab 数据 */
export interface GroupFrameStrategyVo {
  /** 是否被某条策略覆盖 */
  covered: boolean

  /** 覆盖本分组的策略ID */
  strategyId?: string | number

  /** 覆盖本分组的策略名称 */
  strategyName?: string

  /** 抽帧间隔(秒) */
  intervalSeconds?: number

  /** 每次抽帧张数，0 表示持续抽帧 */
  grabCount?: number

  /** 识别算法名称，逗号分隔 */
  algos?: string

  /** 绑定告警规则名称，逗号分隔 */
  ruleNames?: string

  /** 生效时段起点 */
  timeStart?: string

  /** 策略来源说明：分组绑定 / 全局默认 */
  sourceName?: string
}

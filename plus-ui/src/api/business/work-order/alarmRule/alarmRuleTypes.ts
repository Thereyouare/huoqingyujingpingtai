// 告警规则类型定义
/**
 * 查询参数
 * <p>
 * 规则按「识别算法 + 识别结果编码」唯一匹配，不再有应用通道维度。
 */
export interface AlarmRuleQuery extends PageQuery {
  ruleName?: string
  /** 识别算法ID */
  algoId?: string | number
  /** 识别结果编码 */
  alarmType?: string
  level?: string
  status?: string
  searchValue?: string
}

/**
 * 表单数据
 * <p>
 * 注意：`algoId` + `alarmType` 是唯一键，一条规则独占一个「算法 + 识别结果」组合。
 */
export interface AlarmRuleBo {
  id?: string | number
  ruleName?: string
  /** 识别算法ID（必填） */
  algoId?: string | number
  /** 识别结果编码，来自所选算法下的结果目录（必填） */
  alarmType?: string
  /** 告警等级：1一般 2重要 3紧急 */
  level?: string
  /** 告警去重时间窗口(分钟)，空=使用系统默认 */
  dedupWindowMinutes?: number
  /** 最低AI置信度(0-1)，低于该值不构成告警，空=不限制 */
  minConfidence?: number
  /** 连续命中次数，达到该次数才构成正式告警 */
  consecutiveHits?: number
  /** 判定窗口(分钟)，统计连续命中的时间范围 */
  judgeWindowMinutes?: number
  /** 触达方式：通知渠道ID列表（逗号分隔），空=只发站内消息 */
  notifyChannelIds?: string
  status?: string
  remark?: string
}

/** 视图数据 */
export interface AlarmRuleVo {
  id: string | number
  ruleName: string
  /** 识别算法ID */
  algoId: string | number
  /** 识别算法名称（后端按 algoId 回填） */
  algoName?: string
  /** 识别结果编码 */
  alarmType: string
  /** 识别结果中文名，列表直接展示该字段 */
  alarmTypeName?: string
  level: string
  dedupWindowMinutes?: number
  minConfidence?: number
  consecutiveHits?: number
  judgeWindowMinutes?: number
  /** 触达方式：通知渠道ID列表（逗号分隔） */
  notifyChannelIds?: string
  /** 触达方式中文名（渠道名称逗号拼接） */
  notifyChannelNames?: string
  status: string
  remark: string
  createTime: string
  updateTime: string
}

/** 通知渠道（触达方式备选项） */
export interface NotifyChannelOption {
  id: string | number
  channelName: string
  channelType: string
  channelStatus: number
}

/** 算法选项（下拉用，value=算法ID） */
export interface AlgoOption {
  label: string
  value: string | number
}

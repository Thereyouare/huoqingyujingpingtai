// 算法网关 - 算法结果类型定义
/**
 * 说明：本模块只管「算法会返回哪些结果编码」，不决定告警等级。
 * 等级与结果编码的对应关系在「火情告警 > 告警规则配置」里配。
 */

/** 查询参数 */
export interface AlgoResultQuery extends PageQuery {
  /** 所属算法ID（b_ai_config.id） */
  algoId?: string | number
  /** 结果类型：1火情类 2烟雾类 3非火情类 4其他（字典 algo_result_type） */
  resultType?: string
  /** 状态：0停用 1启用（字典 sys_enable_status 口径，1=启用） */
  status?: string
  /** 关键词（匹配结果编码/结果名称） */
  searchValue?: string
}

/** 表单数据 */
export interface AlgoResultBo {
  id?: string | number
  /** 所属算法ID，来自算法目录（编辑态不允许改） */
  algoId?: string | number
  /** 结果编码，算法实际返回码，如 fire / smoke / none，同一算法下唯一 */
  resultCode?: string
  /** 结果名称，如 有火 / 有烟 / 无火 */
  resultName?: string
  /** 含义说明 */
  meaning?: string
  /** 结果类型：1火情类 2烟雾类 3非火情类 4其他 */
  resultType?: string
  /** 状态：0停用 1启用 */
  status?: string
}

/** 视图数据 */
export interface AlgoResultVo {
  id: string | number
  /** 所属算法ID */
  algoId: string | number
  /** 所属算法名称（后端按 algoId 回填） */
  algoName: string
  resultCode: string
  resultName: string
  meaning: string
  resultType: string
  resultTypeName: string
  status: string
  /** 被告警规则引用的条数（只读，实时统计） */
  ruleCount: number
  createTime: string
  createBy: string
}

/** 结果类型兜底选项（字典 algo_result_type 初始化前使用） */
export const ALGO_RESULT_TYPE_FALLBACK: DictItem[] = [
  { label: '火情类', value: '1', elTagType: 'danger', elTagClass: '' },
  { label: '烟雾类', value: '2', elTagType: 'warning', elTagClass: '' },
  { label: '非火情类', value: '3', elTagType: 'info', elTagClass: '' },
  { label: '其他', value: '4', elTagClass: '' }
]

/** 结果可用状态兜底选项（0停用 1启用） */
export const ALGO_RESULT_STATUS_FALLBACK: DictItem[] = [
  { label: '启用', value: '1', elTagType: 'success', elTagClass: '' },
  { label: '停用', value: '0', elTagType: 'danger', elTagClass: '' }
]

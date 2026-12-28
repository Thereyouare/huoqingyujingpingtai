// 算法网关 - 算法目录类型定义
/**
 * 说明：
 * 1）本模块的「算法」就是后端 b_ai_config 的一条记录（升级为算法目录），
 *    算法名称（configName）+ 版本（version）唯一，告警规则与抽帧策略按算法ID关联，不按版本。
 * 2）本章不做熔断、主备切换与调用配额，因此没有备份算法、QPS、超限动作这类字段。
 */

/** 查询参数 */
export interface AlgoQuery extends PageQuery {
  /** 算法名称（模糊） */
  configName?: string
  /** 适用场景编码，多选时为逗号分隔 */
  sceneTags?: string
  /** 状态：0草稿 1启用 2停用（字典 algo_status） */
  status?: string
  /** 关键词（匹配算法名称/备注） */
  searchValue?: string
}

/** 表单数据 */
export interface AlgoBo {
  id?: string | number
  /** 算法名称，全平台按「名称+版本」唯一 */
  configName?: string
  /** 版本号，如 1.0.0；同一算法名称同一时刻只允许一个版本启用 */
  version?: string
  /** 适用场景，多选后以逗号拼接（1白天 2夜间 3林区 4草场 5多烟雾） */
  sceneTags?: string
  /** AI平台编码（字典 fire_ai_platform，决定走哪个客户端实现） */
  platform?: string
  apiUrl?: string
  appId?: string
  /** 密钥（后端密文存储，回显为掩码******，提交掩码或空值保留原密文） */
  appKey?: string
  region?: string
  deviceUuid?: string
  /** 超时时间（秒），5~120 */
  timeout?: number
  /** 重试次数，0~5 */
  retryTimes?: number
  /** 调用方式：0同步 1异步（异步由消息中枢消费者驱动，不配回调地址） */
  callMode?: string
  /** 状态：0草稿 1启用 2停用 */
  status?: string
  remark?: string
}

/** 视图数据 */
export interface AlgoVo {
  id: string | number
  configName: string
  version: string
  sceneTags: string
  callMode: string
  platform: string
  apiUrl: string
  appId: string
  /** 回显为掩码****** */
  appKey: string
  region: string
  deviceUuid: string
  timeout: number
  retryTimes: number
  status: string
  /** 被抽帧策略引用次数（只读，实时统计） */
  referenceCount: number
  /** 该算法下算法结果条数（只读，实时统计） */
  resultCount: number
  createTime: string
  updateTime: string
  remark: string
}

/** 算法下拉选项（供告警规则、抽帧策略选择算法用，value=算法ID） */
export interface AlgoOption {
  label: string
  value: string | number
}

/** 状态计数（页签用） */
export interface AlgoStatusCount {
  /** 全部 */
  total: number
  /** 草稿 */
  draft: number
  /** 启用 */
  enabled: number
  /** 停用 */
  disabled: number
}

/**
 * 字典兜底选项
 * <p>
 * 正常情况下来自 useDict('algo_status' / 'algo_scene' / 'algo_call_mode')，
 * 但字典数据由 SQL 脚本初始化，在脚本执行前字典接口会返回空数组，
 * 页面不能因此变成空白下拉框，所以这里给一份与字典值域完全一致的兜底。
 * 字典一旦有值就以字典为准（见各页面 options 计算属性）。
 */
export const ALGO_STATUS_FALLBACK: DictItem[] = [
  { label: '草稿', value: '0', elTagType: 'info', elTagClass: '' },
  { label: '启用', value: '1', elTagType: 'success', elTagClass: '' },
  { label: '停用', value: '2', elTagType: 'danger', elTagClass: '' }
]

/** 适用场景兜底选项 */
export const ALGO_SCENE_FALLBACK: DictItem[] = [
  { label: '白天', value: '1', elTagClass: '' },
  { label: '夜间', value: '2', elTagClass: '' },
  { label: '林区', value: '3', elTagClass: '' },
  { label: '草场', value: '4', elTagClass: '' },
  { label: '多烟雾', value: '5', elTagClass: '' }
]

/** 调用方式兜底选项 */
export const ALGO_CALL_MODE_FALLBACK: DictItem[] = [
  { label: '同步', value: '0', elTagClass: '' },
  { label: '异步', value: '1', elTagClass: '' }
]

/**
 * 把逗号分隔的场景编码转成中文标签
 * @param sceneTags 场景编码串，如 "1,3"
 * @param options 场景字典（或兜底）
 * @returns 中文标签串，如 "白天/林区"
 */
export const formatSceneTags = (sceneTags?: string, options?: DictItem[]): string => {
  if (!sceneTags) return ''
  const dict = options && options.length ? options : ALGO_SCENE_FALLBACK
  return sceneTags
    .split(',')
    .filter((code) => !!code)
    .map((code) => dict.find((item) => item.value === code)?.label || code)
    .join('/')
}

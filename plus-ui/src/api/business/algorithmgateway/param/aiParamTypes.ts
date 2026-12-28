// 算法网关 - 算法参数配置 v2（参数树 / 鉴权与传输 / 输出参数 / 调试）类型定义
/**
 * 说明：
 * 1）v2 把输入参数与输出参数都改成「显式树表」：一条 b_ai_config 对应一棵参数树，
 *    父子关系的唯一真相是 parentId + keySegment，paramKey/nodeLevel 是后端保存时算出的派生列（前端只读）。
 * 2）九个接口收敛在 aiParamApi.ts：getParamTree / saveParamTree / previewRequest / debugInvoke /
 *    getAiAuth / updateAiAuth / getOutputConfig / saveOutputConfig / parseSample。
 * 3）字段名与后端 BO/VO 逐字一致；后端并行开发中，字段名以本文件为前端唯一口径，
 *    AiDebugVo 的段落字段名按规格文字命名，后端落定后如有差异只改这里。
 * 4）所有编码型字段的选项均为前端内置常量（各 AI_*_FALLBACK / AI_*_OPTIONS，见 41.1 口径），页面不再走 useDict 字典接口；
 *    选项值与后端枚举及 sql/p29_batch14_ai_param.sql 保持一致，后端落定后如有差异只改这里。
 */

/** 参数写入位置编码：1body 2header 3query 4path 5form 6multipart 7cookie */
export type AiParamTypeCode = '1' | '2' | '3' | '4' | '5' | '6' | '7'

/** 参数一级分类编码：1设备参数 2图片参数 3固定参数 4自定义参数 */
export type AiParamCategoryCode = '1' | '2' | '3' | '4'

/** 节点类型编码：1字符 2数字 3布尔 4对象（容器）5数组（容器） */
export type AiParamNodeTypeCode = '1' | '2' | '3' | '4' | '5'

/** 输出槽位编码：1告警类型 2置信度 3是否命中 4检测框 9附加字段 */
export type AiOutputSlotCode = '1' | '2' | '3' | '4' | '5' | '6' | '9'

/**
 * 参数树节点（入参 / 出参同构）
 * 平铺提交：parentId 指向父节点 id 或前端生成的临时 id（负数），后端会重分配雪花 id
 */
export interface AiParamBo {
  /** 主键；新增节点由前端生成临时 id（负数），后端保存后重分配 */
  id?: string | number
  /** 所属算法主键 */
  configId?: string | number
  /** 父节点 id；顶层节点为 null */
  parentId?: string | number | null
  /** 本段键名：对象节点的字段名，数组节点下为 0 起下标 */
  keySegment?: string
  /** 层级（派生列，只读）：顶层为 1 */
  nodeLevel?: number
  /** 全路径（派生列，只读）：父路径逐级拼接本段键名，如 messages[0].content[0].text */
  paramKey?: string
  /** 节点类型：1字符 2数字 3布尔 4对象 5数组 */
  nodeType?: string
  /** 数组元素类型（仅 nodeType=5 有值）：决定「新增元素」的默认类型，子节点类型必须与之一致；空数组粘贴导入时默认按 1 字符 */
  elementType?: string
  /** 一级分类：1设备参数 2图片参数 3固定参数 4自定义参数；容器节点可留空 */
  paramCategory?: string
  /** 写入位置：1body 2header 3query 4path 5form 6multipart 7cookie */
  paramType?: string
  /** 中文名，仅用于展示 */
  paramName?: string
  /** 取值来源：21图片 31固定值 32密钥容器 33算法名 34算法版本 41~46设备参数 51~56自定义参数 */
  valueSource?: string
  /** 表达式，支持 ${var_name} 引用其它基础参数 */
  valueExpr?: string
  /** 固定值：paramCategory=3 时必填；容器节点禁止填写 */
  fixedValue?: string
  /** 图片形态：1裸base64 2dataURI 3图片地址URL 4multipart文件；仅图片分类的叶子可填 */
  imageMode?: string
  /** 值外壳模板，${v} 表示值本身，如 {"type":"base64","data":"${v}"} */
  valueWrap?: string
  /** 是否基础参数：1是（可被 ${var_name} 引用） 0否 */
  isBase?: string
  /** 是否需传值：1是（值来自设备或调用方） 0否 */
  needInput?: string
  /** 变量名：^[a-z][a-z0-9_]{1,63}$，同一配置内唯一，isBase=1 时必填 */
  varName?: string
  /** 依赖的节点：存被依赖节点的 paramKey，逗号分隔（后端据此做环检测与求值顺序） */
  dependsOn?: string
  /** 是否必填：0否 1是 */
  required?: string
  /** 密钥容器键名（appId / appKey / appSecret…，不落明文） */
  secretRef?: string
  /** 是否加密后写入：0否 1是 */
  encryptFlag?: string
  /** 同级排序号：由树展开次序写入，页面只读 */
  sortNo?: number
  remark?: string
}

/** 参数树节点（后端返回） */
export interface AiParamVo extends AiParamBo {
  id: string | number
  configId: string | number
  createTime?: string
  updateTime?: string
}

/** 参数树保存入参：整表替换该 configId + paramType 下的节点 */
export interface AiParamTreeBo {
  configId: string | number
  /** 写入位置：一次保存一棵树（一个位置一棵） */
  paramType: string
  /** 平铺节点（新增节点保留前端临时负 id） */
  nodes: AiParamBo[]
}

/** 鉴权与传输配置（入参） */
export interface AiAuthBo {
  id?: string | number
  configId?: string | number
  /** 请求方法：1GET 2POST 3PUT 4PATCH 5DELETE */
  httpMethod?: string
  /** Content-Type：application/json / x-www-form-urlencoded / multipart/form-data / text/plain */
  contentType?: string
  /** 鉴权类型：1无 2明文请求头 3Bearer 4x-api-key 5Basic 6签名 */
  authType?: string
  /** 鉴权信息写入的请求头名 */
  headerName?: string
  /** 头值前缀，如 "Bearer "（后带空格） */
  headerPrefix?: string
  /** 头值表达式，支持 ${appId} ${appKey} ${appSecret} */
  tokenExpr?: string
  /** 签名算法：1MD5 2HMAC-SHA256 3HMAC-SHA1 4SHA256 5HMAC-MD5（authType=6 时必填） */
  signAlg?: string
  /** 参与签名的要素，逗号分隔：method,path,query,body,appId,appKey,ts,nonce */
  signSource?: string
  /** 签名要素排序：1字典序 2指定顺序 3自定义模板 */
  signOrder?: string
  /** 拼接模板，signOrder=3 时必填，如 appId=${appId}&timestamp=${ts}&nonce=${nonce} */
  signTemplate?: string
  /** 摘要输出：1小写十六进制 2大写十六进制 3Base64 */
  signOutput?: string
  /** 时间戳单位：1秒 2毫秒 */
  tsUnit?: string
  /** 时间戳偏移秒数 */
  tsOffsetSeconds?: number
  /** 随机串生成方式：1UUID 2三十二位十六进制 3时间戳加随机 */
  nonceMode?: string
  /**
   * 变量 / 请求头列表（2026-12-11 扁平段模型：每行 = 名称 + `send` 用途 + 段列表，段按 `sep` 拼成值；
   * 任意段可勾选加密；本轮只在前端本地草稿里跑通，后端字段以 `value_wrap` 承载）
   */
  headers?: AiHeaderBo[]
  remark?: string
}

/** 鉴权与传输配置（后端返回） */
export interface AiAuthVo extends AiAuthBo {
  updateTime?: string
}

// ==================== 请求头值：扁平段列表（2026-12-11 二次调整，替换原树形模型） ====================

/**
 * 一行的值 = 段列表按 `sep` 分隔符拼成一个字符串，**不再有嵌套容器**（拼接组 / 加密段 / 处理段已删除）。
 * 每个段自带段类型；段类型 2「引用其他字段」可在段内放多个引用项（固定值 / 输入参数 / 变量或前面的行 / 运行时算子等），
 * 按段内连接符 `refSep` 拼接；任意段都可以勾选「加密」，勾了就先把该段内容求摘要再参与拼接。
 */

/** 引用项的来源类型 */
export type AiSegmentRefKind = 'text' | 'param' | 'row' | 'ts' | 'nonce' | 'key' | 'sign' | 'method' | 'path' | 'query' | 'digest' | 'runtimeHeader'

/** 段里的一个引用项（段类型 2「引用其他字段」用，多个引用项按 refSep 拼接） */
export interface AiSegmentRef {
  /** 来源：1 固定值 2 输入参数 3 变量或前面的行 4 时间戳 5 随机串 6 密钥字段 7 签名结果 8 请求方法 9 请求路径 10 规范化查询串 11 请求体摘要 12 运行时请求头 */
  kind: AiSegmentRefKind
  /**
   * 引用内容：
   * text=原文；param=输入参数全路径；row=行名称（变量或排在它前面的行）；runtimeHeader=运行时头名；key=密钥字段名
   * ts/nonce/method/path/query/sign 不需要值
   */
  value?: string
  /** 时间戳单位（kind=ts）：1 秒 2 毫秒 */
  unit?: string
  /** 请求体摘要算法（kind=digest）：1 SHA256 2 MD5 3 SHA1 */
  digestAlg?: string
}

/** 段级加密配置：勾选「加密」后该段内容先求摘要、再按编码输出并参与拼接 */
export interface AiSegmentEncrypt {
  /** 加密算法：1MD5 2SHA256 3HMAC-SHA256 4HMAC-SHA1 5HMAC-MD5 */
  alg: string
  /** 输出编码：1小写 hex 2大写 hex 3Base64 */
  output: string
  /** 密钥来源：1 密钥字段（默认） / 2 引用前面的行（变量行或更早的请求头，支持两轮 HMAC） */
  keySource?: string
  /** HMAC 类算法需要的密钥字段名（keySource=1，MD5/SHA256 不需要） */
  secretRef?: string
  /** 引用哪一行的值作为密钥（keySource=2，只能引用排在它前面的行） */
  keyRowRef?: string
}

/** 一个段：段类型决定值从哪来；除固定值与引用段外，其他类型都只有一个值来源 */
export interface AiHeaderSegment {
  /** 段类型：1固定值 2引用其他字段（段内多来源） 3时间戳 4随机串 5密钥字段 6签名结果 7请求方法 8请求路径 10规范化查询串 11请求体摘要 12运行时请求头 */
  type: string
  /** 固定值原文（type=1） */
  text?: string
  /** 引用项列表（type=2），按 refSep 拼接 */
  refs?: AiSegmentRef[]
  /** 段内连接符（type=2）：引用项之间用什么拼起来，默认 & */
  refSep?: string
  /** 时间戳单位：1秒 2毫秒（type=3） */
  unit?: string
  /** 时间戳偏移秒数（type=3）：从输入框来的是字符串，使用时统一转数字 */
  offset?: number | string
  /** 时间戳格式：1数字 2 ISO8601（type=3） */
  format?: string
  /** 随机串形态：1UUID 2三十二位十六进制（type=4） */
  mode?: string
  /** 随机串长度（自定义十六进制位数，留空按形态默认）（type=4） */
  length?: string
  /** 密钥字段名：appId / appKey / appSecret（type=5） */
  keyRef?: string
  /** 请求体摘要算法：1 SHA256 / 2 MD5 / 3 SHA1（type=11） */
  digestAlg?: string
  /** 运行时请求头名称，如 Content-Type / Host（type=12） */
  runtimeHeader?: string
  /** 加密配置：null / undefined 表示不加密；勾选后该段输出摘要 */
  encrypt?: AiSegmentEncrypt | null
}

/** 一行配置：作为请求头发送，或只参与计算（变量） */
export interface AiHeaderBo {
  id?: string | number
  /** 头名称 / 变量名 */
  name: string
  /** 是否启用：默认 true */
  enabled?: boolean
  /**
   * 用途：true（默认）作为请求头发送；false 只参与计算、不进 HTTP 请求（变量行）
   * 变量行恒排在请求头行之前求值，后面的行可以引用它
   */
  send?: boolean
  /** 段间分隔符：各段的值按它拼成一行的最终值，默认 '&'（长度 ≤ 16） */
  sep?: string
  /**
   * 段列表：一行的值由这些段按顺序拼出
   * 允许为空：新增行时可以先只填名称，值留待稍后配置（表格里显示「未配置」）
   */
  segments?: AiHeaderSegment[]
  remark?: string
}

/** 段类型选项（一个段的值从哪来） */
export const AI_HEADER_SEGMENT_TYPE_OPTIONS: DictItem[] = [
  { label: '固定值', value: '1', elTagClass: '' },
  { label: '引用其他字段（段内多来源）', value: '2', elTagClass: 'primary' },
  { label: '时间戳', value: '3', elTagClass: 'success' },
  { label: '随机串', value: '4', elTagClass: 'success' },
  { label: '密钥字段', value: '5', elTagClass: 'warning' },
  { label: '签名结果', value: '6', elTagClass: 'danger' },
  { label: '请求方法', value: '7', elTagClass: 'info' },
  { label: '请求路径', value: '8', elTagClass: 'info' },
  { label: '规范化查询串', value: '10', elTagClass: 'info' },
  { label: '请求体摘要', value: '11', elTagClass: 'info' },
  { label: '运行时请求头', value: '12', elTagClass: 'info' }
]

/** 引用项来源选项（段类型 2 的引用项下拉） */
export const AI_HEADER_REF_KIND_OPTIONS: DictItem[] = [
  { label: '固定值', value: 'text', elTagClass: '' },
  { label: '输入参数', value: 'param', elTagClass: 'primary' },
  { label: '变量或前面的行', value: 'row', elTagClass: 'primary' },
  { label: '时间戳', value: 'ts', elTagClass: 'success' },
  { label: '随机串', value: 'nonce', elTagClass: 'success' },
  { label: '密钥字段', value: 'key', elTagClass: 'warning' },
  { label: '签名结果', value: 'sign', elTagClass: 'danger' },
  { label: '请求方法', value: 'method', elTagClass: 'info' },
  { label: '请求路径', value: 'path', elTagClass: 'info' },
  { label: '规范化查询串', value: 'query', elTagClass: 'info' },
  { label: '请求体摘要', value: 'digest', elTagClass: 'info' },
  { label: '运行时请求头', value: 'runtimeHeader', elTagClass: 'info' }
]

/** 加密段的密钥来源 */
export const AI_HEADER_KEY_SOURCE_OPTIONS: DictItem[] = [
  { label: '密钥字段（appId / appKey / appSecret）', value: '1', elTagClass: '' },
  { label: '引用前面的行（变量 / 请求头）', value: '2', elTagClass: 'primary' }
]

/** 请求体摘要算法 */
export const AI_HEADER_BODY_DIGEST_OPTIONS: DictItem[] = [
  { label: 'SHA256', value: '1', elTagClass: '' },
  { label: 'MD5', value: '2', elTagClass: '' },
  { label: 'SHA1', value: '3', elTagClass: '' }
]

/** 连接符快捷项（段间分隔符与段内连接符共用；也可以选「自定义」后手填任意串） */
export const AI_HEADER_SEP_OPTIONS: DictItem[] = [
  { label: '直接相连（空串）', value: '__none__', elTagClass: '' },
  { label: '&', value: '&', elTagClass: '' },
  { label: '换行', value: '\n', elTagClass: '' },
  { label: '逗号 ,', value: ',', elTagClass: '' },
  { label: '冒号 :', value: ':', elTagClass: '' },
  { label: '竖线 |', value: '|', elTagClass: '' },
  { label: '空格', value: ' ', elTagClass: '' },
  { label: '自定义', value: '__custom__', elTagClass: 'info' }
]

/** 加密算法选项（与签名算法同一套编码，便于将来共用一套实现） */
export const AI_HEADER_ENC_ALG_OPTIONS: DictItem[] = [
  { label: 'MD5', value: '1', elTagClass: '' },
  { label: 'SHA256', value: '2', elTagClass: '' },
  { label: 'HMAC-SHA256', value: '3', elTagClass: '' },
  { label: 'HMAC-SHA1', value: '4', elTagClass: '' },
  { label: 'HMAC-MD5', value: '5', elTagClass: '' }
]

/** 加密输出编码选项 */
export const AI_HEADER_ENC_OUTPUT_OPTIONS: DictItem[] = [
  { label: '小写 hex', value: '1', elTagClass: '' },
  { label: '大写 hex', value: '2', elTagClass: '' },
  { label: 'Base64', value: '3', elTagClass: '' }
]

/** 需要密钥的加密算法编码（HMAC 系） */
export const AI_HEADER_ENC_NEED_SECRET = ['3', '4', '5']

/** 密钥字段候选（与 b_ai_config 的密钥容器键名一致） */
export const AI_HEADER_KEY_FIELD_OPTIONS: DictItem[] = [
  { label: 'appId', value: 'appId', elTagClass: '' },
  { label: 'appKey', value: 'appKey', elTagClass: '' },
  { label: 'appSecret', value: 'appSecret', elTagClass: '' }
]

/** 时间戳格式选项 */
export const AI_HEADER_TS_FORMAT_OPTIONS: DictItem[] = [
  { label: '数字（秒/毫秒按单位）', value: '1', elTagClass: '' },
  { label: 'ISO8601', value: '2', elTagClass: '' }
]

/** 一行的段数上限 */
export const AI_HEADER_MAX_SEGMENTS = 20

/** 一个引用段的引用项数上限 */
export const AI_HEADER_MAX_REFS = 20

/** 请求头名称合法字符：HTTP token */
export const AI_HEADER_NAME_PATTERN = /^[A-Za-z0-9!#$%&'*+.^_`|~-]+$/

/** 新建一个段（按类型给出可编辑的默认值） */
export function createHeaderSegment(type = '1'): AiHeaderSegment {
  const segment: AiHeaderSegment = { type }
  if (type === '1') segment.text = ''
  if (type === '2') {
    segment.refs = [createSegmentRef('param')]
    segment.refSep = '&'
  }
  if (type === '3') {
    segment.unit = '1'
    segment.offset = 0
    segment.format = '1'
  }
  if (type === '4') segment.mode = '2'
  if (type === '5') segment.keyRef = 'appId'
  if (type === '11') segment.digestAlg = '1'
  if (type === '12') segment.runtimeHeader = 'Content-Type'
  return segment
}

/** 新建一个引用项（按来源给出可编辑的默认值） */
export function createSegmentRef(kind: AiSegmentRefKind = 'text'): AiSegmentRef {
  const ref: AiSegmentRef = { kind }
  if (kind === 'text') ref.value = ''
  if (kind === 'param') ref.value = ''
  if (kind === 'row') ref.value = ''
  if (kind === 'ts') ref.unit = '2'
  if (kind === 'key') ref.value = 'appId'
  if (kind === 'digest') ref.digestAlg = '1'
  if (kind === 'runtimeHeader') ref.value = 'Content-Type'
  return ref
}

/** 新建一段加密配置：默认 HMAC-SHA256 + 密钥字段 appSecret（最常用） */
export function createSegmentEncrypt(): AiSegmentEncrypt {
  return { alg: '3', output: '1', keySource: '1', secretRef: 'appSecret' }
}

/** 输出读取规则（入参） */
export interface AiOutputBo {
  id?: string | number
  configId?: string | number
  /** 槽位：1告警类型 2置信度 3是否命中 4检测框 9附加字段 */
  slot?: string
  /** 中文名 */
  fieldName?: string
  /** 首选路径，如 data.objects[0].label */
  fieldPath?: string
  /** 候选路径，换行分隔 */
  altPaths?: string
  /** 值类型：1字符 2布尔 3数字 4置信度 5数组或对象 */
  valueType?: string
  /** 值映射 JSON，如 {"fire":"fire"} */
  valueMap?: string
  /** 比较运算：1大于 2大于等于 3小于 4小于等于 5等于 6不等于 7正则 */
  compareOp?: string
  /** 比较目标值（compareOp=7 时是正则） */
  compareValue?: string
  /** 文本提取：1直接取值 2从文本里抠JSON 3正则 */
  textExtract?: string
  /** 正则表达式，第一个分组为结果 */
  regexExpr?: string
  /** 多值聚合：1第一个 2最大 3最小 4全部拼接 5逐条输出（命中多个元素时产出多条结果） */
  aggregate?: string
  /** 取值内容：1 字段值（默认）/ 2 对象键名（路径命中对象后取键名当值，用于「键即告警类型」的返回形态） */
  valueFrom?: string
  /** 全部取不到时的默认值 */
  defaultValue?: string
  /** 是否必填：0否 1是 */
  required?: string
  /** 排序号 */
  sortNo?: number
  remark?: string
}

/** 输出读取规则（后端返回） */
export interface AiOutputVo extends AiOutputBo {
  id: string | number
  configId: string | number
  updateTime?: string
}

/** 出参配置查询结果：规则列表 + 上一次用于生成树的样例原文 */
export interface AiOutputConfigVo {
  rules?: AiOutputVo[]
  /** 样例响应 JSON 原文，下次打开页签可直接还原树 */
  sampleJson?: string
  /** 样例来源：1手工粘贴 2调试响应自动回填 */
  sampleSource?: string
  sampleTime?: string
}

/** 出参配置保存入参：规则整批 + 样例 */
export interface AiOutputConfigBo {
  configId: string | number
  sampleJson?: string
  sampleSource?: string
  rules: AiOutputBo[]
}

/** 样例解析入参：只做结构解析，不发真实请求 */
export interface AiParseSampleBo {
  configId: string | number
  sampleJson: string
}

/** 样例解析返回的路径树节点（平铺） */
export interface AiSampleNodeVo {
  /** 全路径，如 data.objects[0].label */
  path: string
  /** 本段键名或数组下标 */
  keySegment: string
  /** 父路径，顶层为空串 */
  parentPath: string
  /** 节点类型：1字符 2数字 3布尔 4对象 5数组 */
  nodeType: string
  /** 层级，顶层为 1 */
  depth: number
}

/** 请求预演入参：只回显将要发出的请求，不发真实请求 */
export interface AiPreviewBo {
  configId: string | number
  /** 算法配置更新时间，后端据此判断页面配置是否比库里新 */
  configEditTime?: string
}

/** 请求预演结果 */
export interface AiPreviewVo {
  httpMethod?: string
  url?: string
  headers?: Record<string, string>
  bodyText?: string
  /** 签名原文（未签名时为空） */
  signSource?: string
  /** 签名结果（未签名时为空） */
  signResult?: string
  /** 有键无值 / 缺值的参数，页面标红 */
  missingParams?: string[]
}

/** 接口调试入参：只认已保存的配置，入参只有 configId / 图片 / configEditTime */
export interface AiDebugBo {
  configId: string | number
  /** 调试图片文件名，如 debug.jpg */
  fileName?: string
  /** 调试图片 base64（不含 data: 前缀），上限 5 MB */
  fileBase64?: string
  /** 算法配置更新时间戳：与 b_ai_config.update_time 比对，防止拿过期配置调试 */
  configEditTime?: string
}

/** 调试 - 请求段（密钥一律 ******，图片一律 <image: N bytes>） */
export interface AiDebugRequestVo {
  httpMethod?: string
  url?: string
  headers?: Record<string, string>
  /** 请求体文本 */
  bodyText?: string
  /** 签名原文 */
  signSource?: string
  /** 签名结果 */
  signResult?: string
  /** 有键无值的参数（第 24.2 条：调试允许缺值，但要单独标红） */
  emptyParams?: string[]
}

/** 调试 - 响应段 */
export interface AiDebugResponseVo {
  statusCode?: number
  /** 整次调用耗时（毫秒） */
  costMs?: number
  /** 原始响应报文（超过 8000 字符后端已截断） */
  bodyText?: string
  /** 响应字节数 */
  bodyLength?: number
  /** 是否被截断 */
  truncated?: boolean
}

/** 调试 - 解析段：单个槽位的取值明细 */
export interface AiDebugSlotVo {
  /** 槽位：1告警类型 2置信度 3是否告警 4检测框 5经度 6纬度 9附加字段 */
  slot?: string
  fieldName?: string
  /** 首选路径 */
  fieldPath?: string
  /** 实际命中的路径（首选或第几条候选） */
  hitPath?: string
  /** 是否取到 */
  found?: boolean
  /** 原始值 */
  rawValue?: string
  /** 归一化后值（置信度已归一到 0~1） */
  normalizedValue?: string
  /** 是否被判为命中（仅「是否命中」槽位有意义） */
  hasAlarm?: boolean
}

/** 调试 - 解析段 */
export interface AiDebugParseVo {
  /** 六个固定槽位 + 附加字段的取值明细 */
  slots?: AiDebugSlotVo[]
  /** 附加字段的取值清单 */
  extras?: Record<string, string>
  /** 逐条输出的行（每行一条识别结果；未配「逐条输出」时至多一行） */
  rows?: Array<Record<string, string>>
  /** 必填槽位缺失的字段名 */
  missing?: string[]
  /** 解析失败原因（正常时为空） */
  message?: string
}

/** 调试 - 结论段 */
export interface AiDebugConclusionVo {
  /** 有没有结果 */
  hasResult?: boolean
  /** 告警类型 */
  alarmType?: string
  /** 置信度 */
  confidence?: string | number
  /** 是否命中 */
  hasAlarm?: boolean
  /** 解析是否失败 */
  parseFailed?: boolean
  /** 失败原因 / 附加说明 */
  reason?: string
  /** 一句话结论（后端已给定，页面优先用它） */
  text?: string
}

/**
 * 接口调试结果（四段）
 * 与后端 `AiDebugVo` 的四段结构逐字段对齐（request / response / parse / conclusion），
 * 页面按可选字段取值；后端新增字段不影响编译，后端改名则需同步改本文件。
 */
export interface AiDebugVo {
  request?: AiDebugRequestVo
  response?: AiDebugResponseVo
  parse?: AiDebugParseVo
  conclusion?: AiDebugConclusionVo
}

// ==================== 常量与兜底选项 ====================

/** 写入位置：b_ai_param.param_type
 * 不含 header(2)：请求头已整体搬到「鉴权与传输」页签的请求头清单，参数页签不再有该写入位置 */
export const AI_PARAM_TYPE_FALLBACK: DictItem[] = [
  { label: 'body', value: '1', elTagClass: '' },
  { label: 'query', value: '3', elTagClass: '' },
  { label: 'path', value: '4', elTagClass: '' },
  { label: 'form', value: '5', elTagClass: '' },
  { label: 'multipart', value: '6', elTagClass: '' },
  { label: 'cookie', value: '7', elTagClass: '' }
]

/** 参数一级分类：b_ai_param.param_category */
export const AI_PARAM_CATEGORY_FALLBACK: DictItem[] = [
  { label: '设备参数', value: '1', elTagClass: '' },
  { label: '图片参数', value: '2', elTagClass: '' },
  { label: '固定参数', value: '3', elTagClass: '' },
  { label: '自定义参数', value: '4', elTagClass: '' }
]

/** 取值来源：b_ai_param.value_source */
export const AI_PARAM_SOURCE_FALLBACK: DictItem[] = [
  { label: '图片', value: '21', elTagClass: '' },
  { label: '固定值', value: '31', elTagClass: '' },
  { label: '密钥容器', value: '32', elTagClass: '' },
  { label: '算法名', value: '33', elTagClass: '' },
  { label: '算法版本', value: '34', elTagClass: '' },
  { label: '设备编码', value: '41', elTagClass: '' },
  { label: '设备名称', value: '42', elTagClass: '' },
  { label: '节点编码', value: '43', elTagClass: '' },
  { label: '帧序号', value: '44', elTagClass: '' },
  { label: '采集时间', value: '45', elTagClass: '' },
  { label: '任务号', value: '46', elTagClass: '' },
  { label: '时间戳', value: '51', elTagClass: '' },
  { label: '随机串', value: '52', elTagClass: '' },
  { label: '图片摘要', value: '53', elTagClass: '' },
  { label: '表达式', value: '54', elTagClass: '' },
  { label: '加密值', value: '55', elTagClass: '' },
  { label: '签名中间值', value: '56', elTagClass: '' }
]

/** 图片形态：b_ai_param.image_mode */
export const AI_IMAGE_MODE_FALLBACK: DictItem[] = [
  { label: '裸 base64', value: '1', elTagClass: '' },
  { label: 'data URI', value: '2', elTagClass: '' },
  { label: '图片地址 URL', value: '3', elTagClass: '' },
  { label: 'multipart 文件', value: '4', elTagClass: '' }
]

/** 节点类型：b_ai_param.node_type */
export const AI_NODE_TYPE_FALLBACK: DictItem[] = [
  { label: '字符', value: '1', elTagClass: '' },
  { label: '数字', value: '2', elTagClass: '' },
  { label: '布尔', value: '3', elTagClass: '' },
  { label: '对象', value: '4', elTagClass: 'primary' },
  { label: '数组', value: '5', elTagClass: 'primary' }
]

/** 鉴权类型：b_ai_auth.auth_type */
export const AI_AUTH_TYPE_FALLBACK: DictItem[] = [
  { label: '无鉴权', value: '1', elTagClass: '' },
  { label: '明文请求头', value: '2', elTagClass: '' },
  { label: 'Bearer Token', value: '3', elTagClass: '' },
  { label: 'x-api-key', value: '4', elTagClass: '' },
  { label: 'Basic 认证', value: '5', elTagClass: '' },
  { label: '签名', value: '6', elTagClass: '' }
]

/** 请求方法：b_ai_auth.http_method */
export const AI_HTTP_METHOD_FALLBACK: DictItem[] = [
  { label: 'GET', value: '1', elTagClass: '' },
  { label: 'POST', value: '2', elTagClass: '' },
  { label: 'PUT', value: '3', elTagClass: '' },
  { label: 'PATCH', value: '4', elTagClass: '' },
  { label: 'DELETE', value: '5', elTagClass: '' }
]

/** Content-Type 可选项（与后端 AiInvokeSupport.resolveContentType 的判定口径保持一致） */
export const AI_CONTENT_TYPE_OPTIONS: DictItem[] = [
  { label: 'application/json', value: 'application/json', elTagClass: '' },
  { label: 'application/x-www-form-urlencoded', value: 'application/x-www-form-urlencoded', elTagClass: '' },
  { label: 'multipart/form-data', value: 'multipart/form-data', elTagClass: '' },
  { label: 'text/plain', value: 'text/plain', elTagClass: '' }
]

/** 签名算法：b_ai_auth.sign_alg */
export const AI_SIGN_ALG_FALLBACK: DictItem[] = [
  { label: 'MD5', value: '1', elTagClass: '' },
  { label: 'HMAC-SHA256', value: '2', elTagClass: '' },
  { label: 'HMAC-SHA1', value: '3', elTagClass: '' },
  { label: 'SHA256', value: '4', elTagClass: '' },
  { label: 'HMAC-MD5', value: '5', elTagClass: '' }
]

/** 参与签名要素：b_ai_auth.sign_source（逗号分隔存储） */
export const AI_SIGN_SOURCE_OPTIONS: DictItem[] = [
  { label: 'method', value: 'method', elTagClass: '' },
  { label: 'path', value: 'path', elTagClass: '' },
  { label: 'query', value: 'query', elTagClass: '' },
  { label: 'body', value: 'body', elTagClass: '' },
  { label: 'appId', value: 'appId', elTagClass: '' },
  { label: 'appKey', value: 'appKey', elTagClass: '' },
  { label: 'ts', value: 'ts', elTagClass: '' },
  { label: 'nonce', value: 'nonce', elTagClass: '' }
]

/** 签名要素排序：b_ai_auth.sign_order */
export const AI_SIGN_ORDER_OPTIONS: DictItem[] = [
  { label: '字典序', value: '1', elTagClass: '' },
  { label: '指定顺序', value: '2', elTagClass: '' },
  { label: '自定义模板', value: '3', elTagClass: '' }
]

/** 签名输出编码：b_ai_auth.sign_output */
export const AI_SIGN_OUTPUT_OPTIONS: DictItem[] = [
  { label: '小写 hex', value: '1', elTagClass: '' },
  { label: '大写 hex', value: '2', elTagClass: '' },
  { label: 'Base64', value: '3', elTagClass: '' }
]

/** 时间戳单位：b_ai_auth.ts_unit */
export const AI_TS_UNIT_OPTIONS: DictItem[] = [
  { label: '秒', value: '1', elTagClass: '' },
  { label: '毫秒', value: '2', elTagClass: '' }
]

/** 随机串生成方式：b_ai_auth.nonce_mode */
export const AI_NONCE_MODE_OPTIONS: DictItem[] = [
  { label: 'UUID', value: '1', elTagClass: '' },
  { label: '32 位十六进制', value: '2', elTagClass: '' },
  { label: '时间戳 + 随机', value: '3', elTagClass: '' }
]

/**
 * 请求头「随机串」段可用的生成方式
 * 「时间戳 + 随机」（nonce_mode=3）只属于签名规则，值段里生成不出这个形态，所以单独一套选项
 */
export const AI_HEADER_NONCE_MODE_OPTIONS: DictItem[] = [
  { label: 'UUID', value: '1', elTagClass: '' },
  { label: '定长十六进制', value: '2', elTagClass: '' }
]

/** 输出槽位：b_ai_output.slot */
export const AI_OUTPUT_SLOT_FALLBACK: DictItem[] = [
  { label: '告警类型', value: '1', elTagClass: '' },
  { label: '置信度', value: '2', elTagClass: '' },
  { label: '是否告警', value: '3', elTagClass: '' },
  { label: '检测框', value: '4', elTagClass: '' },
  { label: '经度', value: '5', elTagClass: '' },
  { label: '纬度', value: '6', elTagClass: '' },
  { label: '附加字段', value: '9', elTagClass: '' }
]

/** 输出值类型：b_ai_output.value_type */
export const AI_OUTPUT_VALUE_TYPE_FALLBACK: DictItem[] = [
  { label: '字符', value: '1', elTagClass: '' },
  { label: '布尔', value: '2', elTagClass: '' },
  { label: '数字', value: '3', elTagClass: '' },
  { label: '置信度', value: '4', elTagClass: '' },
  { label: '数组或对象', value: '5', elTagClass: '' }
]

/** 比较运算：b_ai_output.compare_op */
export const AI_COMPARE_OP_OPTIONS: DictItem[] = [
  { label: '大于', value: '1', elTagClass: '' },
  { label: '大于等于', value: '2', elTagClass: '' },
  { label: '小于', value: '3', elTagClass: '' },
  { label: '小于等于', value: '4', elTagClass: '' },
  { label: '等于', value: '5', elTagClass: '' },
  { label: '不等于', value: '6', elTagClass: '' },
  { label: '正则', value: '7', elTagClass: '' }
]

/** 文本提取：b_ai_output.text_extract */
export const AI_TEXT_EXTRACT_OPTIONS: DictItem[] = [
  { label: '直接取值', value: '1', elTagClass: '' },
  { label: '从回答里抠 JSON', value: '2', elTagClass: '' },
  { label: '正则', value: '3', elTagClass: '' }
]

/** 多值聚合：b_ai_output.aggregate */
export const AI_AGGREGATE_OPTIONS: DictItem[] = [
  { label: '第一个', value: '1', elTagClass: '' },
  { label: '最大', value: '2', elTagClass: '' },
  { label: '最小', value: '3', elTagClass: '' },
  { label: '全部拼接', value: '4', elTagClass: '' },
  { label: '逐条输出', value: '5', elTagClass: '' }
]

/** 取值内容：出参规则取命中处的字段值还是对象键名（b_ai_output.value_from，前端先行） */
export const AI_VALUE_FROM_OPTIONS: DictItem[] = [
  { label: '字段值', value: '1', elTagClass: '' },
  { label: '对象键名', value: '2', elTagClass: '' }
]

/** 是/否 通用选项（isBase / needInput / required 复用；这三项本轮前端不展示，常量留给接线后恢复入口） */
export const AI_YES_NO_OPTIONS: DictItem[] = [
  { label: '是', value: '1', elTagClass: '' },
  { label: '否', value: '0', elTagClass: '' }
]

/** 样例来源：b_ai_output_sample.sample_source */
export const AI_SAMPLE_SOURCE_OPTIONS: DictItem[] = [
  { label: '手工粘贴', value: '1', elTagClass: '' },
  { label: '调试响应自动回填', value: '2', elTagClass: '' }
]

/** 参数编辑视图：JSON 文本 */
export const AI_PARAM_VIEW_JSON = 'json'

/** 参数编辑视图：tree 树视图 / keyvalue 键值列表 / json JSON 文本 */
export const AI_PARAM_VIEW_OPTIONS: DictItem[] = [
  { label: '树视图', value: 'tree', elTagClass: 'primary' },
  { label: '键值列表', value: 'keyvalue', elTagClass: 'info' },
  { label: 'JSON 文本', value: 'json', elTagClass: 'info' }
]

// ==================== 常量集合（供校验与视图切换共用） ====================

/** 变量名规则：小写字母开头，2~64 位小写字母/数字/下划线（与后端 AiParamBo 校验一致） */
export const AI_VAR_NAME_PATTERN = /^[a-z][a-z0-9_]{1,63}$/

/** 取值来源：需要填「固定值」的编码 */
export const AI_SOURCE_NEED_FIXED_VALUE = ['31', '55']

/** 取值来源：需要填「表达式」的编码 */
export const AI_SOURCE_NEED_EXPRESSION = ['54', '56']

/** 取值来源：密钥容器（需要填 secretRef） */
export const AI_SOURCE_SECRET = '32'

/** 取值来源：图片（需要选图片形态） */
export const AI_SOURCE_IMAGE = '21'

/** 节点类型：容器（对象 / 数组），只承载子节点、自身不产生值 */
export const AI_NODE_CONTAINER_TYPES = ['4', '5']

/**
 * 分类 → 允许的取值来源（方案 B：参数分类约束来源，见 `1207需求开发.md` 第 27 条）
 * 分类是给配置者的第一个业务问题「这个值从哪来」，选完分类才列出对应来源，
 * 从根上排除「分类=设备参数 + 来源=固定值」这种不成立的组合
 */
export const AI_CATEGORY_SOURCE_MAP: Record<string, string[]> = {
  // 设备/任务上下文：执行端从采集任务里带过来
  '1': ['41', '42', '43', '44', '45', '46'],
  // 待识别图片：唯一来源
  '2': ['21'],
  // 固定值：唯一来源
  '3': ['31'],
  // 平台算出来的：密钥容器 / 算法名版本 / 时间戳 / 随机串 / 摘要 / 加密值
  '4': ['32', '33', '34', '51', '52', '53', '55']
}

/** 写入位置：body（默认树视图） */ export const AI_PARAM_TYPE_BODY = '1'

/** 写入位置：请求头（恒键值列表） */
export const AI_PARAM_TYPE_HEADER = '2'

/** 写入位置：query（GET/DELETE 默认） */
export const AI_PARAM_TYPE_QUERY = '3'

/** 写入位置：form / multipart（表单类默认） */
export const AI_PARAM_TYPE_FORM = '5'
export const AI_PARAM_TYPE_MULTIPART = '6'

/** 输出槽位：单例槽位（每个配置只能配一条；经度 / 纬度拆成两个槽位，2026-12-11 追加） */
export const AI_OUTPUT_SINGLE_SLOTS = ['1', '2', '3', '4', '5', '6']

/** 输出槽位：展示顺序 */
export const AI_OUTPUT_SLOT_ORDER = ['1', '2', '3', '4', '5', '6', '9']

/** 调试图片大小上限（字节）：5 MB，与页面提示一致 */
export const AI_DEBUG_IMAGE_MAX_BYTES = 5 * 1024 * 1024

/** 调试图片大小上限（MB 数值），提示文案用 */
export const AI_DEBUG_IMAGE_MAX_MB = 5

/** 响应报文前端展示上限（字符），超长截断并提示「已截断」 */
export const AI_RESPONSE_DISPLAY_LIMIT = 8000

/** 前端临时 id 起始值：新增节点用负数占位，后端会重分配雪花 id */
export const AI_TEMP_ID_START = -1

/**
 * 取字典项中文名（字典优先，字典为空时用兜底）
 * @param options 字典或兜底选项
 * @param code 编码
 * @returns 中文名，取不到时返回编码本身
 */
export const aiDictLabel = (options: DictItem[] | undefined, code?: string | number): string => {
  if (code === undefined || code === null || code === '') return ''
  const list = options && options.length ? options : []
  const hit = list.find((item) => String(item.value) === String(code))
  return hit ? String(hit.label) : String(code)
}

/**
 * 按节点类型给一个中文短标签（树表里省空间用）
 * @param nodeType 节点类型编码
 * @returns 中文名
 */
export const aiNodeTypeLabel = (nodeType?: string): string => aiDictLabel(AI_NODE_TYPE_FALLBACK, nodeType)

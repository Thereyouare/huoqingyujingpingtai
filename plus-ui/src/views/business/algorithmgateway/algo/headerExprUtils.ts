// 变量 / 请求头值的纯函数工具（2026-12-11 扁平段模型）
// 一行（变量行 / 请求头行）的值 = 段列表按行分隔符 sep 拼成的一个字符串，**没有嵌套容器**；
// 段类型决定取值来源，段类型 2「引用其他字段」可在段内放多个引用项（按段内连接符 refSep 拼接），
// 任意段可勾选「加密」——勾了就把该段内容求摘要、按编码输出后再参与拼接（两轮 HMAC：密钥来源选「引用前面的行」）；
// 变量行（send=false）只参与计算、不发送，恒排在请求头行之前，后面的行可以引用它。
// 这里只做「校验 / 摘要 / 本地占位预览」，不真正计算摘要（真实摘要需要密钥与运行时变量，接线后由运行时算）

import {
  AI_HEADER_ENC_NEED_SECRET,
  AI_HEADER_MAX_REFS,
  AI_HEADER_MAX_SEGMENTS,
  AI_HEADER_NAME_PATTERN
} from '@/api/business/algorithmgateway/param/aiParamTypes'
import type { AiHeaderBo, AiHeaderSegment, AiSegmentEncrypt, AiSegmentRef } from '@/api/business/algorithmgateway/param/aiParamTypes'

/** 预览上下文：拼占位串时用它判断「这个引用是否已配置」 */
export interface HeaderPreviewContext {
  /** 输入参数树里现存的全路径（用于校验引用参数是否存在） */
  paramPaths: string[]
  /** 签名是否已开启（签名结果段 / 签名结果引用项才允许出现） */
  signEnabled: boolean
  /** 当前正在预览第几行（引用其他行只允许指向排在前面的行） */
  headerIndex: number
  /** 当前配置里的全部行（变量行在前，请求头行在后） */
  headers: AiHeaderBo[]
  /** 本次请求的方法（示例值预演用，如 POST） */
  method?: string
  /** 本次请求的 Content-Type（运行时请求头引用项的示例值） */
  contentType?: string
  /** 输入参数叶子的示例值（固定值优先；缺省时回退占位）（示例值预演用） */
  paramValues?: Record<string, string>
}

/** 加密算法编码 → 展示名 */
const ENC_ALG_LABEL: Record<string, string> = {
  '1': 'MD5',
  '2': 'SHA256',
  '3': 'HMAC-SHA256',
  '4': 'HMAC-SHA1',
  '5': 'HMAC-MD5'
}

/** 请求体摘要算法编码 → 展示名 */
const DIGEST_ALG_LABEL: Record<string, string> = {
  '1': 'SHA256',
  '2': 'MD5',
  '3': 'SHA1'
}

/** 密钥字段候选（用于校验 keyRef / 密钥引用项是否合法） */
const KEY_FIELDS = ['appId', 'appKey', 'appSecret']

/** 合法段类型编码（旧「引用其他行」已并入段类型 2 的「变量或前面的行」引用项） */
const SEGMENT_TYPES = ['1', '2', '3', '4', '5', '6', '7', '8', '10', '11', '12']

/** 合法引用项来源 */
const REF_KINDS = ['text', 'param', 'row', 'ts', 'nonce', 'key', 'sign', 'method', 'path', 'query', 'digest', 'runtimeHeader']

/** 校验结果：错误文案（空串=通过） */
type ValidateResult = { ok: boolean; msg: string }

/** 名称是否合法（HTTP token；变量名同一规则，仅用于引用、不发送） */
export function isValidHeaderName(name?: string): boolean {
  return !!name && AI_HEADER_NAME_PATTERN.test(name)
}

/** 这一行是不是变量行（仅参与计算，不发送） */
export function isVariableRow(row: AiHeaderBo): boolean {
  return row.send === false
}

/** 行的段间分隔符：老草稿没存就按 '&' */
function rowSep(row: AiHeaderBo): string {
  return typeof row.sep === 'string' ? row.sep : '&'
}

/** 连接符的展示文案：换行显示成 \n，空串按「+」 */
function sepDisplay(sep: string | undefined): string {
  const value = sep ?? ''
  return value ? ` 「${value.replace(/\n/g, '\\n')}」 ` : ' + '
}

// ==================== 摘要（表格「值组成」列与编辑弹窗标题用） ====================

/** 单个引用项压成一小段摘要 */
function refSummary(ref: AiSegmentRef): string {
  switch (ref.kind) {
    case 'text':
      return `固定「${ref.value ?? ''}」`
    case 'param': {
      const path = ref.value ?? ''
      const parts = path.split(/[.[\]]/g).filter((item) => item !== '')
      return `参数:${parts.length > 2 ? parts.slice(-2).join('.') : path || '未选'}`
    }
    case 'row':
      return `行:${ref.value || '未选'}`
    case 'ts':
      return `时间戳(${ref.unit === '1' ? '秒' : '毫秒'})`
    case 'nonce':
      return '随机串'
    case 'key':
      return `密钥:${ref.value || '未选'}`
    case 'sign':
      return '签名结果'
    case 'method':
      return '请求方法'
    case 'path':
      return '请求路径'
    case 'query':
      return '规范化查询串'
    case 'digest':
      return `体摘要(${DIGEST_ALG_LABEL[ref.digestAlg || '1'] || 'SHA256'})`
    case 'runtimeHeader':
      return `头:${ref.value || '未选'}`
    default:
      return `未知引用(${String(ref.kind)})`
  }
}

/** 单个段压成一行摘要 */
export function segmentSummary(segment?: AiHeaderSegment | null): string {
  if (!segment) return '未配置'
  const inner = segmentInnerSummary(segment)
  const encrypt = segment.encrypt
  if (encrypt) {
    const alg = ENC_ALG_LABEL[encrypt.alg] || encrypt.alg
    const key = encrypt.keySource === '2' ? `行:${encrypt.keyRowRef || '未选'}` : encrypt.secretRef || ''
    return `加密段(${alg}${key ? `,${key}` : ''}) ← ${inner}`
  }
  return inner
}

function segmentInnerSummary(segment: AiHeaderSegment): string {
  switch (segment.type) {
    case '1':
      return `固定「${segment.text ?? ''}」`
    case '2': {
      const refs = segment.refs ?? []
      if (!refs.length) return '引用(未选)'
      return refs.map(refSummary).join(sepDisplay(segment.refSep))
    }
    case '3':
      return `时间戳(${segment.unit === '2' ? '毫秒' : '秒'}${segment.format === '2' ? '·ISO' : ''})`
    case '4':
      return `随机串(${segment.mode === '1' ? 'uuid' : `${segment.length || 32}位`})`
    case '5':
      return `密钥:${segment.keyRef || '未选'}`
    case '6':
      return '签名结果'
    case '7':
      return '请求方法'
    case '8':
      return '请求路径'
    case '10':
      return '规范化查询串'
    case '11':
      return `请求体摘要(${DIGEST_ALG_LABEL[segment.digestAlg || '1'] || 'SHA256'})`
    case '12':
      return `请求头:${segment.runtimeHeader || '未选'}`
    default:
      return `未知段(${segment.type})`
  }
}

/** 一行的值组成摘要：各段摘要按段间分隔符连起来 */
export function rowSummary(row?: AiHeaderBo | null): string {
  const segments = row?.segments ?? []
  if (!segments.length || segments.every((segment) => isEmptySegment(segment))) return '未配置'
  return segments.map((segment) => segmentSummary(segment)).join(sepDisplay(rowSep(row as AiHeaderBo)))
}

// ==================== 本地占位预览（密钥一律 ******，摘要用 <...> 占位） ====================

/** 单个引用项的占位串 */
function refPreview(ref: AiSegmentRef): string {
  switch (ref.kind) {
    case 'text':
      return ref.value ?? ''
    case 'param':
      return `<参数:${ref.value || '未选'}>`
    case 'row':
      return `<行:${ref.value || '未选'}>`
    case 'ts':
      return `<时间戳:${ref.unit === '1' ? '秒' : '毫秒'}>`
    case 'nonce':
      return '<随机串>'
    case 'key':
      return '******'
    case 'sign':
      return '<签名结果>'
    case 'method':
      return '<请求方法>'
    case 'path':
      return '<请求路径>'
    case 'query':
      return '<规范化查询串>'
    case 'digest':
      return `<请求体摘要:${DIGEST_ALG_LABEL[ref.digestAlg || '1'] || 'SHA256'}>`
    case 'runtimeHeader':
      return `<请求头:${ref.value || '未选'}>`
    default:
      return `<未知引用:${String(ref.kind)}>`
  }
}

/** 单个段的占位串（勾了加密就整体包一层「加密段」占位） */
export function segmentPreview(segment: AiHeaderSegment | null | undefined, ctx: HeaderPreviewContext): string {
  if (!segment) return ''
  const inner = segmentInnerPreview(segment, ctx)
  const encrypt = segment.encrypt
  if (encrypt) {
    const alg = ENC_ALG_LABEL[encrypt.alg] || encrypt.alg
    const key = encrypt.keySource === '2' ? `<行:${encrypt.keyRowRef || '未选'}>` : encrypt.secretRef || ''
    return `<加密段(${alg}${key ? `, ${key}` : ''}): ${inner}>`
  }
  return inner
}

function segmentInnerPreview(segment: AiHeaderSegment, ctx: HeaderPreviewContext): string {
  switch (segment.type) {
    case '1':
      return segment.text ?? ''
    case '2':
      return (segment.refs ?? []).map((ref) => refPreview(ref)).join(segment.refSep ?? '')
    case '3': {
      const offNum = segment.offset === undefined || segment.offset === '' ? 0 : Number(segment.offset)
      const offText = offNum === 0 ? '' : `${offNum > 0 ? '+' : ''}${offNum}`
      return `<时间戳:${segment.unit === '2' ? '毫秒' : '秒'}${offText}${segment.format === '2' ? '·ISO' : ''}>`
    }
    case '4':
      return `<随机串:${segment.mode === '1' ? 'uuid' : `${segment.length || 32}位`}>`
    case '5':
      return '******'
    case '6':
      return '<签名结果>'
    case '7':
      return '<请求方法>'
    case '8':
      return '<请求路径>'
    case '10':
      return '<规范化查询串>'
    case '11':
      return `<请求体摘要:${DIGEST_ALG_LABEL[segment.digestAlg || '1'] || 'SHA256'}>`
    case '12':
      return `<请求头:${segment.runtimeHeader || '未选'}>`
    default:
      return `<未知段:${segment.type}>`
  }
}

/** 一行的占位预览：各段占位按段间分隔符连起来 */
export function rowPreview(row: AiHeaderBo | null | undefined, ctx: HeaderPreviewContext): string {
  const segments = row?.segments ?? []
  return segments.map((segment) => segmentPreview(segment, ctx)).join(rowSep(row as AiHeaderBo))
}

// ==================== 示例值预演（本地能算的真实值，密钥仍打码） ====================

/** 取一个 UUID 样本；crypto 不可用时退化成手拼 */
function uuidSample(): string {
  try {
    if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') return crypto.randomUUID()
  } catch {
    /* 忽略，走手拼 */
  }
  const hex = () => Math.floor(Math.random() * 16).toString(16)
  return `${hex()}${hex()}${hex()}${hex()}${hex()}${hex()}${hex()}${hex()}-${hex()}${hex()}${hex()}${hex()}-${hex()}${hex()}${hex()}${hex()}-${hex()}${hex()}${hex()}${hex()}-${hex()}${hex()}${hex()}${hex()}${hex()}${hex()}${hex()}${hex()}${hex()}`
}

/** 取 length 位十六进制随机串样本 */
function hexSample(length: number): string {
  let out = ''
  for (let index = 0; index < length; index += 1) out += Math.floor(Math.random() * 16).toString(16)
  return out
}

/** 参数路径显示用的短形（最后两段），回退占位时避免太长 */
function shortPath(path: string): string {
  const parts = path.split(/[.[\]]/g).filter((item) => item !== '')
  return parts.length > 2 ? parts.slice(-2).join('.') : path
}

/** 单个引用项的示例值 */
function refSample(ref: AiSegmentRef, ctx: HeaderPreviewContext, seen: Set<number>): string {
  switch (ref.kind) {
    case 'text':
      return ref.value ?? ''
    case 'param': {
      const path = ref.value ?? ''
      const sample = path ? ctx.paramValues?.[path] : undefined
      return sample !== undefined && sample !== '' ? sample : `<参数:${shortPath(path || '未选')}>`
    }
    case 'row': {
      const refName = ref.value ?? ''
      const refIndex = ctx.headers.findIndex((item) => item.name === refName && item.enabled !== false)
      if (refIndex < 0) return `「${refName || '未选'}」`
      if (seen.has(refIndex)) return `「${refName}」(循环引用)`
      return rowSample(ctx.headers[refIndex], { ...ctx, headerIndex: refIndex }, seen)
    }
    case 'ts': {
      // 引用项形态的时间戳没有偏移字段，按当前时间直接取
      const base = Date.now()
      return ref.unit === '1' ? String(Math.floor(base / 1000)) : String(base)
    }
    case 'nonce':
      return uuidSample().replace(/-/g, '').slice(0, 32)
    case 'key':
      return '******'
    case 'sign':
      return '<签名摘要>'
    case 'method':
      return ctx.method || 'POST'
    case 'path':
      return '/请求路径'
    case 'query':
      return '<查询串>'
    case 'digest':
      return '<请求体摘要>'
    case 'runtimeHeader':
      return ref.value?.toLowerCase() === 'content-type' && ctx.contentType ? ctx.contentType : `<${ref.value || '头'}的值>`
    default:
      return ''
  }
}

/** 单个段的示例值（勾了加密的段：真实内容样例外面包一层算法占位——没有密钥算不出真摘要） */
function segmentSample(segment: AiHeaderSegment, ctx: HeaderPreviewContext, seen: Set<number>): string {
  let inner: string
  switch (segment.type) {
    case '1':
      inner = segment.text ?? ''
      break
    case '2':
      inner = (segment.refs ?? []).map((ref) => refSample(ref, ctx, seen)).join(segment.refSep ?? '')
      break
    case '3': {
      const offNum = segment.offset === undefined || segment.offset === '' ? 0 : Number(segment.offset)
      const base = Date.now() + offNum * 1000
      inner = segment.format === '2' ? new Date(base).toISOString() : segment.unit === '2' ? String(base) : String(Math.floor(base / 1000))
      break
    }
    case '4':
      inner = segment.mode === '1' ? uuidSample() : hexSample(Number(segment.length || 32) || 32)
      break
    case '5':
      inner = '******'
      break
    case '6':
      inner = '<签名摘要>'
      break
    case '7':
      inner = ctx.method || 'POST'
      break
    case '8':
      inner = '/请求路径'
      break
    case '10':
      inner = '<查询串>'
      break
    case '11':
      inner = '<请求体摘要>'
      break
    case '12':
      inner = segment.runtimeHeader?.toLowerCase() === 'content-type' && ctx.contentType ? ctx.contentType : `<${segment.runtimeHeader || '头'}的值>`
      break
    default:
      inner = ''
  }
  const encrypt = segment.encrypt
  if (encrypt) {
    const alg = ENC_ALG_LABEL[encrypt.alg] || encrypt.alg
    const key = encrypt.keySource === '2' ? `行:${encrypt.keyRowRef || '未选'}` : encrypt.secretRef || ''
    return `<${alg}(${key}): ${inner}>`
  }
  return inner
}

/**
 * 一行的示例值：本地能算的都算成真实值（时间戳 / 随机串 / 方法 / 参数固定值），
 * 密钥字段仍打码 `******`，勾了加密的段显示 `<算法(密钥): 真实内容样例>`（真实摘要在运行时才算）
 * @param row 目标行
 * @param ctx 预览上下文（headerIndex 指向本行）
 * @param seen 引用链防环（内部递归用，调用方不传）
 */
export function rowSample(row: AiHeaderBo | null | undefined, ctx: HeaderPreviewContext, seen?: Set<number>): string {
  const visited = seen ?? new Set<number>()
  if (row) {
    const selfIndex = ctx.headers.indexOf(row)
    if (selfIndex >= 0) visited.add(selfIndex)
  }
  const segments = row?.segments ?? []
  return segments.map((segment) => segmentSample(segment, ctx, visited)).join(rowSep(row as AiHeaderBo))
}

// ==================== 「还没开始配」的判定 ====================

/** 单个段是不是空的（空固定值 / 没有引用项 / 引用项全是空固定值） */
export function isEmptySegment(segment?: AiHeaderSegment | null): boolean {
  if (!segment) return true
  if (segment.type === '1') return (segment.text ?? '') === ''
  if (segment.type === '2') {
    const refs = segment.refs ?? []
    return !refs.length || refs.every((ref) => ref.kind === 'text' && (ref.value ?? '') === '')
  }
  return false
}

/** 一行的值是不是「还没开始配」：没有段，或每一段都是空的 */
export function isEmptyRowValue(row?: AiHeaderBo | null): boolean {
  const segments = row?.segments ?? []
  return !segments.length || segments.every((segment) => isEmptySegment(segment))
}

// ==================== 校验 ====================

/** 校验一个引用项 */
function validateRef(ref: AiSegmentRef, ctx: HeaderPreviewContext, path: string): ValidateResult {
  if (!REF_KINDS.includes(ref.kind)) return { ok: false, msg: `${path}的来源「${String(ref.kind)}」不认识` }
  switch (ref.kind) {
    case 'text':
      return (ref.value ?? '') === '' ? { ok: false, msg: `${path}的固定值不能为空` } : { ok: true, msg: '' }
    case 'param': {
      const paramPath = (ref.value ?? '').trim()
      if (!paramPath) return { ok: false, msg: `${path}未选择引用的参数` }
      if (!ctx.paramPaths.includes(paramPath)) return { ok: false, msg: `${path}引用的参数「${paramPath}」在输入参数里不存在` }
      return { ok: true, msg: '' }
    }
    case 'row': {
      const refName = (ref.value ?? '').trim()
      if (!refName) return { ok: false, msg: `${path}未选择要引用的行` }
      const refIndex = ctx.headers.findIndex((item) => item.name === refName && item.enabled !== false)
      if (refIndex < 0) return { ok: false, msg: `${path}引用的行「${refName}」不存在或已停用` }
      if (refIndex >= ctx.headerIndex) return { ok: false, msg: `${path}只能引用排在它前面的行，不能引用「${refName}」` }
      return { ok: true, msg: '' }
    }
    case 'ts':
      return ['1', '2'].includes(ref.unit || '2') ? { ok: true, msg: '' } : { ok: false, msg: `${path}的时间戳单位「${String(ref.unit)}」不可用` }
    case 'key':
      return KEY_FIELDS.includes(ref.value || '') ? { ok: true, msg: '' } : { ok: false, msg: `${path}的密钥字段「${ref.value || ''}」不在候选里` }
    case 'digest':
      return ['1', '2', '3'].includes(ref.digestAlg || '1')
        ? { ok: true, msg: '' }
        : { ok: false, msg: `${path}的请求体摘要算法「${String(ref.digestAlg)}」不可用` }
    case 'runtimeHeader': {
      const headerName = (ref.value ?? '').trim()
      if (!headerName) return { ok: false, msg: `${path}未填写要取的运行时请求头名称` }
      if (!isValidHeaderName(headerName)) return { ok: false, msg: `${path}的运行时请求头名「${headerName}」不合法` }
      return { ok: true, msg: '' }
    }
    default:
      return { ok: true, msg: '' }
  }
}

/** 校验段级加密配置 */
function validateEncrypt(encrypt: AiSegmentEncrypt | null | undefined, ctx: HeaderPreviewContext, path: string): ValidateResult {
  if (!encrypt) return { ok: true, msg: '' }
  if (!['1', '2', '3', '4', '5'].includes(encrypt.alg)) return { ok: false, msg: `${path}的加密段没选算法` }
  if (!['1', '2', '3'].includes(encrypt.output || '1')) return { ok: false, msg: `${path}的加密段输出编码「${String(encrypt.output)}」不可用` }
  if (AI_HEADER_ENC_NEED_SECRET.includes(encrypt.alg)) {
    const alg = ENC_ALG_LABEL[encrypt.alg] || encrypt.alg
    if (encrypt.keySource === '2') {
      const keyRef = (encrypt.keyRowRef ?? '').trim()
      if (!keyRef) return { ok: false, msg: `${path}的加密算法是 ${alg}，密钥来源选了「引用前面的行」，但还没选具体哪一行` }
      const keyIndex = ctx.headers.findIndex((item) => item.name === keyRef && item.enabled !== false)
      if (keyIndex < 0) return { ok: false, msg: `${path}的加密密钥引用的行「${keyRef}」不存在或已停用` }
      if (keyIndex >= ctx.headerIndex) return { ok: false, msg: `${path}的加密密钥只能引用排在它前面的行，不能引用「${keyRef}」` }
    } else if (!encrypt.secretRef) {
      return { ok: false, msg: `${path}的加密算法是 ${alg}，必须选择密钥字段` }
    }
  }
  return { ok: true, msg: '' }
}

/** 校验一个段 */
export function validateSegment(segment: AiHeaderSegment, ctx: HeaderPreviewContext, path = ''): ValidateResult {
  if (!SEGMENT_TYPES.includes(segment.type)) return { ok: false, msg: `${path}的段类型「${segment.type}」不认识` }
  switch (segment.type) {
    case '1':
      return (segment.text ?? '') === '' ? { ok: false, msg: `${path}的固定值不能为空` } : { ok: true, msg: '' }
    case '2': {
      const refs = segment.refs ?? []
      if (!refs.length) return { ok: false, msg: `${path}至少要添加一个引用项` }
      if (refs.length > AI_HEADER_MAX_REFS) return { ok: false, msg: `${path}的引用项过多（超过 ${AI_HEADER_MAX_REFS} 个），请精简` }
      if ((segment.refSep ?? '').length > 16) return { ok: false, msg: `${path}的段内连接符过长（最多 16 个字符）` }
      for (let index = 0; index < refs.length; index += 1) {
        const result = validateRef(refs[index], ctx, `${path}第 ${index + 1} 个引用项`)
        if (!result.ok) return result
      }
      break
    }
    case '3': {
      const raw = segment.offset
      if (raw !== undefined && raw !== '' && raw !== null) {
        const num = Number(raw)
        if (!Number.isFinite(num) || !Number.isInteger(num)) return { ok: false, msg: `${path}的时间戳偏移「${String(raw)}」不是整数秒` }
      }
      break
    }
    case '4': {
      if (segment.mode !== undefined && segment.mode !== '' && segment.mode !== '1' && segment.mode !== '2') {
        return { ok: false, msg: `${path}的随机串形态「${String(segment.mode)}」不可用（只能选 UUID 或定长十六进制）` }
      }
      const len = segment.length
      if (len !== undefined && len !== '' && len !== null) {
        const num = Number(len)
        if (!Number.isInteger(num) || num < 1 || num > 128) return { ok: false, msg: `${path}的随机串长度「${String(len)}」需为 1~128 的整数` }
      }
      break
    }
    case '5':
      if (!segment.keyRef) return { ok: false, msg: `${path}未选择密钥字段` }
      if (!KEY_FIELDS.includes(segment.keyRef)) return { ok: false, msg: `${path}的密钥字段「${segment.keyRef}」不在候选里` }
      break
    case '6':
      if (!ctx.signEnabled) return { ok: false, msg: `${path}用了签名结果，但上面的签名规则还没开启` }
      break
    case '11':
      if (!['1', '2', '3'].includes(segment.digestAlg || '1')) {
        return { ok: false, msg: `${path}的请求体摘要算法「${String(segment.digestAlg)}」不可用` }
      }
      break
    case '12': {
      const headerName = (segment.runtimeHeader ?? '').trim()
      if (!headerName) return { ok: false, msg: `${path}未填写要取的运行时请求头名称` }
      if (!isValidHeaderName(headerName)) return { ok: false, msg: `${path}的运行时请求头名「${headerName}」不合法` }
      break
    }
    default:
      break
  }
  return validateEncrypt(segment.encrypt, ctx, path)
}

/** 校验一行的段列表 */
function validateSegments(segments: AiHeaderSegment[] | undefined, ctx: HeaderPreviewContext, path: string): ValidateResult {
  const list = segments ?? []
  if (!list.length) return { ok: false, msg: `${path}还没有配置值，点「编辑」增加一个段` }
  if (list.length > AI_HEADER_MAX_SEGMENTS) return { ok: false, msg: `${path}的段数过多（超过 ${AI_HEADER_MAX_SEGMENTS} 段），请精简` }
  for (let index = 0; index < list.length; index += 1) {
    const result = validateSegment(list[index], ctx, `${path}第 ${index + 1} 段`)
    if (!result.ok) return result
  }
  return { ok: true, msg: '' }
}

/**
 * 校验整张清单（变量行 + 请求头行）
 * 变量行恒排在前面，两区共用一套命名空间与「只能向前引用」规则
 * @param headers 清单（变量行在前，请求头行在后）
 * @param opts.paramPaths 输入参数树里的全路径
 * @param opts.signEnabled 签名规则是否开启
 * @param opts.requireValue true 时「启用但值未配置」也算错误（请求预演 / 落库校验）；false 时放行（编辑弹窗 / 确定）
 * @returns 校验结果（ok=false 时 msg 点名行名与段位置）
 */
export function validateHeaders(headers: AiHeaderBo[], opts: { paramPaths: string[]; signEnabled: boolean; requireValue?: boolean }): ValidateResult {
  const names: string[] = []
  for (let index = 0; index < headers.length; index += 1) {
    const row = headers[index]
    const name = (row.name ?? '').trim()
    const kind = isVariableRow(row) ? '变量' : '请求头'
    const label = `${kind}「${name || `第 ${index + 1} 个`}」`
    if (row.enabled === false) continue
    if (!name) return { ok: false, msg: `第 ${index + 1} 行还没填名称` }
    if (!isValidHeaderName(name)) return { ok: false, msg: `${label}的名称不合法（只能用字母数字和 !#$%&'*+.^_\`|~-）` }
    if (names.some((item) => item.toLowerCase() === name.toLowerCase())) {
      return { ok: false, msg: `${label}的名称与前面的行重复（变量与请求头共用命名空间）` }
    }
    names.push(name)
    if (isEmptyRowValue(row)) {
      // 允许先建行后配值（编辑弹窗内不定时拦），但整页保存/预演必须拦下来
      if (opts.requireValue === false) continue
      return { ok: false, msg: `${label}还没有配置值，点「编辑」增加一个段，或先关掉「启用」` }
    }
    const ctx: HeaderPreviewContext = {
      paramPaths: opts.paramPaths,
      signEnabled: opts.signEnabled,
      headerIndex: index,
      headers
    }
    const result = validateSegments(row.segments, ctx, label)
    if (!result.ok) return result
  }
  return { ok: true, msg: '' }
}

/**
 * 请求头的占位预览行：给「请求预演」与编辑弹窗的实时预览用
 * 只出要发送的行（变量行不发送，但仍在 headers 里供引用解析）
 * @param headers 清单（变量行在前，请求头行在后）
 * @param opts 参数路径与签名开关
 * @returns 行数组（名称 / 占位值 / 该行是否就绪）
 */
export function headerPreviewRows(
  headers: AiHeaderBo[],
  opts: { paramPaths: string[]; signEnabled: boolean; method?: string; contentType?: string; paramValues?: Record<string, string> }
): Array<{ name: string; value: string; sample: string; ready: boolean; missing: string[] }> {
  return headers
    .filter((row) => !isVariableRow(row) && row.enabled !== false && (row.name ?? '').trim() !== '')
    .map((row) => {
      const ctx: HeaderPreviewContext = {
        paramPaths: opts.paramPaths,
        signEnabled: opts.signEnabled,
        method: opts.method,
        contentType: opts.contentType,
        paramValues: opts.paramValues,
        headerIndex: headers.indexOf(row),
        headers
      }
      const result = validateSegments(row.segments, ctx, `请求头「${row.name}」`)
      // ready 用「校验通过」判定：引用参数不存在、缺密钥这些都要在预演里红出来
      const hasValue = !isEmptyRowValue(row)
      return {
        name: row.name,
        value: hasValue ? rowPreview(row, ctx) : '（未配置）',
        sample: hasValue ? rowSample(row, ctx) : '（未配置）',
        ready: hasValue && result.ok,
        missing: hasValue ? (result.ok ? [] : [result.msg]) : ['值还没配置']
      }
    })
}

// ==================== 草稿规整（含旧树形草稿升级） ====================

/** 旧树形草稿的原子段形状（仅用于升级转换，不再对外） */
interface LegacyAtom {
  kind: 'atom'
  type: string
  text?: string
  paramPath?: string
  unit?: string
  offset?: number | string
  format?: string
  mode?: string
  length?: string
  keyRef?: string
  headerRef?: string
  digestAlg?: string
  runtimeHeader?: string
}

interface LegacyConcat {
  kind: 'concat'
  sep: string
  children: LegacyNode[]
}

interface LegacyEncrypt {
  kind: 'encrypt'
  alg: string
  output: string
  keySource?: string
  secretRef?: string
  keyRowRef?: string
  input: LegacyNode
}

interface LegacyTransform {
  kind: 'transform'
  op: string
  input: LegacyNode
}

type LegacyNode = LegacyAtom | LegacyConcat | LegacyEncrypt | LegacyTransform

/** 旧原子段 → 新段（类型编码一致，字段平移） */
function atomToSegment(atom: LegacyAtom): AiHeaderSegment {
  const segment: AiHeaderSegment = { type: atom.type }
  if (atom.text !== undefined) segment.text = atom.text
  if (atom.unit !== undefined) segment.unit = atom.unit
  if (atom.offset !== undefined) segment.offset = atom.offset
  if (atom.format !== undefined) segment.format = atom.format
  if (atom.mode !== undefined) segment.mode = atom.mode
  if (atom.length !== undefined) segment.length = atom.length
  if (atom.keyRef !== undefined) segment.keyRef = atom.keyRef
  if (atom.digestAlg !== undefined) segment.digestAlg = atom.digestAlg
  if (atom.runtimeHeader !== undefined) segment.runtimeHeader = atom.runtimeHeader
  return segment
}

/** 旧原子段 → 引用项（类型编码映射到来源） */
function atomToRef(atom: LegacyAtom): AiSegmentRef | null {
  switch (atom.type) {
    case '1':
      return { kind: 'text', value: atom.text ?? '' }
    case '2':
      return { kind: 'param', value: atom.paramPath ?? '' }
    case '3':
      return { kind: 'ts', unit: atom.unit === '1' ? '1' : '2' }
    case '4':
      return { kind: 'nonce' }
    case '5':
      return { kind: 'key', value: atom.keyRef ?? 'appId' }
    case '6':
      return { kind: 'sign' }
    case '7':
      return { kind: 'method' }
    case '8':
      return { kind: 'path' }
    case '9':
      return { kind: 'row', value: atom.headerRef ?? '' }
    case '10':
      return { kind: 'query' }
    case '11':
      return { kind: 'digest', digestAlg: atom.digestAlg ?? '1' }
    case '12':
      return { kind: 'runtimeHeader', value: atom.runtimeHeader ?? '' }
    default:
      return null
  }
}

/** 钻进旧树收集全部原子段（拼接组 / 加密段 / 处理段都往下走） */
function collectLegacyAtoms(node: LegacyNode, out: LegacyAtom[]): void {
  if (node.kind === 'atom') {
    out.push(node)
    return
  }
  if (node.kind === 'concat') {
    node.children.forEach((child) => collectLegacyAtoms(child, out))
    return
  }
  collectLegacyAtoms(node.input, out)
}

/** 旧加密段 → 新段：输入里的原子段平成引用项，保留算法与密钥 */
function encryptToSegment(encrypt: LegacyEncrypt): AiHeaderSegment {
  const cfg: AiSegmentEncrypt = {
    alg: encrypt.alg ?? '1',
    output: encrypt.output ?? '1',
    keySource: encrypt.keySource === '2' ? '2' : '1',
    secretRef: encrypt.secretRef,
    keyRowRef: encrypt.keyRowRef
  }
  const input = encrypt.input
  if (input.kind === 'atom') {
    const segment = atomToSegment(input)
    segment.encrypt = cfg
    return segment
  }
  const atoms: LegacyAtom[] = []
  collectLegacyAtoms(input, atoms)
  const sep = input.kind === 'concat' ? input.sep : '&'
  return { type: '2', refs: atoms.map(atomToRef).filter((ref): ref is AiSegmentRef => !!ref), refSep: sep || '&', encrypt: cfg }
}

/** 旧树形表达式 → 段列表（处理段已删除：转换时丢掉编码动作，保留里面的内容） */
function convertLegacyTree(expr: LegacyNode): AiHeaderSegment[] {
  if (!expr) return []
  if (expr.kind === 'atom') return [atomToSegment(expr)]
  if (expr.kind === 'encrypt') return [encryptToSegment(expr)]
  if (expr.kind === 'transform') return convertLegacyTree(expr.input)
  return expr.children.flatMap((child) => convertLegacyTree(child))
}

/** 清洗一个段：类型 / 引用项 / 加密配置不合法的字段归位，避免界面点开就崩 */
function sanitizeSegment(raw: unknown): AiHeaderSegment {
  const source = (raw ?? {}) as Partial<AiHeaderSegment> & { encrypt?: unknown }
  const type = SEGMENT_TYPES.includes(String(source.type)) ? String(source.type) : '1'
  const segment: AiHeaderSegment = { type }
  if (type === '1') segment.text = typeof source.text === 'string' ? source.text : ''
  if (type === '2') {
    const refs = Array.isArray(source.refs) ? source.refs : []
    segment.refs = refs.slice(0, AI_HEADER_MAX_REFS).map((item) => {
      const ref = (item ?? {}) as Partial<AiSegmentRef>
      const kind = REF_KINDS.includes(String(ref.kind)) ? (String(ref.kind) as AiSegmentRef['kind']) : 'text'
      const next: AiSegmentRef = { kind }
      if (typeof ref.value === 'string') next.value = ref.value
      if (ref.unit === '1' || ref.unit === '2') next.unit = ref.unit
      if (ref.digestAlg === '1' || ref.digestAlg === '2' || ref.digestAlg === '3') next.digestAlg = ref.digestAlg
      return next
    })
    segment.refSep = typeof source.refSep === 'string' ? source.refSep.slice(0, 16) : '&'
  }
  if (type === '3') {
    segment.unit = source.unit === '2' ? '2' : '1'
    segment.offset = source.offset as number | string | undefined
    segment.format = source.format === '2' ? '2' : '1'
  }
  if (type === '4') {
    segment.mode = source.mode === '1' ? '1' : '2'
    segment.length = typeof source.length === 'string' ? source.length : undefined
  }
  if (type === '5') segment.keyRef = typeof source.keyRef === 'string' ? source.keyRef : 'appId'
  if (type === '11') segment.digestAlg = ['1', '2', '3'].includes(String(source.digestAlg)) ? String(source.digestAlg) : '1'
  if (type === '12') segment.runtimeHeader = typeof source.runtimeHeader === 'string' ? source.runtimeHeader : ''
  const encrypt = source.encrypt as AiSegmentEncrypt | null | undefined
  if (encrypt && typeof encrypt === 'object' && ['1', '2', '3', '4', '5'].includes(String(encrypt.alg))) {
    segment.encrypt = {
      alg: String(encrypt.alg),
      output: ['1', '2', '3'].includes(String(encrypt.output)) ? String(encrypt.output) : '1',
      keySource: encrypt.keySource === '2' ? '2' : '1',
      secretRef: typeof encrypt.secretRef === 'string' ? encrypt.secretRef : undefined,
      keyRowRef: typeof encrypt.keyRowRef === 'string' ? encrypt.keyRowRef : undefined
    }
  }
  return segment
}

/** 规整草稿里读出来的清单：缺段的保留为空（表格显示「未配置」），旧树形草稿自动升级成段列表 */
/** 开关值归一：老草稿里可能存成 '1'/'0' 字符串（AFormSwitch 旧默认值），统一成布尔 */
function toBool(value: unknown, fallback: boolean): boolean {
  if (value === '0') return false
  if (value === '1') return true
  if (typeof value === 'boolean') return value
  return fallback
}

export function normalizeHeaders(raw?: Array<AiHeaderBo & { expr?: unknown }> | null): AiHeaderBo[] {
  if (!Array.isArray(raw)) return []
  return raw
    .filter((item) => !!item && typeof item === 'object')
    .map((item) => {
      const segments =
        Array.isArray(item.segments) && item.segments.length ? item.segments.map(sanitizeSegment) : convertLegacyTree(item.expr as LegacyNode)
      return {
        id: item.id,
        name: typeof item.name === 'string' ? item.name : '',
        enabled: toBool(item.enabled, true),
        // 老草稿没有 send 字段：默认按「作为请求头发送」，与升级前行为一致；'0' 视为变量行
        send: toBool(item.send, true),
        sep: typeof item.sep === 'string' ? item.sep.slice(0, 16) : '&',
        remark: item.remark,
        segments: segments.length ? segments : undefined
      }
    })
}

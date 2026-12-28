// 算法网关 - 参数树纯函数工具：组树 / 展平 / JSON 导入展开 / 样例外化 / 前端校验 / 路径取值
/**
 * 为什么单独成文件：
 * 1）参数树的结构操作（组树、展平、按路径合并、校验）都是纯数据变换，留在 .vue 里会与样式和回到后端调用混在一起，
 *    既难验证也难在两处（输入参数 / 输出参数）复用；
 * 2）这里的每个函数都不碰网络与组件，页面只负责把结果塞给树表——结构错了能一眼看出是哪一层的问题。
 */
import {
  AI_CATEGORY_SOURCE_MAP,
  AI_NODE_CONTAINER_TYPES,
  AI_PARAM_CATEGORY_FALLBACK,
  AI_PARAM_SOURCE_FALLBACK,
  AI_SOURCE_NEED_FIXED_VALUE,
  AI_SOURCE_SECRET,
  aiDictLabel,
  aiNodeTypeLabel
} from '@/api/business/algorithmgateway/param/aiParamTypes'
import type { AiParamBo } from '@/api/business/algorithmgateway/param/aiParamTypes'

/** 参数树节点（页面模型）：在 AiParamBo 之上带 children；id 对新增节点是负数临时 id */
export interface ParamNode extends AiParamBo {
  id: string | number
  parentId: string | number | null
  children?: ParamNode[]
}

/** JSON 值 → 节点类型：1字符 2数字 3布尔 4对象 5数组（null 按字符叶子处理） */
export function jsonValueNodeType(value: unknown): string {
  if (Array.isArray(value)) return '5'
  if (value === null) return '1'
  switch (typeof value) {
    case 'number':
      return '2'
    case 'boolean':
      return '3'
    case 'object':
      return '4'
    default:
      return '1'
  }
}

/**
 * 推断数组的元素类型：取第一个非 null 元素的类型；空数组或全 null 时按字符数组
 * 为什么不用整组元素的「最宽类型」：粘贴样例的数组元素通常同构，取首个即代表，混合类型会在校验时被拦下
 * @param value JSON 数组
 * @returns 元素类型编码 1字符 2数字 3布尔 4对象 5数组
 */
export function inferArrayElementType(value: unknown): string {
  if (!Array.isArray(value)) return '1'
  const first = value.find((item) => item !== null && item !== undefined)
  return first === undefined ? '1' : jsonValueNodeType(first)
}

/** 是否容器节点（对象 / 数组）：只承载子节点，自身不产生值 */
export function isContainerNode(node?: AiParamBo | null): boolean {
  return !!node && !!node.nodeType && AI_NODE_CONTAINER_TYPES.includes(node.nodeType)
}

/**
 * 保存前归一化：容器节点只当骨架，剥离全部值属性（分类/来源/固定值/图片形态/密钥键名/变量名/依赖）
 * 后端对容器节点校验「不能配置取值方式 / 固定值 / 表达式」（AiParamTreeSupport.validateNodeRules）；
 * 历史数据里容器节点可能残留分类与来源（如旧版本导入的默认「固定参数 + 固定值」），
 * 提交前在这里统一清掉，整表替换后库里也一并变干净，不需要用户逐个节点手工修
 * @param nodes 平铺节点（提交载荷）
 * @returns 容器节点已剥离值属性的新数组（不改原树）
 */
export function stripContainerValues(nodes: ParamNode[]): ParamNode[] {
  return nodes.map((node) => {
    if (!isContainerNode(node)) return node
    return {
      ...node,
      paramCategory: undefined,
      valueSource: undefined,
      fixedValue: undefined,
      imageMode: undefined,
      secretRef: undefined,
      varName: undefined,
      dependsOn: undefined,
      valueExpr: undefined
    }
  })
}

let tempIdSeed = -1

/** 生成前端临时 id（负数）：后端保存时会重分配雪花 id，这里只保证页内唯一 */
export function nextTempId(): number {
  tempIdSeed -= 1
  return tempIdSeed
}

/** 按 sortNo 升序排同级节点；sortNo 相同的保持既有先后（JS sort 稳定） */
function sortSiblings(list: ParamNode[]): void {
  list.sort((a, b) => (a.sortNo ?? Number.MAX_SAFE_INTEGER) - (b.sortNo ?? Number.MAX_SAFE_INTEGER))
}

/**
 * 平铺节点 → 树：父节点用 parentId 指向，找不到父节点的按顶层处理（容忍脏数据，不丢节点）
 * @param flatList 后端返回的平铺节点或页面当前树展平后的清单
 * @returns 树（根节点数组）
 */
export function buildTree(flatList: AiParamBo[]): ParamNode[] {
  const list: ParamNode[] = flatList.map((item) => ({
    ...item,
    id: item.id ?? nextTempId(),
    parentId: item.parentId ?? null,
    children: []
  }))
  const byId = new Map<string, ParamNode>()
  list.forEach((node) => byId.set(String(node.id), node))
  const roots: ParamNode[] = []
  list.forEach((node) => {
    const parent = node.parentId !== null && node.parentId !== undefined ? byId.get(String(node.parentId)) : undefined
    if (parent && parent !== node) {
      parent.children!.push(node)
    } else {
      roots.push(node)
      if (node.parentId !== null && node.parentId !== undefined) node.parentId = null
    }
  })
  sortSiblings(roots)
  // 每一层都按同一个规则排序，保证展开次序与 sortNo 一致
  const sortDeep = (nodes: ParamNode[]): void => {
    nodes.forEach((node) => {
      if (node.children && node.children.length) {
        sortSiblings(node.children)
        sortDeep(node.children)
      }
    })
  }
  sortDeep(roots)
  return roots
}

/**
 * 重算派生列：nodeLevel、sortNo（同级展开次序，1 起）、paramKey（父路径 + 本段）
 * 派生列后端保存时会重算，这里算一份是为了页面能显示完整路径、并按路径做导入匹配
 *
 * 数组父节点（nodeType=5）下的子节点，键名就是「位置下标」：这里按展开次序重新编号为 0..n-1。
 * 不重排会出两个问题：一是删除中间元素后下标不连续（0 消失、1/2 还在），违反「删除后整体前移」；
 * 二是「追加数组元素」用 children.length 当下标时会与残留的末尾下标撞名，被同父重名校验挡住。
 * 对象父节点（nodeType=4）的键名是业务字段名，保持原值不动。
 * @param roots 树根
 */
export function recomputeDerived(roots: ParamNode[]): void {
  const walk = (nodes: ParamNode[], parentKey: string, parentType: string, level: number): void => {
    nodes.forEach((node, index) => {
      // 数组元素下标由位置决定：父节点是数组时整层重排；此处必须在 joinPath 之前做
      if (parentType === '5') node.keySegment = String(index)
      node.nodeLevel = level
      node.sortNo = index + 1
      node.paramKey = joinPath(parentKey, parentType, node.keySegment || '')
      if (node.children && node.children.length) walk(node.children, node.paramKey, node.nodeType || '', level + 1)
    })
  }
  sortSiblings(roots)
  walk(roots, '', '', 1)
}

/**
 * 拼一段路径：父节点是数组时用 [下标]，对象时用 .字段名
 * @param parentKey 父节点全路径
 * @param parentType 父节点类型
 * @param segment 本段键名
 * @returns 全路径
 */
export function joinPath(parentKey: string, parentType: string, segment: string): string {
  if (!segment) return parentKey
  if (!parentKey) return segment
  return parentType === '5' ? `${parentKey}[${segment}]` : `${parentKey}.${segment}`
}

/**
 * 树 → 平铺（按树展开次序深度优先），返回的节点不带 children，可直接当提交体
 * @param roots 树根
 * @returns 平铺节点
 */
export function flattenTree(roots: ParamNode[]): ParamNode[] {
  const out: ParamNode[] = []
  const walk = (nodes: ParamNode[]): void => {
    nodes.forEach((node) => {
      out.push({ ...node, children: undefined })
      if (node.children && node.children.length) walk(node.children)
    })
  }
  walk(roots)
  return out
}

/** 找某节点的父节点（顶层节点返回 undefined） */
export function findParentNode(roots: ParamNode[], id: string | number): ParamNode | undefined {
  let hit: ParamNode | undefined
  const walk = (nodes: ParamNode[]): void => {
    nodes.some((node) => {
      if (node.children) {
        const index = node.children.findIndex((child) => String(child.id) === String(id))
        if (index >= 0) {
          hit = node
          return true
        }
        return walk(node.children)
      }
      return false
    })
  }
  walk(roots)
  return hit
}

/**
 * 从树里移除节点（连同整棵子树）；返回新的根数组，避免就地改数组让 Vue 的响应式追踪失效
 * @param roots 树根
 * @param id 待删节点 id
 * @returns 新树根
 */
export function removeNodeFromTree(roots: ParamNode[], id: string | number): ParamNode[] {
  const walk = (nodes: ParamNode[]): ParamNode[] =>
    nodes
      .filter((node) => String(node.id) !== String(id))
      .map((node) => (node.children && node.children.length ? { ...node, children: walk(node.children) } : { ...node, children: undefined }))
  return walk(roots)
}

/** 新建一个节点的默认值：叶子默认「固定参数 + 固定值来源」，容器留空分类 */
export function createNode(params: {
  id: string | number
  parentId: string | number | null
  keySegment: string
  nodeType: string
  /** 数组节点的元素类型；仅 nodeType=5 生效，缺省按字符 */
  elementType?: string
  paramType: string
  configId: string | number
}): ParamNode {
  const container = AI_NODE_CONTAINER_TYPES.includes(params.nodeType)
  return {
    id: params.id,
    parentId: params.parentId,
    keySegment: params.keySegment,
    nodeType: params.nodeType,
    elementType: params.nodeType === '5' ? params.elementType || '1' : undefined,
    paramType: params.paramType,
    configId: params.configId,
    paramCategory: container ? undefined : '3',
    valueSource: container ? undefined : '31',
    paramName: undefined,
    fixedValue: undefined,
    imageMode: undefined,
    secretRef: undefined,
    varName: undefined,
    sortNo: undefined,
    children: []
  }
}

/**
 * 粘贴 JSON → 本地展开成树（不落库）
 * 匹配口径：同一父节点下 keySegment 相同视为同一节点，只补 nodeType（保留原分类、值、外壳等配置）；
 * 新节点按值类型给默认标注（叶子默认「固定参数 + 固定值」，固定值先填样例值，方便对照着改）。
 * @param jsonText JSON 文本
 * @param roots 当前树（会被复制，不改原树）
 * @param configId 算法配置主键
 * @param paramType 当前写入位置
 * @param mode merge=粘贴导入（补节点、保留 JSON 里没出现的旧节点）；rebuild=JSON 文本态重建（结构只认文本，标注按路径保留）
 * @returns 新树与被补/新增的节点计数；JSON 语法错误时在 error 里带回原因
 */
export function importJsonToTree(
  jsonText: string,
  roots: ParamNode[],
  configId: string | number,
  paramType: string,
  mode: 'merge' | 'rebuild' = 'merge'
): { roots: ParamNode[]; added: number; matched: number; error: string } {
  const result = { roots, added: 0, matched: 0, error: '' }
  let parsed: unknown
  try {
    parsed = JSON.parse(jsonText)
  } catch (e) {
    result.error = String(e)
    return result
  }
  if (parsed === null || typeof parsed !== 'object') {
    result.error = '顶层必须是 JSON 对象或数组，才能展开成参数树'
    return result
  }

  // 只在「新建节点」时计数；已存在的节点按 keySegment 命中即保留原配置
  let added = 0
  let matched = 0
  const oldRoots: ParamNode[] = roots ?? []
  const newRoots: ParamNode[] = []

  /**
   * 逐层展开：merge 模式把 JSON 里没有的旧节点原样留着（粘贴导入不该删掉手工配好的节点）；
   * rebuild 模式只按 JSON 生成结构，旧节点的标注按「同一父 + 同一 keySegment」搬过来
   */
  const walkContainer = (value: unknown, oldSiblings: ParamNode[], target: ParamNode[], parentId: string | number | null): void => {
    const entries: Array<{ segment: string; child: unknown }> = []
    if (Array.isArray(value)) {
      value.forEach((item, index) => entries.push({ segment: String(index), child: item }))
    } else if (value !== null && typeof value === 'object') {
      Object.keys(value as Record<string, unknown>).forEach((key) => entries.push({ segment: key, child: (value as Record<string, unknown>)[key] }))
    }
    entries.forEach(({ segment, child }) => {
      const childType = jsonValueNodeType(child)
      // 数组节点要记下元素类型：粘贴后「新增元素」才知道该建哪种节点
      const childElementType = childType === '5' ? inferArrayElementType(child) : undefined
      const oldNode = oldSiblings.find((item) => String(item.keySegment) === segment)
      let node: ParamNode
      if (oldNode) {
        // 同路径节点：只补键名与类型，分类/值/外壳等原标注全部保留
        node = {
          ...oldNode,
          nodeType: childType,
          // 旧节点已配过元素类型就保留（用户可能手工改过），否则用样例推断值
          elementType: childType === '5' ? oldNode.elementType || childElementType : undefined,
          keySegment: segment,
          parentId,
          children: []
        }
        matched += 1
      } else {
        node = createNode({
          id: nextTempId(),
          parentId,
          keySegment: segment,
          nodeType: childType,
          elementType: childElementType,
          paramType,
          configId
        })
        // 叶子默认按「固定参数 + 固定值」标注，固定值先填样例值；容器不带值
        if (!AI_NODE_CONTAINER_TYPES.includes(childType)) node.fixedValue = child === null ? '' : String(child)
        added += 1
      }
      target.push(node)
      if (AI_NODE_CONTAINER_TYPES.includes(childType)) {
        walkContainer(child, oldNode?.children ?? [], node.children as ParamNode[], node.id)
      }
    })
    // merge 保留 JSON 里没出现的旧节点（可能是手工加的固定参数），rebuild 则丢弃
    if (mode === 'merge') {
      oldSiblings
        .filter((old) => !entries.some((entry) => String(old.keySegment) === entry.segment))
        .forEach((old) => target.push({ ...old, parentId, children: old.children ?? [] }))
    }
  }

  walkContainer(parsed, oldRoots, newRoots, null)
  recomputeDerived(newRoots)
  return { roots: newRoots, added, matched, error: '' }
}

/**
 * 树 → 样例 JSON：容器递归、叶子用「固定值 / 表达式 / 来源占位」填充，图片用占位串
 * 让配置者在切到 JSON 文本视图时看到的是「将要发出的 body 结构」，而不是一堆空值
 * @param roots 树根
 * @returns 格式化后的 JSON 文本
 */
export function treeToSampleJson(roots: ParamNode[]): string {
  const build = (nodes: ParamNode[], parentType: string): any => {
    if (parentType === '5') {
      return nodes.map((node) => buildNodeValue(node))
    }
    const obj: Record<string, any> = {}
    nodes.forEach((node) => {
      obj[node.keySegment || ''] = buildNodeValue(node)
    })
    return obj
  }
  const buildNodeValue = (node: ParamNode): any => {
    if (node.nodeType === '5') return build(node.children ?? [], '5')
    if (node.nodeType === '4') return build(node.children ?? [], '4')
    return leafSample(node)
  }
  const top = build(roots, '4')
  return JSON.stringify(top, null, 2)
}

/** 叶子样例值：取值文本与 leafPreviewText 同一口径（占位符统一为 ${source:N}），按节点类型转成对应 JS 类型 */
function leafSample(node: ParamNode): any {
  const text = leafPreviewText(node)
  if (node.nodeType === '2') {
    const num = Number(text)
    return Number.isNaN(num) ? text : num
  }
  if (node.nodeType === '3') return text === '1' || text === 'true'
  return text
}

/**
 * 前端即时校验（保存前整体拦一道，后端仍会再校验）
 * 覆盖规格第 20 条的前端可判定部分：同层重名 / 容器填固定值 / 固定参数缺值 /
 * 图片只能一个且必须叶子并选形态 / 自定义参数缺表达式 / 密钥容器缺 secretRef / 固定值与加密值来源缺固定值
 * @param trees 所有已加载位置的树
 * @returns 第一条错误信息，空串表示通过
 */
export function validateParamTrees(trees: ParamNode[][]): string {
  const allNodes: ParamNode[] = trees.reduce<ParamNode[]>((acc, roots) => acc.concat(flattenTree(roots)), [])
  const imageNodes = allNodes.filter((node) => node.paramCategory === '2')
  if (imageNodes.length > 1) return '只能有一个参数承载图片，当前有多条'

  // 变量名作用域是整条配置（不分写入位置），所以先收集再逐个查重
  const varNameMap = new Map<string, string>()
  for (const node of allNodes) {
    if (node.isBase === '1' && node.varName) {
      if (varNameMap.has(node.varName)) return `变量名「${node.varName}」已被其它参数占用`
      varNameMap.set(node.varName, String(node.id))
    }
  }

  for (const roots of trees) {
    const message = walkValidate(roots)
    if (message) return message
  }
  return ''
}

/** 逐层校验：同层重名在每一层各自判断，单节点规则在同处一并查完 */
function walkValidate(nodes: ParamNode[]): string {
  const seen = new Set<string>()
  for (const node of nodes) {
    if (!node.keySegment) return `存在没有键名的节点（${node.paramKey || '未命名'}）`
    if (seen.has(node.keySegment)) return `同一层级下已存在同名节点「${node.keySegment}」`
    seen.add(node.keySegment)
    const message = validateOneNode(node)
    if (message) return message
    if (node.children && node.children.length) {
      const childMessage = walkValidate(node.children)
      if (childMessage) return childMessage
    }
  }
  return ''
}

/** 单节点规则：容器不配值，叶子按分类查必填项 */
function validateOneNode(node: ParamNode): string {
  // 数组必须定元素类型，且子节点类型要与之一致：否则「数组里装什么」是不确定的，执行端拼不出值
  if (node.nodeType === '5') {
    if (!node.elementType) return `数组节点「${node.keySegment}」必须选择元素类型`
    const wrongChild = (node.children ?? []).find((child) => child.nodeType !== node.elementType)
    if (wrongChild) {
      return `数组节点「${node.keySegment}」的元素类型是${aiNodeTypeLabel(node.elementType)}，「${wrongChild.keySegment}」却是${aiNodeTypeLabel(wrongChild.nodeType)}`
    }
  }
  if (node.paramCategory === '2' && isContainerNode(node)) {
    return `图片参数「${node.keySegment}」只能配置在叶子节点上`
  }
  if (isContainerNode(node)) {
    if (node.fixedValue) return `对象/数组节点不能直接配固定值（${node.paramKey || node.keySegment}）`
    return ''
  }
  if (node.paramCategory === '3' && !node.fixedValue) return `固定参数「${node.keySegment}」必须填写固定值`
  if (node.paramCategory === '2' && !node.imageMode) return `图片参数「${node.keySegment}」必须选择图片形态`
  // 分类必须与来源一致（方案 B）：分类决定可选来源，草稿里可能留下旧组合，保存前统一挡掉
  // 判据用「映射表里有没有这个分类」而不是「集合非空」：空集合会静默放过未知分类，映射表缺失则视为脏数据
  if (node.paramCategory && node.valueSource) {
    const allowed = AI_CATEGORY_SOURCE_MAP[node.paramCategory]
    if (!allowed) {
      return `节点「${node.keySegment}」的参数分类「${node.paramCategory}」不在字典内，请重新选择`
    }
    if (!allowed.includes(node.valueSource)) {
      const categoryLabel = aiDictLabel(AI_PARAM_CATEGORY_FALLBACK, node.paramCategory)
      const sourceLabel = aiDictLabel(AI_PARAM_SOURCE_FALLBACK, node.valueSource)
      return `节点「${node.keySegment}」的分类是${categoryLabel}，不能使用来源「${sourceLabel}」`
    }
  }
  if (node.valueSource === AI_SOURCE_SECRET && !node.secretRef) return `取值来源为密钥容器的参数「${node.keySegment}」必须填密钥键名`
  // 来源为固定值 / 加密值时固定值必填（分类 3 已在上面拦过，这里兜住分类 4 的「加密值」来源漏填）
  if (AI_SOURCE_NEED_FIXED_VALUE.includes(node.valueSource || '') && !node.fixedValue) {
    return `取值来源为固定值/加密值的参数「${node.keySegment}」必须填写固定值`
  }
  return ''
}

/** 该配置是否存在图片参数节点（调试前判断「必须上传一张图片」） */
export function hasImageParamNode(trees: ParamNode[][]): boolean {
  return trees.some((roots) => flattenTree(roots).some((node) => node.paramCategory === '2'))
}

/**
 * 按路径从 JSON 里取值（a.b[0].c 口径，与后端 JsonPath 一致）
 * 供出参页签「本地模拟取值」使用：不调真实接口也能看出每个槽位取到什么
 * @param root 解析后的 JSON
 * @param path 路径
 * @returns 取到的值；取不到返回 undefined
 */
export function resolveJsonPath(root: any, path: string): any {
  if (!path) return undefined
  const segments = (path.match(/([^.[\]]+)|\[(\d+)\]/g) ?? []) as string[]
  let current: any = root
  for (const segment of segments) {
    if (current === null || current === undefined) return undefined
    if (segment.startsWith('[')) {
      const index = Number(segment.slice(1, -1))
      current = Array.isArray(current) ? current[index] : undefined
    } else {
      current = typeof current === 'object' ? (current as Record<string, any>)[segment] : undefined
    }
  }
  return current
}

/**
 * 集合/对象自动适配取数：同一条路径同时兼容「对象返回」与「集合（数组）返回」（2026-12-11 口径）
 * 规则：
 * - 路径写法不变（a.b[0].c）；`.键名` 命中数组时自动展开到每个元素继续取（集合返回也能命中）；
 * - `.键名` 命中对象/标量时按字面取（对象返回行为与严格取数一致）；
 * - `[N]` 命中数组按下标取（越界丢弃）；`[N]` 命中非数组时**跳过下标继续**（老的下标路径配对象返回也能取到）；
 * - 段为 `*` 时按**通配键**展开：命中对象 → 遍历每个键、命中数组 → 遍历每个元素（用于「键即告警类型」等运行时才知道键名的返回，如 `*.score` 命中 fire.score 与 smoke.score）；
 * - 返回全部命中（每条含具体路径与键名），交由调用方按「取值内容 / 多条聚合」决定取单个还是多个、取值还是取键名。
 * @param root 解析后的 JSON
 * @param path 规则路径
 * @returns 命中清单（path 为实际取到的具体路径，key 为命中处的键名/下标）
 */
export interface JsonPathHit {
  /** 实际命中路径（自动适配展开后的具体形态） */
  path: string
  /** 命中处的键名（通配键展开时记录；数组元素为下标字符串） */
  key?: string
  /** 命中的值 */
  value: any
}

export function resolveJsonPathAll(root: any, path: string): JsonPathHit[] {
  if (!path) return []
  const segments = (path.match(/([^.[\]]+)|\[(\d+)\]/g) ?? []) as string[]
  let current: JsonPathHit[] = [{ path: '', value: root }]
  for (const segment of segments) {
    const next: JsonPathHit[] = []
    const expandEntries = (hit: JsonPathHit, node: any) => {
      if (Array.isArray(node)) {
        node.forEach((item, i) => {
          if (item !== undefined) next.push({ path: `${hit.path}[${i}]`, key: String(i), value: item })
        })
      } else if (node !== null && typeof node === 'object') {
        Object.keys(node).forEach((entryKey) => {
          const entry = (node as Record<string, any>)[entryKey]
          if (entry !== undefined) next.push({ path: hit.path ? `${hit.path}.${entryKey}` : entryKey, key: entryKey, value: entry })
        })
      }
    }
    for (const hit of current) {
      const node = hit.value
      if (node === null || node === undefined) continue
      if (segment.startsWith('[')) {
        const index = segment.slice(1, -1)
        if (index === '*') {
          expandEntries(hit, node)
        } else if (Array.isArray(node)) {
          const item = node[Number(index)]
          if (item !== undefined) next.push({ path: `${hit.path}[${index}]`, key: index, value: item })
        } else {
          // [N] 落在非数组（对象/标量）上：视为「老配置写死了下标、这次返回的是对象」，跳过下标继续
          next.push({ path: hit.path, key: hit.key, value: node })
        }
      } else if (segment === '*') {
        expandEntries(hit, node)
      } else if (Array.isArray(node)) {
        node.forEach((item, i) => {
          if (item !== null && typeof item === 'object' && (item as Record<string, any>)[segment] !== undefined) {
            next.push({ path: `${hit.path}[${i}].${segment}`, key: segment, value: (item as Record<string, any>)[segment] })
          }
        })
      } else if (typeof node === 'object') {
        const child = (node as Record<string, any>)[segment]
        if (child !== undefined) next.push({ path: hit.path ? `${hit.path}.${segment}` : segment, key: segment, value: child })
      }
    }
    current = next
  }
  return current
}

/** 取值展示：对象 / 数组转 JSON 字符串，其余转文本 */
export function displayValue(value: any): string {
  if (value === undefined || value === null) return ''
  if (typeof value === 'object') return JSON.stringify(value)
  return String(value)
}

// ==================== 请求预览（多格式，纯前端计算） ====================

/** 预览格式：json 请求体 / form-data 分段 / param（query 与表单编码） */
export type PreviewFormat = 'json' | 'form-data' | 'param'

/** 三种格式各出一份文本，页面按单选切换，避免同一时刻只看到一种 */
export interface RequestPreview {
  /** application/json 的请求体 */
  json: string
  /** multipart/form-data 的分段文本形态（不生成 boundary） */
  formData: string
  /** a=1&b=2 编码串，同时适用 query 与 x-www-form-urlencoded */
  param: string
}

/** 叶子取值文本：固定值 → 表达式 → 来源占位 → 图片占位（与 leafSample 共用一套口径） */
export function leafPreviewText(node: ParamNode): string {
  if (node.paramCategory === '2') return '<image: N bytes>'
  if (node.fixedValue !== undefined && node.fixedValue !== null && node.fixedValue !== '') return String(node.fixedValue)
  if (node.valueExpr) return node.valueExpr
  if (node.valueSource) return '${source:' + node.valueSource + '}'
  return ''
}

/**
 * 平铺叶子为 [全路径, 取值]：路径口径与后端 param_key 一致（数组父节点用 [下标]）
 * @param roots 树的根节点
 * @returns 叶子键值对
 */
export function flattenLeafPairs(roots: ParamNode[]): Array<[string, string]> {
  const pairs: Array<[string, string]> = []
  const walk = (nodes: ParamNode[], parentPath: string, parentType: string): void => {
    nodes.forEach((node) => {
      const segment = node.keySegment ?? ''
      const path = parentType === '5' ? `${parentPath}[${segment}]` : parentPath ? `${parentPath}.${segment}` : segment
      if (isContainerNode(node)) {
        walk(node.children ?? [], path, node.nodeType)
        return
      }
      pairs.push([path, leafPreviewText(node)])
    })
  }
  walk(roots, '', '4')
  return pairs
}

/**
 * 生成三种格式的请求预览：全部在前端算，不调接口
 * @param roots 树的根节点
 * @returns 三种格式文本
 */
export function buildRequestPreview(roots: ParamNode[]): RequestPreview {
  const pairs = flattenLeafPairs(roots)
  return {
    json: treeToSampleJson(roots),
    formData: pairs.map(([key, value]) => `--boundary\r\nContent-Disposition: form-data; name="${key}"\r\n\r\n${value}`).join('\r\n'),
    param: pairs.map(([key, value]) => `${encodeURIComponent(key)}=${encodeURIComponent(value)}`).join('&')
  }
}

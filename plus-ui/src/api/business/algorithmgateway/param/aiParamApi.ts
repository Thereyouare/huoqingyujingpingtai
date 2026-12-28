// 算法网关 - 算法配置 v2 九个接口：参数树 / 请求预演 / 接口调试 / 鉴权 / 出参 / 样例解析
import type {
  AiAuthBo,
  AiAuthVo,
  AiDebugBo,
  AiDebugVo,
  AiOutputConfigBo,
  AiOutputConfigVo,
  AiParamTreeBo,
  AiParamVo,
  AiParseSampleBo,
  AiPreviewBo,
  AiPreviewVo,
  AiSampleNodeVo
} from './aiParamTypes'

const BASE = '/algorithmgateway/param'

/**
 * 参数树查询：返回平铺节点，前端按 parentId 组树
 * @param configId 算法配置主键
 * @param paramType 写入位置（1body 2header 3query 4path 5form 6multipart 7cookie）；一个位置一棵树
 * @returns 平铺节点清单
 */
export const getParamTree = (configId: string | number, paramType: string): Result<AiParamVo[]> => {
  return http.get(`${BASE}/getParamTree/${configId}`, { paramType })
}

/**
 * 参数树保存：整表替换该 configId + paramType 下的节点（新增/修改/删除一并）
 * @param data 整棵树（平铺 + parentId；新增节点可带前端临时负 id）
 * @returns 无业务数据
 */
export const saveParamTree = (data: AiParamTreeBo): Result<void> => {
  return http.post(`${BASE}/saveParamTree`, data)
}

/**
 * 请求预演：按入参树与鉴权拼出将要发出的请求（不发真实请求，图片与密钥已占位）
 * @param data 配置主键 + 配置更新时间（防止拿过期配置预演）
 * @returns 方法 / URL / 头 / 体 / 签名原文与结果 / 缺值参数
 */
export const previewRequest = (data: AiPreviewBo): Result<AiPreviewVo> => {
  return http.post(`${BASE}/previewRequest`, data)
}

/**
 * 接口调试：按已保存的配置真实调用一次并解析（不写业务数据）
 * @param data 配置主键 + 图片文件名与 base64 + 配置更新时间
 * @returns 请求段 / 响应段 / 解析段 / 结论段
 */
export const debugInvoke = (data: AiDebugBo): Result<AiDebugVo> => {
  return http.post(`${BASE}/debugInvoke`, data)
}

/**
 * 鉴权与传输配置查询
 * @param configId 算法配置主键
 * @returns 鉴权配置（无记录时后端返回默认值或空）
 */
export const getAiAuth = (configId: string | number): Result<AiAuthVo> => {
  return http.get(`${BASE}/getAiAuth/${configId}`)
}

/**
 * 鉴权与传输配置保存
 * @param data 鉴权配置
 * @returns 无业务数据
 */
export const updateAiAuth = (data: AiAuthBo): Result<void> => {
  return http.put(`${BASE}/updateAiAuth`, data)
}

/**
 * 出参配置查询：规则列表 + 上一次生成树的样例原文
 * @param configId 算法配置主键
 * @returns 规则 + 样例
 */
export const getOutputConfig = (configId: string | number): Result<AiOutputConfigVo> => {
  return http.get(`${BASE}/getOutputConfig/${configId}`)
}

/**
 * 出参配置保存：规则整批提交 + 样例原文
 * @param data 配置主键 + 样例 + 全部规则
 * @returns 无业务数据
 */
export const saveOutputConfig = (data: AiOutputConfigBo): Result<void> => {
  return http.post(`${BASE}/saveOutputConfig`, data)
}

/**
 * 样例解析：JSON → 路径树（只做结构解析，不落库、不发真实请求）
 * @param data 配置主键 + 样例 JSON 文本
 * @returns 平铺路径树节点
 */
export const parseSample = (data: AiParseSampleBo): Result<AiSampleNodeVo[]> => {
  return http.post(`${BASE}/parseSample`, data)
}

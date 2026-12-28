// 视频抽帧 API
import type { FrameGrabBo, FrameGrabVo, DeviceGrabBo, FrameGrabRecordQuery, FrameGrabRecordVo, AiRecognizeVo } from './frameGrabTypes'

/**
 * 测试单帧抽取
 * @param data 抽帧请求参数
 * @returns {Result<FrameGrabVo>} 抽帧结果
 */
export const testGrab = (data: FrameGrabBo): Result<FrameGrabVo> => {
  return http.post<FrameGrabVo>('/fire/frameGrab/testGrab', data)
}

/**
 * 测试抽帧 + AI 识别完整流程
 * @param data 抽帧请求参数
 * @returns {Result<FrameGrabVo>} 抽帧结果
 */
export const testGrabAndDetect = (data: FrameGrabBo): Result<FrameGrabVo> => {
  return http.post<FrameGrabVo>('/fire/frameGrab/testGrabAndDetect', data)
}

/**
 * 通过设备号获取 RTMP 流地址并抽帧
 * @param data 设备号 + memberkey（可选）
 * @returns {Result<FrameGrabVo>} 抽帧结果
 */
export const testGrabByDevice = (data: DeviceGrabBo): Result<FrameGrabVo> => {
  return http.post<FrameGrabVo>('/fire/frameGrab/testGrabByDevice', data)
}

/**
 * 分页查询抽帧记录列表
 * @param params 查询参数
 * @returns {Result<PageResult<FrameGrabRecordVo>>} 分页结果
 */
export const getFrameGrabRecordList = (params: FrameGrabRecordQuery): Result<PageResult<FrameGrabRecordVo>> => {
  return http.get<PageResult<FrameGrabRecordVo>>('/fire/frameGrab/list', params)
}

/**
 * 获取抽帧记录详情
 * @param id 记录ID
 * @returns {Result<FrameGrabRecordVo>} 记录详情
 */
export const getFrameGrabRecord = (id: number): Result<FrameGrabRecordVo> => {
  return http.get<FrameGrabRecordVo>(`/fire/frameGrab/${id}`)
}

/**
 * 手动触发AI识别
 * @param id 记录ID
 * @returns {Result<AiRecognizeVo>} AI识别结果
 */
export const recognizeFrameGrabRecord = (id: number): Result<AiRecognizeVo> => {
  return http.post<AiRecognizeVo>(`/fire/frameGrab/recognize/${id}`)
}

/**
 * 批量删除抽帧记录
 * @param ids 记录ID数组
 * @returns {Result<number>} 删除条数
 */
export const delFrameGrabRecord = (ids: Array<number | string>): Result<number> => {
  return http.del<number>(`/fire/frameGrab/${ids.join(',')}`)
}

/**
 * 清空全部抽帧记录
 * @returns {Result<number>} 删除条数
 */
export const cleanFrameGrabRecord = (): Result<number> => {
  return http.del<number>('/fire/frameGrab/cleanAll')
}

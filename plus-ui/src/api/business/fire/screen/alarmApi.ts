// 报警实时播放 API
import type { NewMediaPlayBo, NewMediaPlayVo } from './screenTypes'

/**
 * 获取新设备实时播放地址
 * @param data 设备ID和业务ID
 * @returns {Result<NewMediaPlayVo>}
 */
export const getNewMediaPlay = (data: NewMediaPlayBo): Result<NewMediaPlayVo> => {
  return http.post<NewMediaPlayVo>('/tyPlatformAIDeviceBind/newPlay', data)
}

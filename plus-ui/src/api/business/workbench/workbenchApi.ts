// 工作台看板 API（FR-3）
import type { WorkbenchVo } from './workbenchTypes'

/**
 * 获取工作台看板数据（指标卡/趋势图/待办/超时高亮）
 * @returns 看板数据
 */
export const getWorkbenchData = (): Result<WorkbenchVo> => {
  return http.get<WorkbenchVo>('/common/base/workbench/getData')
}

// 值班区域管理类型定义

/** 值班区域查询参数 */
export interface DutyAreaQuery extends PageQuery {
  /** 模糊搜索 */
  searchValue?: string

  /** 区域名称 */
  areaName?: string

  /** 区域状态(0禁用 1启用) */
  areaStatus?: number
}

/** 值班区域表单数据 */
export interface DutyAreaBo {
  /** 主键id */
  id?: string | number

  /** 区域名称 */
  areaName?: string

  /** 区域状态(0禁用 1启用) */
  areaStatus?: number

  /** 备注 */
  remark?: string
}

/** 值班区域视图数据 */
export interface DutyAreaVo {
  /** 主键id */
  id: string | number

  /** 区域名称 */
  areaName: string

  /** 区域状态(0禁用 1启用) */
  areaStatus: number

  /** 绑定分组数量 */
  groupCount: number

  /** 绑定设备数量 */
  deviceCount: number

  /** 绑定摄像头数量（IPC/Smart/天翼看家，不含NVR） */
  cameraCount: number

  /** 绑定的设备分组id集合 */
  groupIds?: Array<string | number>

  /** 绑定的设备分组名称 */
  groupNames?: string[]

  /** 创建时间 */
  createTime: string

  /** 更新时间 */
  updateTime: string

  /** 备注 */
  remark?: string
}

/** 值班区域绑定设备分组参数 */
export interface DutyAreaBindBo {
  /** 值班区域id */
  areaId: string | number

  /** 设备分组id集合，可为空列表表示清空绑定 */
  groupIds?: Array<string | number>
}

// 设备信息管理类型定义

/** 设备信息查询参数 */
export interface DeviceInfoQuery extends PageQuery {
  /** 设备分组主键（FR-4.1 按分组筛选，仅查询用） */
  groupId?: number

  /** 视频云租户唯一识别码 */
  memberKey?: string

  /** 设备编码 */
  deviceId?: string

  /** 设备名称 */
  deviceName?: string

  /** 设备类型 */
  deviceType?: number


  /** 在线状态 */
  onlineStatus?: number

  /** 设备状态 */
  deviceStatus?: number

  /** 地区编码 */
  areaCode?: string

  /** 厂家名称 */
  factoryName?: string
}

/** 设备信息表单数据 */
export interface DeviceInfoBo {
  /** 主键id */
  id?: string | number

  /** 视频云租户唯一识别码 */
  memberKey?: string

  /** 设备编码 */
  deviceId?: string

  /** 设备名称 */
  deviceName?: string

  /** 设备类型 */
  deviceType?: number


  /** 在线状态 */
  onlineStatus?: number

  /** 设备状态 */
  deviceStatus?: number

  /** 地区编码 */
  areaCode?: string

  /** 设备地址 */
  address?: string

  /** 经度 */
  longitude?: number

  /** 纬度 */
  latitude?: number

  /** 设备型号 */
  deviceModel?: string

  /** 厂家编码 */
  factoryCode?: string

  /** 厂家名称 */
  factoryName?: string

  /** 备注 */
  remark?: string
}

/** 设备信息视图数据 */
export interface DeviceInfoVo {
  /** 主键id */
  id: string | number

  /** 视频云租户唯一识别码 */
  memberKey: string

  /** 设备编码 */
  deviceId: string

  /** 设备名称 */
  deviceName: string

  /** 设备类型 */
  deviceType: number


  /** 在线状态 */
  onlineStatus: number

  /** 设备状态 */
  deviceStatus: number

  /** 地区编码 */
  areaCode?: string

  /** 设备地址 */
  address?: string

  /** 经度 */
  longitude?: number

  /** 纬度 */
  latitude?: number

  /** 设备型号 */
  deviceModel?: string

  /** 厂家编码 */
  factoryCode?: string

  /** 厂家名称 */
  factoryName?: string

  /** 所属分组名称（多个以、分隔，后端查询填充） */
  groupNames?: string

  /** 创建时间 */
  createTime: string

  /** 更新时间 */
  updateTime: string

  /** 备注 */
  remark?: string
}

/** 设备实时播放地址查询参数 */
export interface DeviceMediaPlayQuery {
  /** memberKey */
  memberkey: string

  /** 设备编码 */
  deviceId: string
}

/** 设备实时播放地址 */
export interface DeviceMediaPlayVo {
  /** 视频云业务状态码，1表示成功 */
  code: string

  /** 设备编码 */
  deviceId: string

  /** 设备状态说明 */
  remark: string

  /** HTTP-FLV播放地址 */
  flvuri?: string

  /** RTMP播放地址 */
  rtmpuri?: string

  /** RTSP播放地址 */
  rtspuri?: string

  /** 视频流序列号 */
  serialNum?: string
}

// 视频抽帧类型定义

/** 抽帧请求参数 */
export interface FrameGrabBo {
  /** 设备编号 */
  deviceCode: string
  /** 流地址（支持 RTSP / RTMP / MP4 文件） */
  rtspUrl: string
  /** 抽帧次数（默认1） */
  grabCount?: number
  /** 抽帧间隔（秒） */
  intervalSeconds?: number
  /** 流类型：rtsp / rtmp / mp4 / flv（默认 rtsp） */
  streamType?: string
}

/** 抽帧结果 */
export interface FrameGrabVo {
  /** 设备编号 */
  deviceCode: string
  /** 抽帧时间 */
  grabTime: string
  /** 图片 BASE64 编码 */
  imageBase64: string
  /** 是否成功 */
  success: boolean
  /** 失败原因 */
  errorMessage: string
  /** 当前抽帧的视频流地址 */
  streamUrl: string
  /** HTTP-FLV 视频流地址（用于前端实时播放） */
  flvUrl: string
  /** 抽帧记录ID（用于自动触发AI识别） */
  recordId?: number
}

/** 通过设备号抽帧请求参数 */
export interface DeviceGrabBo {
  /** 设备编号 */
  deviceCode: string
  /** 租户唯一标识（可选，为空使用默认配置） */
  memberkey?: string
  /** 流类型：rtmp / rtsp / flv（默认 flv） */
  streamType?: string
  /** 抽帧次数（默认1） */
  grabCount?: number
  /** 抽帧间隔（秒） */
  intervalSeconds?: number
}

/** 抽帧记录查询参数 */
export interface FrameGrabRecordQuery {
  pageNum: number
  pageSize: number
  orderByColumn?: string
  isAsc?: string
  /** 设备编号 */
  deviceCode?: string
  /** 抽帧是否成功(1成功 0失败) */
  success?: number
  /** AI识别是否有告警(1有 0无) */
  aiHasAlarm?: number
  /** AI告警类型 */
  aiAlarmType?: string
  /** AI识别是否成功(1成功 0失败) */
  aiSuccess?: number
  /** 抽帧时间-开始(含)（FR-8.2 识别记录时间筛选） */
  beginGrabTime?: string
  /** 抽帧时间-结束(含)（FR-8.2 识别记录时间筛选） */
  endGrabTime?: string
}

/** 抽帧记录视图对象 */
export interface FrameGrabRecordVo {
  /** 主键ID */
  id: number
  /** 设备编号 */
  deviceCode: string
  /** 视频流地址 */
  streamUrl: string
  /** 图片BASE64编码 */
  imageBase64: string
  /** 抽帧时间 */
  grabTime: string
  /** 抽帧是否成功(1成功 0失败) */
  success: number
  /** 是否复用图(1复用 0本次取流)：复用判定下沉采集端后，事实由采集端写帧记录 */
  reuseHit: number
  /** 复用的源记录ID(b_frame_grab_record.id) */
  reuseOfRecordId: number
  /** 失败原因 */
  errorMessage: string
  /** AI识别是否有告警(1有 0无) */
  aiHasAlarm: number
  /** AI告警类型(fire/smoke/light) */
  aiAlarmType: string
  /** AI识别置信度(0-1) */
  aiConfidence: number
  /** AI识别是否成功(1成功 0失败) */
  aiSuccess: number
  /** AI识别错误信息 */
  aiErrorMsg: string
  /** AI识别时间 */
  aiRecognizeTime: string
  /** 创建时间 */
  createTime: string
}

/** AI识别结果对象 */
export interface AiRecognizeVo {
  /** 通道ID */
  channelId: string
  /** 时间戳 */
  timestamp: string
  /** 识别时间 */
  recognizeTime: string
  /** 是否有告警 */
  hasAlarm: boolean
  /** 告警类型 */
  alarmType: string
  /** 置信度 */
  confidence: number
  /** 边界框列表 */
  bboxList: any[]
  /** 任务ID */
  taskId: string
  /** 识别是否成功 */
  success: boolean
  /** 错误信息 */
  errorMsg: string
  /** 原始响应 */
  rawResponse: string
}

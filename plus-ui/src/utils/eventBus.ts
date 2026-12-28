// mitt 事件总线实例
// 替代 Vue2 的 this.$bus，用于大屏组件间通信
// 用法：
//   import { emitter } from '@/utils/eventBus'
//   emitter.on('handlePlay', handler)
//   emitter.emit('handlePlay', info)
//   emitter.off('handlePlay', handler)
import mitt from 'mitt'

/** 大屏事件类型定义 */
export type ScreenEvents = {
  handlePlay: {
    deviceId?: string
    businessId?: string
    phone?: string
    deviceType?: string
    location?: string
    createTime?: string
    address?: string
  }
  /** 火情告警（由 SSE 收到 fire_alarm 类型消息后 emit，大屏页面监听并弹出告警弹窗） */
  fireAlarm: {
    type?: string
    deviceCode?: string
    alarmType?: string
    confidence?: number
    imageBase64?: string
    alarmTime?: string
    rtspUrl?: string
  }
}

const emitter = mitt<ScreenEvents>()

export default emitter
export { emitter }

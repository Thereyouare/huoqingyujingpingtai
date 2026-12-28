// FR-11 站内火情告警通知：右上角弹窗 + 提示音 + 导航栏红点角标
// 链路：后端 SSE 广播(type=fire_alarm) → useSSE 解析 → emitter('fireAlarm') → 本模块消费
import { emitter } from '@/utils/eventBus'
import router from '@/router/router'
import { ElNotification } from 'element-plus'
import { h } from 'vue'
import type { VNode } from 'vue'

/** 今日火情告警数（模块级共享，供导航栏角标读取） */
export const fireAlarmCount = ref(0)

let initialized = false
let audioCtx: AudioContext | null = null

/** 播放告警提示音：三连急促蜂鸣（Web Audio 合成，无需音频文件） */
const playAlarmSound = () => {
  try {
    audioCtx = audioCtx ?? new AudioContext()
    if (audioCtx.state === 'suspended') {
      audioCtx.resume()
    }
    const now = audioCtx.currentTime
    ;[0, 0.28, 0.56].forEach((offset) => {
      const osc = audioCtx!.createOscillator()
      const gain = audioCtx!.createGain()
      osc.type = 'square'
      osc.frequency.value = 880
      gain.gain.setValueAtTime(0.12, now + offset)
      gain.gain.exponentialRampToValueAtTime(0.001, now + offset + 0.22)
      osc.connect(gain).connect(audioCtx!.destination)
      osc.start(now + offset)
      osc.stop(now + offset + 0.24)
    })
  } catch (e) {
    console.warn('告警提示音播放失败(浏览器可能未授权音频):', e)
  }
}

interface FireAlarmPayload {
  deviceCode?: string
  alarmType?: string
  confidence?: number
  imageBase64?: string
  alarmTime?: string
  rtspUrl?: string
}

/** 显示火情告警通知（大屏路由下不弹窗，由大屏自带告警面板展示，但提示音保留） */
const showFireAlarmNotification = (data: FireAlarmPayload) => {
  fireAlarmCount.value++
  playAlarmSound()

  // 大屏页面有自己的全屏告警弹窗，避免重复弹窗
  if (router.currentRoute.value.path.startsWith('/screen')) {
    return
  }

  const alarmTypeText = data.alarmType === 'smoke' ? '烟雾' : '火焰'
  const confidenceText = data.confidence != null ? `${(data.confidence * 100).toFixed(1)}%` : '未知'
  // ISO时间(2026-09-15T18:40:29.075) → 友好格式(2026-09-15 18:40:29)
  const alarmTimeText = (data.alarmTime ?? '').split('.')[0].replace('T', ' ') || '未知'

  // 带抓拍图的通知内容（VNode）
  const children: Array<VNode | string> = [
    h('div', { class: 'text-13px leading-22px' }, [
      h('div', `设备编号：${data.deviceCode ?? '未知'}`),
      h('div', `告警类型：${alarmTypeText}（置信度 ${confidenceText}）`),
      h('div', `告警时间：${alarmTimeText}`)
    ])
  ]
  if (data.imageBase64) {
    children.push(
      h('img', {
        src: `data:image/jpeg;base64,${data.imageBase64}`,
        style: 'width: 200px; margin-top: 8px; border-radius: 4px; display: block;',
        alt: '告警抓拍图'
      })
    )
  }

  ElNotification.error({
    title: '火情告警',
    dangerouslyUseHTMLString: false,
    message: h('div', null, children),
    duration: 0,
    position: 'top-right',
    offset: 60,
    onClick: () => {
      router.push('/fireManage/realtimeAlarm')
    }
  })
}

/** 初始化火情告警监听（幂等，布局挂载时调用一次） */
export const initAlarmNotify = () => {
  if (initialized) return
  initialized = true
  emitter.on('fireAlarm', showFireAlarmNotification)
}

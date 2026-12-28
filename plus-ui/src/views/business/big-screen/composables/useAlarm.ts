import { ref, onBeforeUnmount } from 'vue'
import { activeAlarmDetail } from '../mock/fireAlarm'

/**
 * 告警联动状态管理 composable
 * 管理：全屏闪动 / 底部告警条 / 弹窗显隐 / 蜂鸣音效
 *
 * 数据来源：后端 SSE 推送（通过 triggerAlarmByData() 触发）
 */
export function useAlarm() {
  const alarmActive = ref(false)      // 全屏是否处于告警状态
  const popupVisible = ref(false)     // 告警弹窗是否显示
  const alarmTotal = ref(0)           // 今日告警总数
  const aiCollapsed = ref(false)      // AI分析面板是否折叠
  const popupCam = ref('')
  const popupTime = ref('')
  const popupLocation = ref('')
  const popupType = ref('')
  const popupConfidence = ref(0)
  const popupDetail = ref(activeAlarmDetail)
  const popupImageBase64 = ref('')    // 告警图片 BASE64
  const popupRtspUrl = ref('')        // RTSP 流地址

  let autoDismissTimer: ReturnType<typeof setTimeout> | null = null
  let alarmInterval: ReturnType<typeof setInterval> | null = null
  let audioCtx: AudioContext | null = null

  const pad = (n: number) => String(n).padStart(2, '0')

  /** 播放告警蜂鸣音（浏览器需先有用户交互才允许出声） */
  function playAlarmSound() {
    if (audioCtx) return
    try {
      audioCtx = new (window.AudioContext || (window as any).webkitAudioContext)()
      const beep = () => {
        if (!audioCtx) return
        const osc = audioCtx.createOscillator()
        const gain = audioCtx.createGain()
        osc.connect(gain)
        gain.connect(audioCtx.destination)
        osc.type = 'sine'
        osc.frequency.value = 880
        gain.gain.setValueAtTime(0.12, audioCtx.currentTime)
        gain.gain.exponentialRampToValueAtTime(0.001, audioCtx.currentTime + 0.3)
        osc.start(audioCtx.currentTime)
        osc.stop(audioCtx.currentTime + 0.3)
      }
      beep()
      alarmInterval = setInterval(beep, 1000)
    } catch (e) {
      // 环境不支持音频时静默降级，不影响主流程
    }
  }

  function stopAlarmSound() {
    if (alarmInterval) {
      clearInterval(alarmInterval)
      alarmInterval = null
    }
    if (audioCtx) {
      try { audioCtx.close() } catch (e) { /* ignore */ }
      audioCtx = null
    }
  }

  /** 触发告警：全屏闪动 + 弹窗 + 音效；由后端 SSE 消息驱动 */
  function triggerAlarmByData(data: {
    deviceCode?: string
    alarmType?: string
    confidence?: number
    imageBase64?: string
    alarmTime?: string
    rtspUrl?: string
  }) {
    // 如果已有告警正在展示，先关闭旧的
    if (alarmActive.value) {
      dismissAlarm()
    }

    alarmActive.value = true
    popupVisible.value = true

    // 填充告警数据
    popupCam.value = data.deviceCode || '未知设备'
    popupType.value = data.alarmType === 'fire' ? '火焰识别' : data.alarmType === 'smoke' ? '烟雾识别' : (data.alarmType || '火情告警')
    popupConfidence.value = data.confidence != null ? Math.round(data.confidence * 100) / 100 : 0
    popupImageBase64.value = data.imageBase64 || ''
    popupRtspUrl.value = data.rtspUrl || ''

    // 告警时间
    if (data.alarmTime) {
      popupTime.value = data.alarmTime
    } else {
      const d = new Date()
      popupTime.value = `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
    }

    // 设备位置暂用设备编号代替，后续可查设备表补充
    popupLocation.value = data.deviceCode || '未知位置'

    playAlarmSound()

    // 30 秒后自动关闭（不再循环触发）
    autoDismissTimer = setTimeout(() => {
      if (alarmActive.value) dismissAlarm()
    }, 30000)
  }

  /** 关闭/忽略告警 */
  function dismissAlarm() {
    if (!alarmActive.value) return
    alarmActive.value = false
    popupVisible.value = false
    stopAlarmSound()
    if (autoDismissTimer) {
      clearTimeout(autoDismissTimer)
      autoDismissTimer = null
    }
  }

  /** 立即处理：关闭当前告警 */
  function processAlarm() {
    dismissAlarm()
    alarmTotal.value += 1
  }

  // 卸载时统一清理所有定时器与音频
  onBeforeUnmount(() => {
    stopAlarmSound()
    if (autoDismissTimer) clearTimeout(autoDismissTimer)
  })

  return {
    alarmActive,
    popupVisible,
    alarmTotal,
    aiCollapsed,
    popupCam,
    popupTime,
    popupLocation,
    popupType,
    popupConfidence,
    popupDetail,
    popupImageBase64,
    popupRtspUrl,
    triggerAlarmByData,
    dismissAlarm,
    processAlarm,
  }
}

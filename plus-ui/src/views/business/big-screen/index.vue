<template>
  <div class="fire-screen-wrapper">
  <div id="fire-screen" :class="{ 'alarm-active': alarmActive }">
    <!-- 顶部 -->
    <DashboardHeader @toggle-ai="toggleAiPanel" />

    <!-- 主体 -->
    <div class="main">
      <!-- 左侧 -->
      <div class="left-panel">
        <DeviceStats :stats="deviceStats" />
        <AlarmStats :stats="alarmStats" />
        <TrendChart :data="trendData" />
      </div>

      <!-- 中间地图 -->
      <div class="center-map">
        <ParkMap :cameras="cameras" />
      </div>

      <!-- 右侧 -->
      <div class="right-panel">
        <CameraStatusList :cameras="cameras" />
        <AlarmList :alarms="alarmList" />
      </div>
    </div>

    <!-- 告警弹窗 -->
    <AlarmPopup
      :visible="popupVisible"
      :cam="popupCam"
      :time="popupTime"
      :location="popupLocation"
      :type="popupType"
      :confidence="popupConfidence"
      :detail="popupDetail"
      :ai-collapsed="aiCollapsed"
      :image-base64="popupImageBase64"
      :rtsp-url="popupRtspUrl"
      @dismiss="dismissAlarm"
      @process="processAlarm"
      @toggle-ai="toggleAiAnalysis"
    />

    <!-- 底部告警条 -->
    <div class="alarm-bar" :class="{ show: alarmActive }">
      <span class="alarm-bar-icon">!</span>
      <span>{{ popupCam }} 检测到{{ popupType }}告警 · {{ popupLocation }} · 置信度 {{ popupConfidence }}% · 请立即处理</span>
      <span class="alarm-bar-icon">!</span>
    </div>

    <!-- Toast -->
    <div class="toast" :class="{ show: toastVisible }">{{ toastText }}</div>
  </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'
import DashboardHeader from './components/DashboardHeader.vue'
import DeviceStats from './components/DeviceStats.vue'
import AlarmStats from './components/AlarmStats.vue'
import TrendChart from './components/TrendChart.vue'
import ParkMap from './components/ParkMap.vue'
import CameraStatusList from './components/CameraStatusList.vue'
import AlarmList from './components/AlarmList.vue'
import AlarmPopup from './components/AlarmPopup.vue'

import { useAlarm } from './composables/useAlarm'
import { deviceStats, alarmStats, trendData, cameras, alarmList } from './mock/fireAlarm'
import { emitter } from '@/utils/eventBus'

// 告警联动状态（解构到顶层，ref 在模板中自动解包）
const {
  alarmActive,
  popupVisible,
  popupCam,
  popupTime,
  popupLocation,
  popupType,
  popupConfidence,
  popupDetail,
  popupImageBase64,
  popupRtspUrl,
  aiCollapsed,
  triggerAlarmByData,
  dismissAlarm,
  processAlarm,
} = useAlarm()

// ===== 轮询：定时查询后端最新告警（替代 SSE） =====
let pollTimer: ReturnType<typeof setInterval> | null = null
let lastAlarmTimestamp = 0  // 记录上次告警的时间戳，避免重复弹窗

function handlePollAlarm() {
  http.get<any>('/workorder/alarmTicket/latestAlarm').then((res) => {
    const alarm = res.data
    if (!alarm) return  // 无告警
    // 通过 timestamp 判断是否是新告警（避免重复弹窗）
    const ts = alarm.timestamp || 0
    if (ts <= lastAlarmTimestamp) return  // 已处理过的告警，跳过
    if (alarm.type !== 'fire_alarm') return  // 非火情告警，跳过

    lastAlarmTimestamp = ts
    triggerAlarmByData({
      deviceCode: alarm.deviceCode,
      alarmType: alarm.alarmType,
      confidence: alarm.confidence,
      imageBase64: alarm.imageBase64,
      alarmTime: alarm.alarmTime,
      rtspUrl: alarm.rtspUrl,
    })
  }).catch(() => {
    // 轮询失败静默处理，下次继续
  })
}

// Toast
const toastVisible = ref(false)
const toastText = ref('')
let toastTimer: ReturnType<typeof setTimeout> | null = null

function showToast(text: string) {
  toastText.value = text
  toastVisible.value = true
  if (toastTimer) clearTimeout(toastTimer)
  toastTimer = setTimeout(() => {
    toastVisible.value = false
  }, 2500)
}

function toggleAiAnalysis() {
  aiCollapsed.value = !aiCollapsed.value
}

function toggleAiPanel() {
  if (popupVisible.value) {
    toggleAiAnalysis()
  } else {
    showToast('当前无活跃告警，AI分析面板在告警弹窗中展示')
  }
}

// ===== SSE 火情告警事件监听（通过事件总线接收，零延迟弹窗） =====
function onFireAlarm(data: {
  type?: string
  deviceCode?: string
  alarmType?: string
  confidence?: number
  imageBase64?: string
  alarmTime?: string
  rtspUrl?: string
}) {
  if (!data || data.type !== 'fire_alarm') return
  console.log('🔥 大屏收到火情告警事件:', data.deviceCode)
  triggerAlarmByData({
    deviceCode: data.deviceCode,
    alarmType: data.alarmType,
    confidence: data.confidence,
    imageBase64: data.imageBase64,
    alarmTime: data.alarmTime,
    rtspUrl: data.rtspUrl,
  })
}

// ===== 屏幕缩放适配（1920x1080 设计稿，Layout 内嵌） =====
const DESIGN_W = 1920
const DESIGN_H = 1080

function scaleScreen() {
  const el = document.getElementById('fire-screen')
  if (!el) return
  // 获取父容器（fire-screen-wrapper）的可用宽高
  const parent = el.parentElement
  if (!parent) return
  const pw = parent.clientWidth
  const ph = parent.clientHeight
  const sw = pw / DESIGN_W
  const sh = ph / DESIGN_H
  const s = Math.min(sw, sh)
  el.style.transform = `scale(${s})`
  el.style.left = (pw - DESIGN_W * s) / 2 + 'px'
  el.style.top = (ph - DESIGN_H * s) / 2 + 'px'
}

function unlockAudio() {
  const ac = (window as any).__alarmAudioCtx
  if (ac && ac.state === 'suspended') ac.resume()
}

onMounted(() => {
  scaleScreen()
  window.addEventListener('resize', scaleScreen)
  document.body.addEventListener('click', unlockAudio, { once: true })

  // 监听 SSE 火情告警事件（通过事件总线转发，零延迟弹窗）
  emitter.on('fireAlarm', onFireAlarm)

  // 启动轮询：每 3 秒查询后端最新告警（作为 SSE 的备份通道）
  handlePollAlarm()  // 立即执行一次
  pollTimer = setInterval(handlePollAlarm, 3000)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', scaleScreen)
  document.body.removeEventListener('click', unlockAudio)
  if (toastTimer) clearTimeout(toastTimer)
  // 清理轮询定时器
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
  // 清理 SSE 事件监听
  emitter.off('fireAlarm', onFireAlarm)
})
</script>

<style>
/* 火情大屏全局样式 — 非 scoped，确保子组件和全局动画生效 */
/* 大屏专用深色背景，通过 #fire-screen 限定作用域，不影响项目其他页面 */

/* 大屏外层容器：填满 Layout 内容区，作为缩放定位上下文 */
.fire-screen-wrapper {
  position: relative;
  width: 100%;
  height: 100%;
  min-height: calc(100vh - 84px);
  background: #0a0e1a;
  overflow: hidden;
}

#fire-screen {
  width: 1920px;
  height: 1080px;
  position: absolute;
  transform-origin: 0 0;
  background: #0a0e1a;
  overflow: hidden;
}
#fire-screen::before {
  content: "";
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(64, 159, 255, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(64, 159, 255, 0.04) 1px, transparent 1px);
  background-size: 40px 40px;
  pointer-events: none;
  z-index: 0;
}

/* 全屏告警闪动（红色边框脉冲） */
#fire-screen.alarm-active::after {
  content: "";
  position: absolute;
  inset: 0;
  border: 4px solid rgba(255, 0, 0, 0.7);
  box-shadow: inset 0 0 100px rgba(255, 0, 0, 0.2);
  pointer-events: none;
  z-index: 999;
  animation: fire-red-flash 1s infinite;
}

@keyframes fire-red-flash {
  0%, 100% { opacity: 0.3; }
  50% { opacity: 1; }
}

/* 主体布局 */
#fire-screen .main {
  display: flex;
  gap: 16px;
  padding: 16px;
  height: calc(1080px - 64px);
  position: relative;
  z-index: 1;
}
#fire-screen .left-panel {
  width: 340px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}
#fire-screen .center-map {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
}
#fire-screen .right-panel {
  width: 340px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* 底部告警条 */
#fire-screen .alarm-bar {
  position: absolute;
  bottom: 50px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 8px 32px;
  border-radius: 6px;
  border: 1px solid rgba(255, 68, 68, 0.5);
  background: rgba(255, 68, 68, 0.15);
  font-size: 15px;
  font-weight: bold;
  color: #ff6b6b;
  white-space: nowrap;
  opacity: 0;
  visibility: hidden;
  transition: opacity 0.3s;
  z-index: 20;
}
#fire-screen .alarm-bar.show {
  opacity: 1;
  visibility: visible;
  animation: fire-alarm-bar-flash 1s infinite;
}
#fire-screen .alarm-bar-icon {
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  animation: fire-blink 0.5s infinite;
}

@keyframes fire-alarm-bar-flash {
  0%, 100% { background: rgba(255, 68, 68, 0.15); border-color: rgba(255, 68, 68, 0.4); }
  50% { background: rgba(255, 68, 68, 0.35); border-color: rgba(255, 68, 68, 0.8); }
}
@keyframes fire-blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.2; }
}

/* Toast 提示 */
#fire-screen .toast {
  position: absolute;
  top: 80px;
  left: 50%;
  transform: translateX(-50%) translateY(-20px);
  padding: 12px 24px;
  background: rgba(16, 24, 48, 0.95);
  border: 1px solid rgba(0, 255, 136, 0.3);
  border-radius: 6px;
  font-size: 14px;
  color: #00ff88;
  opacity: 0;
  transition: all 0.3s;
  z-index: 200;
  box-shadow: 0 0 20px rgba(0, 255, 136, 0.1);
}
#fire-screen .toast.show {
  opacity: 1;
  transform: translateX(-50%) translateY(0);
}
</style>

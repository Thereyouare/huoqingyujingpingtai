<template>
  <div class="card map-card">
    <div class="map-header">
      <div class="card-title">园区监控地图<span class="count">{{ cameras.length }}个监控点</span></div>
    </div>
    <div class="map-wrapper" ref="mapWrapper">
      <svg class="map-svg" viewBox="0 0 900 580">
        <defs>
          <linearGradient id="radarGrad" x1="0" y1="0" x2="1" y2="0.5">
            <stop offset="0%" stop-color="rgba(0,212,255,0)" />
            <stop offset="100%" stop-color="rgba(0,212,255,0.12)" />
          </linearGradient>
          <filter id="glow">
            <feGaussianBlur stdDeviation="3" result="blur" />
            <feMerge>
              <feMergeNode in="blur" />
              <feMergeNode in="SourceGraphic" />
            </feMerge>
          </filter>
        </defs>

        <!-- 雷达扫描圈 -->
        <circle cx="450" cy="290" r="260" fill="none" stroke="rgba(0,212,255,.06)" stroke-width="1" />
        <circle cx="450" cy="290" r="180" fill="none" stroke="rgba(0,212,255,.05)" stroke-width="1" />
        <circle cx="450" cy="290" r="100" fill="none" stroke="rgba(0,212,255,.04)" stroke-width="1" />
        <!-- 雷达扫描扇区 -->
        <g>
          <path d="M 450 290 L 450 30 A 260 260 0 0 1 680 120 Z" fill="url(#radarGrad)" opacity="0.4" />
          <animateTransform attributeName="transform" type="rotate" from="0 450 290" to="360 450 290" dur="4s" repeatCount="indefinite" />
        </g>

        <!-- 绿地 -->
        <rect class="green-area" x="320" y="260" width="40" height="40" rx="4" />
        <rect class="green-area" x="620" y="260" width="50" height="50" rx="4" />
        <rect class="green-area" x="460" y="320" width="60" height="40" rx="4" />

        <!-- 道路 -->
        <line class="road" x1="20" y1="260" x2="880" y2="260" />
        <line class="road" x1="340" y1="20" x2="340" y2="560" />
        <line class="road" x1="640" y1="20" x2="640" y2="560" />
        <line class="road-line" x1="20" y1="260" x2="880" y2="260" />
        <line class="road-line" x1="340" y1="20" x2="340" y2="560" />
        <line class="road-line" x1="640" y1="20" x2="640" y2="560" />

        <!-- 建筑 -->
        <rect class="building" x="50" y="60" width="250" height="140" rx="6" />
        <text class="building-label" x="175" y="135">1号楼 · 生产车间</text>
        <rect class="building" x="380" y="60" width="220" height="120" rx="6" />
        <text class="building-label" x="490" y="125">2号楼 · 仓储中心</text>
        <rect class="building" x="680" y="60" width="180" height="140" rx="6" />
        <text class="building-label" x="770" y="135">3号楼 · 综合办公楼</text>
        <rect class="building" x="150" y="350" width="280" height="160" rx="6" />
        <text class="building-label" x="290" y="435">4号楼 · 员工宿舍</text>
        <rect class="building" x="520" y="350" width="200" height="100" rx="6" />
        <text class="building-label" x="620" y="405">5号楼 · 配电房</text>

        <!-- 摄像头点位 -->
        <template v-for="cam in cameras" :key="cam.id">
          <!-- 告警：双层脉冲圈 -->
          <g v-if="cam.status === 'alarm'" class="cam-group" :data-id="cam.id" @mouseenter="showTip($event, cam)" @mousemove="moveTip" @mouseleave="hideTip">
            <circle :cx="cam.x" :cy="cam.y" r="8" fill="none" stroke="#ff4444" stroke-width="2" opacity="0.6">
              <animate attributeName="r" values="8;30;8" dur="2s" repeatCount="indefinite" />
              <animate attributeName="opacity" values="0.8;0;0.8" dur="2s" repeatCount="indefinite" />
            </circle>
            <circle :cx="cam.x" :cy="cam.y" r="8" fill="none" stroke="#ff4444" stroke-width="2" opacity="0.4">
              <animate attributeName="r" values="8;20;8" dur="2s" begin="0.5s" repeatCount="indefinite" />
              <animate attributeName="opacity" values="0.6;0;0.6" dur="2s" begin="0.5s" repeatCount="indefinite" />
            </circle>
            <circle class="cam-alarm" :cx="cam.x" :cy="cam.y" r="7" filter="url(#glow)" />
            <text class="cam-label" :x="cam.x" :y="cam.y - 15" fill="#ff6b6b">{{ cam.id }}</text>
          </g>

          <!-- 离线：灰色 -->
          <g v-else-if="cam.status === 'offline'" class="cam-group" :data-id="cam.id" @mouseenter="showTip($event, cam)" @mousemove="moveTip" @mouseleave="hideTip">
            <circle class="cam-ring" :cx="cam.x" :cy="cam.y" r="14" style="stroke: #555" />
            <circle :cx="cam.x" :cy="cam.y" r="6" fill="#555" />
            <text class="cam-label" :x="cam.x" :y="cam.y - 15" style="fill: #666">{{ cam.id }}</text>
          </g>

          <!-- 正常：青色 -->
          <g v-else class="cam-group" @mouseenter="showTip($event, cam)" @mousemove="moveTip" @mouseleave="hideTip">
            <circle class="cam-ring" :cx="cam.x" :cy="cam.y" r="14" />
            <circle class="cam-normal" :cx="cam.x" :cy="cam.y" r="6" filter="url(#glow)" />
            <text class="cam-label" :x="cam.x" :y="cam.y - 15">{{ cam.id }}</text>
          </g>
        </template>
      </svg>

      <!-- 悬浮提示 -->
      <div class="cam-tooltip" ref="tipRef" :class="{ show: tipVisible }">
        <div class="tooltip-row">
          <span class="tooltip-label">编号:</span>{{ tipData.id }}
        </div>
        <div class="tooltip-row">
          <span class="tooltip-label">位置:</span>{{ tipData.name }}
        </div>
        <div class="tooltip-row">
          <span class="tooltip-label">状态:</span>
          <span :style="statusColor">{{ tipData.statusText }}</span>
        </div>
      </div>
    </div>
    <div class="map-legend">
      <div class="legend-item"><span class="legend-dot cyan"></span>正常摄像头</div>
      <div class="legend-item"><span class="legend-dot red"></span>告警摄像头</div>
      <div class="legend-item"><span class="legend-dot gray"></span>离线设备</div>
      <div class="legend-item"><span class="legend-rect"></span>建筑</div>
      <div class="legend-item"><span class="legend-line"></span>道路</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { cameras as cameraList } from '../mock/fireAlarm'

const props = defineProps({
  cameras: { type: Array as () => typeof cameraList, default: cameraList },
})

const mapWrapper = ref<HTMLElement | null>(null)
const tipRef = ref<HTMLElement | null>(null)
const tipVisible = ref(false)
const tipData = ref({ id: '', name: '', statusText: '' })

const statusMap: Record<string, { text: string; color: string }> = {
  online: { text: '在线', color: '#00ff88' },
  alarm: { text: '告警', color: '#ff6b6b' },
  offline: { text: '离线', color: '#888' },
}

const statusColor = computed(() => {
  const s = statusMap[tipData.value.statusText] || statusMap.online
  return { color: s.color }
})

function showTip(e: MouseEvent, cam: any) {
  tipData.value = {
    id: cam.id,
    name: cam.name,
    statusText: statusMap[cam.status]?.text || '',
  }
  tipVisible.value = true
  moveTip(e)
}

function moveTip(e: MouseEvent) {
  if (!mapWrapper.value || !tipRef.value) return
  const rect = mapWrapper.value.getBoundingClientRect()
  tipRef.value.style.left = e.clientX - rect.left + 15 + 'px'
  tipRef.value.style.top = e.clientY - rect.top + 10 + 'px'
}

function hideTip() {
  tipVisible.value = false
}
</script>

<style scoped>
.map-card {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: rgba(16, 24, 48, 0.85);
  border: 1px solid rgba(64, 159, 255, 0.2);
  border-radius: 8px;
  position: relative;
  overflow: hidden;
}
.map-card::before {
  content: "";
  position: absolute;
  top: 0;
  left: 10%;
  right: 10%;
  height: 2px;
  background: linear-gradient(90deg, transparent, #409eff, transparent);
}
.map-header {
  padding: 16px 16px 0;
}
.card-title {
  font-size: 16px;
  font-weight: bold;
  color: #e0f0ff;
  margin-bottom: 14px;
  display: flex;
  align-items: center;
  gap: 8px;
  letter-spacing: 1px;
}
.card-title::before {
  content: "";
  width: 4px;
  height: 16px;
  background: linear-gradient(180deg, #00d4ff, #409eff);
  border-radius: 2px;
}
.card-title .count {
  margin-left: auto;
  font-size: 12px;
  color: #80a0c0;
  font-weight: normal;
}
.map-wrapper {
  flex: 1;
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 8px;
  min-height: 0;
}
.map-svg {
  width: 100%;
  height: 100%;
  max-width: 900px;
}
.map-legend {
  display: flex;
  gap: 24px;
  padding: 10px 20px;
  border-top: 1px solid rgba(64, 159, 255, 0.1);
  font-size: 12px;
  color: #80a0c0;
}
.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
}
.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}
.legend-dot.cyan {
  background: #00d4ff;
  box-shadow: 0 0 6px #00d4ff;
}
.legend-dot.red {
  background: #ff4444;
  box-shadow: 0 0 6px #ff4444;
}
.legend-dot.gray {
  background: #555;
}
.legend-line {
  width: 16px;
  height: 3px;
  background: #3a4a6a;
  border-radius: 1px;
}
.legend-rect {
  width: 12px;
  height: 10px;
  background: rgba(64, 159, 255, 0.15);
  border: 1px solid rgba(64, 159, 255, 0.4);
  border-radius: 2px;
}
/* SVG 元素 */
.building {
  fill: rgba(64, 159, 255, 0.1);
  stroke: rgba(64, 159, 255, 0.35);
  stroke-width: 1.5;
}
.building-label {
  fill: #80a0c0;
  font-size: 13px;
  font-weight: bold;
  text-anchor: middle;
}
.road {
  fill: none;
  stroke: #2a3a5a;
  stroke-width: 20;
  stroke-linecap: round;
}
.road-line {
  fill: none;
  stroke: #3a4a6a;
  stroke-width: 1;
  stroke-dasharray: 6, 4;
}
.green-area {
  fill: rgba(0, 255, 136, 0.05);
  stroke: rgba(0, 255, 136, 0.15);
  stroke-width: 1;
}
.cam-normal {
  fill: #00d4ff;
}
.cam-ring {
  fill: none;
  stroke: #00d4ff;
  stroke-width: 1;
  opacity: 0.3;
}
.cam-label {
  fill: #00d4ff;
  font-size: 11px;
  font-weight: bold;
  text-anchor: middle;
}
.cam-alarm {
  fill: #ff4444;
}
.cam-group {
  cursor: pointer;
}
.cam-tooltip {
  position: absolute;
  background: rgba(16, 24, 48, 0.95);
  border: 1px solid rgba(64, 159, 255, 0.3);
  border-radius: 6px;
  padding: 8px 12px;
  font-size: 12px;
  color: #e0f0ff;
  pointer-events: none;
  opacity: 0;
  transition: opacity 0.2s;
  z-index: 50;
  white-space: nowrap;
}
.cam-tooltip.show {
  opacity: 1;
}
.tooltip-row {
  display: flex;
  gap: 6px;
  margin: 2px 0;
}
.tooltip-label {
  color: #80a0c0;
}
</style>

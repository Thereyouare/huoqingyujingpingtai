<template>
  <div class="card">
    <div class="card-title">设备总数统计</div>
    <div class="device-total">
      <span class="big-number">{{ stats.total }}</span>
      <span class="unit">台</span>
    </div>
    <div class="device-breakdown">
      <div class="device-tag">
        <div class="tag-num">{{ stats.camera }}</div>
        <div class="tag-label">摄像头</div>
      </div>
      <div class="device-tag">
        <div class="tag-num">{{ stats.smoke }}</div>
        <div class="tag-label">烟感探测器</div>
      </div>
      <div class="device-tag">
        <div class="tag-num">{{ stats.heat }}</div>
        <div class="tag-label">温感探测器</div>
      </div>
    </div>
    <div class="device-status">
      <div class="ds-item"><span class="ds-dot green"></span>在线 {{ stats.online }}</div>
      <div class="ds-item"><span class="ds-dot gray"></span>离线 {{ stats.offline }}</div>
    </div>
    <div class="progress-bar">
      <div class="progress-fill" :style="{ width: barWidth }"></div>
    </div>
    <div class="progress-text">在线率 {{ stats.onlineRate }}%</div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { deviceStats } from '../mock/fireAlarm'

const props = defineProps({
  stats: { type: Object as () => typeof deviceStats, default: () => deviceStats },
})

const barWidth = ref('0%')
onMounted(() => {
  setTimeout(() => {
    barWidth.value = props.stats.onlineRate + '%'
  }, 300)
})
</script>

<style scoped>
.card {
  background: rgba(16, 24, 48, 0.85);
  border: 1px solid rgba(64, 159, 255, 0.2);
  border-radius: 8px;
  padding: 16px;
  position: relative;
  overflow: hidden;
}
.card::before {
  content: "";
  position: absolute;
  top: 0;
  left: 10%;
  right: 10%;
  height: 2px;
  background: linear-gradient(90deg, transparent, #409eff, transparent);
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
.device-total {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-bottom: 12px;
}
.big-number {
  font-size: 42px;
  font-weight: bold;
  font-family: "Consolas", monospace;
  background: linear-gradient(180deg, #00d4ff, #409eff);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}
.unit {
  font-size: 16px;
  color: #80a0c0;
}
.device-breakdown {
  display: flex;
  gap: 12px;
  margin-bottom: 14px;
}
.device-tag {
  flex: 1;
  text-align: center;
  padding: 6px 0;
  border-radius: 4px;
  background: rgba(64, 159, 255, 0.08);
  border: 1px solid rgba(64, 159, 255, 0.15);
}
.tag-num {
  font-size: 18px;
  font-weight: bold;
  color: #00d4ff;
  font-family: "Consolas", monospace;
}
.tag-label {
  font-size: 11px;
  color: #80a0c0;
  margin-top: 2px;
}
.device-status {
  display: flex;
  gap: 16px;
  margin-bottom: 10px;
}
.ds-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
}
.ds-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
.ds-dot.green {
  background: #00ff88;
  box-shadow: 0 0 6px #00ff88;
}
.ds-dot.gray {
  background: #666;
}
.progress-bar {
  height: 6px;
  background: rgba(64, 159, 255, 0.1);
  border-radius: 3px;
  overflow: hidden;
  position: relative;
  margin-top: 4px;
}
.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, #00ff88, #00d4ff);
  border-radius: 3px;
  transition: width 1s;
}
.progress-text {
  font-size: 11px;
  color: #80a0c0;
  margin-top: 4px;
  text-align: right;
}
</style>

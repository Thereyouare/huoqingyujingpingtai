<template>
  <div class="header">
    <div class="header-left">
      <span class="header-btn" @click="$emit('toggle-ai')">AI智能分析</span>
      <span class="header-btn">数据概览</span>
    </div>
    <div class="title">火情智能预警平台</div>
    <div class="header-right">
      <div class="time">{{ now }}</div>
      <div class="status"><span class="status-dot"></span>系统运行正常</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useClock } from '../composables/useClock'

defineEmits(['toggle-ai'])
const { now } = useClock()
</script>

<style scoped>
.header {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 40px;
  position: relative;
  z-index: 10;
  background: linear-gradient(180deg, rgba(16, 24, 48, 0.9), rgba(16, 24, 48, 0.3));
}
.header::after {
  content: "";
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 2px;
  background: linear-gradient(90deg, transparent 5%, rgba(64, 159, 255, 0.6) 50%, transparent 95%);
}
.header-left,
.header-right {
  display: flex;
  align-items: center;
  gap: 24px;
  min-width: 300px;
}
.header-right {
  justify-content: flex-end;
}
.title {
  font-size: 30px;
  font-weight: bold;
  letter-spacing: 6px;
  background: linear-gradient(90deg, #00d4ff, #409eff, #00d4ff);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  position: absolute;
  left: 50%;
  transform: translateX(-50%);
  white-space: nowrap;
}
.time {
  font-size: 18px;
  font-family: "Consolas", "Courier New", monospace;
  color: #00d4ff;
  letter-spacing: 1px;
}
.status {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #80a0c0;
}
.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #00ff88;
  box-shadow: 0 0 10px #00ff88;
  animation: dot-pulse 2s infinite;
}
.header-btn {
  padding: 4px 16px;
  border: 1px solid rgba(64, 159, 255, 0.3);
  border-radius: 4px;
  font-size: 12px;
  color: #80a0c0;
  cursor: pointer;
  transition: all 0.3s;
}
.header-btn:hover {
  border-color: #409eff;
  color: #00d4ff;
  background: rgba(64, 159, 255, 0.1);
}
@keyframes dot-pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.3; }
}
</style>

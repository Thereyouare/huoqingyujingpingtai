<template>
  <div class="card">
    <div class="card-title">摄像头状态列表<span class="count">{{ cameras.length }}台设备</span></div>
    <div class="cam-list">
      <div
        v-for="cam in cameras"
        :key="cam.id"
        class="cam-row"
        :class="{ alarm: cam.status === 'alarm', offline: cam.status === 'offline' }"
      >
        <span class="cam-row-id">{{ cam.id }}</span>
        <span class="cam-row-name">{{ cam.name }}</span>
        <span class="cam-row-status" :class="cam.status">
          {{ statusText[cam.status] }}
        </span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { cameras as cameraList } from '../mock/fireAlarm'

defineProps({
  cameras: { type: Array as () => typeof cameraList, default: cameraList },
})

const statusText: Record<string, string> = {
  online: '在线',
  alarm: '告警',
  offline: '离线',
}
</script>

<style scoped>
.card {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: rgba(16, 24, 48, 0.85);
  border: 1px solid rgba(64, 159, 255, 0.2);
  border-radius: 8px;
  padding: 16px;
  position: relative;
  overflow: hidden;
  min-height: 0;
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
.card-title .count {
  margin-left: auto;
  font-size: 12px;
  color: #80a0c0;
  font-weight: normal;
}
.cam-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  flex: 1;
  overflow-y: auto;
}
.cam-list::-webkit-scrollbar {
  width: 4px;
}
.cam-list::-webkit-scrollbar-thumb {
  background: rgba(64, 159, 255, 0.3);
  border-radius: 2px;
}
.cam-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: 6px;
  background: rgba(16, 24, 48, 0.6);
  border: 1px solid rgba(64, 159, 255, 0.1);
  transition: all 0.3s;
}
.cam-row:hover {
  border-color: rgba(64, 159, 255, 0.3);
}
.cam-row.alarm {
  border-color: rgba(255, 68, 68, 0.4);
  background: rgba(255, 68, 68, 0.05);
}
.cam-row.offline {
  opacity: 0.5;
}
.cam-row-id {
  font-size: 12px;
  font-weight: bold;
  color: #00d4ff;
  font-family: "Consolas", monospace;
  width: 36px;
  flex-shrink: 0;
}
.cam-row.alarm .cam-row-id {
  color: #ff6b6b;
}
.cam-row-name {
  flex: 1;
  font-size: 12px;
  color: #a0b0d0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.cam-row-status {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 3px;
  flex-shrink: 0;
}
.cam-row-status.online {
  background: rgba(0, 255, 136, 0.15);
  color: #00ff88;
}
.cam-row-status.alarm {
  background: rgba(255, 68, 68, 0.15);
  color: #ff6b6b;
  animation: fire-blink 1s infinite;
}
.cam-row-status.offline {
  background: rgba(102, 102, 102, 0.2);
  color: #888;
}
@keyframes fire-blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.2; }
}
</style>

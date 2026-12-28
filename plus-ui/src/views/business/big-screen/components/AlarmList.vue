<template>
  <div class="card">
    <div class="card-title">
      实时告警列表
      <span class="count">{{ pendingCount }}</span>
    </div>
    <div class="alarm-list">
      <div
        v-for="item in alarms"
        :key="item.id"
        class="alarm-item"
        :class="{ urgent: item.level === 'urgent', handled: item.handled }"
      >
        <div class="alarm-icon" :class="item.type">{{ typeText[item.type] }}</div>
        <div class="alarm-info">
          <div class="alarm-row1">
            <span class="alarm-dev">{{ item.cam }}</span>
            <span class="alarm-level" :class="item.level">{{ levelText[item.level] }}</span>
          </div>
          <div class="alarm-row2">
            <span>{{ item.time }}</span>
            <span>{{ item.location }}</span>
          </div>
          <div class="alarm-row3">
            {{ item.desc }} · AI置信度{{ item.confidence }}%<span v-if="item.handled"> · 已处理</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { alarmList as alarmData } from '../mock/fireAlarm'

const props = defineProps({
  alarms: { type: Array as () => typeof alarmData, default: alarmData },
})

const typeText: Record<string, string> = { fire: '火', smoke: '烟' }
const levelText: Record<string, string> = { urgent: '紧急', high: '高', medium: '中', low: '低' }

const pendingCount = computed(() =>
  props.alarms.filter((a: any) => !a.handled).length + '条待处理'
)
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
.alarm-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  overflow-y: auto;
  flex: 1;
}
.alarm-list::-webkit-scrollbar {
  width: 4px;
}
.alarm-list::-webkit-scrollbar-thumb {
  background: rgba(64, 159, 255, 0.3);
  border-radius: 2px;
}
.alarm-item {
  display: flex;
  gap: 10px;
  padding: 10px;
  border-radius: 6px;
  background: rgba(16, 24, 48, 0.6);
  border: 1px solid rgba(64, 159, 255, 0.1);
  transition: all 0.3s;
  cursor: pointer;
}
.alarm-item:hover {
  border-color: rgba(64, 159, 255, 0.3);
  background: rgba(16, 24, 48, 0.9);
}
.alarm-item.urgent {
  border-color: rgba(255, 68, 68, 0.3);
  background: rgba(255, 68, 68, 0.05);
}
.alarm-item.urgent:hover {
  border-color: rgba(255, 68, 68, 0.6);
}
.alarm-item.handled {
  opacity: 0.55;
}
.alarm-icon {
  width: 32px;
  height: 32px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: bold;
  flex-shrink: 0;
}
.alarm-icon.fire {
  background: rgba(255, 68, 68, 0.2);
  color: #ff6b6b;
  border: 1px solid rgba(255, 68, 68, 0.3);
}
.alarm-icon.smoke {
  background: rgba(255, 170, 0, 0.2);
  color: #ffaa00;
  border: 1px solid rgba(255, 170, 0, 0.3);
}
.alarm-info {
  flex: 1;
  min-width: 0;
}
.alarm-row1 {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}
.alarm-dev {
  font-size: 13px;
  font-weight: bold;
  color: #e0f0ff;
}
.alarm-level {
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 2px;
  font-weight: bold;
}
.alarm-level.urgent {
  background: rgba(255, 68, 68, 0.2);
  color: #ff6b6b;
}
.alarm-level.high {
  background: rgba(255, 170, 0, 0.2);
  color: #ffaa00;
}
.alarm-level.medium {
  background: rgba(64, 159, 255, 0.2);
  color: #409eff;
}
.alarm-level.low {
  background: rgba(102, 102, 102, 0.2);
  color: #888;
}
.alarm-row2 {
  display: flex;
  gap: 8px;
  font-size: 11px;
  color: #80a0c0;
  margin-bottom: 2px;
}
.alarm-row3 {
  font-size: 11px;
  color: #a0b0d0;
}
</style>

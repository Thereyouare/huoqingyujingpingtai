<template>
  <div class="card">
    <div class="card-title">今日告警统计</div>
    <div class="alarm-total">
      <span class="big-number">{{ stats.total }}</span>
      <span class="unit">次</span>
    </div>
    <div class="alarm-grid">
      <div class="alarm-cell high">
        <span class="ac-badge high">高级</span>
        <span class="ac-count high">{{ stats.high }}</span>
      </div>
      <div class="alarm-cell medium">
        <span class="ac-badge medium">中级</span>
        <span class="ac-count medium">{{ stats.medium }}</span>
      </div>
      <div class="alarm-cell low">
        <span class="ac-badge low">低级</span>
        <span class="ac-count low">{{ stats.low }}</span>
      </div>
      <div class="alarm-cell false">
        <span class="ac-badge false">误报</span>
        <span class="ac-count false">{{ stats.false }}</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { alarmStats } from '../mock/fireAlarm'

defineProps({
  stats: { type: Object as () => typeof alarmStats, default: alarmStats },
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
.alarm-total {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-bottom: 14px;
}
.big-number {
  font-size: 42px;
  font-weight: bold;
  font-family: "Consolas", monospace;
  background: linear-gradient(180deg, #ff6b6b, #ff4444);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}
.unit {
  font-size: 16px;
  color: #80a0c0;
}
.alarm-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}
.alarm-cell {
  padding: 10px 12px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.alarm-cell.high {
  background: rgba(255, 68, 68, 0.1);
  border: 1px solid rgba(255, 68, 68, 0.3);
}
.alarm-cell.medium {
  background: rgba(255, 170, 0, 0.1);
  border: 1px solid rgba(255, 170, 0, 0.3);
}
.alarm-cell.low {
  background: rgba(64, 159, 255, 0.1);
  border: 1px solid rgba(64, 159, 255, 0.3);
}
.alarm-cell.false {
  background: rgba(102, 102, 102, 0.1);
  border: 1px solid rgba(102, 102, 102, 0.3);
}
.ac-badge {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 3px;
  font-weight: bold;
}
.ac-badge.high {
  background: rgba(255, 68, 68, 0.2);
  color: #ff6b6b;
}
.ac-badge.medium {
  background: rgba(255, 170, 0, 0.2);
  color: #ffaa00;
}
.ac-badge.low {
  background: rgba(64, 159, 255, 0.2);
  color: #409eff;
}
.ac-badge.false {
  background: rgba(102, 102, 102, 0.2);
  color: #888;
}
.ac-count {
  font-size: 22px;
  font-weight: bold;
  font-family: "Consolas", monospace;
}
.ac-count.high {
  color: #ff6b6b;
}
.ac-count.medium {
  color: #ffaa00;
}
.ac-count.low {
  color: #409eff;
}
.ac-count.false {
  color: #888;
}
</style>

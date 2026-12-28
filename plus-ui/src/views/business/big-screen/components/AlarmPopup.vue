<template>
  <div class="alarm-popup" :class="{ show: visible }">
    <div class="popup-header">
      <div class="popup-title">
        <span class="warn-icon">!</span>火情告警 · {{ cam }} {{ location }}
      </div>
      <div class="popup-close" @click="$emit('dismiss')">&times;</div>
    </div>
    <div class="popup-body">
      <!-- 左侧：告警截图 / 模拟视频画面 -->
      <div class="popup-video">
        <!-- 有真实告警截图时展示（截图来自视频流抽帧，即AI识别时刻的画面） -->
        <img
          v-if="imageBase64"
          :src="'data:image/jpeg;base64,' + imageBase64"
          class="alarm-snapshot"
          alt="告警截图"
        />
        <!-- 无截图时回退到 CSS 模拟火焰动画 -->
        <template v-else>
        <div class="flame-glow"></div>
        <div class="flame-container">
          <div class="flame flame-1"></div>
          <div class="flame flame-2"></div>
          <div class="flame flame-3"></div>
          <div class="spark spark-1"></div>
          <div class="spark spark-2"></div>
          <div class="spark spark-3"></div>
          <div class="spark spark-4"></div>
        </div>
        <div class="smoke smoke-1"></div>
        <div class="smoke smoke-2"></div>
        <div class="smoke smoke-3"></div>
        </template>
        <div class="video-overlay">
          <div class="rec-indicator"><span class="rec-dot"></span>REC</div>
          <div class="cam-id-overlay">{{ cam }} · CH-07</div>
          <div class="timestamp-overlay">{{ now }}</div>
          <div class="live-badge">LIVE</div>
        </div>
        <!-- 视频流地址信息栏 -->
        <div v-if="rtspUrl" class="stream-info">
          <span class="stream-label">视频流</span>
          <span class="stream-url" :title="rtspUrl">{{ rtspUrl }}</span>
        </div>
        <div class="scanlines"></div>
      </div>

      <!-- 右侧：告警详情 -->
      <div class="popup-details">
        <div class="detail-row">
          <span class="detail-label">设备编号</span>
          <span class="detail-value">{{ cam }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">告警时间</span>
          <span class="detail-value">{{ time }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">设备位置</span>
          <span class="detail-value">{{ location }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">告警类型</span>
          <span class="detail-value danger">{{ type }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">AI置信度</span>
          <span class="detail-value confidence">{{ confidence }}%</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">处理状态</span>
          <span class="detail-value danger">待处理</span>
        </div>

        <!-- AI 智能分析（可折叠） -->
        <div class="ai-analysis" :class="{ collapsed: aiCollapsed }">
          <div class="ai-header" @click="toggleAI">
            <div class="ai-title">AI智能分析</div>
            <div class="ai-toggle">▼</div>
          </div>
          <div class="ai-content">
            <div class="ai-item">
              <span class="ai-item-label">火势评估</span>
              <span class="ai-item-value">{{ detail.ai.fireAssess }}</span>
            </div>
            <div class="ai-item">
              <span class="ai-item-label">蔓延风险</span>
              <span class="ai-item-value" style="color: #ff6b6b">{{ detail.ai.spreadRisk }}</span>
            </div>
            <div class="ai-item">
              <span class="ai-item-label">建议措施</span>
              <span class="ai-item-value">{{ detail.ai.suggest }}</span>
            </div>
            <div class="ai-item">
              <span class="ai-item-label">历史分析</span>
              <span class="ai-item-value">{{ detail.ai.history }}</span>
            </div>
            <div class="ai-item">
              <span class="ai-item-label">周边设备</span>
              <span class="ai-item-value">{{ detail.ai.nearby }}</span>
            </div>
          </div>
        </div>

        <div class="popup-buttons">
          <button class="btn btn-process" @click="$emit('process')">立即处理</button>
          <button class="btn btn-ignore" @click="$emit('dismiss')">忽略</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useClock } from '../composables/useClock'
import { activeAlarmDetail } from '../mock/fireAlarm'

const props = defineProps({
  visible: { type: Boolean, default: false },
  cam: { type: String, default: 'C07' },
  time: { type: String, default: '' },
  location: { type: String, default: '2号楼仓储中心东侧' },
  type: { type: String, default: '火焰识别' },
  confidence: { type: Number, default: 96.8 },
  detail: { type: Object, default: () => activeAlarmDetail },
  aiCollapsed: { type: Boolean, default: false },
  imageBase64: { type: String, default: '' },
  rtspUrl: { type: String, default: '' },
})

const emit = defineEmits(['dismiss', 'process', 'toggle-ai'])

const { now } = useClock()

function toggleAI() {
  emit('toggle-ai')
}
</script>

<style scoped>
.alarm-popup {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%) scale(0.9);
  width: 720px;
  background: rgba(16, 24, 48, 0.95);
  border: 2px solid rgba(255, 68, 68, 0.5);
  border-radius: 10px;
  box-shadow: 0 0 40px rgba(255, 68, 68, 0.2), 0 0 80px rgba(0, 0, 0, 0.5);
  z-index: 100;
  opacity: 0;
  visibility: hidden;
  transition: all 0.3s ease;
}
.alarm-popup.show {
  opacity: 1;
  visibility: visible;
  transform: translate(-50%, -50%) scale(1);
}
.popup-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  border-bottom: 1px solid rgba(255, 68, 68, 0.2);
}
.popup-title {
  font-size: 16px;
  font-weight: bold;
  color: #ff6b6b;
  display: flex;
  align-items: center;
  gap: 8px;
}
.warn-icon {
  display: inline-block;
  width: 20px;
  height: 20px;
  border: 2px solid #ff6b6b;
  border-radius: 50%;
  text-align: center;
  line-height: 16px;
  font-size: 12px;
}
.popup-close {
  width: 28px;
  height: 28px;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: #80a0c0;
  font-size: 18px;
  transition: all 0.3s;
}
.popup-close:hover {
  background: rgba(255, 68, 68, 0.2);
  color: #ff6b6b;
}
.popup-body {
  display: flex;
  gap: 0;
}
.popup-video {
  width: 380px;
  height: 260px;
  background: #0a0a0a;
  position: relative;
  overflow: hidden;
  border-radius: 0 0 0 10px;
  flex-shrink: 0;
}
.alarm-snapshot {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.popup-details {
  flex: 1;
  padding: 16px 20px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.detail-row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.detail-label {
  font-size: 12px;
  color: #80a0c0;
  width: 70px;
  flex-shrink: 0;
}
.detail-value {
  font-size: 14px;
  color: #e0f0ff;
  font-weight: bold;
}
.detail-value.danger {
  color: #ff6b6b;
}
.detail-value.confidence {
  color: #00d4ff;
  font-family: "Consolas", monospace;
}
/* AI 分析 */
.ai-analysis {
  margin-top: 6px;
  border: 1px solid rgba(64, 159, 255, 0.2);
  border-radius: 6px;
  overflow: hidden;
}
.ai-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background: rgba(64, 159, 255, 0.08);
  cursor: pointer;
  transition: background 0.3s;
}
.ai-header:hover {
  background: rgba(64, 159, 255, 0.15);
}
.ai-title {
  font-size: 13px;
  font-weight: bold;
  color: #00d4ff;
  display: flex;
  align-items: center;
  gap: 6px;
}
.ai-toggle {
  font-size: 12px;
  color: #80a0c0;
  transition: transform 0.3s;
}
.ai-analysis.collapsed .ai-toggle {
  transform: rotate(-90deg);
}
.ai-content {
  max-height: 200px;
  overflow: hidden;
  transition: max-height 0.3s ease;
  padding: 8px 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.ai-analysis.collapsed .ai-content {
  max-height: 0;
  padding: 0 12px;
}
.ai-item {
  display: flex;
  gap: 8px;
  font-size: 12px;
  line-height: 1.5;
}
.ai-item-label {
  color: #00d4ff;
  flex-shrink: 0;
  width: 64px;
}
.ai-item-value {
  color: #a0b0d0;
}
/* 按钮 */
.popup-buttons {
  display: flex;
  gap: 10px;
  margin-top: 6px;
}
.btn {
  flex: 1;
  padding: 8px 0;
  border-radius: 6px;
  font-size: 14px;
  font-weight: bold;
  cursor: pointer;
  text-align: center;
  transition: all 0.3s;
  border: none;
}
.btn-process {
  background: linear-gradient(135deg, #ff4444, #ff6666);
  color: #fff;
  box-shadow: 0 0 12px rgba(255, 68, 68, 0.3);
}
.btn-process:hover {
  box-shadow: 0 0 20px rgba(255, 68, 68, 0.5);
}
.btn-ignore {
  background: rgba(64, 159, 255, 0.1);
  border: 1px solid rgba(64, 159, 255, 0.3);
  color: #80a0c0;
}
.btn-ignore:hover {
  background: rgba(64, 159, 255, 0.2);
  color: #e0f0ff;
}
/* 视频画面效果 */
.video-overlay {
  position: absolute;
  inset: 0;
  pointer-events: none;
}
.rec-indicator {
  position: absolute;
  top: 10px;
  left: 10px;
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #ff4444;
  font-weight: bold;
}
.rec-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #ff4444;
  animation: fire-blink 1s infinite;
}
.cam-id-overlay {
  position: absolute;
  top: 10px;
  right: 10px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.6);
  font-family: "Consolas", monospace;
}
.timestamp-overlay {
  position: absolute;
  bottom: 10px;
  left: 10px;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.5);
  font-family: "Consolas", monospace;
}
.live-badge {
  position: absolute;
  bottom: 10px;
  right: 10px;
  font-size: 10px;
  color: #00ff88;
  border: 1px solid rgba(0, 255, 136, 0.4);
  padding: 1px 6px;
  border-radius: 2px;
}
/* 视频流地址信息栏 */
.stream-info {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  background: rgba(0, 0, 0, 0.7);
  font-size: 11px;
  font-family: "Consolas", monospace;
  z-index: 5;
}
.stream-label {
  color: #00d4ff;
  flex-shrink: 0;
  font-weight: bold;
}
.stream-url {
  color: rgba(255, 255, 255, 0.6);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.scanlines {
  position: absolute;
  inset: 0;
  background: repeating-linear-gradient(
    0deg,
    transparent,
    transparent 2px,
    rgba(0, 0, 0, 0.08) 2px,
    rgba(0, 0, 0, 0.08) 4px
  );
  pointer-events: none;
}
.flame-container {
  position: absolute;
  bottom: 30px;
  left: 50%;
  transform: translateX(-50%);
  width: 100px;
  height: 140px;
  pointer-events: none;
}
.flame {
  position: absolute;
  bottom: 0;
  left: 50%;
  transform: translateX(-50%);
  border-radius: 50% 50% 50% 50% / 60% 60% 40% 40%;
  animation: flame-flicker 0.3s infinite alternate;
}
.flame-1 {
  width: 80px;
  height: 120px;
  background: radial-gradient(ellipse at center 70%, rgba(255, 102, 0, 0.9), rgba(255, 0, 0, 0.6) 50%, transparent 80%);
  z-index: 1;
}
.flame-2 {
  width: 55px;
  height: 90px;
  background: radial-gradient(ellipse at center 70%, rgba(255, 170, 0, 0.9), rgba(255, 102, 0, 0.6) 50%, transparent 80%);
  z-index: 2;
  animation-delay: 0.1s;
}
.flame-3 {
  width: 30px;
  height: 55px;
  background: radial-gradient(ellipse at center 70%, rgba(255, 255, 0, 0.9), rgba(255, 170, 0, 0.6) 50%, transparent 80%);
  z-index: 3;
  animation-delay: 0.15s;
}
.flame-glow {
  position: absolute;
  bottom: 20px;
  left: 50%;
  transform: translateX(-50%);
  width: 140px;
  height: 80px;
  background: radial-gradient(ellipse at center, rgba(255, 102, 0, 0.2), transparent 70%);
  z-index: 0;
  animation: glow-pulse 1s infinite alternate;
}
.spark {
  position: absolute;
  width: 3px;
  height: 3px;
  background: #ffaa00;
  border-radius: 50%;
  animation: spark-rise 1.5s infinite;
}
.spark-1 { left: 40%; bottom: 60px; animation-delay: 0s; }
.spark-2 { left: 55%; bottom: 70px; animation-delay: 0.3s; }
.spark-3 { left: 48%; bottom: 50px; animation-delay: 0.6s; }
.spark-4 { left: 60%; bottom: 65px; animation-delay: 0.9s; }
.smoke {
  position: absolute;
  bottom: 80px;
  border-radius: 50%;
  background: rgba(100, 100, 100, 0.15);
  animation: smoke-rise 3s infinite;
}
.smoke-1 { left: 30%; width: 30px; height: 30px; animation-delay: 0s; }
.smoke-2 { left: 55%; width: 25px; height: 25px; animation-delay: 1s; }
.smoke-3 { left: 45%; width: 20px; height: 20px; animation-delay: 2s; }
@keyframes fire-blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.2; }
}
@keyframes flame-flicker {
  0% { transform: translateX(-50%) scale(1) rotate(-1deg); opacity: 0.9; }
  50% { transform: translateX(-50%) scale(1.08) rotate(1deg); opacity: 1; }
  100% { transform: translateX(-50%) scale(0.95) rotate(0deg); opacity: 0.85; }
}
@keyframes glow-pulse {
  0% { opacity: 0.6; transform: translateX(-50%) scale(0.9); }
  100% { opacity: 1; transform: translateX(-50%) scale(1.1); }
}
@keyframes spark-rise {
  0% { transform: translateY(0) scale(1); opacity: 1; }
  100% { transform: translateY(-40px) scale(0); opacity: 0; }
}
@keyframes smoke-rise {
  0% { transform: translateY(0) scale(0.5); opacity: 0.4; }
  100% { transform: translateY(-60px) scale(1.5); opacity: 0; }
}
</style>

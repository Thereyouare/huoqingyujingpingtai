<template>
  <div class="card trend-card">
    <div class="card-title">近7天告警趋势</div>
    <div ref="chartRef" class="chart"></div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, watch } from 'vue'
import * as echarts from 'echarts'
import { trendData } from '../mock/fireAlarm'

const props = defineProps({
  data: { type: Object as () => typeof trendData, default: trendData },
})

const chartRef = ref<HTMLElement | null>(null)
let chart: echarts.ECharts | null = null

function renderChart() {
  if (!chartRef.value) return
  chart = echarts.init(chartRef.value)
  chart.setOption({
    backgroundColor: 'transparent',
    grid: { top: 30, right: 15, bottom: 25, left: 38 },
    legend: {
      data: ['高级告警', '中级告警'],
      textStyle: { color: '#80a0c0', fontSize: 11 },
      right: 5,
      top: 0,
      itemWidth: 12,
      itemHeight: 8,
    },
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(16,24,48,.95)',
      borderColor: 'rgba(64,159,255,.3)',
      textStyle: { color: '#e0f0ff', fontSize: 12 },
    },
    xAxis: {
      type: 'category',
      data: props.data.dates,
      axisLine: { lineStyle: { color: '#2a3a5a' } },
      axisLabel: { color: '#80a0c0', fontSize: 10 },
      axisTick: { show: false },
    },
    yAxis: {
      type: 'value',
      axisLine: { show: false },
      axisLabel: { color: '#80a0c0', fontSize: 10 },
      splitLine: { lineStyle: { color: 'rgba(42,58,90,.2)' } },
    },
    series: [
      {
        name: '高级告警',
        type: 'line',
        smooth: true,
        data: props.data.high,
        lineStyle: { color: '#ff4444', width: 2 },
        itemStyle: { color: '#ff4444' },
        symbol: 'circle',
        symbolSize: 5,
        areaStyle: {
          color: {
            type: 'linear',
            x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(255,68,68,.25)' },
              { offset: 1, color: 'rgba(255,68,68,0)' },
            ],
          },
        },
      },
      {
        name: '中级告警',
        type: 'line',
        smooth: true,
        data: props.data.medium,
        lineStyle: { color: '#ffaa00', width: 2 },
        itemStyle: { color: '#ffaa00' },
        symbol: 'circle',
        symbolSize: 5,
        areaStyle: {
          color: {
            type: 'linear',
            x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(255,170,0,.2)' },
              { offset: 1, color: 'rgba(255,170,0,0)' },
            ],
          },
        },
      },
    ],
  })
}

function handleResize() {
  chart && chart.resize()
}

onMounted(() => {
  renderChart()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  if (chart) {
    chart.dispose()
    chart = null
  }
})

watch(
  () => props.data,
  () => {
    if (chart) {
      chart.dispose()
      chart = null
    }
    renderChart()
  },
  { deep: true }
)
</script>

<style scoped>
.trend-card {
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
.trend-card::before {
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
.chart {
  flex: 1;
  min-height: 0;
}
</style>

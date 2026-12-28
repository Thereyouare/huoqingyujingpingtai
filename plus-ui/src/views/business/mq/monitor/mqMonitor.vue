<!-- 消息中枢 - 队列与消费监控（统计卡 / 队列状态 / 消费进度 / 趋势） -->
<template>
  <div class="mq-monitor-page">
    <!-- 统计卡：口径全部来自 MqMonitorServiceImpl#getStatistics，避免页面自己算一套 -->
    <el-row :gutter="12" class="mq-stat-row">
      <el-col v-for="card in statCards" :key="card.key" :xs="12" :sm="8" :md="4">
        <div class="mq-stat-card" :class="`is-${card.tone}`">
          <div class="mq-stat-card__label">{{ card.label }}</div>
          <div class="mq-stat-card__value">
            {{ card.value }}
            <span v-if="card.unit" class="mq-stat-card__unit">{{ card.unit }}</span>
          </div>
          <div class="mq-stat-card__hint">{{ card.hint }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- 按业务类型分布：与统计卡同源，用来快速判断是哪个业务在堆积 -->
    <el-card shadow="hover" class="mq-section">
      <template #header>
        <div class="mq-card-header">
          <span class="mq-card-title">按业务类型分布</span>
          <span class="mq-card-tip">待消费条数为全量未终态；消费速率取统计窗口内的平均值</span>
        </div>
      </template>
      <el-table v-loading="statLoading" :data="statistic.ratioList ?? []" max-height="220" stripe>
        <el-table-column prop="bizTypeName" label="业务类型" min-width="160" show-overflow-tooltip />
        <el-table-column prop="pendingCount" label="待消费条数" width="140" align="center" />
        <el-table-column prop="consumeRate" label="消费速率（条/秒）" width="170" align="center" />
        <template #empty>
          <el-empty description="暂无启用中的消费管道" :image-size="70" />
        </template>
      </el-table>
    </el-card>

    <!-- 队列状态：窗口内的消费速率与积压判定 -->
    <el-card shadow="hover" class="mq-section">
      <template #header>
        <div class="mq-card-header">
          <span class="mq-card-title">队列状态</span>
          <div class="mq-card-actions">
            <span class="mq-card-tip">统计窗口</span>
            <AFormSelect
              v-model="queueMinutes"
              :options="queueWindowOptions"
              label="统计窗口"
              :width="150"
              :show-form-item="false"
              @change="getQueueStatus"
            />
            <el-button plain icon="Refresh" :loading="queueLoading" @click="getQueueStatus">{{ t('刷新') }}</el-button>
            <el-button v-permi="['mq:monitor:export']" type="warning" plain icon="Download" @click="handleExport">{{ t('导出') }}</el-button>
          </div>
        </div>
      </template>
      <el-table v-loading="queueLoading" :data="queueStatus" max-height="360" stripe>
        <el-table-column prop="pipelineName" label="管道名称" min-width="160" show-overflow-tooltip />
        <el-table-column prop="topicName" label="Topic" min-width="170" show-overflow-tooltip />
        <el-table-column prop="consumerGroup" label="消费组" min-width="180" show-overflow-tooltip />
        <el-table-column prop="pendingCount" label="积压条数" width="110" align="center" />
        <el-table-column prop="lagState" label="积压状态" width="110" align="center">
          <template #default="{ row }">
            <DictTag :options="mqLagStateOptions" :value="row.lagState" />
          </template>
        </el-table-column>
        <el-table-column prop="ratePerSecond" label="消费速率（条/秒）" width="160" align="center" />
        <el-table-column prop="lagMinutes" label="预计追平（分钟）" width="150" align="center">
          <template #default="{ row }">{{ formatLagMinutes(row.lagMinutes) }}</template>
        </el-table-column>
        <el-table-column prop="lastConsumeTime" label="最近消费时间" width="170" align="center" />
        <el-table-column prop="lastProduceTime" label="最近生产时间" width="170" align="center" />
        <template #empty>
          <el-empty description="没有启用中的管道，消息中枢当前不消费任何 Topic" :image-size="70" />
        </template>
      </el-table>
    </el-card>

    <!-- 消费进度：只有条数维度，Kafka 位点后端未提供 -->
    <el-card shadow="hover" class="mq-section">
      <template #header>
        <div class="mq-card-header">
          <span class="mq-card-title">消费进度</span>
          <span class="mq-card-tip">后端按管道统计各状态条数，不下发 Kafka offset / lag 位点</span>
        </div>
      </template>
      <el-table v-loading="progressLoading" :data="progressList" max-height="320" stripe>
        <el-table-column prop="pipelineName" label="管道" min-width="160" show-overflow-tooltip />
        <el-table-column prop="consumerGroup" label="消费组" min-width="180" show-overflow-tooltip />
        <el-table-column prop="pendingCount" label="待消费" width="100" align="center" />
        <el-table-column prop="consumedCount" label="已消费" width="100" align="center" />
        <el-table-column prop="finalFailedCount" label="最终失败" width="100" align="center" />
        <el-table-column prop="canceledCount" label="已取消" width="100" align="center" />
        <el-table-column prop="earliestPendingTime" label="最早待消费时间" width="180" align="center" />
        <el-table-column prop="lastConsumeTime" label="最近消费时间" width="170" align="center" />
        <template #empty>
          <el-empty description="暂无消费进度" :image-size="70" />
        </template>
      </el-table>
    </el-card>

    <!-- 趋势：后端只有分钟窗口聚合（60 分钟内 1 分钟一桶，以上 5 分钟一桶），没有小时/天类型 -->
    <el-card shadow="hover" class="mq-section">
      <template #header>
        <div class="mq-card-header">
          <span class="mq-card-title">生产 / 消费趋势</span>
          <div class="mq-card-actions">
            <span class="mq-card-tip">管道</span>
            <AFormSelect
              v-model="trendPipelineId"
              :options="trendPipelineOptions"
              label="管道"
              :width="220"
              :show-form-item="false"
              placeholder="全部管道"
              tooltip="不选表示全部启用管道合计；后端按管道分别埋点后汇总"
              @change="getTrend"
            />
            <span class="mq-card-tip">时间范围</span>
            <AFormSelect
              v-model="trendMinutes"
              :options="trendWindowOptions"
              label="时间范围"
              :width="150"
              :show-form-item="false"
              @change="getTrend"
            />
            <el-button plain icon="Refresh" :loading="trendLoading" @click="getTrend">{{ t('刷新') }}</el-button>
          </div>
        </div>
      </template>
      <div v-show="trendData.length" ref="trendChartRef" class="mq-trend-chart"></div>
      <el-empty v-if="!trendData.length" description="所选窗口内没有生产/消费数据" :image-size="80" />
    </el-card>
  </div>
</template>

<script setup name="MqMonitor" lang="ts">
import * as echarts from 'echarts'
import type { EChartsOption } from 'echarts'
import { getMqStatistics, getQueueTrend, listProgress, listQueueStatus, MQ_MONITOR_EXPORT_URL } from '@/api/business/mq/monitor/monitorApi'
import { mqLagStateOptions, queueWindowOptions, trendWindowOptions } from '@/api/business/mq/monitor/monitorTypes'
import type { MqProgressVo, MqQueueStatusVo, MqStatVo, MqTrendVo } from '@/api/business/mq/monitor/monitorTypes'
import { showMsgError } from '@/utils/modal'

/** 队列状态导出参数：后端固定签名只接收 minutes，其余分页字段仅为满足导出工具的类型约束 */
interface MqMonitorExportQuery extends PageQuery {
  /** 统计窗口（分钟） */
  minutes: number
}

const { t } = useI18n()
const { exportExcel } = useDownload()

const statistic = ref<MqStatVo>({})
const statLoading = ref(false)
const queueStatus = ref<MqQueueStatusVo[]>([])
const queueLoading = ref(false)
const progressList = ref<MqProgressVo[]>([])
const progressLoading = ref(false)
const trendData = ref<MqTrendVo[]>([])
const trendLoading = ref(false)

/** 队列统计窗口（分钟）。AFormSelect 单选会回写字符串，所以类型放宽为 number | string */
const queueMinutes = ref<number | string>(5)
/** 趋势统计窗口（分钟） */
const trendMinutes = ref<number | string>(60)
/** 趋势管道（为空表示全部管道） */
const trendPipelineId = ref<string | number | undefined>(undefined)

const trendChartRef = ref<HTMLDivElement>()
let trendChart: ReturnType<typeof echarts.init> | null = null

/** 趋势管道下拉：直接复用队列状态里的启用管道，避免额外请求 */
const trendPipelineOptions = computed<Array<{ label: string; value: string }>>(() =>
  queueStatus.value.map((item) => ({
    label: item.pipelineName || String(item.pipelineId),
    value: String(item.pipelineId)
  }))
)

/** 今日失败率：失败 / (已消费 + 失败)，无样本时不给数字，避免显示 0% 误导 */
const failureRate = computed<{ value: string; unit: string }>(() => {
  const consumed = Number(statistic.value.consumedToday ?? 0)
  const failed = Number(statistic.value.failedToday ?? 0)
  const total = consumed + failed
  if (!total) {
    return { value: '—', unit: '' }
  }
  return { value: ((failed / total) * 100).toFixed(2), unit: '%' }
})

/** 统计卡：字段与 MqStatVo 一一对应 */
const statCards = computed(() => {
  const rate = failureRate.value
  return [
    {
      key: 'pending',
      label: '待消费总量',
      value: Number(statistic.value.pendingCount ?? 0),
      unit: '条',
      tone: 'primary',
      hint: '全部未终态消息（待消费 / 消费中 / 待重试）'
    },
    {
      key: 'consumedToday',
      label: '今日已消费',
      value: Number(statistic.value.consumedToday ?? 0),
      unit: '条',
      tone: 'success',
      hint: '今日 0 点起累计消费成功'
    },
    {
      key: 'failedToday',
      label: '今日最终失败',
      value: Number(statistic.value.failedToday ?? 0),
      unit: '条',
      tone: 'danger',
      hint: '重试已耗尽，需要人工重投或取消'
    },
    {
      key: 'avgConsumeMs',
      label: '平均消费耗时',
      value: Number(statistic.value.avgConsumeMs ?? 0),
      unit: '毫秒',
      tone: 'info',
      hint: '今日已消费消息的均值，无样本时为 0'
    },
    {
      key: 'blocked',
      label: '阻塞管道',
      value: Number(statistic.value.blockedPipelineCount ?? 0),
      unit: '个',
      tone: 'warning',
      hint: '窗口内零消费且有积压，通常意味着消费节点掉线'
    },
    {
      key: 'failureRate',
      label: '今日失败率',
      value: rate.value,
      unit: rate.unit,
      tone: 'danger',
      hint: '失败 / (已消费 + 失败)'
    }
  ]
})

/** 队列查询：分钟窗口上限 1440，超出后端会直接报错，这里不再重复校验 */
const getStatistics = async () => {
  statLoading.value = true
  const [err, data] = await getMqStatistics()
  statLoading.value = false
  if (err) {
    showMsgError(err.message)
    return
  }
  statistic.value = data ?? {}
}

const getQueueStatus = async () => {
  queueLoading.value = true
  const [err, data] = await listQueueStatus(Number(queueMinutes.value))
  queueLoading.value = false
  if (err) {
    showMsgError(err.message)
    return
  }
  queueStatus.value = data ?? []
}

const getProgress = async () => {
  progressLoading.value = true
  const [err, data] = await listProgress()
  progressLoading.value = false
  if (err) {
    showMsgError(err.message)
    return
  }
  progressList.value = data ?? []
}

/** 趋势查询后重绘图表：先等 v-show 容器出现再 init，避免拿到 0 宽容器 */
const getTrend = async () => {
  trendLoading.value = true
  const [err, data] = await getQueueTrend(trendPipelineId.value, Number(trendMinutes.value))
  trendLoading.value = false
  if (err) {
    showMsgError(err.message)
    return
  }
  trendData.value = data ?? []
  await nextTick()
  renderTrendChart()
}

/** 渲染双线趋势图（生产量 vs 消费量） */
const renderTrendChart = () => {
  if (!trendChartRef.value || !trendData.value.length) {
    return
  }
  if (!trendChart) {
    trendChart = echarts.init(trendChartRef.value)
  }
  const points = trendData.value
  const option: EChartsOption = {
    tooltip: { trigger: 'axis' },
    legend: { data: ['生产量', '消费量'], top: 0 },
    grid: { left: 56, right: 24, top: 40, bottom: 32 },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: points.map((point) => point.timePoint ?? '')
    },
    yAxis: { type: 'value', name: '条', minInterval: 1 },
    series: [
      {
        name: '生产量',
        type: 'line',
        smooth: true,
        showSymbol: false,
        itemStyle: { color: '#409eff' },
        areaStyle: { opacity: 0.08 },
        data: points.map((point) => Number(point.produceCount ?? 0))
      },
      {
        name: '消费量',
        type: 'line',
        smooth: true,
        showSymbol: false,
        itemStyle: { color: '#67c23a' },
        data: points.map((point) => Number(point.consumeCount ?? 0))
      }
    ]
  }
  trendChart.setOption(option, true)
  trendChart.resize()
}

/** 窗口缩放时自适应 */
const resizeTrendChart = () => {
  trendChart?.resize()
}

/** 预计追平分钟：后端 -1 表示窗口内没有消费，无法估算 */
const formatLagMinutes = (value?: number): string => {
  if (value === undefined || value === null || value < 0) {
    return '—'
  }
  return String(value)
}

/** 导出队列状态快照（分钟窗口参与导出，分页参数后端固定签名不参与查询） */
const handleExport = () => {
  const params: MqMonitorExportQuery = { pageNum: 1, pageSize: 10, minutes: Number(queueMinutes.value) }
  exportExcel<MqMonitorExportQuery>(t('消息队列状态'), MQ_MONITOR_EXPORT_URL, params)
}

onMounted(async () => {
  await Promise.all([getStatistics(), getQueueStatus(), getProgress()])
  await getTrend()
  window.addEventListener('resize', resizeTrendChart)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeTrendChart)
  trendChart?.dispose()
  trendChart = null
})
</script>

<style scoped lang="scss">
.mq-monitor-page {
  .mq-stat-row {
    margin-bottom: 12px;
  }

  .mq-stat-card {
    padding: 14px 16px;
    margin-bottom: 12px;
    background: var(--el-bg-color);
    border: 1px solid var(--el-border-color-lighter);
    border-left: 4px solid var(--el-color-primary);
    border-radius: 6px;

    &.is-success {
      border-left-color: var(--el-color-success);
    }

    &.is-danger {
      border-left-color: var(--el-color-danger);
    }

    &.is-warning {
      border-left-color: var(--el-color-warning);
    }

    &.is-info {
      border-left-color: var(--el-color-info);
    }

    &__label {
      font-size: 13px;
      color: var(--el-text-color-secondary);
    }

    &__value {
      margin: 6px 0 4px;
      font-size: 26px;
      font-weight: 600;
      line-height: 1.2;
      color: var(--el-text-color-primary);
    }

    &__unit {
      margin-left: 4px;
      font-size: 12px;
      font-weight: 400;
      color: var(--el-text-color-secondary);
    }

    &__hint {
      font-size: 12px;
      line-height: 1.5;
      color: var(--el-text-color-placeholder);
    }
  }

  .mq-section {
    margin-bottom: 12px;
  }

  .mq-card-header {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    align-items: center;
    justify-content: space-between;
  }

  .mq-card-title {
    font-size: 15px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  .mq-card-tip {
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .mq-card-actions {
    display: flex;
    gap: 8px;
    align-items: center;
  }

  .mq-trend-chart {
    width: 100%;
    height: 320px;
  }
}
</style>

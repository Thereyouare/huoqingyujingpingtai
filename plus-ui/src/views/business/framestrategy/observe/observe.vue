<!-- 抽帧运行观测：运行总览（指标卡+双线趋势+失败原因）/ 通道健康度 / 耗时分析，窗口 1/6/24/72 小时统一生效 -->
<template>
  <div class="app-container">
    <!-- 窗口选择：对三个页签同时生效 -->
    <el-card shadow="hover" class="mb-3">
      <div class="observe-toolbar">
        <span class="observe-title">{{ t('抽帧运行观测') }}</span>
        <el-radio-group v-model="hoursValue" @change="handleHoursChange">
          <el-radio-button v-for="item in frameObserveWindowOptions" :key="item.value" :value="item.value">
            {{ item.label }}
          </el-radio-button>
        </el-radio-group>
        <span class="observe-tip">{{ t('统计窗口对运行总览、通道健康度、耗时分析同时生效') }}</span>
        <el-button
          v-permi="['frame:frameObserve:export']"
          type="warning"
          plain
          icon="Download"
          class="ml-auto"
          :loading="downloading"
          @click="handleExport"
        >
          {{ t('导出') }}
        </el-button>
      </div>
    </el-card>

    <el-tabs v-model="activeTab" type="border-card">
      <!-- 一、运行总览 -->
      <el-tab-pane :label="t('运行总览')" name="overview">
        <div class="stat-grid mb-3">
          <el-card v-for="card in overviewCards" :key="card.key" shadow="hover" class="stat-card">
            <div class="stat-label">{{ card.label }}</div>
            <div class="stat-value" :class="`stat-${card.tone}`">{{ card.value }}</div>
            <div class="stat-tip">{{ card.tip }}</div>
          </el-card>
        </div>

        <el-card shadow="hover" class="mb-3">
          <template #header>
            <div class="card-header-row">
              <span class="card-title">{{ t('任务趋势：任务数 vs 失败数') }}</span>
              <el-radio-group v-model="trendType" @change="loadTrend">
                <el-radio-button value="hour">{{ t('按小时') }}</el-radio-button>
                <el-radio-button value="day">{{ t('按天') }}</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <ALineChart :data="trendSeries" :x-axis-data="trendLabels" :loading="trendLoading" :is-empty="!trendRows.length" height="18rem" />
        </el-card>

        <el-card shadow="hover">
          <template #header>
            <span class="card-title">{{ t('失败原因 Top10') }}</span>
          </template>
          <ABarChart v-if="failReasonRows.length" :data="failReasonCounts" :x-axis-data="failReasonLabels" :loading="failLoading" height="18rem" />
          <el-empty v-else :description="t('当前窗口内没有失败任务')" :image-size="80" />
          <!--
            明细表：图只看得出「哪个原因最多」，看不出「是取流失败还是算法失败」。
            调用类型来自执行端写的 b_frame_call_log，只有这一列能区分阶段。
          -->
          <el-table v-if="failReasonRows.length" :data="failReasonRows" class="mt-3" size="small" border>
            <el-table-column prop="callTypeName" :label="t('调用环节')" width="130">
              <template #default="{ row }">
                <el-tag v-if="row.callTypeName" type="info" size="small">{{ row.callTypeName }}</el-tag>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column prop="reason" :label="t('失败原因')" min-width="200" show-overflow-tooltip />
            <el-table-column prop="count" :label="t('次数')" width="90" align="right" />
            <el-table-column :label="t('占比')" width="90" align="right">
              <template #default="{ row }">{{ failReasonRatio(row.count) }}</template>
            </el-table-column>
            <el-table-column prop="lastError" :label="t('最近一次错误')" min-width="240" show-overflow-tooltip>
              <template #default="{ row }">{{ row.lastError || '-' }}</template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>

      <!-- 二、通道健康度 -->
      <el-tab-pane :label="t('通道健康度')" name="health">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header-row">
              <span class="card-title">{{ t('通道健康度') }}</span>
              <span class="card-tip">{{ t('后端已按异常优先排序，异常通道排在前面') }}</span>
            </div>
          </template>
          <el-table v-loading="healthLoading" :data="healthRows" :height="tableHeight" :row-class-name="healthRowClassName" stripe>
            <el-table-column :label="t('设备编码')" prop="deviceCode" align="center" min-width="140" show-overflow-tooltip />
            <el-table-column :label="t('设备名称')" prop="deviceName" align="center" min-width="140" show-overflow-tooltip />
            <el-table-column :label="t('所属分组')" prop="groupNames" align="center" min-width="130" show-overflow-tooltip />
            <el-table-column :label="t('生效策略')" prop="strategyName" align="center" min-width="150" show-overflow-tooltip />
            <el-table-column :label="t('运行状态')" align="center" width="110">
              <template #default="{ row }">
                <DictTag :options="frameRunStatusOptions" :value="String(row.runStatus ?? '')" />
              </template>
            </el-table-column>
            <el-table-column :label="t('成功率')" align="center" width="100">
              <template #default="{ row }">
                <span>{{ formatPercent(row.successRate) }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('平均取流耗时')" align="center" width="130">
              <template #default="{ row }">
                <span>{{ formatMs(row.avgGrabCostMs) }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('失败次数')" prop="failCount" align="center" width="100">
              <template #default="{ row }">
                <span>{{ row.failCount ?? 0 }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('最近抽帧时间')" prop="lastGrabTime" align="center" width="170">
              <template #default="{ row }">
                <span>{{ row.lastGrabTime || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('健康度')" align="center" width="120">
              <template #default="{ row }">
                <el-tooltip :content="row.mainFailReason || row.pauseReason || row.healthStatusName || '-'" placement="top">
                  <DictTag :options="frameHealthStatusOptions" :value="String(row.healthStatus ?? '')" />
                </el-tooltip>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>

      <!-- 三、耗时分析 -->
      <el-tab-pane :label="t('耗时分析')" name="cost">
        <el-card shadow="hover">
          <template #header>
            <span class="card-title">{{ t('阶段耗时分析') }}</span>
          </template>
          <el-alert type="info" :closable="false" show-icon class="mb-3" :title="stageConclusion" />
          <el-table v-loading="stageLoading" :data="stageRows" border stripe>
            <el-table-column :label="t('阶段')" align="center" min-width="140">
              <template #default="{ row }">
                <span>{{ row.stageName || stageNameOf(row.stage) }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('平均耗时')" align="center" min-width="120">
              <template #default="{ row }">
                <span>{{ formatMs(row.avgMs) }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('P95 耗时')" align="center" min-width="130">
              <template #default="{ row }">
                <span :class="{ 'sample-not-enough': row.sampleEnough === false }">
                  {{ row.sampleEnough === false ? t('样本不足') : formatMs(row.p95Ms) }}
                </span>
              </template>
            </el-table-column>
            <el-table-column :label="t('最大耗时')" align="center" min-width="120">
              <template #default="{ row }">
                <span>{{ formatMs(row.maxMs) }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('样本数')" align="center" min-width="110">
              <template #default="{ row }">
                <span>{{ row.sampleCount ?? 0 }}</span>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts" name="FrameObserve">
import {
  EXPORT_OBSERVE_URL,
  getObserve,
  getTrend,
  listChannelHealth,
  listFailReasonStats,
  listStageCost
} from '@/api/business/framestrategy/observe/observeApi'
import type {
  FrameChannelHealthVo,
  FrameFailReasonStatVo,
  FrameObserveVo,
  FrameStageCostVo,
  FrameTrendVo
} from '@/api/business/framestrategy/observe/observeTypes'
import { frameHealthStatusOptions, frameObserveWindowOptions, frameStageOptions } from '@/api/business/framestrategy/observe/observeTypes'
import { frameRunStatusOptions } from '@/api/business/framestrategy/strategy/strategyTypes'

const { t } = useI18n()

// 表格高度（通道健康度使用）
const { tableHeight } = useTableHeight()
// 导出能力
const { exportExcel, downloading } = useDownload()

/** 当前页签 */
const activeTab = ref('overview')
/** 统计窗口（小时，按字符串存便于单选组绑定） */
const hoursValue = ref('24')
/** 趋势粒度：hour 按小时 / day 按天 */
const trendType = ref('hour')

const observeLoading = ref(false)
const trendLoading = ref(false)
const healthLoading = ref(false)
const stageLoading = ref(false)
const failLoading = ref(false)

/** 运行总览 */
const observeData = ref<FrameObserveVo>({})
/** 趋势点 */
const trendRows = ref<FrameTrendVo[]>([])
/** 通道健康度（后端已排序，前端不再排序） */
const healthRows = ref<FrameChannelHealthVo[]>([])
/** 阶段耗时 */
const stageRows = ref<FrameStageCostVo[]>([])
/** 失败原因 */
const failReasonRows = ref<FrameFailReasonStatVo[]>([])

/** 当前小时数 */
const hours = computed(() => Number(hoursValue.value) || 24)

/** 百分比展示 */
const formatPercent = (value?: number): string => (value === undefined || value === null ? '-' : `${value}%`)

/** 毫秒展示 */
const formatMs = (value?: number): string => (value === undefined || value === null ? '-' : `${value} ms`)

/** 阶段名称兜底（后端未返回 stageName 时按枚举翻译） */
const stageNameOf = (stage?: string): string => {
  const hit = frameStageOptions.find((item) => item.value === stage)
  return hit ? hit.label : '-'
}

/** 6 张指标卡：任务总数/成功/失败/跳过/成功率/平均接口耗时 */
const overviewCards = computed(() => {
  const data = observeData.value
  return [
    { key: 'taskCount', label: '任务总数', value: data.taskCount ?? 0, tip: '窗口内生成的抽帧任务', tone: 'primary' },
    { key: 'doneCount', label: '成功', value: data.doneCount ?? 0, tip: '已完成的任务数', tone: 'success' },
    { key: 'failCount', label: '失败', value: data.failCount ?? 0, tip: `失败率告警阈值 ${data.failRateThreshold ?? '-'}%`, tone: 'danger' },
    { key: 'skipCount', label: '跳过', value: data.skipCount ?? 0, tip: '未命中策略/非生效时段等', tone: 'info' },
    { key: 'successRate', label: '成功率', value: formatPercent(data.successRate), tip: `失败率 ${formatPercent(data.failRate)}`, tone: 'success' },
    {
      key: 'avgApiCostMs',
      label: '平均接口耗时',
      // 样本为 0 时后端返回 null，这里显示「—」而不是 0 ms，避免读成「接口瞬间返回」
      value: data.avgApiCostMs === null || data.avgApiCostMs === undefined ? '—' : `${data.avgApiCostMs} ms`,
      tip: `执行端上报的取地址到算法返回总耗时，样本 ${data.apiSampleCount ?? 0} 次`,
      tone: 'warning'
    }
  ]
})

/** 趋势 X 轴标签 */
const trendLabels = computed(() => trendRows.value.map((row) => row.label || ''))

/** 趋势双线：任务数 vs 失败数 */
const trendSeries = computed(() => [
  { name: t('任务数'), data: trendRows.value.map((row) => row.taskCount ?? 0) },
  { name: t('失败数'), data: trendRows.value.map((row) => row.failCount ?? 0) }
])

/** 失败原因标签（过长截断，完整文案见表格/提示） */
const failReasonLabels = computed(() =>
  failReasonRows.value.map((row) => {
    const text = row.reason || '-'
    return text.length > 8 ? `${text.slice(0, 8)}…` : text
  })
)

/** 失败原因次数 */
const failReasonCounts = computed(() => failReasonRows.value.map((row) => row.count ?? 0))

/** 失败总数：明细行求和，占比用它做分母 */
const failReasonTotal = computed(() => failReasonRows.value.reduce((sum, row) => sum + (row.count ?? 0), 0))

/** 单条原因占比（分母为 0 时返回 '-'，避免出现 NaN%） */
const failReasonRatio = (count?: number): string => {
  const total = failReasonTotal.value
  if (!total || count === undefined || count === null) return '-'
  return `${Math.round((count / total) * 100)}%`
}

/** 耗时分析结论文案 */
const stageConclusion = computed(() => {
  if (!stageRows.value.length) return '当前窗口内暂无阶段耗时样本'
  const sorted = [...stageRows.value].sort((a, b) => (b.avgMs ?? 0) - (a.avgMs ?? 0))
  const top = sorted[0]
  const total = stageRows.value.reduce((sum, row) => sum + (row.avgMs ?? 0), 0)
  const ratio = total > 0 ? Math.round(((top.avgMs ?? 0) / total) * 100) : 0
  const abnormal = healthRows.value.filter((row) => row.healthStatus === '3')
  const abnormalNames = abnormal
    .slice(0, 3)
    .map((row) => row.deviceName || row.deviceCode || '')
    .filter(Boolean)
    .join('、')
  const abnormalText = abnormal.length
    ? `异常设备集中在 ${abnormal.length} 台${abnormalNames ? `（${abnormalNames}${abnormal.length > 3 ? ' 等' : ''}）` : ''}`
    : '暂无异常设备'
  return `${top.stageName || stageNameOf(top.stage)}耗时占大头（平均 ${formatMs(top.avgMs)}，占全链路 ${ratio}%），${abnormalText}`
})

/** 健康度行样式：异常/亚健康整行浅色标记 */
const healthRowClassName = ({ row }: { row: FrameChannelHealthVo }): string => {
  if (row.healthStatus === '3') return 'health-bad-row'
  if (row.healthStatus === '2') return 'health-warn-row'
  return ''
}

/** 加载运行总览 */
const loadObserve = async () => {
  observeLoading.value = true
  const [err, data] = await getObserve(hours.value)
  if (!err && data) {
    observeData.value = data
  }
  observeLoading.value = false
}

/** 加载趋势 */
const loadTrend = async () => {
  trendLoading.value = true
  const [err, data] = await getTrend(hours.value, trendType.value)
  if (!err && data) {
    trendRows.value = data
  }
  trendLoading.value = false
}

/** 加载通道健康度 */
const loadHealth = async () => {
  healthLoading.value = true
  const [err, data] = await listChannelHealth(hours.value)
  if (!err && data) {
    healthRows.value = data
  }
  healthLoading.value = false
}

/** 加载阶段耗时 */
const loadStage = async () => {
  stageLoading.value = true
  const [err, data] = await listStageCost(hours.value)
  if (!err && data) {
    stageRows.value = data
  }
  stageLoading.value = false
}

/** 加载失败原因 */
const loadFailReasons = async () => {
  failLoading.value = true
  const [err, data] = await listFailReasonStats(hours.value)
  if (!err && data) {
    failReasonRows.value = data
  }
  failLoading.value = false
}

/** 刷新全部页签数据 */
const reloadAll = async () => {
  await Promise.all([loadObserve(), loadTrend(), loadHealth(), loadStage(), loadFailReasons()])
}

/** 切换统计窗口 */
const handleHoursChange = () => {
  reloadAll()
}

/** 导出观测数据 */
const handleExport = () => {
  // 后端按查询参数 hours 取窗口，exportExcel 只发请求体，所以导出统一走默认 24 小时窗口
  exportExcel(t('抽帧运行观测'), EXPORT_OBSERVE_URL, {})
}

/** 切换页签时按需刷新（数据量小，直接全量刷新） */
watch(activeTab, () => {
  reloadAll()
})

/** 初始化 */
onMounted(() => {
  reloadAll()
})

/** 页签缓存唤醒时刷新 */
onActivated(() => {
  reloadAll()
})
</script>

<style scoped lang="scss">
.observe-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.75rem;
}

.observe-title {
  font-size: 0.9375rem;
  font-weight: 700;
}

.observe-tip {
  font-size: 0.75rem;
  color: var(--el-text-color-secondary);
}

.card-header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-title {
  font-size: 0.875rem;
  font-weight: 700;
}

.card-tip {
  font-size: 0.75rem;
  color: var(--el-text-color-secondary);
}

/* 6 张指标卡等宽排布 */
.stat-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 0.75rem;
}

.stat-label {
  font-size: 0.8125rem;
  color: var(--el-text-color-secondary);
}

.stat-value {
  margin: 0.25rem 0;
  font-size: 1.375rem;
  font-weight: 700;
  line-height: 1.2;
}

.stat-primary {
  color: var(--el-color-primary);
}

.stat-success {
  color: var(--el-color-success);
}

.stat-warning {
  color: var(--el-color-warning);
}

.stat-danger {
  color: var(--el-color-danger);
}

.stat-info {
  color: var(--el-text-color-regular);
}

.stat-tip {
  font-size: 0.75rem;
  color: var(--el-text-color-placeholder);
}

.sample-not-enough {
  color: var(--el-text-color-placeholder);
}

:deep(.el-table .health-bad-row td.el-table__cell) {
  background-color: #fef0f0 !important;
}

:deep(.el-table .health-warn-row td.el-table__cell) {
  background-color: #fdf6ec !important;
}
</style>

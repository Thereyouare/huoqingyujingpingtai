<!-- 接口状态监控（FR-10.2）：按类型聚合统计 + 健康看板 + 近7天趋势（点击看板行切换类型） -->
<template>
  <div>
    <!-- 健康看板：按类型聚合（近7天） -->
    <el-card shadow="hover" class="mb-3">
      <template #header>
        <div class="flex items-center justify-between">
          <span class="font-bold">{{ t('接口健康看板') }}<span class="ml-2 text-xs font-normal text-gray-400">{{ t('统计窗口：近7天，连续失败≥3次判定异常') }}</span></span>
          <el-button size="small" icon="Refresh" :loading="loading" @click="loadAll">{{ t('刷新') }}</el-button>
        </div>
      </template>
      <el-table
        v-loading="loading"
        :data="monitorRows"
        height="16rem"
        stripe
        highlight-current-row
        :row-class-name="healthRowClass"
        @row-click="handleRowClick"
      >
        <el-table-column :label="t('日志类型')" prop="logType" align="center" width="130">
          <template #default="{ row }">
            <DictTag :options="logTypeOptions" :value="row.logType" />
          </template>
        </el-table-column>
        <el-table-column :label="t('健康状态')" prop="healthStatus" align="center" width="100">
          <template #default="{ row }">
            <DictTag :options="healthStatusOptions" :value="row.healthStatus" :show-value="false" />
          </template>
        </el-table-column>
        <el-table-column :label="t('调用次数')" prop="total" align="center" width="100">
          <template #default="{ row }">{{ row.total ?? 0 }}</template>
        </el-table-column>
        <el-table-column :label="t('成功次数')" prop="successCount" align="center" width="100">
          <template #default="{ row }">{{ row.successCount ?? 0 }}</template>
        </el-table-column>
        <el-table-column :label="t('失败次数')" align="center" width="100">
          <template #default="{ row }">
            <span :class="failCount(row) > 0 ? 'text-red-500 font-bold' : ''">{{ failCount(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('成功率(%)')" align="center" width="100">
          <template #default="{ row }">{{ successRate(row) }}</template>
        </el-table-column>
        <el-table-column :label="t('平均耗时(ms)')" prop="avgCostMs" align="center" width="110">
          <template #default="{ row }">{{ row.avgCostMs != null ? Math.round(row.avgCostMs) : '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('连续失败')" align="center" width="90">
          <template #default="{ row }">
            <span :class="(row.consecutiveFails ?? 0) >= 3 ? 'text-red-500 font-bold' : ''">{{ row.consecutiveFails ?? 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('最近调用时间')" prop="lastCallTime" align="center" width="165">
          <template #default="{ row }">{{ row.lastCallTime || '-' }}</template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 选中类型的近7天趋势（次数 + 成功率） -->
    <el-row :gutter="12">
      <el-col :xs="24" :md="12">
        <el-card shadow="hover">
          <template #header>
            <span class="font-bold">{{ t('近7天调用次数') }}<span class="ml-2 text-xs font-normal text-gray-400">{{ selectedLabel }}</span></span>
          </template>
          <ABarChart :data="trendVolumeSeries" :x-axis-data="trendXAxis" :show-legend="false" height="16rem" />
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card shadow="hover">
          <template #header>
            <span class="font-bold">{{ t('近7天成功率(%)') }}<span class="ml-2 text-xs font-normal text-gray-400">{{ selectedLabel }}</span></span>
          </template>
          <ALineChart :data="trendQualitySeries" :x-axis-data="trendXAxis" :show-legend="false" height="16rem" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts" name="IntegrationStatusMonitor">
import { getIntegrationMonitor, getIntegrationTrend } from '@/api/business/integrationlog/integrationLogApi'
import type { IntegrationTrendVo, IntegrationTypeStatVo } from '@/api/business/integrationlog/integrationLogTypes'
import { logTypeOptions, healthStatusOptions } from '@/api/business/integrationlog/integrationLogTypes'

const { t } = useI18n()

const loading = ref(false)
const monitorRows = ref<IntegrationTypeStatVo[]>([])
const trendData = ref<IntegrationTrendVo[]>([])
/** 当前选中的趋势类型（默认第一个类型） */
const selectedType = ref<string>(logTypeOptions[0]?.value || '')

/** 失败次数 */
const failCount = (row: IntegrationTypeStatVo) => (row.total ?? 0) - (row.successCount ?? 0)

/** 成功率（百分数保留2位小数） */
const successRate = (row: IntegrationTypeStatVo) => {
  const total = row.total ?? 0
  if (total <= 0) return '-'
  return Math.round(((row.successCount ?? 0) * 10000) / total) / 100
}

/** 选中类型的中文名 */
const selectedLabel = computed(() => {
  const opt = logTypeOptions.find((o) => o.value === selectedType.value)
  return opt ? t(opt.label) : ''
})

/** 连续失败达到阈值或状态异常的行红色高亮（FR-10.2） */
const healthRowClass = ({ row }: { row: IntegrationTypeStatVo }) => {
  return row.healthStatus === 'abnormal' || (row.consecutiveFails ?? 0) >= 3 ? 'bg-red-50' : ''
}

/** 选中类型的趋势行（按类型过滤后按日期升序） */
const selectedTrend = computed(() => trendData.value.filter((p) => p.logType === selectedType.value))

/** X轴：MM-dd */
const trendXAxis = computed(() => selectedTrend.value.map((p) => p.period.slice(5, 10)))

/** 调用次数系列 */
const trendVolumeSeries = computed(() => [{ name: t('调用次数'), data: selectedTrend.value.map((p) => p.total) }])

/** 成功率系列 */
const trendQualitySeries = computed(() => [
  {
    name: t('成功率(%)'),
    data: selectedTrend.value.map((p) => (p.total > 0 ? Math.round((p.successCount * 10000) / p.total) / 100 : (null as any)))
  }
])

/** 点击健康看板行切换趋势类型 */
const handleRowClick = (row: IntegrationTypeStatVo) => {
  selectedType.value = row.logType
}

const loadMonitor = async () => {
  const [err, data] = await getIntegrationMonitor()
  if (!err && data) {
    monitorRows.value = data
    // 选中类型若不存在（如首次进入），回退到第一个类型
    if (!monitorRows.value.some((r) => r.logType === selectedType.value)) {
      selectedType.value = monitorRows.value[0]?.logType || ''
    }
  }
}

const loadTrend = async () => {
  const [err, data] = await getIntegrationTrend(7)
  if (!err && data) trendData.value = data
}

const loadAll = () => {
  loading.value = true
  Promise.all([loadMonitor(), loadTrend()]).finally(() => {
    loading.value = false
  })
}

onMounted(() => {
  loadAll()
})
</script>

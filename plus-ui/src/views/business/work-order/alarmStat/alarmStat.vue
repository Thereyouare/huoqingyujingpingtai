<!-- 告警统计 -->
<template>
  <div>
    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2" align="middle">
          <el-col :span="1.5">
            <el-segmented v-model="days" :options="dayOptions" @change="loadAll" />
          </el-col>
          <el-col :span="12.5">
            <el-alert type="info" :closable="false" show-icon>
              <template #title>
                统计口径：闭环率 = 已闭环 ÷ 已复核，误报率 = 误报 ÷ 已复核；
                分母不含待复核与已派单，它们还没有结论，算进去会把口径整体拉低。
              </template>
            </el-alert>
          </el-col>
          <el-col :span="1.5" class="ml-auto">
            <el-button v-permi="['workorder:alarmStat:export']" type="warning" plain icon="Download" @click="handleExport">
              {{ t('导出') }}
            </el-button>
          </el-col>
        </el-row>
      </template>

      <!-- 总体指标卡 -->
      <el-row :gutter="12" v-loading="overallLoading" class="stat-cards">
        <el-col :span="4">
          <div class="stat-card">
            <div class="stat-card-label">{{ t('告警总数') }}</div>
            <div class="stat-card-value">{{ overall.alarmCount ?? 0 }}</div>
          </div>
        </el-col>
        <el-col :span="4">
          <div class="stat-card stat-card--warning">
            <div class="stat-card-label">{{ t('待复核') }}</div>
            <div class="stat-card-value">{{ overall.pendingCount ?? 0 }}</div>
          </div>
        </el-col>
        <el-col :span="4">
          <div class="stat-card">
            <div class="stat-card-label">{{ t('已派单') }}</div>
            <div class="stat-card-value">{{ overall.dispatchedCount ?? 0 }}</div>
          </div>
        </el-col>
        <el-col :span="4">
          <div class="stat-card stat-card--success">
            <div class="stat-card-label">{{ t('已复核') }}</div>
            <div class="stat-card-value">{{ overall.reviewedCount ?? 0 }}</div>
          </div>
        </el-col>
        <el-col :span="4">
          <div class="stat-card stat-card--success">
            <div class="stat-card-label">{{ t('闭环率') }}</div>
            <div class="stat-card-value">{{ formatRate(overall.closeRate) }}</div>
          </div>
        </el-col>
        <el-col :span="4">
          <div class="stat-card stat-card--danger">
            <div class="stat-card-label">{{ t('误报率') }}</div>
            <div class="stat-card-value">{{ formatRate(overall.falseRate) }}</div>
          </div>
        </el-col>
      </el-row>

      <!-- 平均耗时段 -->
      <el-descriptions :column="2" border class="mt-3">
        <el-descriptions-item :label="t('平均复核时长')">
          {{ formatMinutes(overall.avgReviewMinutes) }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('平均处置时长')">
          {{ formatMinutes(overall.avgDisposalMinutes) }}
        </el-descriptions-item>
      </el-descriptions>
    </el-card>

    <!-- 按设备分组统计 -->
    <el-card shadow="hover" class="mt-3">
      <template #header>
        <div class="flex items-center justify-between">
          <span class="font-bold">{{ t('按设备分组统计') }}</span>
          <el-tag type="info" effect="plain">{{ t('最近') }} {{ days }} {{ t('天') }}</el-tag>
        </div>
      </template>

      <el-alert v-if="ungroupedCount > 0" type="warning" :closable="false" show-icon class="mb-3">
        <template #title>
          {{ t('有') }} {{ ungroupedCount }} {{ t('条告警的设备未归属任何设备分组，无法按分组统计；请先到「设备管理 > 设备分组」补齐归属') }}
        </template>
      </el-alert>

      <el-table v-loading="groupLoading" :data="groupRows" stripe border show-summary :summary-method="getSummary">
        <el-table-column :label="t('设备分组')" prop="groupName" align="center" min-width="140" />
        <el-table-column :label="t('分组负责人')" prop="ownerNames" align="center" min-width="120">
          <template #default="{ row }">
            <span v-if="row.ownerNames">{{ row.ownerNames }}</span>
            <el-tag v-else type="danger" effect="plain" size="small">{{ t('未配置') }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('设备数')" prop="deviceCount" align="center" width="90" />
        <el-table-column :label="t('告警数')" prop="alarmCount" align="center" width="90" sortable />
        <el-table-column :label="t('待复核')" prop="pendingCount" align="center" width="90" />
        <el-table-column :label="t('已派单')" prop="dispatchedCount" align="center" width="90" />
        <el-table-column :label="t('已复核')" prop="reviewedCount" align="center" width="90" />
        <el-table-column :label="t('已闭环')" prop="closedCount" align="center" width="90" />
        <el-table-column :label="t('误报')" prop="falseCount" align="center" width="90" />
        <el-table-column :label="t('闭环率')" align="center" width="100" sortable prop="closeRate">
          <template #default="{ row }">
            <span v-if="row.reviewedCount > 0">{{ formatRate(row.closeRate) }}</span>
            <span v-else class="text-gray-400">—</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('误报率')" align="center" width="100" sortable prop="falseRate">
          <template #default="{ row }">
            <span v-if="row.reviewedCount > 0">{{ formatRate(row.falseRate) }}</span>
            <span v-else class="text-gray-400">—</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 告警趋势 -->
    <el-card shadow="hover" class="mt-3">
      <template #header>
        <span class="font-bold">{{ t('告警趋势') }}</span>
      </template>
      <el-table v-loading="trendLoading" :data="trendRows" stripe border max-height="360">
        <el-table-column :label="t('日期')" prop="statDate" align="center" width="140" />
        <el-table-column :label="t('告警数')" prop="alarmCount" align="center" />
        <el-table-column :label="t('已闭环')" prop="closedCount" align="center" />
        <el-table-column :label="t('误报')" prop="falseCount" align="center" />
        <el-table-column :label="t('当日已复核')" align="center">
          <template #default="{ row }">
            {{ (row.closedCount || 0) + (row.falseCount || 0) }}
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts" name="AlarmStat">
import { getGroupStatistics, getOverallStatistics, getAlarmTrend, EXPORT_GROUP_STATISTICS_URL } from '@/api/business/work-order/alarmStat/alarmStatApi'
import type { AlarmGroupStatisticsVo, AlarmOverallStatisticsVo, AlarmStatQuery, AlarmTrendVo } from '@/api/business/work-order/alarmStat/alarmStatTypes'

const { t } = useI18n()

/** 统计区间天数选项 */
const dayOptions = [
  { label: t('近7天'), value: 7 },
  { label: t('近30天'), value: 30 },
  { label: t('近90天'), value: 90 }
]

/** 当前统计区间天数，默认 30 天（与后端 DEFAULT_DAYS 保持一致） */
const days = ref<number>(30)

/** 总体统计 */
const overall = ref<AlarmOverallStatisticsVo>({} as AlarmOverallStatisticsVo)
const overallLoading = ref(false)

/** 分组统计行 */
const groupRows = ref<AlarmGroupStatisticsVo[]>([])
const groupLoading = ref(false)

/** 趋势数据 */
const trendRows = ref<AlarmTrendVo[]>([])
const trendLoading = ref(false)

/** 未归属分组的告警条数（只用于提示，不作为一个分组展示） */
const ungroupedCount = computed(() => {
  const row = groupRows.value.find((item) => item.excluded)
  return row ? row.alarmCount || 0 : 0
})

/** 比率格式化：后端给的是百分比数字，保留两位小数直接加 % */
const formatRate = (rate?: number) => {
  if (rate == null) return '—'
  return `${Number(rate).toFixed(2)}%`
}

/** 分钟转「X小时Y分钟」，便于阅读 */
const formatMinutes = (minutes?: number) => {
  if (minutes == null || Number.isNaN(minutes)) return '—'
  const total = Math.round(Number(minutes))
  if (total < 60) return `${total} ${t('分钟')}`
  const hour = Math.floor(total / 60)
  const rest = total % 60
  return rest === 0 ? `${hour} ${t('小时')}` : `${hour} ${t('小时')} ${rest} ${t('分钟')}`
}

/**
 * 表格合计行
 * <p>
 * 比率不能直接求和，必须用合计后的分子分母重新算，
 * 否则「各组闭环率相加」会得出远超 100% 的数字。
 */
const getSummary = ({ columns }: { columns: any[] }) => {
  const sums: string[] = []
  const countFields = ['deviceCount', 'alarmCount', 'pendingCount', 'dispatchedCount', 'reviewedCount', 'closedCount', 'falseCount']
  const sumOf = (field: string) => groupRows.value.reduce((acc, row: any) => acc + (Number(row[field]) || 0), 0)

  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = t('合计')
      return
    }
    const prop = column.property as string
    if (countFields.includes(prop)) {
      sums[index] = String(sumOf(prop))
      return
    }
    if (prop === 'closeRate' || prop === 'falseRate') {
      const reviewed = sumOf('reviewedCount')
      if (reviewed === 0) {
        sums[index] = '—'
        return
      }
      const numerator = prop === 'closeRate' ? sumOf('closedCount') : sumOf('falseCount')
      sums[index] = `${((numerator * 100) / reviewed).toFixed(2)}%`
      return
    }
    sums[index] = ''
  })
  return sums
}

/** 加载总体统计 */
const loadOverall = async () => {
  overallLoading.value = true
  const [err, data] = await getOverallStatistics(days.value)
  if (!err && data) {
    overall.value = data
  }
  overallLoading.value = false
}

/** 加载分组统计 */
const loadGroups = async () => {
  groupLoading.value = true
  const [err, data] = await getGroupStatistics(days.value)
  if (!err) {
    // 真实分组排前面，「未归属分组」汇总行放最后，避免混在分组里被误读
    const rows = data || []
    const real = rows.filter((row) => !row.excluded)
    const ungrouped = rows.filter((row) => row.excluded)
    groupRows.value = [...real, ...ungrouped]
  }
  groupLoading.value = false
}

/** 加载趋势 */
const loadTrend = async () => {
  trendLoading.value = true
  const [err, data] = await getAlarmTrend(days.value)
  if (!err) {
    trendRows.value = data || []
  }
  trendLoading.value = false
}

/** 一次性加载全部数据（三个接口互不依赖，并行请求） */
const loadAll = async () => {
  await Promise.all([loadOverall(), loadGroups(), loadTrend()])
}

/** 导出分组统计 */
const handleExport = () => {
  // exportExcel 的入参是 PageQuery 的子类型，用显式查询对象传参，
  // 直接写字面量会因为 days 不属于 PageQuery 而触发多余属性检查
  const exportQuery: AlarmStatQuery = { days: days.value }
  useDownload().exportExcel(t('告警统计'), EXPORT_GROUP_STATISTICS_URL, exportQuery)
}

// =========== 生命周期 ===========
onMounted(() => {
  loadAll()
})
onActivated(() => {
  loadAll()
})
</script>

<style scoped>
.stat-cards {
  margin-bottom: 4px;
}

.stat-card {
  border-radius: 6px;
  padding: 12px 16px;
  background: var(--el-fill-color-light);
  border-left: 4px solid var(--el-border-color-dark);
}

.stat-card--warning {
  border-left-color: var(--el-color-warning);
}

.stat-card--success {
  border-left-color: var(--el-color-success);
}

.stat-card--danger {
  border-left-color: var(--el-color-danger);
}

.stat-card-label {
  font-size: 13px;
  color: var(--el-text-color-secondary);
  margin-bottom: 6px;
}

.stat-card-value {
  font-size: 22px;
  font-weight: 700;
  color: var(--el-text-color-primary);
}
</style>

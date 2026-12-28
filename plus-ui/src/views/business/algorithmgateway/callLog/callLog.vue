<!-- 算法网关 - 算法调用记录（系统写入，页面只读；失败原因 4 类） -->
<template>
  <div>
    <!-- 调用记录查询栏（调用编号 / 设备编号 / 算法 / 是否成功 / 失败原因 / 时间） -->
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="调用编号" v-model="queryParams.callNo" prop="callNo" @input="handleQuery"></AFormInput>
      <AFormInput label="设备编号" v-model="queryParams.deviceCode" prop="deviceCode" @input="handleQuery"></AFormInput>
      <AFormSelect label="算法名称" v-model="queryParams.algoName" prop="algoName" :options="algoSelectOptions" @change="handleQuery"></AFormSelect>
      <AFormSelect label="调用结果" v-model="queryParams.success" prop="success" :options="sys_boolean_flag" @change="handleQuery"></AFormSelect>
      <AFormSelect
        label="失败原因"
        v-model="queryParams.failReason"
        prop="failReason"
        :options="failReasonOptions"
        @change="handleQuery"
      ></AFormSelect>
      <AFormDate v-model="dateRangeCreateTime" prop="createTime" type="daterange" label="调用时间" @change="handleQuery"></AFormDate>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5" v-permi="['fire:aiCallLog:export']">
            <el-button type="warning" plain icon="Download" @click="handleExport">{{ t('导出') }}</el-button>
          </el-col>
          <TableToolbar
            v-model:showSearch="showSearch"
            @reset-query="resetQuery"
            @query-table="getList"
            :table-columns="detailFields"
            :table-data="callLogList"
          ></TableToolbar>
        </el-row>

        <!-- 统计卡（默认近 24 小时，可切到 7 天/30 天；口径为全量，不随下方列表筛选变化） -->
        <el-row v-if="statistics" :gutter="10" class="stat-row">
          <el-col :span="6"><el-statistic :title="t('总调用')" :value="statistics.totalCount" /></el-col>
          <el-col :span="6"><el-statistic :title="t('成功率(%)')" :value="statistics.successRate" /></el-col>
          <el-col :span="6"><el-statistic :title="t('平均耗时(ms)')" :value="statistics.avgCostTime" /></el-col>
          <el-col :span="6"><el-statistic :title="t('失败次数')" :value="statistics.failCount" /></el-col>
        </el-row>
        <!-- 窗口切换单独一行：近 24 小时跨天就会归零，只写死 24 小时会被当成统计错误 -->
        <el-radio-group v-if="statistics" v-model="statHours" size="small" class="mt-2" @change="loadStatistics">
          <el-radio-button :value="24">{{ t('近24小时') }}</el-radio-button>
          <el-radio-button :value="168">{{ t('近7天') }}</el-radio-button>
          <el-radio-button :value="720">{{ t('近30天') }}</el-radio-button>
        </el-radio-group>

        <!-- 失败原因分布（超时 / 服务不可达 / 返回格式异常 / 其他异常） -->
        <el-row v-if="failReasons.length" :gutter="10" class="mt-2">
          <el-col :span="24">
            <div class="fail-reason-bar">
              <span class="fail-title">{{ t('失败原因分布') }}（{{ statWindowLabel }}）</span>
              <span v-for="item in failReasons" :key="item.failReason" class="fail-item">
                <DictTag :options="failReasonOptions" :value="item.failReason" />
                <span class="fail-count">{{ item.count }} ({{ item.ratio }}%)</span>
              </span>
            </div>
          </el-col>
        </el-row>
      </template>

      <!-- 调用明细表格（共 N 条） -->
      <div class="mb-2 text-xs text-gray-400">{{ t('调用明细') }} · {{ t('共') }} {{ total }} {{ t('条') }}</div>
      <el-table ref="callLogTableRef" v-loading="isLoading" :data="callLogList" :height="tableHeight" stripe>
        <el-table-column :label="t('callNo', '调用编号')" prop="callNo" align="center" width="150" show-overflow-tooltip />
        <el-table-column :label="t('deviceCode', '设备编号')" prop="deviceCode" align="center" width="130" show-overflow-tooltip>
          <template #default="{ row }">{{ row.deviceCode || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('algoName', '算法')" align="center" min-width="150" show-overflow-tooltip>
          <template #default="{ row }"
            >{{ row.algoName || '-' }}<span v-if="row.algoVersion" class="text-xs text-gray-400"> v{{ row.algoVersion }}</span></template
          >
        </el-table-column>
        <el-table-column :label="t('success', '结果')" prop="success" align="center" width="80">
          <template #default="{ row }">
            <DictTag :options="sys_boolean_flag" :value="row.success" />
          </template>
        </el-table-column>
        <el-table-column :label="t('failReason', '失败原因')" align="center" width="120">
          <template #default="{ row }">
            <DictTag v-if="row.failReason" :options="failReasonOptions" :value="row.failReason" />
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('hasAlarmAndType', '识别结论')" align="center" min-width="140">
          <template #default="{ row }">
            <span v-if="row.success === '1'">
              {{ row.hasAlarm === '1' ? row.alarmType || t('有告警') : t('无告警') }}
            </span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <!-- 置信度单独成列：置信度是判断「这条识别结论可不可信」的主要依据，混在识别结论里看不清 -->
        <el-table-column :label="t('confidence', '置信度')" prop="confidence" align="center" width="100">
          <template #default="{ row }">
            <span v-if="row.confidence != null" :class="confidenceClass(row.confidence)">{{ formatConfidence(row.confidence) }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('costTime', '耗时(ms)')" prop="costTime" align="center" width="100" />
        <el-table-column :label="t('httpStatus', 'HTTP状态')" prop="httpStatus" align="center" width="95">
          <template #default="{ row }">{{ row.httpStatus || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('createTime', '调用时间')" prop="createTime" align="center" width="160" />
        <el-table-column :label="t('操作')" align="center" fixed="right" width="90">
          <template #default="{ row }">
            <el-tooltip :content="t('详情')" placement="top">
              <el-button v-permi="['fire:aiCallLog:query']" link type="primary" icon="View" @click="handleView(row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <!-- 调用详情（HTTP 状态、请求/响应原文都在这里） -->
    <AModal v-model="viewDialog.visible" :title="viewDialog.title" :show-footer="false">
      <el-descriptions :column="2" border>
        <el-descriptions-item :label="t('callNo', '调用编号')">{{ viewData.callNo || viewData.id }}</el-descriptions-item>
        <el-descriptions-item :label="t('deviceCode', '设备编号')">{{ viewData.deviceCode || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('algoName', '算法')">{{ viewData.algoName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('algoVersion', '算法版本')">{{ viewData.algoVersion || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('aiPlatform', 'AI平台')">
          <DictTag :options="fire_ai_platform" :value="viewData.aiPlatform" />
        </el-descriptions-item>
        <el-descriptions-item :label="t('frameNo', '帧编号')">{{ viewData.frameNo || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('success', '调用结果')">
          <DictTag :options="sys_boolean_flag" :value="viewData.success" />
        </el-descriptions-item>
        <el-descriptions-item :label="t('failReason', '失败原因')">
          <DictTag v-if="viewData.failReason" :options="failReasonOptions" :value="viewData.failReason" />
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item :label="t('hasAlarm', '是否有告警')">
          <DictTag :options="sys_boolean_flag" :value="viewData.hasAlarm" />
        </el-descriptions-item>
        <el-descriptions-item :label="t('confidence', '置信度')">{{ viewData.confidence ?? '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('costTime', '耗时(ms)')">{{ viewData.costTime }}</el-descriptions-item>
        <el-descriptions-item :label="t('retryCount', '重试次数')">{{ viewData.retryCount }}</el-descriptions-item>
        <el-descriptions-item :label="t('httpStatus', 'HTTP状态码')">{{ viewData.httpStatus || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('createTime', '调用时间')">{{ viewData.createTime }}</el-descriptions-item>
        <el-descriptions-item :label="t('errorMsg', '错误信息')" :span="2">{{ viewData.errorMsg || '-' }}</el-descriptions-item>
      </el-descriptions>

      <el-tabs class="mt-2">
        <el-tab-pane :label="t('请求数据')">
          <div v-if="requestImageUrl" class="mb-2">
            <div class="mb-1 font-bold">{{ t('识别原图') }}</div>
            <ImagePreview :src="requestImageUrl" :width="480" :height="300" />
          </div>
          <div v-else-if="viewData.requestData" class="mb-2 text-xs text-gray-400">{{ t('已按配置不保存原图') }}</div>
          <el-input type="textarea" :model-value="formatJson(viewData.requestData)" :rows="8" readonly />
        </el-tab-pane>
        <el-tab-pane :label="t('响应数据')">
          <el-input type="textarea" :model-value="formatJson(viewData.responseData)" :rows="8" readonly />
        </el-tab-pane>
      </el-tabs>

      <el-alert class="mt-2" type="info" :closable="false" :title="t('调用记录由系统写入，页面不提供修改与删除')" />
    </AModal>
  </div>
</template>

<script setup lang="ts" name="CallLog">
import {
  pageCallLogs,
  getCallLog,
  getCallStatistics,
  getFailReasonStatistics,
  getDailyCallStatistics
} from '@/api/business/algorithmgateway/callLog/callLogApi'
import { AI_FAIL_REASON_FALLBACK } from '@/api/business/algorithmgateway/callLog/callLogTypes'
import type { CallLogQuery, CallLogVo, CallStatisticsVo, FailReasonStatVo } from '@/api/business/algorithmgateway/callLog/callLogTypes'
import { optionAlgos } from '@/api/business/algorithmgateway/algo/algoApi'
import type { AlgoVo } from '@/api/business/algorithmgateway/algo/algoTypes'
import { addDateRange } from '@/utils/date'

/** 字典：逻辑标志 / 失败原因 / AI平台 */
const { sys_boolean_flag, ai_fail_reason, fire_ai_platform } = useDict('sys_boolean_flag', 'ai_fail_reason', 'fire_ai_platform')

const { t } = useI18n()

const { tableHeight, queryFormRef, showSearch } = useTableHeight()

/** 统计窗口（小时），可在页面上切换近 24 小时 / 7 天 / 30 天 */
const statHours = ref(24)

/** 统计窗口文案：随切换显示，避免「近24小时」写死后与实际口径不符 */
const statWindowLabel = computed(() => {
  const map: Record<number, string> = { 24: t('近24小时'), 168: t('近7天'), 720: t('近30天') }
  return map[statHours.value] ?? `${statHours.value}${t('小时')}`
})

// =========== 查询相关 ===========
/** 查询参数 */
const queryParams = ref<CallLogQuery>({
  pageNum: 1,
  pageSize: 10,
  orderByColumn: 'id',
  isAsc: 'desc',
  callNo: undefined,
  deviceCode: undefined,
  algoName: undefined,
  success: undefined,
  failReason: undefined,
  beginTime: undefined,
  endTime: undefined
})

/** 日期范围 */
const dateRangeCreateTime = ref<[ElDateModelType, ElDateModelType]>(['', ''])

/** 失败原因选项（字典优先，未初始化时用兜底） */
const failReasonOptions = computed<DictItem[]>(() => (ai_fail_reason.length ? ai_fail_reason : AI_FAIL_REASON_FALLBACK))

/** 算法下拉选项 */
const algoList = ref<AlgoVo[]>([])
const algoSelectOptions = computed<DictItem[]>(() => algoList.value.map((algo) => ({ label: algo.configName, value: algo.configName })))

/** 查询 */
const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置 */
const resetQuery = () => {
  dateRangeCreateTime.value = ['', '']
  queryFormRef.value?.resetFields()
  handleQuery()
}

// =========== 列表与统计 ===========
/** 加载状态 */
const isLoading = ref(true)
/** 列表数据 */
const callLogList = ref<CallLogVo[]>([])
/** 总记录数 */
const total = ref(0)
/** 表格实例 */
const callLogTableRef = ref()
/** 统计数据 */
const statistics = ref<CallStatisticsVo>()
/** 失败原因分布 */
const failReasons = ref<FailReasonStatVo[]>([])

/** 查询调用记录列表（时间范围按后端字段 beginTime/endTime 传，不走 params） */
const getList = async () => {
  isLoading.value = true
  const [begin, end] = dateRangeCreateTime.value
  queryParams.value.beginTime = begin ? `${begin} 00:00:00` : undefined
  queryParams.value.endTime = end ? `${end} 23:59:59` : undefined
  const [err, data] = await pageCallLogs(queryParams.value)
  if (!err) {
    callLogList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

/** 查询统计与失败原因分布 */
const loadStatistics = async () => {
  const [statErr, statData] = await getCallStatistics(statHours.value)
  if (!statErr) statistics.value = statData
  const [reasonErr, reasonData] = await getFailReasonStatistics(statHours.value)
  if (!reasonErr) failReasons.value = reasonData
  // 趋势数据预留：图表组件接入后直接用，不额外请求
  await getDailyCallStatistics(7)
}

/** 查询左侧算法下拉 */
const loadAlgos = async () => {
  const [err, data] = await optionAlgos()
  if (!err) algoList.value = data
}

/** 导出（沿用后端 POST 导出，参数用类型化变量避免泛型多余属性检查） */
const handleExport = () => {
  const exportQuery: CallLogQuery = { ...queryParams.value }
  useDownload().exportExcel(t('算法调用记录'), '/fire/aiCallLog/exportAiCallLogs', exportQuery)
}

// =========== 详情 ===========
/** 查看弹窗 */
const viewDialog = ref<DialogState>({ visible: false, title: '' })
/** 查看数据 */
const viewData = ref<CallLogVo>({} as CallLogVo)

/** 详情字段（供列设置） */
const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'callNo', label: t('callNo', '调用编号') },
  { prop: 'deviceCode', label: t('deviceCode', '设备编号') },
  { prop: 'algoName', label: t('algoName', '算法') },
  { prop: 'success', label: t('success', '结果') },
  { prop: 'failReason', label: t('failReason', '失败原因') },
  { prop: 'hasAlarm', label: t('hasAlarmAndType', '识别结论') },
  { prop: 'confidence', label: t('confidence', '置信度') },
  { prop: 'costTime', label: t('costTime', '耗时(ms)') },
  { prop: 'httpStatus', label: t('httpStatus', 'HTTP状态') },
  { prop: 'createTime', label: t('createTime', '调用时间'), type: 'datetime' }
])

/** 查看详情 */
const handleView = async (row: CallLogVo) => {
  const [err, data] = await getCallLog(row.id)
  if (!err) {
    viewData.value = data
    viewDialog.value.title = `${t('调用详情')} · ${data.callNo || data.id}`
    viewDialog.value.visible = true
  }
}

/**
 * 置信度按百分比展示：后端存 0~1 的小数，页面统一显示成 99% 这类整数百分比，
 * 小数位对现场判断没有意义，反而让列宽飘忽
 */
const formatConfidence = (value?: number | string | null): string => {
  if (value === null || value === undefined || value === '') return '-'
  const num = Number(value)
  if (Number.isNaN(num)) return String(value)
  return `${Math.round(num * 100)}%`
}

/** 置信度分档着色：高可信绿、需复核橙、低可信红 */
const confidenceClass = (value?: number | string | null): string => {
  const num = Number(value)
  if (Number.isNaN(num)) return ''
  if (num >= 0.8) return 'confidence-high'
  if (num >= 0.5) return 'confidence-mid'
  return 'confidence-low'
}

/** 格式化 JSON（原文非合法 JSON 时原样返回） */
const formatJson = (text?: string): string => {
  if (!text) return ''
  try {
    return JSON.stringify(JSON.parse(text), null, 2)
  } catch {
    return text
  }
}

/** 从请求数据中提取原图（未保存原图时返回空，由页面提示「已按配置不保存原图」） */
const requestImageUrl = computed<string>(() => {
  if (!viewData.value.requestData) return ''
  try {
    const parsed = JSON.parse(viewData.value.requestData)
    const imageData: string | undefined = parsed?.imageData
    if (!imageData || !imageData.startsWith('data:image/')) return ''
    return imageData
  } catch {
    return ''
  }
})

// =========== 生命周期 ===========
onMounted(() => {
  loadAlgos()
  getList()
  loadStatistics()
})

onActivated(() => {
  if (isLoading.value) return
  getList()
  loadStatistics()
})
</script>

<style scoped>
/* 失败原因分布：一行横排，标签 + 数量 + 占比 */
.fail-reason-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 13px;
}
.fail-title {
  color: var(--el-text-color-secondary);
}
.fail-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.fail-count {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}
/* 置信度分档：高可信绿、0.5~0.8 需复核橙、更低红 */
.confidence-high {
  color: var(--el-color-success);
  font-weight: 600;
}
.confidence-mid {
  color: var(--el-color-warning);
  font-weight: 600;
}
.confidence-low {
  color: var(--el-color-danger);
  font-weight: 600;
}
</style>

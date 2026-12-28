<!-- 抽帧定时任务调度：调度参数卡（总开关明确「定时器仍在跑，只是不发任务」）+ 近 24 轮趋势 + 调度明细 -->
<template>
  <div class="app-container">
    <!-- 一、调度参数 -->
    <el-card shadow="hover" class="mb-3">
      <template #header>
        <div class="card-header-row">
          <span class="card-title">{{ t('调度参数') }}</span>
          <div>
            <el-button v-permi="['frame:frameSchedule:run']" type="primary" plain icon="Check" :loading="saveLoading" @click="handleSaveParam">
              {{ t('保存') }}
            </el-button>
            <el-button v-permi="['frame:frameSchedule:run']" type="success" plain icon="Promotion" :loading="runLoading" @click="handleRunRound">
              {{ t('手动执行一轮') }}
            </el-button>
          </div>
        </div>
      </template>

      <el-form :model="paramForm" label-width="auto">
        <el-row :gutter="10">
          <AFormSwitch label="抽帧总开关" v-model="paramForm.enabled" active-text="开启" inactive-text="关闭" span="auto" :show-form-item="true" />
          <AFormInput label="明细保留天数（天）" v-model.number="paramForm.detailKeepDays" type="number" :min="1" :max="365" span="auto">
            <template #append>{{ t('天') }}</template>
          </AFormInput>
          <AFormInput label="趋势保留轮数（轮）" v-model.number="paramForm.trendKeepRounds" type="number" :min="1" :max="240" span="auto">
            <template #append>{{ t('轮') }}</template>
          </AFormInput>
          <AFormInput label="失败率告警阈值（%）" v-model.number="paramForm.failRateThreshold" type="number" :min="1" :max="100" span="auto">
            <template #append>%</template>
          </AFormInput>
        </el-row>
      </el-form>

      <!-- 开关状态说明：关闭时明确「定时器仍在跑，只是不发任务」 -->
      <el-alert :type="paramForm.enabled === '1' ? 'success' : 'warning'" :closable="false" show-icon class="mb-2">
        <template #title>
          <span class="param-hint">{{ enabledHint }}</span>
        </template>
      </el-alert>

      <div class="param-meta">
        <span>{{ t('调度周期') }}：{{ param.cronSeconds ? `${param.cronSeconds} ${t('秒')}` : '-' }}</span>
        <span>{{ t('上一轮') }}：{{ param.lastRoundTime || '-' }}</span>
        <span>{{ t('下一轮') }}：{{ param.nextRoundTime || '-' }}</span>
        <span v-if="param.lastRound">
          {{ t('最近一轮') }} {{ param.lastRound.roundNo || '-' }}：{{ t('生成') }} {{ param.lastRound.generatedCount ?? 0 }} / {{ t('跳过') }}
          {{ param.lastRound.skipCount ?? 0 }}
        </span>
      </div>
    </el-card>

    <!-- 二、近 24 轮趋势 -->
    <el-card shadow="hover" class="mb-3">
      <template #header>
        <div class="card-header-row">
          <span class="card-title">{{ t('近 24 轮调度趋势：生成数 vs 跳过数') }}</span>
          <span class="card-tip">{{ t('每根刻度为一轮调度，用于观察空跑与失败堆积') }}</span>
        </div>
      </template>
      <ALineChart :data="roundSeries" :x-axis-data="roundLabels" :loading="roundLoading" :is-empty="!roundRows.length" height="16rem" />
    </el-card>

    <!-- 查询条件：轮次号 / 任务号 / 设备 / 类型 / 状态 / 跳过原因 / 时间范围 -->
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput v-model="queryParams.roundNo" label="轮次号" prop="roundNo" :placeholder="t('请输入轮次号')" @input="handleQuery" />
      <AFormInput v-model="queryParams.taskNo" label="任务号" prop="taskNo" :placeholder="t('请输入任务号')" @input="handleQuery" />
      <AFormInput v-model="queryParams.deviceCode" label="设备编码" prop="deviceCode" :placeholder="t('请输入设备编码')" @input="handleQuery" />
      <AFormInput v-model="queryParams.deviceName" label="设备名称" prop="deviceName" :placeholder="t('请输入设备名称')" @input="handleQuery" />
      <AFormSelect
        v-model="queryParams.taskType"
        label="任务类型"
        prop="taskType"
        :options="frameTaskTypeOptions"
        clearable
        :placeholder="t('请选择任务类型')"
        @change="handleQuery"
      />
      <AFormSelect
        v-model="queryParams.status"
        label="任务状态"
        prop="status"
        :options="frameTaskStatusOptions"
        clearable
        :placeholder="t('请选择任务状态')"
        @change="handleQuery"
      />
      <AFormSelect
        v-model="queryParams.skipReason"
        label="跳过原因"
        prop="skipReason"
        :options="frameSkipReasonOptions"
        clearable
        :placeholder="t('请选择跳过原因')"
        @change="handleQuery"
      />
      <!-- 时间范围直接落成 beginTime/endTime 字段（不用 addDateRange，那只会塞进 params） -->
      <AFormDate
        v-model="dateRange"
        label="时间范围"
        prop="beginTime"
        type="daterange"
        :start-placeholder="t('开始时间')"
        :end-placeholder="t('结束时间')"
        @change="handleQuery"
      />
    </ASearchForm>

    <!-- 三、调度明细 -->
    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5">
            <el-button
              v-permi="['frame:frameSchedule:export']"
              type="warning"
              plain
              icon="Download"
              :loading="downloading"
              @click="handleExportTasks"
            >
              {{ t('导出') }}
            </el-button>
          </el-col>
          <TableToolbar
            v-model:showSearch="showSearch"
            :table-columns="taskDetailFields"
            :table-data="taskList"
            @reset-query="resetQuery"
            @query-table="getTaskList"
          />
        </el-row>
      </template>

      <el-table v-loading="isLoading" :data="taskList" :height="tableHeight" stripe>
        <el-table-column :label="t('任务号')" prop="taskNo" align="center" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('轮次号')" prop="roundNo" align="center" min-width="150" show-overflow-tooltip />
        <el-table-column :label="t('设备编码')" prop="deviceCode" align="center" min-width="140" show-overflow-tooltip />
        <el-table-column :label="t('设备名称')" prop="deviceName" align="center" min-width="140" show-overflow-tooltip />
        <el-table-column :label="t('所属分组')" prop="groupNames" align="center" min-width="130" show-overflow-tooltip />
        <el-table-column :label="t('生效策略')" prop="strategyName" align="center" min-width="150" show-overflow-tooltip />
        <el-table-column :label="t('任务类型')" align="center" width="110">
          <template #default="{ row }">
            <DictTag :options="frameTaskTypeOptions" :value="String(row.taskType ?? '')" />
          </template>
        </el-table-column>
        <el-table-column :label="t('任务状态')" align="center" width="110">
          <template #default="{ row }">
            <DictTag :options="frameTaskStatusOptions" :value="String(row.status ?? '')" />
          </template>
        </el-table-column>
        <el-table-column :label="t('跳过原因')" align="center" min-width="130">
          <template #default="{ row }">
            <span>{{ row.skipReasonName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('投递失败原因')" align="center" min-width="140">
          <template #default="{ row }">
            <span>{{ row.deliverFailReasonName || row.deliverFailReason || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('抽帧时间')" prop="grabTime" align="center" width="170">
          <template #default="{ row }">
            <span>{{ row.grabTime || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('耗时')" align="center" width="100">
          <template #default="{ row }">
            <span>{{ row.costMs === undefined || row.costMs === null ? '-' : `${row.costMs} ms` }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('操作')" align="center" width="90" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link icon="View" @click="handleDetail(row)">{{ t('详情') }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getTaskList" />
    </el-card>

    <!-- 任务详情 -->
    <ADetail v-model="detailVisible" :title="t('调度任务详情')" :data="detailData" :fields="taskDetailFields" :column="2" />
  </div>
</template>

<script setup lang="ts" name="FrameSchedule">
import {
  EXPORT_TASKS_URL,
  getScheduleParam,
  getTask,
  listRecentRounds,
  pageTasks,
  runRound,
  updateScheduleParam
} from '@/api/business/framestrategy/schedule/scheduleApi'
import type {
  FrameScheduleParamBo,
  FrameScheduleParamVo,
  FrameScheduleRoundVo,
  FrameTaskQuery,
  FrameTaskVo
} from '@/api/business/framestrategy/schedule/scheduleTypes'
import { frameSkipReasonOptions, frameTaskStatusOptions, frameTaskTypeOptions } from '@/api/business/framestrategy/schedule/scheduleTypes'
import { showMsgSuccess, showMsgError } from '@/utils/modal'

const { t } = useI18n()

/**
// 表格高度、查询表单引用、搜索栏显隐
const { tableHeight, queryFormRef, showSearch } = useTableHeight()
// 导出能力
const { exportExcel, downloading } = useDownload()

/** 调度参数（后端返回，仅用于展示周期与上/下一轮） */
const param = ref<FrameScheduleParamVo>({})
/** 调度参数表单 */
const paramForm = reactive<FrameScheduleParamBo>({
  enabled: '1',
  detailKeepDays: 30,
  trendKeepRounds: 24,
  failRateThreshold: 20
})
/** 保存按钮 loading */
const saveLoading = ref(false)
/** 手动执行按钮 loading */
const runLoading = ref(false)

/** 近 24 轮调度 */
const roundRows = ref<FrameScheduleRoundVo[]>([])
const roundLoading = ref(false)

/** 任务明细列表 */
const taskList = ref<FrameTaskVo[]>([])
const total = ref(0)
const isLoading = ref(true)
/** 时间范围（daterange 直接产出 yyyy-MM-dd HH:mm:ss） */
const dateRange = ref<[ElDateModelType, ElDateModelType]>(['', ''])

/** 任务详情弹窗 */
const detailVisible = ref(false)
const detailData = ref<FrameTaskVo>({} as FrameTaskVo)

/** 明细查询条件（时间范围直接落 beginTime/endTime 字段） */
const queryParams = ref<FrameTaskQuery>({
  pageNum: 1,
  pageSize: 10,
  roundNo: '',
  taskNo: '',
  deviceCode: '',
  deviceName: '',
  taskType: '',
  status: '',
  skipReason: '',
  beginTime: '',
  endTime: ''
})

/** 开关说明：关闭时必须讲清「定时器仍在跑，只是不发任务」 */
const enabledHint = computed(() => {
  const cycle = param.value.cronSeconds ? `每 ${param.value.cronSeconds} 秒一轮` : '按固定周期'
  const keep = paramForm.detailKeepDays ?? '-'
  const last = param.value.lastRoundTime || '-'
  const next = param.value.nextRoundTime || '-'
  if (paramForm.enabled === '1') {
    return `抽帧总开关已开启：定时器${cycle}正常运行，会按策略生成并投递抽帧任务；明细保留 ${keep} 天。上一轮 ${last}，下一轮 ${next}`
  }
  return `抽帧总开关已关闭：定时器仍在跑，只是不再生成和投递抽帧任务（空跑不产生任务明细）；已产生的明细继续保留 ${keep} 天。上一轮 ${last}，下一轮空跑时间 ${next}`
})

/** 趋势 X 轴：取轮次开始时间的时分，缺失时退回轮次号 */
const roundLabels = computed(() =>
  roundRows.value.map((row) => {
    if (row.beginTime && row.beginTime.length >= 16) return row.beginTime.slice(11, 16)
    return row.roundNo || ''
  })
)

/** 趋势双线：生成数 vs 跳过数 */
const roundSeries = computed(() => [
  { name: t('生成数'), data: roundRows.value.map((row) => row.generatedCount ?? 0) },
  { name: t('跳过数'), data: roundRows.value.map((row) => row.skipCount ?? 0) }
])

/** 明细字段（同时用于打印列设置与详情弹窗） */
const taskDetailFields = computed<FieldConfig[]>(() => [
  { prop: 'taskNo', label: t('任务号') },
  { prop: 'roundNo', label: t('轮次号') },
  { prop: 'deviceCode', label: t('设备编码') },
  { prop: 'deviceName', label: t('设备名称') },
  { prop: 'groupNames', label: t('所属分组') },
  { prop: 'strategyName', label: t('生效策略') },
  { prop: 'algoNames', label: t('识别算法'), type: 'array' },
  { prop: 'taskType', label: t('任务类型'), type: 'dict', dictOptions: frameTaskTypeOptions },
  { prop: 'status', label: t('任务状态'), type: 'dict', dictOptions: frameTaskStatusOptions },
  { prop: 'skipReason', label: t('跳过原因'), type: 'dict', dictOptions: frameSkipReasonOptions },
  { prop: 'skipReasonName', label: t('跳过原因说明') },
  { prop: 'deliverFailReasonName', label: t('投递失败原因') },
  { prop: 'failReason', label: t('执行失败原因') },
  { prop: 'grabTime', label: t('抽帧时间') },
  { prop: 'beginTime', label: t('开始时间') },
  { prop: 'endTime', label: t('结束时间') },
  { prop: 'costMs', label: t('耗时(毫秒)') },
  { prop: 'nodeName', label: t('执行节点') }
])

/** 加载调度参数 */
const loadParam = async () => {
  const [err, data] = await getScheduleParam()
  if (err || !data) return
  param.value = data
  // 只回填允许修改的字段，未返回时保留默认值
  paramForm.enabled = data.enabled ?? '1'
  paramForm.detailKeepDays = data.detailKeepDays ?? 30
  paramForm.trendKeepRounds = data.trendKeepRounds ?? 24
  paramForm.failRateThreshold = data.failRateThreshold ?? 20
}

/** 加载近 24 轮趋势 */
const loadRounds = async () => {
  roundLoading.value = true
  const [err, data] = await listRecentRounds(24)
  if (!err && data) {
    roundRows.value = data
  }
  roundLoading.value = false
}

/** 保存调度参数 */
const handleSaveParam = async () => {
  saveLoading.value = true
  const [err] = await updateScheduleParam({
    enabled: paramForm.enabled,
    detailKeepDays: paramForm.detailKeepDays,
    trendKeepRounds: paramForm.trendKeepRounds,
    failRateThreshold: paramForm.failRateThreshold
  })
  saveLoading.value = false
  if (err) return
  showMsgSuccess(t('调度参数已保存'))
  await loadParam()
}

/** 手动执行一轮：失败时把后端 message 原样提示 */
const handleRunRound = async () => {
  runLoading.value = true
  const [err, data] = await runRound()
  runLoading.value = false
  if (err) {
    // 例如「上一轮调度还在执行中，请稍后重试」，直接用后端原文
    showMsgError(err.message || t('手动执行失败'))
    return
  }
  const generated = data?.generatedCount ?? 0
  const skipped = data?.skipCount ?? 0
  showMsgSuccess(`本轮执行完成：生成 ${generated} 个任务，跳过 ${skipped} 个`)
  await Promise.all([loadParam(), loadRounds(), getTaskList()])
}

/** 查询任务明细 */
const getTaskList = async () => {
  isLoading.value = true
  // 时间范围必须直接拼字段，后端只读 beginTime / endTime
  queryParams.value.beginTime = (dateRange.value?.[0] as string) || ''
  queryParams.value.endTime = (dateRange.value?.[1] as string) || ''
  const [err, data] = await pageTasks(queryParams.value)
  if (!err && data) {
    taskList.value = data.records || []
    total.value = data.total || 0
  }
  isLoading.value = false
}

/** 搜索：回到第一页 */
const handleQuery = () => {
  queryParams.value.pageNum = 1
  getTaskList()
}

/** 重置查询 */
const resetQuery = () => {
  queryParams.value.roundNo = ''
  queryParams.value.taskNo = ''
  queryParams.value.deviceCode = ''
  queryParams.value.deviceName = ''
  queryParams.value.taskType = ''
  queryParams.value.status = ''
  queryParams.value.skipReason = ''
  queryParams.value.beginTime = ''
  queryParams.value.endTime = ''
  dateRange.value = ['', '']
  queryFormRef.value?.resetFields()
  handleQuery()
}

/** 详情 */
const handleDetail = async (row: FrameTaskVo) => {
  const [err, data] = await getTask(row.id)
  if (err || !data) return
  detailData.value = data
  detailVisible.value = true
}

/** 导出明细（带上当前查询条件） */
const handleExportTasks = () => {
  queryParams.value.beginTime = (dateRange.value?.[0] as string) || ''
  queryParams.value.endTime = (dateRange.value?.[1] as string) || ''
  exportExcel(t('抽帧调度明细'), EXPORT_TASKS_URL, { ...queryParams.value })
}

/** 初始化 */
onMounted(async () => {
  await Promise.all([loadParam(), loadRounds(), getTaskList()])
})

/** 页签缓存唤醒时刷新 */
onActivated(() => {
  if (isLoading.value) return
  Promise.all([loadParam(), loadRounds(), getTaskList()])
})
</script>

<style scoped lang="scss">
.card-header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-title {
  font-size: 0.9375rem;
  font-weight: 700;
}

.card-tip {
  font-size: 0.75rem;
  color: var(--el-text-color-secondary);
}

.param-hint {
  font-size: 0.8125rem;
  line-height: 1.5;
}

.param-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 1.25rem;
  font-size: 0.75rem;
  color: var(--el-text-color-secondary);
}
</style>

<!-- 抽帧策略总览：4 张统计卡 + 设备级生效策略列表 + 导出 -->
<template>
  <div class="app-container">
    <!-- 统计卡片：设备总数 / 已配置策略 / 未配置（回落全局） / 异常暂停 -->
    <div class="stat-grid mb-3">
      <el-card v-for="card in summaryCards" :key="card.key" shadow="hover" class="stat-card">
        <div class="stat-label">{{ card.label }}</div>
        <div class="stat-value" :class="`stat-${card.tone}`">{{ card.value }}</div>
        <div class="stat-tip">{{ card.tip }}</div>
      </el-card>
    </div>

    <!-- 查询条件：关键字（设备编码/名称） / 策略名称 / 设备分组 -->
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput v-model="queryParams.searchValue" label="关键字" prop="searchValue" :placeholder="t('设备编码或设备名称')" @input="handleQuery" />
      <AFormInput v-model="queryParams.strategyName" label="策略名称" prop="strategyName" :placeholder="t('请输入策略名称')" @input="handleQuery" />
      <AFormSelect
        v-model="queryParams.groupName"
        label="设备分组"
        prop="groupName"
        :options="groupOptions"
        filterable
        clearable
        :placeholder="t('请选择设备分组')"
        @change="handleQuery"
      />
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5">
            <el-button v-permi="['frame:frameOverview:export']" type="warning" plain icon="Download" :loading="downloading" @click="handleExport">
              {{ t('导出') }}
            </el-button>
          </el-col>
          <TableToolbar
            v-model:showSearch="showSearch"
            :table-columns="detailFields"
            :table-data="overviewList"
            @reset-query="resetQuery"
            @query-table="getList"
          />
        </el-row>
      </template>

      <el-table v-loading="isLoading" :data="overviewList" :height="tableHeight" stripe>
        <el-table-column :label="t('设备编码')" prop="deviceCode" align="center" min-width="140" show-overflow-tooltip />
        <el-table-column :label="t('设备名称')" prop="deviceName" align="center" min-width="140" show-overflow-tooltip />
        <el-table-column :label="t('所属分组')" prop="groupNames" align="center" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.groupNames || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('生效策略')" align="center" min-width="210">
          <template #default="{ row }">
            <span>{{ row.strategyName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('策略来源')" align="center" width="120">
          <template #default="{ row }">
            <DictTag :options="sourceOptions" :value="row.strategySource" />
          </template>
        </el-table-column>
        <el-table-column :label="t('抽帧间隔（秒）')" align="center" width="130">
          <template #default="{ row }">
            <span>{{ row.intervalSeconds ?? '-' }} {{ t('秒') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('运行状态')" align="center" width="120">
          <template #default="{ row }">
            <DictTag :options="frameRunStatusOptions" :value="String(row.runStatus ?? '')" />
          </template>
        </el-table-column>
        <el-table-column :label="t('最近抽帧时间')" prop="lastGrabTime" align="center" width="170">
          <template #default="{ row }">
            <span>{{ row.lastGrabTime || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('最近结果')" prop="lastResult" align="center" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.lastResult || '-' }}</span>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
  </div>
</template>

<script setup lang="ts" name="FrameOverview">
import { EXPORT_OVERVIEW_URL, getSummary, pageOverview } from '@/api/business/framestrategy/overview/overviewApi'
import type { FrameOverviewQuery, FrameOverviewSummaryVo, FrameOverviewVo } from '@/api/business/framestrategy/overview/overviewTypes'
import { frameRunStatusOptions } from '@/api/business/framestrategy/strategy/strategyTypes'
import { listDeviceGroups } from '@/api/business/device/deviceGroupApi'

const { t } = useI18n()

// 表格高度、查询表单引用、搜索栏显隐
const { tableHeight, queryFormRef, showSearch } = useTableHeight()
// 导出能力（导出接口为 POST，导出全部/本页由弹窗选择）
const { exportExcel, downloading } = useDownload()

/** 列表数据 */
const overviewList = ref<FrameOverviewVo[]>([])
/** 分页总数 */
const total = ref(0)
/** 加载状态 */
const isLoading = ref(true)
/** 统计汇总 */
const summary = ref<FrameOverviewSummaryVo>({})
/** 设备分组选项 */
const groupList = ref<Array<{ id: string | number; groupName: string }>>([])

/** 查询条件 */
const queryParams = ref<FrameOverviewQuery>({
  pageNum: 1,
  pageSize: 10,
  searchValue: '',
  strategyName: '',
  groupName: ''
})

/** 策略来源字典（对齐后端 strategySource：GROUP/GLOBAL） */
const sourceOptions: DictItem[] = [
  { label: '分组策略', value: 'GROUP', elTagType: 'primary' },
  { label: '全局默认', value: 'GLOBAL', elTagType: 'info' }
]

/** 统计卡片定义 */
const summaryCards = computed(() => [
  {
    key: 'totalDevices',
    label: '设备总数',
    value: summary.value.totalDevices ?? 0,
    tip: '已接入抽帧策略体系的设备',
    tone: 'primary'
  },
  {
    key: 'configuredCount',
    label: '已配置策略',
    value: summary.value.configuredCount ?? 0,
    tip: '命中分组策略的设备',
    tone: 'success'
  },
  {
    key: 'globalCount',
    label: '未配置（回落全局）',
    value: summary.value.globalCount ?? 0,
    tip: '没有分组策略，按全局默认执行',
    tone: 'info'
  },
  {
    key: 'pausedCount',
    label: '异常暂停',
    value: summary.value.pausedCount ?? 0,
    tip: '连续失败达到阈值被自动暂停',
    tone: 'danger'
  }
])

/** 分组下拉（按名称过滤，值用分组名称对齐后端 groupName 字段） */
const groupOptions = computed(() => groupList.value.map((group) => ({ label: group.groupName, value: group.groupName })))

/** 打印/列设置字段 */
const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'deviceCode', label: t('设备编码') },
  { prop: 'deviceName', label: t('设备名称') },
  { prop: 'groupNames', label: t('所属分组') },
  { prop: 'strategyName', label: t('生效策略') },
  { prop: 'strategySource', label: t('策略来源'), type: 'dict', dictOptions: sourceOptions },
  { prop: 'intervalSeconds', label: t('抽帧间隔（秒）') },
  { prop: 'runStatus', label: t('运行状态'), type: 'dict', dictOptions: frameRunStatusOptions },
  { prop: 'lastGrabTime', label: t('最近抽帧时间') },
  { prop: 'lastResult', label: t('最近结果') }
])

/** 加载设备分组 */
const loadGroups = async () => {
  const [err, data] = await listDeviceGroups()
  if (!err && data) {
    groupList.value = data.map((group) => ({ id: group.id, groupName: group.groupName }))
  }
}

/** 加载统计 */
const loadSummary = async () => {
  const [err, data] = await getSummary()
  if (!err && data) {
    summary.value = data
  }
}

/** 查询列表 */
const getList = async () => {
  isLoading.value = true
  const [err, data] = await pageOverview(queryParams.value)
  if (!err && data) {
    overviewList.value = data.records || []
    total.value = data.total || 0
  }
  isLoading.value = false
}

/** 刷新全部数据 */
const reloadAll = async () => {
  await Promise.all([getList(), loadSummary()])
}

/** 搜索：回到第一页 */
const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置查询 */
const resetQuery = () => {
  queryParams.value.searchValue = ''
  queryParams.value.strategyName = ''
  queryParams.value.groupName = ''
  queryFormRef.value?.resetFields()
  handleQuery()
}

/** 导出总览（后端直接写 Excel 响应） */
const handleExport = () => {
  exportExcel(t('抽帧策略总览'), EXPORT_OVERVIEW_URL, {})
}

/** 初始化 */
onMounted(async () => {
  await loadGroups()
  await reloadAll()
})

/** 页签缓存唤醒时刷新 */
onActivated(() => {
  if (isLoading.value) return
  reloadAll()
})
</script>

<style scoped lang="scss">
.stat-col {
  margin-bottom: 0.75rem;
}

/* 4 张卡片等宽排布，窄屏自动折行 */
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 0.75rem;
}

.stat-card {
  height: 100%;
}

.stat-label {
  font-size: 0.8125rem;
  color: var(--el-text-color-secondary);
}

.stat-value {
  margin: 0.25rem 0;
  font-size: 1.5rem;
  font-weight: 700;
  line-height: 1.2;
}

.stat-primary {
  color: var(--el-color-primary);
}

.stat-success {
  color: var(--el-color-success);
}

.stat-info {
  color: var(--el-text-color-regular);
}

.stat-warning {
  color: var(--el-color-warning);
}

.stat-danger {
  color: var(--el-color-danger);
}

.stat-tip {
  font-size: 0.75rem;
  color: var(--el-text-color-placeholder);
}

</style>

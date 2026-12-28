<template>
  <!-- 抽帧详情：一级=策略名下任务分页列表；二级=任务的 AI 调用记录 -->
  <AModal v-model="visible" :title="drillDownTitle" footer-type="close-only" width="1150px" @closed="resetState">
    <!-- 状态数量分布 -->
    <el-alert v-if="strategyDeleted" :title="t('原策略已删除，以下为历史任务快照')" type="warning" :closable="false" style="margin-bottom: 10px" />
    <div style="margin-bottom: 10px">
      <el-tag v-for="(count, status) in statusCounts" :key="status" :type="statusTagType(String(status))" size="small" style="margin-right: 8px">
        {{ statusLabel(String(status)) }}：{{ count }}
      </el-tag>
    </div>

    <!-- 工具条：状态筛选 + 任务号搜索 + 导出 -->
    <div style="margin-bottom: 8px">
      <el-radio-group v-model="taskQuery.status" size="small" @change="onStatusChange">
        <el-radio-button value="">{{ t('全部') }}</el-radio-button>
        <el-radio-button v-for="opt in frameTaskStatusOptions" :key="opt.value" :value="opt.value">{{ opt.label }}</el-radio-button>
      </el-radio-group>
      <el-input
        v-model="taskQuery.taskNo"
        size="small"
        clearable
        class="task-no-input"
        :placeholder="t('任务号')"
        @keyup.enter="onSearch"
        @clear="onSearch"
      />
      <el-button size="small" icon="Search" @click="onSearch">{{ t('搜索') }}</el-button>
      <el-button v-permi="['frame:frameSchedule:export']" class="float-right" link type="primary" size="small" icon="Download" @click="handleExcel">
        {{ t('导出') }}
      </el-button>
    </div>

    <el-table v-loading="loading" :data="taskList" stripe>
      <el-table-column :label="t('任务号')" prop="taskNo" align="center" min-width="150" show-overflow-tooltip />
      <el-table-column :label="t('轮次号')" prop="roundNo" align="center" min-width="140" show-overflow-tooltip />
      <el-table-column :label="t('设备编码')" prop="deviceCode" align="center" min-width="120" show-overflow-tooltip />
      <el-table-column :label="t('设备名称')" prop="deviceName" align="center" min-width="120" show-overflow-tooltip />
      <el-table-column :label="t('任务状态')" align="center" width="100">
        <template #default="{ row }">
          <DictTag :options="frameTaskStatusOptions" :value="String(row.status ?? '')" />
        </template>
      </el-table-column>
      <el-table-column :label="t('图片来源')" align="center" min-width="140">
        <template #default="{ row }">
          <span>{{ imageSourceText(row) }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('抽帧时间')" align="center" width="160">
        <template #default="{ row }">
          <span>{{ row.grabTime || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('耗时(毫秒)')" prop="costMs" align="center" width="110" />
      <el-table-column :label="t('操作')" align="center" width="110">
        <template #default="{ row }">
          <el-button link type="primary" icon="View" @click="openAiLogs(row)">
            {{ t('AI调用记录') }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <Pagination v-model:page="taskQuery.pageNum" v-model:limit="taskQuery.pageSize" :total="taskTotal" @pagination="getTaskList" />
  </AModal>

  <!-- 二级：单个任务的 AI 调用记录 -->
  <AModal v-model="aiLogsVisible" :title="aiLogsTitle" footer-type="close-only" width="1050px">
    <el-descriptions :column="2" border size="small" style="margin-bottom: 10px">
      <el-descriptions-item :label="t('任务号')">
        {{ aiCurrent?.taskNo || '-' }}
      </el-descriptions-item>
      <el-descriptions-item :label="t('设备')"> {{ aiCurrent?.deviceName || '-' }}（{{ aiCurrent?.deviceCode || '-' }}） </el-descriptions-item>
      <el-descriptions-item :label="t('识别算法')">
        {{ aiCurrent?.algoNames || '-' }}
      </el-descriptions-item>
      <el-descriptions-item :label="t('任务状态')">
        <DictTag :options="frameTaskStatusOptions" :value="String(aiCurrent?.status ?? '')" />
      </el-descriptions-item>
    </el-descriptions>

    <!-- 算法切换：按记录中的算法去重 -->
    <el-select v-model="aiAlgoFilter" size="small" clearable style="width: 220px; margin-bottom: 8px" :placeholder="t('全部算法')">
      <el-option v-for="name in aiAlgoOptions" :key="name" :value="name">{{ name }}</el-option>
    </el-select>

    <el-table v-loading="aiLoading" :data="aiLogsFiltered" stripe>
      <el-table-column :label="t('帧号')" prop="frameNo" align="center" width="70" />
      <el-table-column :label="t('图片')" align="center" width="130">
        <template #default="{ row }">
          <el-image
            v-if="row.imageBase64"
            :src="`data:image/jpeg;base64,${row.imageBase64}`"
            :preview-src-list="[`data:image/jpeg;base64,${row.imageBase64}`]"
            preview-teleported
            fit="cover"
            style="width: 110px; height: 62px"
          />
          <span v-else class="text-gray-400">-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('算法')" min-width="150" show-overflow-tooltip>
        <template #default="{ row }">
          <span>{{ row.algoName }}{{ row.algoVersion ? ` v${row.algoVersion}` : '' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('结果')" align="center" width="90">
        <template #default="{ row }">
          <el-tag v-if="row.success === '1'" type="success" size="small">
            {{ row.hasAlarm === '1' ? t('有告警') : t('无告警') }}
          </el-tag>
          <el-tag v-else type="danger" size="small">{{ t('失败') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('耗时(毫秒)')" prop="costTime" align="center" width="105" />
      <el-table-column :label="t('调用时间')" prop="createTime" align="center" width="150" />
      <el-table-column :label="t('入参')" align="center" width="90">
        <template #default="{ row }">
          <el-button link size="small" type="primary" @click="openRequest(row)">{{ t('查看') }}</el-button>
        </template>
      </el-table-column>
      <el-table-column :label="t('出参')" align="center" width="90">
        <template #default="{ row }">
          <el-button link size="small" type="primary" @click="openResponse(row)">{{ t('查看') }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!aiLoading && aiLogsFiltered.length === 0" :description="t('该任务没有 AI 调用记录')" />
  </AModal>

  <!-- 入参/出参原文 -->
  <AModal v-model="paramVisible" :title="paramTitle" footer-type="close-only" width="620px">
    <el-input :model-value="paramContent" type="textarea" :rows="16" readonly />
  </AModal>
</template>

<script setup lang="ts">
import { getStrategyDrillDown, getTaskAiLogs, EXPORT_TASKS_URL } from '@/api/business/framestrategy/schedule/scheduleApi'
import type { FrameTaskQuery, FrameTaskVo, StrategyDrillDownVo, TaskAiLogVo } from '@/api/business/framestrategy/schedule/scheduleTypes'
import { frameTaskStatusOptions } from '@/api/business/framestrategy/schedule/scheduleTypes'

const props = defineProps<{
  strategyId: number | string
  strategyName: string
}>()

const { t } = useI18n()
const { exportExcel } = useDownload()

/** 组件可见性（v-model） */
const visible = defineModel<boolean>({ default: false })

/** 抽帧详情视图（strategyId / 名称 / 状态分布 / 任务分页） */
const drillDown = ref<StrategyDrillDownVo>({})
/** 任务列表加载状态 */
const loading = ref(false)
/** 策略名下任务分页 */
const taskList = ref<FrameTaskVo[]>([])
const taskTotal = ref(0)
/** 任务查询参数（状态 / 任务号 / 分页） */
const taskQuery = ref<FrameTaskQuery>({ pageNum: 1, pageSize: 10, status: '' })

/** 策略已被删除（名称为空即视为已删除） */
const strategyDeleted = computed(() => visible.value && !drillDown.value.strategyName)

/** 状态数量分布 */
const statusCounts = computed(() => drillDown.value.statusCounts ?? {})

/** 状态标签文案 */
const statusLabel = (status: string): string => frameTaskStatusOptions.find((opt) => opt.value === status)?.label ?? status
/** 任务状态 -> 标签颜色（key 与任务状态字典 0~5 一致） */
const STATUS_TAG_TYPE: Record<string, 'success' | 'danger' | 'warning' | 'info' | 'primary'> = {
  '3': 'success',
  '4': 'danger',
  '2': 'primary'
}
/** 状态标签颜色 */
const statusTagType = (status: string): 'success' | 'danger' | 'warning' | 'info' | 'primary' => STATUS_TAG_TYPE[status] ?? 'info'

/** 图片来源文案：复用 / 取流帧数；帧记录未回写时返回 - */
const imageSourceText = (row: FrameTaskVo): string => {
  if (row.reuseFrames === null || row.reuseFrames === undefined) return '-'
  return `${t('复用')} ${row.reuseFrames} / ${t('取流')} ${row.grabbedFrames ?? 0}`
}

/** 查询名下任务分页（归属按任务生成时刻快照；状态/任务号条件一并传给后端） */
const getTaskList = async () => {
  loading.value = true
  const query: FrameTaskQuery = {
    pageNum: taskQuery.value.pageNum,
    pageSize: taskQuery.value.pageSize,
    // 全部状态不发送 status：后端任务状态为 0~5 正则，空串会被校验拒绝
    ...(taskQuery.value.taskNo ? { taskNo: taskQuery.value.taskNo } : {}),
    ...(taskQuery.value.status ? { status: taskQuery.value.status } : {})
  }
  const [err, result] = await getStrategyDrillDown(String(props.strategyId), query)
  loading.value = false
  if (err) {
    return
  }
  drillDown.value = result ?? {}
  taskList.value = drillDown.value.tasks?.records ?? []
  taskTotal.value = drillDown.value.tasks?.total ?? 0
}

/** 状态变更回到第一页再查询 */
const onStatusChange = () => {
  taskQuery.value.pageNum = 1
  getTaskList()
}

/** 任务号搜索（回到第一页再查询） */
const onSearch = () => {
  taskQuery.value.pageNum = 1
  getTaskList()
}

/** 导出该策略名下任务（复用调度明细导出，按策略与当前条件过滤） */
const handleExcel = () => {
  exportExcel(t('抽帧详情任务明细'), EXPORT_TASKS_URL, {
    strategyId: props.strategyId,
    ...(taskQuery.value.taskNo ? { taskNo: taskQuery.value.taskNo } : {}),
    ...(taskQuery.value.status ? { status: taskQuery.value.status } : {})
  })
}

/** 二级视图：AI 调用记录 */
const aiLogsVisible = ref(false)
const aiLoading = ref(false)
const aiCurrent = ref<FrameTaskVo | null>(null)
const aiLogs = ref<TaskAiLogVo[]>([])
const aiAlgoFilter = ref('')

/** 二级标题 */
const aiLogsTitle = computed(() => `${t('AI调用记录')}-${aiCurrent.value?.taskNo ?? ''}`)

/** 算法选项（按记录去重，用于切换算法） */
const aiAlgoOptions = computed(() => [...new Set(aiLogs.value.map((log) => log.algoName).filter(Boolean))])

/** 按算法过滤后的调用记录 */
const aiLogsFiltered = computed(() => (!aiAlgoFilter.value ? aiLogs.value : aiLogs.value.filter((log) => log.algoName === aiAlgoFilter.value)))

/** 打开某任务的 AI 调用记录 */
const openAiLogs = async (row: FrameTaskVo) => {
  aiCurrent.value = row
  aiLogs.value = []
  aiAlgoFilter.value = ''
  aiLogsVisible.value = true
  aiLoading.value = true
  const [err, data] = await getTaskAiLogs(row.id)
  aiLoading.value = false
  if (err) {
    return
  }
  aiLogs.value = data ?? []
}

/** 入参/出参原文弹窗 */
const paramVisible = ref(false)
const paramTitle = ref('')
const paramContent = ref('')
/** 打开入参 JSON 原文 */
const openRequest = (row: TaskAiLogVo) => openJson(`${t('入参')} · ${row.callNo ?? ''}`, row.requestData)
/** 打开出参 JSON 原文 */
const openResponse = (row: TaskAiLogVo) => openJson(`${t('出参')} · ${row.callNo ?? ''}`, row.responseData)

/** 打开 JSON 原文弹窗（非法 JSON 原样展示） */
const openJson = (title: string, text?: string) => {
  paramTitle.value = title
  paramContent.value = formatJson(text)
  paramVisible.value = true
}

/** 格式化 JSON 原文 */
const formatJson = (text?: string): string => {
  if (!text) return ''
  try {
    return JSON.stringify(JSON.parse(text), null, 2)
  } catch {
    return text
  }
}

/** 关闭一级弹窗后清理 */
const resetState = () => {
  drillDown.value = {}
  taskList.value = []
  taskTotal.value = 0
}

/** 首次打开立即查询（修复「进入抽帧详情没有一开始就搜索任务」） */
watch(
  visible,
  (val) => {
    if (val) {
      taskQuery.value.pageNum = 1
      getTaskList()
    }
  },
  { immediate: true }
)
</script>

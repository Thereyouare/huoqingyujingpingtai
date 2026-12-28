<!-- 设备自动巡检（策略列表 + 策略详情与执行信息） -->
<template>
  <div>
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="模糊搜索" prop="searchValue" v-model="queryParams.searchValue" @input="handleQuery"></AFormInput>
      <AFormInput label="策略名称" prop="policyName" v-model="queryParams.policyName" @input="handleQuery"></AFormInput>
      <AFormSelect label="判定方式" prop="judgeMode" v-model="queryParams.judgeMode" :options="judgeModeOptions" @change="handleQuery"></AFormSelect>
      <AFormSelect label="启用状态" prop="status" v-model="queryParams.status" :options="statusOptions" @change="handleQuery"></AFormSelect>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5" v-permi="['device:inspectPolicy:add']">
            <el-button type="primary" plain icon="Plus" @click="handleAdd">{{ t('新增') }}</el-button>
          </el-col>
          <el-col :span="1.5" v-permi="['device:inspectPolicy:update']">
            <el-button type="success" plain icon="Edit" :disabled="selectionItems.length !== 1" @click="handleUpdate()">
              {{ t('修改') }}
            </el-button>
          </el-col>
          <el-col :span="1.5" v-permi="['device:inspectPolicy:delete']">
            <el-button type="danger" plain icon="Delete" :disabled="selectionItems.length === 0" @click="handleDelete()">
              {{ t('删除') }}
            </el-button>
          </el-col>

          <TableToolbar
            v-model:showSearch="showSearch"
            @reset-query="resetQuery"
            @query-table="getList"
            :table-columns="detailFields"
            :table-data="policyList"
          ></TableToolbar>
        </el-row>
      </template>

      <el-table
        ref="policyTableRef"
        v-loading="isLoading"
        :data="policyList"
        :height="tableHeight"
        highlight-current-row
        stripe
        @selection-change="handleSelectionChange"
        @current-change="handleCurrentChange"
      >
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="策略名称" prop="policyName" align="left" min-width="160" show-overflow-tooltip />
        <el-table-column label="判定方式" prop="judgeModeName" align="center" width="130">
          <template #default="{ row }">
            <el-tag size="small" type="info">{{ row.judgeModeName || '—' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="失败阈值" prop="failThreshold" align="center" width="100">
          <template #default="{ row }">
            <span v-if="needFailThreshold(row.judgeMode)">{{ row.failThreshold ?? '—' }} 次</span>
            <span v-else class="cell-muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="离线阈值" prop="offlineMinutes" align="center" width="100">
          <template #default="{ row }">
            <span v-if="needOfflineMinutes(row.judgeMode)">{{ row.offlineMinutes ?? '—' }} 分钟</span>
            <span v-else class="cell-muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="巡检时间" prop="scheduleDesc" align="left" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">{{ row.scheduleDesc || '—' }}</template>
        </el-table-column>
        <el-table-column label="关联分组" prop="groupNames" align="left" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.groupNames && row.groupNames.length">{{ row.groupNames.join('、') }}</span>
            <span v-else class="cell-muted">未关联</span>
          </template>
        </el-table-column>
        <el-table-column label="覆盖设备" prop="deviceCount" align="center" width="100">
          <template #default="{ row }">{{ row.deviceCount ?? 0 }} 台</template>
        </el-table-column>
        <el-table-column label="最近执行" prop="lastRunTime" align="center" width="165">
          <template #default="{ row }">
            <span v-if="row.lastRunTime">{{ row.lastRunTime }}</span>
            <span v-else class="cell-muted">从未执行</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" prop="status" align="center" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === '1' ? 'success' : 'info'" size="small">
              {{ row.status === '1' ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('操作')" align="center" fixed="right" width="170">
          <template #default="{ row }">
            <el-tooltip content="查看执行信息" placement="top">
              <el-button link type="primary" icon="View" @click="handleViewDetail(row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('修改')" placement="top">
              <el-button v-permi="['device:inspectPolicy:update']" link type="success" icon="Edit" @click="handleUpdate(row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('删除')" placement="top">
              <el-button v-permi="['device:inspectPolicy:delete']" link type="danger" icon="Delete" @click="handleDelete(row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <Pagination
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        :total="total"
        @pagination="getList"
      />
    </el-card>

    <!-- 策略详情与执行信息：点「查看执行信息」后弹出 -->
    <ADetail
      v-model="detailDialog.visible"
      :title="detailDialog.title"
      :data="detailData"
      :fields="[]"
      mode="dialog"
      size="xl"
      :column="3"
    >
      <template #content>
        <div v-loading="detailLoading" class="inspect-detail">
          <!-- 第一段：策略参数。用紧凑的 label:value 网格，避免 el-descriptions 三列把短字段撑得很空 -->
          <div class="param-grid">
            <div class="param-item">
              <span class="param-label">判定方式</span>
              <span class="param-value">{{ policyDetail?.judgeModeName || '—' }}</span>
            </div>
            <div class="param-item">
              <span class="param-label">连续失败阈值（次）</span>
              <span class="param-value">{{ needFailThreshold(policyDetail?.judgeMode) ? `${policyDetail?.failThreshold} 次` : '不适用' }}</span>
            </div>
            <div class="param-item">
              <span class="param-label">离线时长阈值（分钟）</span>
              <span class="param-value">{{ needOfflineMinutes(policyDetail?.judgeMode) ? `${policyDetail?.offlineMinutes} 分钟` : '不适用' }}</span>
            </div>
            <div class="param-item">
              <span class="param-label">开始时间</span>
              <span class="param-value">{{ policyDetail?.inspectStartTime || '—' }}</span>
            </div>
            <div class="param-item">
              <span class="param-label">巡检间隔（分钟）</span>
              <span class="param-value">{{ policyDetail?.inspectIntervalMinutes }} 分钟</span>
            </div>
            <div class="param-item">
              <span class="param-label">巡检次数（次）</span>
              <span class="param-value">{{ policyDetail?.inspectTimes }} 次</span>
            </div>
            <div class="param-item">
              <span class="param-label">抑制窗口（小时）</span>
              <span class="param-value">{{ policyDetail?.suppressHours }} 小时</span>
            </div>
            <div class="param-item">
              <span class="param-label">自动关单</span>
              <span class="param-value">{{ policyDetail?.autoClose === '1' ? '是' : '否' }}</span>
            </div>
            <div class="param-item is-wide">
              <span class="param-label">关联分组</span>
              <span class="param-value">{{ policyDetail?.groupNames?.length ? policyDetail.groupNames.join('、') : '未关联' }}</span>
            </div>
          </div>

          <!-- 第二段：三张统计卡 -->
          <el-row :gutter="12" class="mt-4">
            <el-col :span="8">
              <div class="stat-card">
                <div class="stat-label">关联分组</div>
                <div class="stat-value">{{ summary?.groupCount ?? 0 }} 个</div>
              </div>
            </el-col>
            <el-col :span="8">
              <div class="stat-card">
                <div class="stat-label">覆盖设备</div>
                <div class="stat-value">{{ summary?.deviceCount ?? 0 }} 台</div>
              </div>
            </el-col>
            <el-col :span="8">
              <div class="stat-card">
                <div class="stat-label">当前命中</div>
                <div v-if="summary && summary.abnormalCount != null" class="stat-value" :class="summary.abnormalCount > 0 ? 'is-danger' : 'is-success'">
                  {{ summary.abnormalCount }} 台
                </div>
                <div v-else class="stat-value cell-muted">—</div>
                <div class="stat-tip">
                  {{ summary && summary.latestStartTime ? `最近一次巡检 ${summary.latestStartTime}` : '该策略还没有执行记录' }}
                </div>
              </div>
            </el-col>
          </el-row>

          <!-- 最近一次执行摘要 -->
          <el-alert
            v-if="summary && summary.latestRecordId"
            :type="summary.latestResult === '1' ? 'success' : 'error'"
            :closable="false"
            show-icon
            class="mt-3"
            :title="latestSummaryTitle"
          />

          <!-- 第三段：执行记录 -->
          <InspectRecordTable :policy-id="detailPolicyId" @select="handleRecordSelect" />

          <!-- 第四段：设备级明细 -->
          <InspectDetailTable :record="selectedRecord" />
        </div>
      </template>
    </ADetail>

    <InspectPolicyForm ref="policyFormRef" :policy-id="editingId" @saved="getList" />
  </div>
</template>

<script setup lang="ts" name="InspectPolicy">
import {
  deleteInspectPolicies,
  getInspectPolicy,
  getInspectSummary,
  pageInspectPolicies
} from '@/api/business/device/inspectPolicyApi'
import type {
  DeviceInspectPolicyQuery,
  DeviceInspectPolicySummaryVo,
  DeviceInspectPolicyVo,
  DeviceInspectRecordVo
} from '@/api/business/device/inspectPolicyTypes'
import { showConfirm, showMsgSuccess } from '@/utils/modal'
import InspectDetailTable from './InspectDetailTable.vue'
import InspectPolicyForm from './InspectPolicyForm.vue'
import InspectRecordTable from './InspectRecordTable.vue'

const { t } = useI18n()
const { tableHeight, queryFormRef, showSearch } = useTableHeight()

/** 判定方式选项 */
const judgeModeOptions = [
  { label: '连续失败次数', value: '1' },
  { label: '离线持续时长', value: '2' },
  { label: '两者满足其一', value: '3' }
]

/** 启用状态选项 */
const statusOptions = [
  { label: '启用', value: '1' },
  { label: '停用', value: '0' }
]

// =========== 查询相关 ===========

const queryParams = ref<DeviceInspectPolicyQuery>({
  pageNum: 1,
  pageSize: 10,
  orderByColumn: 'createTime',
  isAsc: 'desc',
  searchValue: undefined,
  policyName: undefined,
  judgeMode: undefined,
  status: undefined
})

const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

const resetQuery = () => {
  queryFormRef.value?.resetFields()
  handleQuery()
}

// =========== 表格数据相关 ===========

const isLoading = ref(true)
const policyList = ref<DeviceInspectPolicyVo[]>([])
const total = ref(0)
const policyTableRef = ref()
const selectionItems = ref<DeviceInspectPolicyVo[]>([])

const handleSelectionChange = (selection: DeviceInspectPolicyVo[]) => {
  selectionItems.value = selection
}

/**
 * 点击行直接查看执行信息：比「先选中行再点按钮」少一步，
 * 因为这一页的主要用途就是看某条策略最近跑得怎么样。
 * @param row 当前行
 */
const handleCurrentChange = (row?: DeviceInspectPolicyVo) => {
  if (row) {
    handleViewDetail(row)
  }
}

const getList = async () => {
  isLoading.value = true
  const [err, data] = await pageInspectPolicies(queryParams.value)
  if (!err) {
    policyList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

const handleDelete = async (row?: DeviceInspectPolicyVo) => {
  const idsToDelete = row ? [row.id] : selectionItems.value.map((item) => item.id)
  if (idsToDelete.length === 0) return
  const names = row ? row.policyName : selectionItems.value.map((item) => item.policyName).join(', ')
  const [confirmErr] = await showConfirm(
    `${t('是否确认删除')}「${names}」？仍有设备分组关联该策略时无法删除，请先在分组中解除关联`
  )
  if (confirmErr) return

  const [deleteErr] = await deleteInspectPolicies(idsToDelete)
  if (!deleteErr) {
    showMsgSuccess(t('message.deleteSuccess'))
    await getList()
  }
}

// =========== 新增与修改 ===========

const policyFormRef = ref<InstanceType<typeof InspectPolicyForm>>()
const editingId = ref<string | number | undefined>(undefined)

const handleAdd = () => {
  editingId.value = undefined
  policyFormRef.value?.open()
}

const handleUpdate = (row?: DeviceInspectPolicyVo) => {
  const target = row || selectionItems.value[0]
  if (!target) return
  editingId.value = target.id
  policyFormRef.value?.open(target.id)
}

// =========== 详情与执行信息 ===========

const detailDialog = ref<DialogState>({ visible: false, title: '' })
const detailLoading = ref(false)
const detailPolicyId = ref<string | number | undefined>(undefined)
const policyDetail = ref<DeviceInspectPolicyVo>()
const summary = ref<DeviceInspectPolicySummaryVo>()
const selectedRecord = ref<DeviceInspectRecordVo>()

/** ADetail 的 data 只用于撑标题，内容全部走 content 插槽 */
const detailData = computed(() => ({}))

const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'policyName', label: '策略名称' },
  { prop: 'judgeModeName', label: '判定方式' },
  { prop: 'failThreshold', label: '连续失败次数阈值（次）' },
  { prop: 'offlineMinutes', label: '离线持续时间阈值（分钟）' },
  { prop: 'inspectStartTime', label: '巡检开始时间' },
  { prop: 'inspectIntervalMinutes', label: '巡检间隔（分钟）' },
  { prop: 'inspectTimes', label: '巡检次数（次）' },
  { prop: 'suppressHours', label: '重复抑制窗口（小时）' },
  { prop: 'autoClose', label: '恢复后自动关单' },
  { prop: 'scheduleDesc', label: '巡检时段' },
  { prop: 'status', label: '启用状态' },
  { prop: 'remark', label: '备注' }
])

/** 最近一次执行的一句话摘要，放在统计卡下方 */
const latestSummaryTitle = computed(() => {
  const s = summary.value
  if (!s || !s.latestRecordId) return ''
  const cost = s.latestCostMs != null ? `${(s.latestCostMs / 1000).toFixed(1)} 秒` : '耗时未知'
  const result = s.latestResult === '1' ? '成功' : '失败'
  const fail = s.latestResult === '1' ? '' : `：${s.latestFailReason || '未记录原因'}`
  return `最近一次执行${result}，耗时 ${cost}；巡检 ${s.deviceCount ?? 0} 台设备，命中 ${s.abnormalCount ?? 0} 台，生成工单 ${s.latestHitCount ?? 0} 张，抑制跳过 ${s.latestSuppressCount ?? 0} 台${fail}`
})

const handleViewDetail = async (row: DeviceInspectPolicyVo) => {
  detailPolicyId.value = row.id
  selectedRecord.value = undefined
  policyDetail.value = row
  summary.value = undefined
  detailDialog.value.title = `策略详情与执行信息 - ${row.policyName}`
  detailDialog.value.visible = true

  detailLoading.value = true
  // 同时拉策略完整信息与执行汇总：列表行里的字段不全（比如备注），详情要以库里为准
  const [[policyErr, policyData], [summaryErr, summaryData]] = await Promise.all([
    getInspectPolicy(row.id),
    getInspectSummary(row.id)
  ])
  if (!policyErr && policyData) {
    policyDetail.value = policyData
  }
  if (!summaryErr && summaryData) {
    summary.value = summaryData
  }
  detailLoading.value = false
}

const handleRecordSelect = (record?: DeviceInspectRecordVo) => {
  selectedRecord.value = record
}

/**
 * 判定方式是否包含「连续失败次数」
 * @param judgeMode 判定方式编码
 * @returns 是否显示该阈值
 */
const needFailThreshold = (judgeMode?: string) => ['1', '3'].includes(judgeMode || '')

/**
 * 判定方式是否包含「离线时长」
 * @param judgeMode 判定方式编码
 * @returns 是否显示该阈值
 */
const needOfflineMinutes = (judgeMode?: string) => ['2', '3'].includes(judgeMode || '')

onMounted(() => {
  getList()
})
</script>

<style scoped>
.cell-muted {
  color: var(--el-text-color-secondary);
}

.inspect-detail {
  min-height: 200px;
}

/* 策略参数用紧凑网格：短字段不再被描述表的三等分撑开两侧空白 */
.param-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 8px 16px;
  padding: 10px 14px;
  background: var(--el-fill-color-lighter);
  border-radius: 6px;
}

.param-item {
  display: flex;
  gap: 8px;
  align-items: baseline;
  min-width: 0;
  font-size: 13px;
  line-height: 20px;

  &.is-wide {
    grid-column: 1 / -1;
  }
}

.param-label {
  flex-shrink: 0;
  color: var(--el-text-color-secondary);
}

.param-value {
  overflow: hidden;
  color: var(--el-text-color-primary);
  white-space: nowrap;
  text-overflow: ellipsis;
}

.stat-card {
  padding: 14px 16px;
  background: var(--el-fill-color-lighter);
  border-radius: 6px;
}

.stat-label {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.stat-value {
  margin-top: 6px;
  font-size: 24px;
  font-weight: 600;
  line-height: 1.2;
}

.stat-value.is-danger {
  color: var(--el-color-danger);
}

.stat-value.is-success {
  color: var(--el-color-success);
}

.stat-tip {
  margin-top: 4px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
</style>

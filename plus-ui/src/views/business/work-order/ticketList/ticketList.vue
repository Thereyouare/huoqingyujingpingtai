<!-- 工单列表（全量查询：筛选 / 详情 / 转派 / 作废；不提供新建与删除） -->
<template>
  <div>
    <!-- 统计卡片：状态数量，点击按状态筛选 -->
    <el-row :gutter="10" class="mb-2">
      <el-col v-for="card in statCards" :key="card.key" :xs="12" :sm="8" :md="4">
        <el-card shadow="hover" class="cursor-pointer" :class="{ 'stats-active': queryParams.status === card.key }" @click="clickStatCard(card.key)">
          <div class="flex items-center justify-between">
            <div>
              <div class="text-2xl font-bold" :class="card.cls">{{ card.value }}</div>
              <div class="text-xs text-gray-500 mt-1">{{ card.label }}</div>
            </div>
            <el-icon :size="28" :class="card.cls"><component :is="card.icon" /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="8" :md="4">
        <el-card shadow="hover" class="cursor-pointer" @click="openStatsDialog">
          <div class="flex items-center justify-between">
            <div>
              <div class="text-2xl font-bold text-primary">{{ statistics?.avgDisposalMinutes != null ? statistics.avgDisposalMinutes : '-' }}</div>
              <div class="text-xs text-gray-500 mt-1">{{ t('平均处置(分钟)') }}</div>
            </div>
            <el-icon :size="28" class="text-primary"><TrendCharts /></el-icon>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="工单编号" prop="orderNo" v-model="queryParams.orderNo" @input="handleQuery"></AFormInput>
      <AFormSelect label="工单来源" v-model="queryParams.sourceType" prop="sourceType" :options="workorder_source_type" @change="handleQuery"></AFormSelect>
      <AFormSelect label="状态" v-model="queryParams.status" prop="status" :options="workorder_status" @change="handleQuery"></AFormSelect>
      <AFormSelect label="紧急程度" v-model="queryParams.level" prop="level" :options="workorder_alarm_level" @change="handleQuery"></AFormSelect>
      <AFormSelect label="设备分组" v-model="queryParams.groupId" prop="groupId" :options="groupOptions" @change="handleQuery"></AFormSelect>
      <AFormDate v-model="dateRangeDispatchTime" prop="dispatchTime" type="daterange" label="派发时间" @change="handleQuery"></AFormDate>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5">
            <el-button v-permi="['workorder:workOrder:export']" type="warning" plain icon="Download" @click="handleExport">
              {{ t('导出') }}
            </el-button>
          </el-col>
          <TableToolbar
            v-model:showSearch="showSearch"
            @reset-query="resetQuery"
            @query-table="getList"
            :table-columns="detailFields"
            :table-data="orderList"
          ></TableToolbar>
        </el-row>
      </template>

      <el-table v-loading="isLoading" :data="orderList" :height="tableHeight" stripe>
        <el-table-column :label="t('orderNo', '工单编号')" prop="orderNo" align="center" width="145" />
        <el-table-column :label="t('sourceType', '工单来源')" prop="sourceType" align="center" width="110">
          <template #default="{ row }">
            <DictTag :options="workorder_source_type" :value="row.sourceType" />
          </template>
        </el-table-column>
        <!-- 设备类工单没有告警等级，一律显示 — -->
        <el-table-column :label="t('level', '紧急程度')" prop="level" align="center" width="90">
          <template #default="{ row }">
            <DictTag v-if="row.level" :options="workorder_alarm_level" :value="row.level" />
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('groupName', '设备分组')" prop="groupName" align="center" min-width="130" show-overflow-tooltip>
          <template #default="{ row }">{{ row.groupName || row.regionName || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('assigneeUserName', '处置人')" prop="assigneeUserName" align="center" width="95">
          <template #default="{ row }">{{ row.assigneeUserName || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('auditorUserName', '审核人')" prop="auditorUserName" align="center" width="95">
          <template #default="{ row }">{{ row.auditorUserName || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('status', '状态')" prop="status" align="center" width="95">
          <template #default="{ row }">
            <DictTag :options="workorder_status" :value="row.status" />
          </template>
        </el-table-column>
        <el-table-column :label="t('dispatchTime', '派发时间')" prop="dispatchTime" align="center" width="160" />
        <el-table-column :label="t('createTime', '创建时间')" prop="createTime" align="center" width="160" />
        <el-table-column :label="t('操作')" align="center" fixed="right" width="170">
          <template #default="{ row }">
            <!-- 仅处理中可转派；作废仅管理员（权限 + 后端 canVoid 双重约束） -->
            <el-button v-if="row.canTransfer" v-permi="['workorder:workOrder:dispose']" link type="warning" icon="Sort" @click="openTransfer(row)">
              {{ t('转派') }}
            </el-button>
            <el-button v-if="row.canVoid" v-permi="['workorder:workOrder:void']" link type="danger" icon="CircleClose" @click="openVoid(row)">
              {{ t('作废') }}
            </el-button>
            <el-button v-permi="['workorder:workOrder:query']" link type="primary" icon="View" @click="handleView(row)">
              {{ t('详情') }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <!-- 工单详情对话框（告警画面 + 工单信息 + 处置记录 + 留痕时间轴） -->
    <AModal v-model="viewDialog.visible" :title="viewDialog.title" :show-footer="false" width="820px">
      <div v-if="detail.alarmTicket?.imageUrl" class="mb-3 flex items-start gap-3">
        <ImagePreview :src="detail.alarmTicket.imageUrl" :width="280" :height="180" />
        <el-descriptions :column="1" border class="flex-1">
          <el-descriptions-item :label="t('alarmNo', '告警编号')">{{ detail.alarmTicket.ticketNo || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('algoResultName', '识别结果')">
            {{ detail.alarmTicket.algoResultName || detail.alarmTicket.alarmType || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('alarmLevel', '告警等级')">
            <DictTag :options="workorder_alarm_level" :value="detail.alarmTicket.level" />
          </el-descriptions-item>
          <el-descriptions-item :label="t('alarmTime', '告警时间')">{{ detail.alarmTicket.alarmTime || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('auditUserName', '复核人')">{{ detail.alarmTicket.auditUserName || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <el-descriptions :column="2" border :title="t('工单信息')">
        <el-descriptions-item :label="t('orderNo', '工单编号')">{{ detail.workOrder?.orderNo }}</el-descriptions-item>
        <el-descriptions-item :label="t('status', '状态')">
          <DictTag :options="workorder_status" :value="detail.workOrder?.status" />
        </el-descriptions-item>
        <el-descriptions-item :label="t('sourceType', '工单来源')">
          <DictTag :options="workorder_source_type" :value="detail.workOrder?.sourceType" />
        </el-descriptions-item>
        <el-descriptions-item :label="t('sourceDetail', '来源说明')">{{ detail.workOrder?.sourceDetail || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('dispatchUserName', '派发人')">{{ detail.workOrder?.dispatchUserName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('dispatchTime', '派发时间')">{{ detail.workOrder?.dispatchTime || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('assigneeUserName', '处置人')">{{ detail.workOrder?.assigneeUserName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('auditorUserName', '审核人')">{{ detail.workOrder?.auditorUserName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('dispatchRemark', '派发说明')" :span="2">{{ detail.workOrder?.dispatchRemark || '-' }}</el-descriptions-item>
        <el-descriptions-item v-if="detail.workOrder?.voidReason" :label="t('voidReason', '作废原因')" :span="2">
          {{ detail.workOrder.voidReason }}
        </el-descriptions-item>
      </el-descriptions>

      <div v-if="detail.disposals?.length" class="mt-3">
        <div class="mb-2 font-bold">{{ t('处置记录') }}</div>
        <el-descriptions v-for="d in detail.disposals" :key="d.id" :column="2" border class="mb-2">
          <el-descriptions-item :label="t('handlerUserName', '处置人')">{{ d.handlerUserName }}</el-descriptions-item>
          <el-descriptions-item :label="t('handlerTime', '提交时间')">{{ d.handlerTime }}</el-descriptions-item>
          <el-descriptions-item :label="t('fireStatus', '火情现状')">
            <DictTag :options="workorder_fire_status" :value="d.fireStatus" />
          </el-descriptions-item>
          <el-descriptions-item :label="t('disposeResult', '处置结论')">
            <DictTag :options="workorder_dispose_result" :value="d.disposeResult" />
          </el-descriptions-item>
          <el-descriptions-item :label="t('handlerResult', '处置说明')" :span="2">{{ d.handlerResult }}</el-descriptions-item>
          <el-descriptions-item v-if="d.handlerImages" :label="t('handlerImages', '现场照片')" :span="2">
            <ImagePreview v-for="(img, i) in d.handlerImages.split(',')" :key="i" :src="img" :width="80" :height="60" class="mr-1" />
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <div class="mt-3">
        <div class="mb-2 font-bold">{{ t('流转留痕') }}</div>
        <el-timeline>
          <el-timeline-item
            v-for="(node, i) in detail.logs || []"
            :key="node.id || i"
            :timestamp="`${node.createTime || ''}  ${node.operatorName || ''}`"
            :type="i === (detail.logs?.length || 0) - 1 ? 'primary' : undefined"
          >
            <div class="font-bold">{{ node.nodeName }}</div>
            <div v-if="node.logContent" class="text-sm opacity-75">{{ node.logContent }}</div>
          </el-timeline-item>
        </el-timeline>
      </div>
    </AModal>

    <!-- 转派对话框（仅处理中） -->
    <AModal
      v-model="transferDialog.visible"
      :title="transferDialog.title"
      :loading="buttonLoading"
      @confirm="submitTransfer"
      @cancel="transferDialog.visible = false"
    >
      <el-alert :title="t('transferTip', '转派后该工单归新处置人处理')" type="warning" show-icon class="mb-2" :closable="false" />
      <el-form ref="transferFormRef" :model="transferForm" :rules="transferRules" label-width="auto">
        <el-form-item :label="t('新处置人')" prop="assigneeUserId">
          <UserSelect v-model="assignee" show-inline-tags :button-text="t('选择处置人')" @confirm-call-back="handleAssigneeSelect" />
        </el-form-item>
        <AFormInput
          label="转派原因"
          v-model="transferForm.transferReason"
          type="textarea"
          :maxlength="512"
          prop="transferReason"
          span="24"
          :placeholder="t('请说明转派原因，不少于10个字符')"
        ></AFormInput>
      </el-form>
    </AModal>

    <!-- 作废对话框（仅管理员，二次确认由弹窗触发） -->
    <AModal
      v-model="voidDialog.visible"
      :title="voidDialog.title"
      :loading="buttonLoading"
      @confirm="submitVoid"
      @cancel="voidDialog.visible = false"
    >
      <el-alert
        :title="t('voidTip', '作废后该工单不再流转，关联告警退回待复核，需要重新确认派单')"
        type="error"
        show-icon
        class="mb-2"
        :closable="false"
      />
      <el-form ref="voidFormRef" :model="voidForm" :rules="voidRules" label-width="auto">
        <AFormInput
          label="作废原因"
          v-model="voidForm.voidReason"
          type="textarea"
          :maxlength="512"
          prop="voidReason"
          span="24"
          :placeholder="t('请说明作废原因，不少于10个字符')"
        ></AFormInput>
      </el-form>
    </AModal>

    <!-- 处置统计弹窗（按处置人） -->
    <AModal v-model="statsDialog.visible" :title="statsDialog.title" :show-footer="false" width="560px">
      <el-table :data="statistics?.assigneeStats || []" max-height="400" stripe>
        <el-table-column type="index" :label="t('序号')" align="center" width="60" />
        <el-table-column :label="t('assigneeUserName', '处置人')" prop="assigneeUserName" align="center" />
        <el-table-column :label="t('处置工单数')" prop="totalCount" align="center" width="110" />
        <el-table-column :label="t('平均处置时长(分钟)')" align="center" width="150">
          <template #default="{ row }">{{ row.avgDisposalMinutes != null ? row.avgDisposalMinutes : '-' }}</template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!statistics?.assigneeStats?.length" :description="t('暂无已完成工单统计数据')" :image-size="80" />
    </AModal>
  </div>
</template>

<script setup lang="ts" name="TicketList">
import { pageWorkOrders, getWorkOrder, transferWorkOrder, voidWorkOrder, getWorkOrderStatistics } from '@/api/business/work-order/workOrder/workOrderApi'
import type { WorkOrderQuery, WorkOrderVo, WorkOrderDetailVo, WorkOrderStatisticsVo, WorkOrderTransferBo, WorkOrderVoidBo } from '@/api/business/work-order/workOrder/workOrderTypes'
import { listDeviceGroups } from '@/api/business/device/deviceGroupApi'
import { toValidate } from '@/utils/to'
import { showMsgSuccess } from '@/utils/modal'
import { useRoute } from 'vue-router'

/** 工单相关字典 */
const {
  workorder_alarm_level,
  workorder_source_type,
  workorder_status,
  workorder_fire_status,
  workorder_dispose_result,
  sys_boolean_flag
} = useDict(
  'workorder_alarm_level',
  'workorder_source_type',
  'workorder_status',
  'workorder_fire_status',
  'workorder_dispose_result',
  'sys_boolean_flag'
)

const { t } = useI18n()
const route = useRoute()

// 使用表格高度处理钩子
const { tableHeight, queryFormRef, showSearch } = useTableHeight()

// =========== 工单查询相关 ===========

const queryParams = ref<WorkOrderQuery>({
  pageNum: 1,
  pageSize: 10,
  orderNo: undefined,
  sourceType: undefined,
  status: undefined,
  level: undefined,
  groupId: undefined
})

/** 派发时间范围（转成 beginDispatchTime / endDispatchTime 两个独立参数，不再拼进 params） */
const dateRangeDispatchTime = ref<[ElDateModelType, ElDateModelType]>(['', ''])

/** 设备分组下拉（用于按分组筛选） */
const groupOptions = ref<{ label: string; value: string }[]>([])

/** 加载分组下拉（失败静默，不影响列表） */
const loadGroupOptions = async () => {
  const [err, data] = await listDeviceGroups()
  if (!err && data) {
    groupOptions.value = data.map(g => ({ label: g.groupName, value: String(g.id) }))
  }
}

const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

const resetQuery = () => {
  dateRangeDispatchTime.value = ['', '']
  queryFormRef.value?.resetFields()
  handleQuery()
}

// =========== 表格数据相关 ===========
const isLoading = ref(true)
const orderList = ref<WorkOrderVo[]>([])
const total = ref(0)

/** 查询工单列表 */
const getList = async () => {
  isLoading.value = true
  const [begin, end] = dateRangeDispatchTime.value
  queryParams.value.beginDispatchTime = begin ? `${begin} 00:00:00` : undefined
  queryParams.value.endDispatchTime = end ? `${end} 23:59:59` : undefined
  const [err, data] = await pageWorkOrders(queryParams.value)
  if (!err) {
    orderList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

// =========== 详情相关 ===========
const viewDialog = ref<DialogState>({ visible: false, title: '' })
const detail = ref<Partial<WorkOrderDetailVo>>({})

/** 查看工单详情 */
const handleView = async (row: WorkOrderVo) => {
  const [err, data] = await getWorkOrder(row.id)
  if (!err) {
    detail.value = data
    viewDialog.value.title = `${t('工单详情')} - ${row.orderNo}`
    viewDialog.value.visible = true
  }
}

// =========== 转派相关 ===========
const buttonLoading = ref(false)
const transferDialog = ref<DialogState>({ visible: false, title: '' })
const transferForm = ref<WorkOrderTransferBo>({ workOrderId: '' })
const transferFormRef = ref<ElFormInstance>()
/** 处置人选择对象（UserSelect 单选返回用户对象） */
const assignee = ref<any>(null)

/** 转派校验规则（新处置人与原因均必填，原因不少于10字符） */
const transferRules = ref<ElFormRules>({
  assigneeUserId: [{ required: true, message: t('请选择新处置人'), trigger: 'change' }],
  transferReason: [
    { required: true, message: t('转派原因不能为空'), trigger: 'blur' },
    { min: 10, message: t('转派原因不少于10个字符'), trigger: 'blur' }
  ]
})

/** 打开转派对话框 */
const openTransfer = (row: WorkOrderVo) => {
  transferForm.value = { workOrderId: row.id }
  assignee.value = null
  transferDialog.value.title = `${t('转派')} - ${row.orderNo}`
  transferDialog.value.visible = true
}

/** 处置人选择回调 */
const handleAssigneeSelect = (val: any) => {
  if (val && typeof val === 'object') {
    transferForm.value.assigneeUserId = val.userId
    transferForm.value.assigneeUserName = val.nickName || val.userName
  } else {
    transferForm.value.assigneeUserId = undefined
    transferForm.value.assigneeUserName = undefined
  }
}

/** 提交转派 */
const submitTransfer = async () => {
  const [validateErr] = await toValidate(transferFormRef)
  if (validateErr) return

  buttonLoading.value = true
  const [err] = await transferWorkOrder(transferForm.value)
  if (!err) {
    showMsgSuccess(t('工单已转派'))
    transferDialog.value.visible = false
    await getList()
  }
  buttonLoading.value = false
}

// =========== 作废相关（仅管理员） ===========
const voidDialog = ref<DialogState>({ visible: false, title: '' })
const voidForm = ref<WorkOrderVoidBo>({ workOrderId: '' })
const voidFormRef = ref<ElFormInstance>()

/** 作废校验规则（原因必填不少于10字符） */
const voidRules = ref<ElFormRules>({
  voidReason: [
    { required: true, message: t('作废原因不能为空'), trigger: 'blur' },
    { min: 10, message: t('作废原因不少于10个字符'), trigger: 'blur' }
  ]
})

/** 打开作废对话框 */
const openVoid = (row: WorkOrderVo) => {
  voidForm.value = { workOrderId: row.id }
  voidDialog.value.title = `${t('作废工单')} - ${row.orderNo}`
  voidDialog.value.visible = true
}

/** 提交作废（作废后关联告警退回待复核，由后端同一事务处理） */
const submitVoid = async () => {
  const [validateErr] = await toValidate(voidFormRef)
  if (validateErr) return

  buttonLoading.value = true
  const [err] = await voidWorkOrder(voidForm.value)
  if (!err) {
    showMsgSuccess(t('工单已作废，关联告警已退回待复核'))
    voidDialog.value.visible = false
    await getList()
    await loadStatistics()
  }
  buttonLoading.value = false
}

/** 导出工单列表 */
const handleExport = () => {
  const [begin, end] = dateRangeDispatchTime.value
  const exportQuery: WorkOrderQuery = {
    ...queryParams.value,
    beginDispatchTime: begin ? `${begin} 00:00:00` : undefined,
    endDispatchTime: end ? `${end} 23:59:59` : undefined
  }
  useDownload().exportExcel(t('工单'), '/workorder/workOrder/exportWorkOrders', exportQuery)
}

/** 导出列配置 */
const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'orderNo', label: t('orderNo', '工单编号') },
  { prop: 'sourceType', label: t('sourceType', '工单来源') },
  { prop: 'groupName', label: t('groupName', '设备分组') },
  { prop: 'assigneeUserName', label: t('assigneeUserName', '处置人') },
  { prop: 'auditorUserName', label: t('auditorUserName', '审核人') },
  { prop: 'status', label: t('status', '状态') },
  { prop: 'dispatchTime', label: t('dispatchTime', '派发时间'), type: 'datetime' }
])

// =========== 工单统计 ===========
const statistics = ref<WorkOrderStatisticsVo>()

/** 统计卡片配置（状态 key 与 workorder_status 一致） */
const statCards = computed(() => {
  const sc = statistics.value?.statusCounts || {}
  return [
    { key: '0', label: t('待处理'), value: sc['0'] || 0, icon: 'Bell', cls: 'text-warning' },
    { key: '1', label: t('处理中'), value: sc['1'] || 0, icon: 'Loading', cls: 'text-primary' },
    { key: '2', label: t('待审核'), value: sc['2'] || 0, icon: 'Stamp', cls: 'text-warning' },
    { key: '3', label: t('已完成'), value: sc['3'] || 0, icon: 'CircleCheck', cls: 'text-success' }
  ]
})

const statsDialog = ref<DialogState>({ visible: false, title: '' })

/** 加载统计数据（失败静默，不影响列表） */
const loadStatistics = async () => {
  const [err, data] = await getWorkOrderStatistics()
  if (!err) statistics.value = data
}

/** 点击统计卡片：按状态筛选 */
const clickStatCard = (key: string) => {
  queryParams.value.status = queryParams.value.status === key ? undefined : key
  handleQuery()
}

/** 打开处置统计弹窗 */
const openStatsDialog = () => {
  statsDialog.value.title = t('处置统计')
  statsDialog.value.visible = true
}

// =========== 生命周期 ===========
onMounted(async () => {
  loadGroupOptions()
  getList()
  loadStatistics()
  // 支持从告警列表跳转自动打开详情（query.orderId）
  const orderId = route.query.orderId as string
  if (orderId) {
    const [err, data] = await getWorkOrder(orderId)
    if (!err) {
      detail.value = data
      viewDialog.value.title = `${t('工单详情')} - ${data.workOrder?.orderNo || ''}`
      viewDialog.value.visible = true
    }
  }
})

onActivated(() => {
  if (isLoading.value) return
  getList()
  loadStatistics()
})
</script>

<style lang="scss" scoped>
.stats-active {
  border: 1px solid var(--el-color-primary);
}
</style>

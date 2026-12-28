<!-- 待审核工单（指定审核人视角：AI 画面与现场照片同屏对照，通过或退回） -->
<template>
  <div>
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="工单编号" v-model="queryParams.orderNo" prop="orderNo" @input="handleQuery"></AFormInput>
      <AFormSelect label="工单来源" v-model="queryParams.sourceType" prop="sourceType" :options="workorder_source_type" @change="handleQuery"></AFormSelect>
      <AFormInput label="区域名称" v-model="queryParams.regionName" prop="regionName" @input="handleQuery"></AFormInput>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <TableToolbar
            v-model:showSearch="showSearch"
            @reset-query="resetQuery"
            @query-table="getList"
            :table-columns="detailFields"
            :table-data="orderList"
          ></TableToolbar>
        </el-row>
        <el-alert
          :title="t('auditTip', '这里只有派单时指定你为审核人的工单；超过 2 小时未审核会标红')"
          type="info"
          show-icon
          :closable="false"
        />
      </template>

      <el-table v-loading="isLoading" :data="orderList" :height="tableHeight" stripe>
        <el-table-column :label="t('orderNo', '工单编号')" prop="orderNo" align="center" width="150" />
        <el-table-column :label="t('sourceType', '工单来源')" prop="sourceType" align="center" width="110">
          <template #default="{ row }">
            <DictTag :options="workorder_source_type" :value="row.sourceType" />
          </template>
        </el-table-column>
        <!-- 设备类工单没有告警等级，统一显示 — -->
        <el-table-column :label="t('level', '紧急程度')" prop="level" align="center" width="90">
          <template #default="{ row }">
            <DictTag v-if="row.level" :options="workorder_alarm_level" :value="row.level" />
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('assigneeUserName', '处置人')" prop="assigneeUserName" align="center" width="100">
          <template #default="{ row }">{{ row.assigneeUserName || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('groupName', '设备分组')" prop="groupName" align="center" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">{{ row.groupName || row.regionName || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('dispatchUserName', '派发人')" prop="dispatchUserName" align="center" width="95">
          <template #default="{ row }">{{ row.dispatchUserName || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('finishTime', '提交处置时间')" prop="finishTime" align="center" width="160" />
        <!-- 等待时长：提交后等审核的时长，超过 2 小时标红（审核慢了就是问题） -->
        <el-table-column :label="t('waitDuration', '等待时长')" align="center" width="120">
          <template #default="{ row }">
            <span :class="waitInfo(row).cls">{{ waitInfo(row).text }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('rejectCount', '退回次数')" prop="rejectCount" align="center" width="90">
          <template #default="{ row }">{{ row.rejectCount || 0 }}</template>
        </el-table-column>
        <el-table-column :label="t('操作')" align="center" fixed="right" width="160">
          <template #default="{ row }">
            <!-- 处置人本人审不了自己的单：canAudit 由后端算，这里只读 -->
            <el-button v-if="row.canAudit" v-permi="['workorder:workOrder:audit']" link type="primary" icon="Checked" @click="openAudit(row)">
              {{ t('审核') }}
            </el-button>
            <el-tooltip :content="t('详情')" placement="top">
              <el-button v-permi="['workorder:workOrder:query']" link type="info" icon="View" @click="openAudit(row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <!-- 审核对话框：左 AI 命中帧、右现场照片并排对照；下方只读处置结论 + 审核结论 -->
    <AModal
      v-model="auditDialog.visible"
      :title="auditDialog.title"
      :loading="buttonLoading"
      :show-footer="canAuditNow"
      width="980px"
      @confirm="submitAudit"
      @cancel="auditDialog.visible = false"
    >
      <div class="mb-3 flex items-stretch gap-3">
        <div class="flex-1">
          <div class="mb-1 font-bold">{{ t('alarmFrame', '告警画面（AI 看到的）') }}</div>
          <ImagePreview v-if="detail.alarmTicket?.imageUrl" :src="detail.alarmTicket.imageUrl" :width="420" :height="280" />
          <div v-else class="empty-box">{{ t('无告警画面') }}</div>
        </div>
        <div class="flex-1">
          <div class="mb-1 font-bold">{{ t('scenePhoto', '现场照片（人看到的）') }}</div>
          <div v-if="disposal?.handlerImages" class="flex flex-wrap gap-2">
            <ImagePreview v-for="(img, i) in disposal.handlerImages.split(',')" :key="i" :src="img" :width="130" :height="100" />
          </div>
          <div v-else class="empty-box">{{ t('未上传现场照片（非必填）') }}</div>
        </div>
      </div>

      <el-descriptions :column="3" border :title="t('处置结果（只读）')">
        <el-descriptions-item :label="t('handlerUserName', '处置人')">{{ disposal?.handlerUserName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('handlerTime', '提交时间')">{{ disposal?.handlerTime || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('handlerCost', '处置耗时(分钟)')">{{ disposal?.handlerCost ?? '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('fireStatus', '火情现状')">
          <DictTag :options="workorder_fire_status" :value="disposal?.fireStatus" />
        </el-descriptions-item>
        <el-descriptions-item :label="t('disposeResult', '处置结论')">
          <DictTag :options="workorder_dispose_result" :value="disposal?.disposeResult" />
        </el-descriptions-item>
        <el-descriptions-item :label="t('burnedArea', '过火面积(亩)')">{{ disposal?.burnedArea ?? '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('needSupport', '是否需要增援')">
          <DictTag :options="sys_boolean_flag" :value="disposal?.needSupport" />
        </el-descriptions-item>
        <el-descriptions-item :label="t('disposalAction', '处置措施')" :span="2">{{ actionLabels(disposal?.disposalAction) }}</el-descriptions-item>
        <el-descriptions-item :label="t('handlerResult', '处置说明')" :span="3">{{ disposal?.handlerResult || '-' }}</el-descriptions-item>
      </el-descriptions>

      <div v-if="detail.workOrder?.lastRejectReason" class="mt-2">
        <el-alert
          :title="`${t('lastRejectReason', '上一次退回原因')}：${detail.workOrder?.lastRejectReason}`"
          type="warning"
          show-icon
          :closable="false"
        />
      </div>

      <!-- 审核结论：只有指定审核人且未在终态时才显示 -->
      <el-form v-if="canAuditNow" ref="auditFormRef" :model="auditForm" :rules="auditRules" label-width="auto" class="mt-3">
        <AFormRadio label="审核结论" v-model="auditForm.conclusion" prop="conclusion" :options="conclusionOptions" span="24"></AFormRadio>
        <AFormInput
          :label="t('auditOpinion', '审核意见')"
          v-model="auditForm.auditOpinion"
          type="textarea"
          :maxlength="512"
          prop="auditOpinion"
          span="24"
          :placeholder="auditForm.conclusion === 'reject' ? t('退回时请说明原因，不少于10个字符') : t('通过时可填写意见，选填')"
        ></AFormInput>
      </el-form>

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
  </div>
</template>

<script setup lang="ts" name="AuditWorkOrder">
import { pagePendingAuditWorkOrders, getWorkOrder, auditPassWorkOrder, auditRejectWorkOrder } from '@/api/business/work-order/workOrder/workOrderApi'
import type { WorkOrderQuery, WorkOrderVo, WorkOrderDetailVo, TicketDisposalVo, WorkOrderAuditBo, WorkOrderRejectBo } from '@/api/business/work-order/workOrder/workOrderTypes'
import { toValidate } from '@/utils/to'
import { showMsgSuccess, showMsgError } from '@/utils/modal'

/** 工单相关字典 */
const {
  workorder_alarm_level,
  workorder_source_type,
  workorder_fire_status,
  workorder_dispose_result,
  workorder_disposal_action,
  sys_boolean_flag
} = useDict(
  'workorder_alarm_level',
  'workorder_source_type',
  'workorder_fire_status',
  'workorder_dispose_result',
  'workorder_disposal_action',
  'sys_boolean_flag'
)

const { t } = useI18n()

// 使用表格高度处理钩子
const { tableHeight, queryFormRef, showSearch } = useTableHeight()

/** 审核结论选项（radio 单选：通过 / 退回） */
const conclusionOptions = computed(() => [
  { label: t('通过'), value: 'pass', tagType: 'success' },
  { label: t('退回'), value: 'reject', tagType: 'danger' }
])

// =========== 查询相关 ===========
/** 查询参数（审核人由服务端强制为当前用户，前端不传） */
const queryParams = ref<WorkOrderQuery>({
  pageNum: 1,
  pageSize: 10,
  orderNo: undefined,
  sourceType: undefined,
  regionName: undefined
})

const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

const resetQuery = () => {
  queryFormRef.value?.resetFields()
  handleQuery()
}

// =========== 表格数据 ===========
const isLoading = ref(true)
const orderList = ref<WorkOrderVo[]>([])
const total = ref(0)

const getList = async () => {
  isLoading.value = true
  const [err, data] = await pagePendingAuditWorkOrders(queryParams.value)
  if (!err) {
    orderList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

/**
 * 等待时长（提交处置→现在的时长），超过 2 小时标红
 * 依据：审核慢了会拖住告警闭环，必须在列表上第一时间看出来
 */
const waitInfo = (row: WorkOrderVo): { text: string; cls: string } => {
  if (!row.finishTime) return { text: '—', cls: '' }
  const waitMs = Date.now() - new Date(row.finishTime).getTime()
  if (waitMs < 0) return { text: '—', cls: '' }
  const waitMin = Math.floor(waitMs / 60000)
  const text = waitMin >= 60 ? `${Math.floor(waitMin / 60)}h${waitMin % 60}m` : `${waitMin}m`
  return waitMin >= 120 ? { text, cls: 'text-red-500 font-bold' } : { text, cls: '' }
}

/** 处置措施多选值回显（库里存逗号分隔编码） */
const actionLabels = (codes?: string): string => {
  if (!codes) return '-'
  return codes
    .split(',')
    .filter(Boolean)
    .map(code => {
      const hit = workorder_disposal_action.find((d: DictItem) => d.value === code)
      return hit?.label || code
    })
    .join('、')
}

// =========== 审核相关 ===========
const auditDialog = ref<DialogState>({ visible: false, title: '' })
const auditFormRef = ref<ElFormInstance>()
const buttonLoading = ref(false)
const detail = ref<Partial<WorkOrderDetailVo>>({})
/** 最近一次处置记录（审核看的就是这一条） */
const disposal = computed<TicketDisposalVo | undefined>(() => {
  const list = detail.value.disposals || []
  return list.length ? list[list.length - 1] : undefined
})
/** 当前是否可审核：状态待审核 + 后端 canAudit（处置人本人不可审） */
const canAuditNow = computed(() => detail.value.workOrder?.canAudit === true)

/** 审核表单 */
const auditForm = ref<{ workOrderId: string | number; conclusion: string; auditOpinion: string }>({
  workOrderId: '',
  conclusion: 'pass',
  auditOpinion: ''
})

/** 审核校验：退回必须填原因且不少于 10 个字符；通过选填 */
const auditRules = computed<ElFormRules>(() => ({
  conclusion: [{ required: true, message: t('请选择审核结论'), trigger: 'change' }],
  auditOpinion:
    auditForm.value.conclusion === 'reject'
      ? [
          { required: true, message: t('退回原因不能为空'), trigger: 'blur' },
          { min: 10, message: t('退回原因不少于10个字符'), trigger: 'blur' }
        ]
      : [{ max: 512, message: t('审核意见最多512个字符'), trigger: 'blur' }]
}))

/** 打开审核对话框（同时拉取详情，保证画面与照片是最新的） */
const openAudit = async (row: WorkOrderVo) => {
  const [err, data] = await getWorkOrder(row.id)
  if (err) return
  detail.value = data
  auditForm.value = { workOrderId: row.id, conclusion: 'pass', auditOpinion: '' }
  auditDialog.value.title = `${t('审核工单')} - ${row.orderNo}`
  auditDialog.value.visible = true
}

/** 提交审核（通过走 auditPass，退回走 auditReject，两个独立接口两个独立 BO） */
const submitAudit = async () => {
  const [validateErr] = await toValidate(auditFormRef)
  if (validateErr) return

  buttonLoading.value = true
  if (auditForm.value.conclusion === 'pass') {
    const bo: WorkOrderAuditBo = { workOrderId: auditForm.value.workOrderId, auditOpinion: auditForm.value.auditOpinion }
    const [err] = await auditPassWorkOrder(bo)
    if (!err) {
      showMsgSuccess(t('审核通过，关联告警已闭环'))
      auditDialog.value.visible = false
      await getList()
    }
  } else {
    const bo: WorkOrderRejectBo = { workOrderId: auditForm.value.workOrderId, rejectReason: auditForm.value.auditOpinion }
    const [err] = await auditRejectWorkOrder(bo)
    if (!err) {
      showMsgSuccess(t('已退回，处置人可修改后重新提交'))
      auditDialog.value.visible = false
      await getList()
    }
  }
  buttonLoading.value = false
}

/** 导出列配置 */
const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'orderNo', label: t('orderNo', '工单编号') },
  { prop: 'sourceType', label: t('sourceType', '工单来源') },
  { prop: 'assigneeUserName', label: t('assigneeUserName', '处置人') },
  { prop: 'finishTime', label: t('finishTime', '提交处置时间'), type: 'datetime' },
  { prop: 'rejectCount', label: t('rejectCount', '退回次数') }
])

// =========== 生命周期 ===========
onMounted(() => {
  getList()
})

onActivated(() => {
  if (isLoading.value) return
  getList()
})
</script>

<style lang="scss" scoped>
.empty-box {
  height: 280px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px dashed var(--el-border-color);
  border-radius: 4px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}
</style>

<!-- 我的工单（处置人视角：接单 / 签到 / 提交处置 / 转派 / 查看留痕） -->
<template>
  <div>
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="工单编号" v-model="queryParams.orderNo" prop="orderNo" @input="handleQuery"></AFormInput>
      <AFormSelect label="工单来源" v-model="queryParams.sourceType" prop="sourceType" :options="workorder_source_type" @change="handleQuery"></AFormSelect>
      <AFormSelect label="紧急程度" v-model="queryParams.level" prop="level" :options="workorder_alarm_level" @change="handleQuery"></AFormSelect>
      <AFormSelect label="签到状态" v-model="queryParams.checkinStatus" prop="checkinStatus" :options="workorder_checkin_status" @change="handleQuery"></AFormSelect>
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
        <!-- 两个标签：未完成 = 待处理/处理中/待审核/已退回；已完成 = 已完成/已作废 -->
        <el-radio-group v-model="activeTab" @change="handleTabChange">
          <el-radio-button value="todo">
            {{ t('unfinished', '未完成') }}{{ todoTotal ? `(${todoTotal})` : '' }}
          </el-radio-button>
          <el-radio-button value="done">{{ t('finished', '已完成') }}</el-radio-button>
        </el-radio-group>
        <!-- 新任务提醒（BR-M06-02：新任务到达时页面给出提示） -->
        <el-alert
          v-if="activeTab === 'todo' && todoTotal > 0"
          class="mt-2"
          :title="t('newTodoTip', `您有 ${todoTotal} 个未完成工单，请及时处置`)"
          type="warning"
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
        <!-- 设备类工单（设备异常/设备故障/节点异常）没有告警等级，统一显示 — -->
        <el-table-column :label="t('level', '紧急程度')" prop="level" align="center" width="90">
          <template #default="{ row }">
            <DictTag v-if="row.level" :options="workorder_alarm_level" :value="row.level" />
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('status', '状态')" prop="status" align="center" width="95">
          <template #default="{ row }">
            <DictTag :options="workorder_status" :value="row.status" />
          </template>
        </el-table-column>
        <el-table-column :label="t('checkinStatus', '签到')" prop="checkinStatus" align="center" width="85">
          <template #default="{ row }">
            <DictTag :options="workorder_checkin_status" :value="row.checkinStatus" />
          </template>
        </el-table-column>
        <el-table-column :label="t('channelName', '通道名称')" prop="channelName" align="center" min-width="130" show-overflow-tooltip>
          <template #default="{ row }">{{ row.channelName || row.sourceDetail || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('dispatchTime', '派发时间')" prop="dispatchTime" align="center" width="160" />
        <el-table-column :label="t('dispatchUserName', '派发人')" prop="dispatchUserName" align="center" width="95">
          <template #default="{ row }">{{ row.dispatchUserName || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('auditorUserName', '审核人')" prop="auditorUserName" align="center" width="95">
          <template #default="{ row }">{{ row.auditorUserName || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('操作')" align="center" fixed="right" width="230">
          <template #default="{ row }">
            <!-- 按钮可见性统一读后端 canXxx 标记，前端不重复判断状态与责任人 -->
            <el-button
              v-if="row.canAccept"
              v-permi="['workorder:workOrder:dispose']"
              link
              type="success"
              icon="Pointer"
              @click="handleAccept(row)"
            >
              {{ t('接单') }}
            </el-button>
            <el-button
              v-if="row.status === '1' && row.checkinStatus !== '1'"
              v-permi="['workorder:workOrder:dispose']"
              link
              type="info"
              icon="Location"
              @click="handleCheckin(row)"
            >
              {{ t('签到') }}
            </el-button>
            <el-button v-if="row.canDispose" v-permi="['workorder:workOrder:dispose']" link type="primary" icon="Edit" @click="openDisposal(row)">
              {{ t('提交处置') }}
            </el-button>
            <el-button v-if="row.canTransfer" v-permi="['workorder:workOrder:dispose']" link type="warning" icon="Sort" @click="openTransfer(row)">
              {{ t('转派') }}
            </el-button>
            <el-tooltip :content="t('详情')" placement="top">
              <el-button v-permi="['workorder:workOrder:query']" link type="info" icon="View" @click="handleView(row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <!-- 提交处置对话框（签到只是留痕，不阻断提交；现场照片非必填） -->
    <AModal
      v-model="disposalDialog.visible"
      :title="disposalDialog.title"
      :loading="buttonLoading"
      width="720px"
      @confirm="submitDisposal"
      @cancel="disposalDialog.visible = false"
    >
      <el-alert
        :title="t('disposalTip', '提交后工单进入待审核，审核通过才算办结；照片非必填，签到不影响提交')"
        type="warning"
        show-icon
        class="mb-2"
        :closable="false"
      />
      <el-form ref="disposalFormRef" :model="disposalForm" :rules="disposalRules" label-width="auto">
        <el-row :gutter="10">
          <AFormSelect label="火情现状" v-model="disposalForm.fireStatus" prop="fireStatus" :options="workorder_fire_status" span="12"
                       :placeholder="t('到场时看到的实际情况')"></AFormSelect>
          <AFormSelect label="处置结论" v-model="disposalForm.disposeResult" prop="disposeResult" :options="workorder_dispose_result" span="12"
                       :placeholder="t('请选择处置结论')"></AFormSelect>
          <AFormInput label="过火面积(亩)" v-model="disposalForm.burnedArea" type="number" prop="burnedArea" span="12"
                      :placeholder="t('选填，单位亩')"></AFormInput>
          <AFormSelect label="是否需要增援" v-model="disposalForm.needSupport" prop="needSupport" :options="sys_boolean_flag" span="12"
                       :placeholder="t('现场力量是否足够')"></AFormSelect>
          <AFormCheckbox label="处置措施" v-model="actionArray" :options="workorder_disposal_action" prop="disposalAction" span="24"></AFormCheckbox>
          <AFormInput
            label="处置说明"
            v-model="disposalForm.handlerResult"
            type="textarea"
            :maxlength="512"
            prop="handlerResult"
            span="24"
            :placeholder="t('请描述现场情况和处置过程，不少于10个字符')"
          ></AFormInput>
          <AFormInput label="处置耗时(分钟)" v-model="disposalForm.handlerCost" type="number" prop="handlerCost" span="12"
                      :placeholder="t('从接单到提交的分钟数，选填')"></AFormInput>
          <AFormImgUpload label="现场照片" v-model="disposalForm.handlerImages" prop="handlerImages" :limit="9" span="24"></AFormImgUpload>
        </el-row>
      </el-form>
    </AModal>

    <!-- 转派对话框（仅处理中可转派） -->
    <AModal
      v-model="transferDialog.visible"
      :title="transferDialog.title"
      :loading="buttonLoading"
      @confirm="submitTransfer"
      @cancel="transferDialog.visible = false"
    >
      <el-alert :title="t('transferTip', '转派后该工单归新处置人处理，您将不再看到它')" type="warning" show-icon class="mb-2" :closable="false" />
      <el-form ref="transferFormRef" :model="transferForm" :rules="transferRules" label-width="auto">
        <el-form-item :label="t('新处置人')" prop="assigneeUserId">
          <!-- show-inline-tags 必须开启：UserSelect 默认不渲染选择按钮，仅显示已选标签 -->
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

    <!-- 工单详情对话框（告警画面 + 工单信息 + 处置记录 + 留痕时间轴） -->
    <AModal v-model="viewDialog.visible" :title="viewDialog.title" :show-footer="false" width="820px">
      <div v-if="detail.alarmTicket?.imageUrl" class="mb-3 flex items-start gap-3">
        <ImagePreview :src="detail.alarmTicket.imageUrl" :width="280" :height="180" />
        <el-descriptions :column="1" border class="flex-1">
          <el-descriptions-item :label="t('algoResultName', '识别结果')">
            {{ detail.alarmTicket.algoResultName || detail.alarmTicket.alarmType || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('matchRuleName', '命中规则')">{{ detail.alarmTicket.matchRuleName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('frameNo', '命中帧')">{{ detail.alarmTicket.frameNo || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('alarmTime', '告警时间')">{{ detail.alarmTicket.alarmTime || '-' }}</el-descriptions-item>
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
        <el-descriptions-item :label="t('level', '紧急程度')">
          <DictTag v-if="detail.workOrder?.level" :options="workorder_alarm_level" :value="detail.workOrder?.level" />
          <span v-else>—</span>
        </el-descriptions-item>
        <el-descriptions-item :label="t('dispatchUserName', '派发人')">{{ detail.workOrder?.dispatchUserName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('dispatchTime', '派发时间')">{{ detail.workOrder?.dispatchTime || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('auditorUserName', '审核人')">{{ detail.workOrder?.auditorUserName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('checkinStatus', '签到状态')">
          <DictTag :options="workorder_checkin_status" :value="detail.workOrder?.checkinStatus" />
        </el-descriptions-item>
        <el-descriptions-item :label="t('checkinTime', '签到时间')">{{ detail.workOrder?.checkinTime || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('dispatchRemark', '派发说明')" :span="2">{{ detail.workOrder?.dispatchRemark || '-' }}</el-descriptions-item>
        <el-descriptions-item v-if="detail.workOrder?.lastRejectReason" :label="t('lastRejectReason', '退回原因')" :span="2">
          {{ detail.workOrder.lastRejectReason }}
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
          <el-descriptions-item :label="t('burnedArea', '过火面积(亩)')">{{ d.burnedArea ?? '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('needSupport', '是否需要增援')">
            <DictTag :options="sys_boolean_flag" :value="d.needSupport" />
          </el-descriptions-item>
          <el-descriptions-item :label="t('disposalAction', '处置措施')" :span="2">{{ actionLabels(d.disposalAction) }}</el-descriptions-item>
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
  </div>
</template>

<script setup lang="ts" name="TicketTodo">
import { pageMyTodoWorkOrders, pageMyDoneWorkOrders, getWorkOrder, acceptWorkOrder, checkinWorkOrder, submitDisposal as submitDisposalApi, transferWorkOrder } from '@/api/business/work-order/workOrder/workOrderApi'
import type {
  WorkOrderQuery,
  WorkOrderVo,
  WorkOrderDetailVo,
  WorkOrderAcceptBo,
  WorkOrderDisposalBo,
  WorkOrderTransferBo
} from '@/api/business/work-order/workOrder/workOrderTypes'
import { toValidate } from '@/utils/to'
import { showMsgSuccess, showNotifyWarning, showMsgError } from '@/utils/modal'

/** 工单相关字典（工单状态与告警状态是两套，这里只用工单侧） */
const {
  workorder_alarm_level,
  workorder_source_type,
  workorder_status,
  workorder_checkin_status,
  workorder_fire_status,
  workorder_dispose_result,
  workorder_disposal_action,
  sys_boolean_flag
} = useDict(
  'workorder_alarm_level',
  'workorder_source_type',
  'workorder_status',
  'workorder_checkin_status',
  'workorder_fire_status',
  'workorder_dispose_result',
  'workorder_disposal_action',
  'sys_boolean_flag'
)

const { t } = useI18n()

// 使用表格高度处理钩子
const { tableHeight, queryFormRef, showSearch } = useTableHeight()

// =========== 页签与查询相关 ===========

/** 当前页签：todo 未完成(0待处理/1处理中/2待审核/4已退回) / done 已完成(3已完成/5已作废) */
const activeTab = ref<'todo' | 'done'>('todo')

/** 查询参数（处置人由服务端强制为当前用户，前端不传） */
const queryParams = ref<WorkOrderQuery>({
  pageNum: 1,
  pageSize: 10,
  orderNo: undefined,
  sourceType: undefined,
  level: undefined,
  checkinStatus: undefined
})

const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

const resetQuery = () => {
  queryFormRef.value?.resetFields()
  handleQuery()
}

/** 页签切换：重置分页后重新查询 */
const handleTabChange = () => {
  queryParams.value.pageNum = 1
  getList()
}

// =========== 表格数据相关 ===========
const isLoading = ref(true)
const orderList = ref<WorkOrderVo[]>([])
const total = ref(0)
/** 未完成工单总数（角标与新任务提醒用） */
const todoTotal = ref(0)
/** 上次未完成总数（用于检测新任务 BR-M06-02） */
let lastTodoTotal = -1

/** 查询当前页签工单列表 */
const getList = async () => {
  isLoading.value = true
  const api = activeTab.value === 'todo' ? pageMyTodoWorkOrders : pageMyDoneWorkOrders
  const [err, data] = await api(queryParams.value)
  if (!err) {
    orderList.value = data.records
    total.value = data.total
    if (activeTab.value === 'todo') {
      // 新任务到达提醒：未完成总数较上次增加时通知（BR-M06-02）
      if (lastTodoTotal >= 0 && data.total > lastTodoTotal) {
        showNotifyWarning(t('newTodoTip', `您有 ${data.total} 个未完成工单，其中 ${data.total - lastTodoTotal} 个新工单`))
      }
      lastTodoTotal = data.total
      todoTotal.value = data.total
    }
  }
  isLoading.value = false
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

// =========== 接单与签到 ===========
const buttonLoading = ref(false)

/** 接单（待处理→处理中） */
const handleAccept = async (row: WorkOrderVo) => {
  const bo: WorkOrderAcceptBo = { workOrderId: row.id }
  const [err] = await acceptWorkOrder(bo)
  if (!err) {
    showMsgSuccess(t('接单成功，请及时处置'))
    lastTodoTotal = -1
    await getList()
  }
}

/**
 * 到场签到（只记录，不做位置校验，也不阻断提交处置）
 * 能拿到定位就带上经纬度，拿不到允许直接签到
 */
const handleCheckin = async (row: WorkOrderVo) => {
  const bo: WorkOrderAcceptBo = { workOrderId: row.id }
  if (navigator.geolocation) {
    await new Promise<void>(resolve => {
      navigator.geolocation.getCurrentPosition(
        pos => {
          bo.checkinLongitude = Number(pos.coords.longitude.toFixed(6))
          bo.checkinLatitude = Number(pos.coords.latitude.toFixed(6))
          resolve()
        },
        () => {
          // 定位失败不阻断签到，只记录签到动作本身
          resolve()
        },
        { timeout: 5000 }
      )
    })
  }
  const [err] = await checkinWorkOrder(bo)
  if (!err) {
    showMsgSuccess(t('签到成功'))
    await getList()
  }
}

// =========== 提交处置相关 ===========
const disposalDialog = ref<DialogState>({ visible: false, title: '' })
const disposalForm = ref<WorkOrderDisposalBo>({ workOrderId: '' })
/** 处置措施多选绑定数组，提交时拼成逗号分隔字符串 */
const actionArray = ref<string[]>([])
const disposalFormRef = ref<ElFormInstance>()

/** 处置校验规则（除照片与耗时外均必填，说明不少于10字符） */
const disposalRules = ref<ElFormRules>({
  fireStatus: [{ required: true, message: t('请选择火情现状'), trigger: 'change' }],
  disposeResult: [{ required: true, message: t('请选择处置结论'), trigger: 'change' }],
  needSupport: [{ required: true, message: t('请选择是否需要增援'), trigger: 'change' }],
  handlerResult: [
    { required: true, message: t('处置说明不能为空'), trigger: 'blur' },
    { min: 10, message: t('处置说明不少于10个字符'), trigger: 'blur' }
  ]
})

/** 打开提交处置对话框 */
const openDisposal = (row: WorkOrderVo) => {
  disposalForm.value = { workOrderId: row.id }
  actionArray.value = []
  disposalDialog.value.title = `${t('提交处置')} - ${row.orderNo}`
  disposalDialog.value.visible = true
}

/** 提交处置（处理中/已退回→待审核，同时写一条处置记录） */
const submitDisposal = async () => {
  const [validateErr] = await toValidate(disposalFormRef)
  if (validateErr) return
  if (!actionArray.value.length) {
    showMsgError(t('请至少选择一项处置措施'))
    return
  }

  buttonLoading.value = true
  disposalForm.value.disposalAction = actionArray.value.join(',')
  const [err] = await submitDisposalApi(disposalForm.value)
  if (!err) {
    showMsgSuccess(t('处置已提交，等待审核人审核'))
    disposalDialog.value.visible = false
    lastTodoTotal = -1
    await getList()
  }
  buttonLoading.value = false
}

// =========== 转派相关 ===========
const transferDialog = ref<DialogState>({ visible: false, title: '' })
const transferForm = ref<WorkOrderTransferBo>({ workOrderId: '' })
const transferFormRef = ref<ElFormInstance>()
/** 处置人选择对象（UserSelect 单选返回用户对象） */
const assignee = ref<any>(null)

/** 转派校验规则（新处置人+原因均必填，原因不少于10字符） */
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

/** 处置人选择回调（捕获用户对象用于提交姓名） */
const handleAssigneeSelect = (val: any) => {
  if (val && typeof val === 'object') {
    transferForm.value.assigneeUserId = val.userId
    transferForm.value.assigneeUserName = val.nickName || val.userName
  } else {
    transferForm.value.assigneeUserId = undefined
    transferForm.value.assigneeUserName = undefined
  }
}

/** 提交转派（仅处理中且处置人本人，后端会再校验一次） */
const submitTransfer = async () => {
  const [validateErr] = await toValidate(transferFormRef)
  if (validateErr) return

  buttonLoading.value = true
  const [err] = await transferWorkOrder(transferForm.value)
  if (!err) {
    showMsgSuccess(t('工单已转派'))
    transferDialog.value.visible = false
    lastTodoTotal = -1
    await getList()
  }
  buttonLoading.value = false
}

// =========== 详情相关 ===========
const viewDialog = ref<DialogState>({ visible: false, title: '' })
const detail = ref<Partial<WorkOrderDetailVo>>({})

/** 查看工单详情（含关联告警、处置记录、留痕时间轴） */
const handleView = async (row: WorkOrderVo) => {
  const [err, data] = await getWorkOrder(row.id)
  if (!err) {
    detail.value = data
    viewDialog.value.title = `${t('工单详情')} - ${row.orderNo}`
    viewDialog.value.visible = true
  }
}

/** 表格导出列配置 */
const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'orderNo', label: t('orderNo', '工单编号') },
  { prop: 'sourceType', label: t('sourceType', '工单来源') },
  { prop: 'status', label: t('status', '状态') },
  { prop: 'assigneeUserName', label: t('assigneeUserName', '处置人') },
  { prop: 'dispatchTime', label: t('dispatchTime', '派发时间'), type: 'datetime' }
])

// =========== 生命周期 ===========
/** 页面首次加载时查询列表 */
onMounted(() => {
  getList()
})

/** 页面激活时刷新列表 */
onActivated(() => {
  if (isLoading.value) return
  getList()
})
</script>

<style lang="scss" scoped></style>

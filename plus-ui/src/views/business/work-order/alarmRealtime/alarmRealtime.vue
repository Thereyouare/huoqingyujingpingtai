<!-- 实时告警（告警列表 + 人工复核 + 确认即派单） -->
<template>
  <div>
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="模糊搜索" prop="searchValue" v-model="queryParams.searchValue" @input="handleQuery"></AFormInput>
      <AFormInput label="通道名称" v-model="queryParams.channelName" prop="channelName" @input="handleQuery"></AFormInput>
      <AFormSelect label="识别算法" v-model="queryParams.algo" prop="algo" :options="algoOptions" @change="handleQuery"></AFormSelect>
      <AFormSelect label="识别结果" v-model="queryParams.alarmType" prop="alarmType" :options="resultOptions" @change="handleQuery"></AFormSelect>
      <AFormSelect label="告警等级" v-model="queryParams.level" prop="level" :options="workorder_alarm_level" @change="handleQuery"></AFormSelect>
      <AFormSelect
        label="复核范围"
        v-model="queryParams.reviewScope"
        prop="reviewScope"
        :options="[{ label: '全部', value: '' }, { label: '我的待复核', value: 'mine' }, { label: '公共池', value: 'pool' }]"
        @change="handleQuery"
      ></AFormSelect>
      <AFormDate v-model="dateRangeAlarmTime" prop="alarmTime" type="daterange" label="告警时间" @change="handleQuery"></AFormDate>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2" align="middle">
          <!-- 状态页签：0待复核 / 2误报 / 3已派单 / 4已闭环 -->
          <el-radio-group v-model="queryParams.status" @change="handleQuery">
            <el-radio-button value="0">{{ t('待复核') }}{{ statistics?.pendingCount ? `(${statistics.pendingCount})` : '' }}</el-radio-button>
            <el-radio-button value="2">{{ t('误报') }}</el-radio-button>
            <el-radio-button value="3">{{ t('已派单') }}</el-radio-button>
            <el-radio-button value="4">{{ t('已闭环') }}</el-radio-button>
            <el-radio-button value="">{{ t('全部') }}</el-radio-button>
          </el-radio-group>
        </el-row>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5">
            <!-- 批量误报：明显误报场景批量处理 -->
            <el-button
              v-permi="['workorder:alarmTicket:audit']"
              type="warning"
              plain
              icon="CircleClose"
              :disabled="selectedIds.length === 0"
              @click="openBatchFalse"
            >
              {{ t('批量误报') }}{{ selectedIds.length ? `(${selectedIds.length})` : '' }}
            </el-button>
          </el-col>
          <TableToolbar
            v-model:showSearch="showSearch"
            @reset-query="resetQuery"
            @query-table="getList"
            :table-columns="detailFields"
            :table-data="ticketList"
          ></TableToolbar>
        </el-row>
      </template>

      <!-- 告警列表 -->
      <el-table
        ref="ticketTableRef"
        v-loading="isLoading"
        :data="ticketList"
        :height="tableHeight"
        stripe
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="50" :selectable="(row) => row.status === '0'" />
        <el-table-column :label="t('ticketNo', '告警编号')" prop="ticketNo" align="center" width="130" />
        <el-table-column :label="t('level', '等级')" prop="level" align="center" width="75">
          <template #default="{ row }">
            <DictTag :options="workorder_alarm_level" :value="row.level" />
          </template>
        </el-table-column>
        <el-table-column :label="t('status', '状态')" prop="status" align="center" width="85">
          <template #default="{ row }">
            <DictTag :options="workorder_ticket_status" :value="row.status" />
          </template>
        </el-table-column>
        <el-table-column :label="t('imageUrl', '现场图片')" prop="imageUrl" align="center" width="80">
          <template #default="{ row }">
            <ImagePreview v-if="row.imageUrl" :src="row.imageUrl" :width="60" :height="40" />
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('algo', '识别算法')" prop="algo" align="center" width="120" show-overflow-tooltip>
          <template #default="{ row }">{{ row.algo || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('algoResultName', '识别结果')" prop="algoResultName" align="center" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.algoResultName" type="danger" effect="plain">{{ row.algoResultName }}</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('groupName', '设备分组')" prop="groupName" align="center" width="130" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.groupName || '-' }}</span>
            <!-- 未配置负责人：不影响查看，但派发前必须配，这里只做提示 -->
            <el-tooltip v-if="row.groupOwnerMissingFlag === 1" :content="t('该分组未配置负责人，确认火情时请手动指定处置人')" placement="top">
              <el-tag type="danger" effect="plain" size="small" class="ml-1">{{ t('无负责人') }}</el-tag>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column :label="t('channelName', '通道名称')" prop="channelName" align="center" show-overflow-tooltip />
        <el-table-column :label="t('alarmTime', '告警时间')" prop="alarmTime" align="center" width="160" />
        <el-table-column :label="t('matchRuleName', '命中规则')" prop="matchRuleName" align="center" width="130" show-overflow-tooltip>
          <template #default="{ row }">{{ row.matchRuleName || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('aiConfidence', 'AI置信度')" prop="aiConfidence" align="center" width="95">
          <template #default="{ row }">
            {{ row.aiConfidence != null ? (row.aiConfidence * 100).toFixed(1) + '%' : '-' }}
          </template>
        </el-table-column>
        <el-table-column :label="t('复核路由')" align="center" width="150" show-overflow-tooltip>
          <template #default="{ row }">
            <template v-if="row.poolFlag === 1">
              <el-tag type="danger" effect="plain">公共池</el-tag>
            </template>
            <template v-else-if="row.claimUserName">
              <el-tag type="success" effect="plain">已认领:{{ row.claimUserName }}</el-tag>
            </template>
            <template v-else-if="row.routeAreaName || row.routeUserName">
              <span>{{ [row.routeAreaName, row.routeUserName].filter(Boolean).join(' / ') }}</span>
            </template>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('auditUserName', '复核人')" prop="auditUserName" align="center" width="90">
          <template #default="{ row }">{{ row.auditUserName || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('操作')" align="center" fixed="right" width="250">
          <template #default="{ row }">
            <!-- 待复核：确认（确认即派单）/ 误报 -->
            <template v-if="row.status === '0'">
              <el-button v-permi="['workorder:alarmTicket:audit']" link type="primary" icon="CircleCheck" @click="openConfirm(row)">
                {{ t('确认') }}
              </el-button>
              <el-button v-permi="['workorder:alarmTicket:audit']" link type="warning" icon="CircleClose" @click="openFalse(row)">
                {{ t('误报') }}
              </el-button>
              <!-- 公共池待认领：在岗值班人员认领后复核 -->
              <el-button
                v-if="row.poolFlag === 1"
                v-permi="['workorder:alarmTicket:audit']"
                link
                type="danger"
                icon="Pointer"
                @click="handleClaim(row)"
              >
                {{ t('认领') }}
              </el-button>
            </template>
            <!-- 已派单/已闭环：查看工单 -->
            <el-button
              v-if="row.workOrderId"
              v-permi="['workorder:workOrder:query']"
              link
              type="success"
              icon="Tickets"
              @click="goWorkOrder(row)"
            >
              {{ t('查看工单') }}
            </el-button>
            <el-tooltip :content="t('详情')" placement="top">
              <el-button v-permi="['workorder:alarmTicket:query']" link type="info" icon="View" @click="handleView(row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <!-- 确认火情对话框：确认即派发，必须同时指定处置人与审核人 -->
    <AModal v-model="confirmDialog.visible" :title="confirmDialog.title" :loading="buttonLoading" @confirm="submitConfirm" @cancel="confirmDialog.visible = false">
      <el-alert
        :title="t('确认火情将立即生成处置工单：处置人负责现场处置，审核人在处置完成后审核结果并闭环')"
        type="warning"
        show-icon
        class="mb-2"
        :closable="false"
      />
      <el-form ref="confirmFormRef" :model="auditForm" :rules="confirmRules" label-width="auto">
        <AFormInput
          label="复核说明"
          v-model="auditForm.auditOpinion"
          type="textarea"
          :maxlength="512"
          prop="auditOpinion"
          span="24"
          :placeholder="t('请填写确认依据，不少于 5 个字')"
        ></AFormInput>
        <el-form-item :label="t('处置人')" prop="assigneeUserId">
          <!-- 不选则后端回落到设备分组负责人；分组未配置负责人时必须在这里指定 -->
          <UserSelect
            v-model="assignee"
            show-inline-tags
            :button-text="t('选择处置人')"
            :button-size="'default'"
            :initial-user-names="auditForm.assigneeUserName"
            @confirm-call-back="handleAssigneeSelect"
          />
          <div class="text-xs mt-1" :class="confirmTipWarn ? 'text-red-500' : 'text-gray-500'">
            {{ confirmTip || t('不选择则派给该设备分组的负责人') }}
          </div>
        </el-form-item>
        <el-form-item :label="t('审核人')" prop="auditorUserId">
          <UserSelect
            v-model="auditor"
            show-inline-tags
            :button-text="t('选择审核人')"
            :button-size="'default'"
            :initial-user-names="auditForm.auditorUserName"
            @confirm-call-back="handleAuditorSelect"
          />
          <div class="text-xs text-gray-500 mt-1">{{ t('审核人不能是处置人本人，处置完成后由该用户审核') }}</div>
        </el-form-item>
        <el-form-item :label="t('处置时限')" prop="deadline">
          <el-date-picker
            v-model="auditForm.deadline"
            type="datetime"
            :placeholder="t('不填则按告警等级默认时限（紧急30分/重要2小时/一般8小时）')"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
        <AFormInput
          label="派单说明"
          v-model="auditForm.dispatchRemark"
          type="textarea"
          :maxlength="512"
          prop="dispatchRemark"
          span="24"
          :placeholder="t('可填写处置要求（可选）')"
        ></AFormInput>
      </el-form>
    </AModal>

    <!-- 标记误报对话框：误报原因必填 -->
    <AModal v-model="falseDialog.visible" :title="falseDialog.title" :loading="buttonLoading" @confirm="submitFalse" @cancel="falseDialog.visible = false">
      <el-alert :title="t('标记误报后告警直接归档，不派发工单')" type="warning" show-icon class="mb-2" :closable="false" />
      <el-form ref="falseFormRef" :model="auditForm" :rules="falseRules" label-width="auto">
        <AFormSelect label="误报原因" v-model="auditForm.falseReason" prop="falseReason" :options="workorder_false_reason" span="24"
                     :placeholder="t('请选择误报原因')"></AFormSelect>
      </el-form>
    </AModal>

    <!-- 告警详情对话框：AI 识别截图含标注框 -->
    <AModal v-model="viewDialog.visible" :title="viewDialog.title" :show-footer="false" width="720px">
      <el-descriptions :column="2" border>
        <el-descriptions-item :label="t('ticketNo', '告警编号')">{{ viewData.ticketNo }}</el-descriptions-item>
        <el-descriptions-item :label="t('status', '状态')">
          <DictTag :options="workorder_ticket_status" :value="viewData.status" />
        </el-descriptions-item>
        <el-descriptions-item :label="t('level', '告警等级')">
          <DictTag :options="workorder_alarm_level" :value="viewData.level" />
        </el-descriptions-item>
        <el-descriptions-item :label="t('algo', '识别算法')">{{ viewData.algo || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('algoResultName', '识别结果')">{{ viewData.algoResultName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('matchRuleName', '命中规则')">{{ viewData.matchRuleName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('groupName', '设备分组')">{{ viewData.groupName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('channelName', '通道名称')">{{ viewData.channelName }}</el-descriptions-item>
        <el-descriptions-item :label="t('regionName', '所属区域')">{{ viewData.regionName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('alarmTime', '告警时间')">{{ viewData.alarmTime }}</el-descriptions-item>
        <el-descriptions-item :label="t('frameNo', '命中帧编号')">{{ viewData.frameNo || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('frameTime', '抽帧时间')">{{ viewData.frameTime || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('aiConfidence', 'AI置信度')">
          {{ viewData.aiConfidence != null ? (viewData.aiConfidence * 100).toFixed(1) + '%' : '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('workOrderNo', '关联工单')">{{ viewData.workOrderNo || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('auditUserName', '复核人')">{{ viewData.auditUserName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('auditTime', '复核时间')">{{ viewData.auditTime || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('assigneeUserName', '处置人')">{{ viewData.assigneeUserName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('routeAreaName', '路由值班区域')">{{ viewData.routeAreaName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('routeUserName', '路由值班人员')">{{ viewData.routeUserName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('claimUserName', '公共池认领人')">
          {{ viewData.claimUserName ? `${viewData.claimUserName}（${viewData.claimTime}）` : '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('auditOpinion', '复核说明')" :span="2">{{ viewData.auditOpinion || '-' }}</el-descriptions-item>
        <el-descriptions-item v-if="viewData.falseReason" :label="t('falseReason', '误报原因')" :span="2">{{ viewData.falseReason }}</el-descriptions-item>
      </el-descriptions>
      <!-- AI识别截图 + 目标框叠加（兼容像素/归一化两种坐标） -->
      <div v-if="viewData.imageUrl" class="mt-3">
        <div class="mb-1 font-bold">{{ t('AI识别截图') }}</div>
        <div class="relative inline-block" ref="imgBoxRef">
          <img :src="viewData.imageUrl" class="block max-w-full rounded" style="max-height: 420px" @load="onImgLoad" />
          <div
            v-for="(box, i) in bboxBoxes"
            :key="i"
            class="absolute border-2 border-red-500 border-dashed pointer-events-none"
            :style="{ left: box.left, top: box.top, width: box.width, height: box.height }"
          >
            <span class="absolute -top-5 left-0 bg-red-500 text-white text-xs px-1 rounded whitespace-nowrap">
              {{ box.label }} {{ box.confidence ? (box.confidence * 100).toFixed(0) + '%' : '' }}
            </span>
          </div>
        </div>
      </div>
      <div v-if="viewData.aiResponse" class="mt-3">
        <div class="mb-1 font-bold">{{ t('AI原始响应') }}</div>
        <el-input type="textarea" :model-value="formatJson(viewData.aiResponse)" :rows="6" readonly />
      </div>
    </AModal>
  </div>
</template>

<script setup lang="ts" name="AlarmRealtime">
import {
  pageAlarmTickets,
  getAlarmTicket,
  getConfirmDefault,
  confirmAlarmTicket,
  markFalseAlarmTicket,
  batchMarkFalseAlarmTicket,
  claimPoolAlarmTicket,
  getTicketStatistics
} from '@/api/business/work-order/alarmTicket/alarmTicketApi'
import type { AlarmTicketQuery, TicketAuditBo, AlarmTicketVo, TicketStatisticsVo } from '@/api/business/work-order/alarmTicket/alarmTicketTypes'
import { pageAlarmRules } from '@/api/business/work-order/alarmRule/alarmRuleApi'
import { addDateRange } from '@/utils/date'
import { toValidate } from '@/utils/to'
import { showMsgSuccess, showMsgError } from '@/utils/modal'
import { useRoute, useRouter } from 'vue-router'

/** 筛选下拉选项结构（识别算法 / 识别结果共用） */
interface FilterOption {
  label: string
  value: string
}

/** 告警相关字典（告警类型已改为「识别算法 + 识别结果」，不再用字典翻译编码） */
const { workorder_alarm_level, workorder_ticket_status, workorder_false_reason } = useDict(
  'workorder_alarm_level', 'workorder_ticket_status', 'workorder_false_reason'
)

const { t } = useI18n()
const router = useRouter()
const route = useRoute()

// 使用表格高度处理钩子
const { tableHeight, queryFormRef, showSearch } = useTableHeight()

// =========== 告警查询相关 ===========

/** 查询参数 */
const queryParams = ref<AlarmTicketQuery>({
  pageNum: 1,
  pageSize: 10,
  status: '0',
  channelName: undefined,
  algo: undefined,
  alarmType: undefined,
  level: undefined,
  reviewScope: undefined,
  searchValue: undefined
})

/** 日期范围选择器 */
const dateRangeAlarmTime = ref<[ElDateModelType, ElDateModelType]>(['', ''])

/** 识别算法 / 识别结果筛选选项（来源于已配置的告警规则，保证口径一致） */
const algoOptions = ref<FilterOption[]>([])
const resultOptions = ref<FilterOption[]>([])

/**
 * 加载识别算法与识别结果选项
 * <p>
 * 识别结果是规则配置出来的（算法 + 结果编码一一对应），直接取规则表最准。
 * 无「告警规则」查询权限时静默降级为无选项，不影响列表本身。
 */
const loadFilterOptions = async () => {
  const [err, data] = await pageAlarmRules({ pageNum: 1, pageSize: 200 })
  if (err) return
  const algoMap = new Map<string, FilterOption>()
  const resultMap = new Map<string, FilterOption>()
  for (const rule of data.records) {
    if (rule.algo) algoMap.set(rule.algo, { label: rule.algo, value: rule.algo })
    if (rule.alarmType) resultMap.set(rule.alarmType, { label: rule.alarmTypeName || rule.alarmType, value: rule.alarmType })
  }
  algoOptions.value = [...algoMap.values()]
  resultOptions.value = [...resultMap.values()]
}

/** 搜索按钮操作 */
const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
const resetQuery = () => {
  dateRangeAlarmTime.value = ['', '']
  queryFormRef.value?.resetFields()
  queryParams.value.status = '0'
  handleQuery()
}

// =========== 表格数据相关 ===========
const isLoading = ref(true)
const ticketList = ref<AlarmTicketVo[]>([])
const total = ref(0)
const ticketTableRef = ref()
const statistics = ref<TicketStatisticsVo>()

/** 勾选的待复核告警ID（批量误报用） */
const selectedIds = ref<(string | number)[]>([])

/** 上次待复核数量（用于检测新增告警） */
let lastPendingCount = 0

/** 查询告警列表 */
const getList = async () => {
  isLoading.value = true
  queryParams.value.params = {}
  addDateRange(queryParams.value, dateRangeAlarmTime.value, 'alarmTime')
  const [err, data] = await pageAlarmTickets(queryParams.value)
  if (!err) {
    ticketList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

/** 查询统计数据（待复核数量增加时触发声音提醒） */
const getStatisticsData = async () => {
  const [err, data] = await getTicketStatistics()
  if (!err) {
    statistics.value = data
    // 待复核数量增加即提醒（不再依赖页面开关，是否提醒由系统统一约定）
    if (lastPendingCount > 0 && data.pendingCount > lastPendingCount) {
      playBeep()
    }
    lastPendingCount = data.pendingCount
  }
}

/** 播放提示音（Web Audio 短促蜂鸣） */
const playBeep = () => {
  try {
    const ctx = new AudioContext()
    // 浏览器自动播放策略可能让上下文初始为 suspended：尝试恢复，失败则静默降级
    if (ctx.state === 'suspended') {
      ctx.resume().catch(() => {})
    }
    const osc = ctx.createOscillator()
    const gain = ctx.createGain()
    osc.connect(gain)
    gain.connect(ctx.destination)
    osc.frequency.value = 880
    gain.gain.setValueAtTime(0.3, ctx.currentTime)
    gain.gain.exponentialRampToValueAtTime(0.01, ctx.currentTime + 0.8)
    // 响完后关闭上下文，避免每响一次就新建一个 AudioContext 累积到浏览器上限
    osc.onended = () => {
      ctx.close().catch(() => {})
    }
    osc.start()
    osc.stop(ctx.currentTime + 0.8)
  } catch {
    // 浏览器不支持时静默忽略
  }
}

/** 勾选变化（仅待复核可勾选） */
const handleSelectionChange = (rows: AlarmTicketVo[]) => {
  selectedIds.value = rows.filter((r) => r.status === '0').map((r) => r.id)
}

// =========== 复核/派单操作相关 ===========
const buttonLoading = ref(false)
const auditForm = ref<TicketAuditBo>({})
/** 处置人选择对象（UserSelect 单选返回用户对象） */
const assignee = ref<any>(null)
/** 审核人选择对象 */
const auditor = ref<any>(null)

const confirmDialog = ref<DialogState>({ visible: false, title: '' })
const confirmFormRef = ref<ElFormInstance>()
const falseDialog = ref<DialogState>({ visible: false, title: '' })
const falseFormRef = ref<ElFormInstance>()

/** 处置人默认值提示语（来自后端 getConfirmDefault，区分「已带出」「无负责人」「负责人全部停用」） */
const confirmTip = ref<string>('')
/** 提示语是否属于需要人工干预的情况，用于标红 */
const confirmTipWarn = ref<boolean>(false)

/**
 * 打开确认火情对话框（确认即派单，需先选审核人）
 * 1207 R2：打开时按告警所在设备分组的负责人预填处置人，用户可改
 */
const openConfirm = async (row: AlarmTicketVo) => {
  auditForm.value = {
    ticketId: row.id,
    auditOpinion: undefined,
    assigneeUserId: undefined,
    assigneeUserName: undefined,
    auditorUserId: undefined,
    auditorUserName: undefined,
    dispatchRemark: undefined,
    deadline: undefined
  }
  assignee.value = null
  auditor.value = null
  confirmTip.value = ''
  confirmTipWarn.value = false
  confirmDialog.value.title = `${t('确认火情')} - ${row.ticketNo}`
  confirmDialog.value.visible = true

  // 默认值取不到时不影响开窗：后端对这个接口不抛业务异常，前端兜底静默，用户手动指定即可
  const [err, data] = await getConfirmDefault(row.id)
  if (err || !data) {
    return
  }
  confirmTip.value = data.tip || ''
  if (data.defaultAssigneeUserId) {
    auditForm.value.assigneeUserId = data.defaultAssigneeUserId
    auditForm.value.assigneeUserName = data.defaultAssigneeUserName || ''
    assignee.value = { userId: data.defaultAssigneeUserId, nickName: data.defaultAssigneeUserName || '' }
  } else {
    confirmTipWarn.value = true
  }
}

/** 打开标记误报对话框 */
const openFalse = (row: AlarmTicketVo) => {
  auditForm.value = { ticketId: row.id, falseReason: undefined }
  falseDialog.value.title = `${t('标记误报')} - ${row.ticketNo}`
  falseDialog.value.visible = true
}

/** 打开批量误报对话框 */
const openBatchFalse = () => {
  auditForm.value = { ticketIds: [...selectedIds.value], falseReason: undefined }
  falseDialog.value.title = `${t('批量标记误报')}（${selectedIds.value.length}${t('条')}）`
  falseDialog.value.visible = true
}

/** 处置人选择回调 */
const handleAssigneeSelect = (val: any) => {
  if (val && typeof val === 'object') {
    auditForm.value.assigneeUserId = val.userId
    auditForm.value.assigneeUserName = val.nickName || val.userName
    // 处置人与审核人不能是同一人：选完处置人后把审核人的同一条目排除在提示之外
    if (auditForm.value.auditorUserId && String(auditForm.value.auditorUserId) === String(val.userId)) {
      auditForm.value.auditorUserId = undefined
      auditForm.value.auditorUserName = undefined
      auditor.value = null
    }
  } else {
    auditForm.value.assigneeUserId = undefined
    auditForm.value.assigneeUserName = undefined
  }
}

/** 审核人选择回调 */
const handleAuditorSelect = (val: any) => {
  if (val && typeof val === 'object') {
    auditForm.value.auditorUserId = val.userId
    auditForm.value.auditorUserName = val.nickName || val.userName
  } else {
    auditForm.value.auditorUserId = undefined
    auditForm.value.auditorUserName = undefined
  }
}

/** 认领公共池告警（在岗值班人员认领后复核） */
const handleClaim = async (row: AlarmTicketVo) => {
  const [err] = await claimPoolAlarmTicket(row.id)
  if (!err) {
    showMsgSuccess(t('认领成功，请及时复核'))
    await Promise.all([getList(), getStatisticsData()])
  }
}

/** 提交确认火情（确认即派发，生成工单） */
const submitConfirm = async () => {
  const [validateErr] = await toValidate(confirmFormRef)
  if (validateErr) return
  // 审核人不能与处置人相同，后端也会校验，这里先给出即时反馈
  if (auditForm.value.assigneeUserId && auditForm.value.auditorUserId
      && String(auditForm.value.assigneeUserId) === String(auditForm.value.auditorUserId)) {
    showMsgError(t('审核人不能与处置人是同一人，请另选一位'))
    return
  }

  buttonLoading.value = true
  const [err] = await confirmAlarmTicket(auditForm.value)
  if (!err) {
    showMsgSuccess(t('已确认火情并生成处置工单'))
    confirmDialog.value.visible = false
    selectedIds.value = []
    await Promise.all([getList(), getStatisticsData()])
  }
  buttonLoading.value = false
}

/** 提交标记误报（单条或批量，误报原因必填） */
const submitFalse = async () => {
  const [validateErr] = await toValidate(falseFormRef)
  if (validateErr) return

  buttonLoading.value = true
  if (auditForm.value.ticketIds?.length) {
    const [err, count] = await batchMarkFalseAlarmTicket(auditForm.value)
    if (!err) {
      showMsgSuccess(`${t('已批量标记误报')} ${count ?? 0} ${t('条')}`)
      falseDialog.value.visible = false
      selectedIds.value = []
      await Promise.all([getList(), getStatisticsData()])
    }
  } else {
    const [err] = await markFalseAlarmTicket(auditForm.value)
    if (!err) {
      showMsgSuccess(t('已标记误报并归档'))
      falseDialog.value.visible = false
      await Promise.all([getList(), getStatisticsData()])
    }
  }
  buttonLoading.value = false
}

/** 确认火情校验规则（复核说明不少于 5 字、审核人必填） */
const confirmRules = ref<ElFormRules>({
  auditOpinion: [
    { required: true, message: t('复核说明不能为空'), trigger: 'blur' },
    { min: 5, message: t('复核说明不少于 5 个字'), trigger: 'blur' }
  ],
  auditorUserId: [{ required: true, message: t('请选择审核人'), trigger: 'change' }]
})

/** 标记误报校验规则（原因必填） */
const falseRules = ref<ElFormRules>({
  falseReason: [{ required: true, message: t('误报原因不能为空'), trigger: 'change' }]
})

/** 跳转工单列表页并自动打开详情 */
const goWorkOrder = (row: AlarmTicketVo) => {
  router.push({ path: '/workOrder/list', query: { orderId: String(row.workOrderId) } })
}

// =========== 详情相关 ===========
const viewDialog = ref<DialogState>({ visible: false, title: '' })
const viewData = ref<AlarmTicketVo>({} as AlarmTicketVo)
const imgBoxRef = ref<HTMLElement>()
/** 图片原始尺寸（像素坐标 bbox 归一化用） */
const imgNatural = ref({ width: 0, height: 0 })

/** 图片加载完成记录原始尺寸 */
const onImgLoad = (e: Event) => {
  const img = e.target as HTMLImageElement
  imgNatural.value = { width: img.naturalWidth, height: img.naturalHeight }
}

/**
 * 解析 bbox JSON 为叠加框样式（兼容两种坐标格式）
 * DeepSeek：归一化 0-1 比例；TeleAI：像素坐标（按图片原始尺寸归一化）
 */
const bboxBoxes = computed(() => {
  if (!viewData.value.bbox) return []
  try {
    const list = JSON.parse(viewData.value.bbox) as { x: number; y: number; width: number; height: number; label?: string; confidence?: number }[]
    const isNormalized = list.every((b) => b.x <= 1 && b.y <= 1 && b.width <= 1 && b.height <= 1)
    const { width: nw, height: nh } = imgNatural.value
    return list.map((b) => {
      if (isNormalized || !nw || !nh) {
        return {
          left: b.x * 100 + '%',
          top: b.y * 100 + '%',
          width: b.width * 100 + '%',
          height: b.height * 100 + '%',
          label: b.label || '',
          confidence: b.confidence
        }
      }
      return {
        left: (b.x / nw) * 100 + '%',
        top: (b.y / nh) * 100 + '%',
        width: (b.width / nw) * 100 + '%',
        height: (b.height / nh) * 100 + '%',
        label: b.label || '',
        confidence: b.confidence
      }
    })
  } catch {
    return []
  }
})

/** 查看告警详情 */
const handleView = async (row: AlarmTicketVo) => {
  const [err, data] = await getAlarmTicket(row.id)
  if (!err) {
    viewData.value = data
    viewDialog.value.title = `${t('告警详情')} - ${row.ticketNo}`
    viewDialog.value.visible = true
  }
}

/** 格式化 JSON 文本（原文非合法JSON时原样返回） */
const formatJson = (text?: string): string => {
  if (!text) return ''
  try {
    return JSON.stringify(JSON.parse(text), null, 2)
  } catch {
    return text
  }
}

/** 详情字段配置（导出与列设置用） */
const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'ticketNo', label: t('ticketNo', '告警编号') },
  { prop: 'level', label: t('level', '告警等级') },
  { prop: 'status', label: t('status', '状态') },
  { prop: 'algo', label: t('algo', '识别算法') },
  { prop: 'algoResultName', label: t('algoResultName', '识别结果') },
  { prop: 'groupName', label: t('groupName', '设备分组') },
  { prop: 'channelName', label: t('channelName', '通道名称') },
  { prop: 'regionName', label: t('regionName', '所属区域') },
  { prop: 'alarmTime', label: t('alarmTime', '告警时间'), type: 'datetime' },
  { prop: 'matchRuleName', label: t('matchRuleName', '命中规则') },
  { prop: 'aiConfidence', label: t('aiConfidence', 'AI置信度') },
  { prop: 'auditUserName', label: t('auditUserName', '复核人') }
])

// =========== 生命周期 ===========
/** 定时刷新（30秒，保持待复核数量与声音提醒时效） */
let refreshTimer: ReturnType<typeof setInterval> | null = null

onMounted(() => {
  // 支持识别记录页跳转预填搜索：?searchValue=设备编号
  const routeSearch = route.query.searchValue
  if (routeSearch) {
    queryParams.value.searchValue = String(routeSearch)
  }
  loadFilterOptions()
  getList()
  getStatisticsData()
  refreshTimer = setInterval(() => {
    if (!isLoading.value) {
      getStatisticsData()
      if (queryParams.value.status === '0') getList()
    }
  }, 30000)
})

onActivated(() => {
  if (isLoading.value) return
  getList()
  getStatisticsData()
})

onDeactivated(() => {
  if (refreshTimer) {
    clearInterval(refreshTimer)
    refreshTimer = null
  }
})

onBeforeUnmount(() => {
  if (refreshTimer) {
    clearInterval(refreshTimer)
    refreshTimer = null
  }
})
</script>

<style lang="scss" scoped></style>

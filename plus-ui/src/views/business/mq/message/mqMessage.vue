<!-- 消息中枢 - 消息明细与处置（重投 / 留痕） -->
<template>
  <div class="mq-message-page">
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput v-model="queryParams.msgKey" label="消息业务号" prop="msgKey" placeholder="业务键，支持模糊匹配" @input="handleQuery" />
      <AFormSelect v-model="queryParams.bizType" :options="mqBizTypeOptions" label="业务类型" prop="bizType" @change="handleQuery" />
      <AFormSelect v-model="queryParams.msgStatus" :options="mqMessageStatusOptions" label="状态" prop="msgStatus" @change="handleQuery" />
      <AFormSelect v-model="queryParams.failReason" :options="mqFailReasonOptions" label="失败原因" prop="failReason" @change="handleQuery" />
      <AFormSelect v-model="queryParams.pipelineId" :options="pipelineOptions" label="管道" prop="pipelineId" filterable @change="handleQuery" />
      <AFormDate
        v-model="dateRange"
        label="生产时间"
        prop="produceTime"
        type="daterange"
        value-format="YYYY-MM-DD"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        tooltip="时间范围必填，单次最多查询 7 天；时间直接拼到 beginTime / endTime，走 params 后端读不到"
        @change="handleDateChange"
      />
      <AFormInput v-model="queryParams.searchValue" label="关键字" prop="searchValue" placeholder="设备编码 / 备注" @input="handleQuery" />
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5">
            <el-button v-permi="['mq:message:export']" type="warning" plain icon="Download" @click="handleExport">{{ t('导出') }}</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button plain icon="Refresh" @click="getList">{{ t('刷新') }}</el-button>
          </el-col>
          <TableToolbar
            v-model:showSearch="showSearch"
            :table-columns="messageFields"
            :table-data="messageList"
            @reset-query="resetQuery"
            @query-table="getList"
          />
        </el-row>
      </template>

      <el-table v-loading="isLoading" :data="messageList" :height="tableHeight" stripe>
        <el-table-column prop="id" label="消息号" min-width="170" show-overflow-tooltip />
        <el-table-column prop="bizType" label="业务类型" width="150" align="center">
          <template #default="{ row }">
            <DictTag :options="mqBizTypeTagOptions" :value="row.bizType" />
          </template>
        </el-table-column>
        <el-table-column prop="msgKey" label="业务单号" min-width="170" show-overflow-tooltip />
        <el-table-column prop="msgStatus" label="状态" width="100" align="center">
          <template #default="{ row }">
            <DictTag :options="mqMessageStatusOptions" :value="row.msgStatus" />
          </template>
        </el-table-column>
        <el-table-column prop="retryCount" label="重试次数" width="90" align="center" />
        <el-table-column prop="consumeNodeName" label="消费节点" width="140" align="center">
          <template #default="{ row }">{{ row.consumeNodeName ?? '-' }}</template>
        </el-table-column>
        <el-table-column prop="failReason" label="失败原因" width="140" align="center">
          <template #default="{ row }">
            <DictTag :options="mqFailReasonOptions" :value="row.failReason" />
          </template>
        </el-table-column>
        <el-table-column prop="produceTime" label="生产时间" width="170" align="center" />
        <el-table-column prop="consumeTime" label="最近消费时间" width="170" align="center" />
        <el-table-column prop="nextRetryTime" label="下次重试时间" width="170" align="center" />
        <el-table-column label="操作" width="230" fixed="right" align="center">
          <template #default="{ row }">
            <el-tooltip content="详情" placement="top">
              <el-button link type="primary" icon="View" @click="handleDetail(row)" />
            </el-tooltip>
            <el-tooltip :content="canReplayMessage(row.msgStatus) ? '重发' : '仅「最终失败」的消息允许重发'" placement="top">
              <el-button
                v-permi="['mq:message:replay']"
                link
                type="warning"
                icon="RefreshRight"
                :disabled="!canReplayMessage(row.msgStatus)"
                @click="openReasonDialog(row)"
              />
            </el-tooltip>

            <el-tooltip content="留痕" placement="top">
              <el-button link type="info" icon="Tickets" @click="handleLog(row)" />
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <!-- 详情：MqMessageDetailVo 全字段 + 完整报文（等宽小字滚动区） -->
    <ADetail
      v-model="detailDialog.visible"
      :title="detailDialog.title"
      :data="detailData"
      :fields="detailFields"
      :column="2"
      :loading="detailLoading"
    >
      <template #payload="{ value }">
        <pre class="mq-payload">{{ !value || value === '-' ? '（该消息没有留存报文）' : value }}</pre>
      </template>
    </ADetail>

    <!-- 重投原因弹窗：后端要求 10~512 字，必须写清处置依据 -->
    <AModal
      v-model="reasonDialog.visible"
      :title="reasonDialog.title"
      :loading="buttonLoading"
      width="560px"
      @confirm="submitReason"
      @cancel="cancelReason"
    >
      <div class="mq-reason-tip">重投不会立即投递，而是在下一轮调度中重新入队；重复消费风险由消费侧幂等保证。</div>
      <AFormInput
        v-model="reasonForm.reason"
        label="处置原因"
        prop="reason"
        type="textarea"
        :rows="4"
        :maxlength="512"
        placeholder="请写清处置依据，例如：Kafka 侧消费组已恢复，重投以补齐漏检帧"
      />
      <div class="mq-reason-count">{{ reasonForm.reason.length }} / 512（不少于 10 字）</div>
    </AModal>

    <!-- 处置留痕：pageMqActionLogs 分页数据 -->
    <AModal v-model="logDialog.visible" title="处置留痕" width="1200px" footer-type="close-only" @cancel="logDialog.visible = false">
      <el-table v-loading="logLoading" :data="logList" max-height="460" stripe>
        <el-table-column prop="actionName" label="动作" width="110" align="center" />
        <el-table-column prop="transitionDesc" label="状态流转" min-width="180" show-overflow-tooltip />
        <el-table-column prop="reason" label="原因" min-width="220" show-overflow-tooltip />
        <el-table-column prop="resultName" label="结果" width="90" align="center" />
        <el-table-column prop="failDetail" label="失败详情" min-width="180" show-overflow-tooltip />
        <el-table-column prop="applyUserName" label="操作人" width="120" align="center" />
        <el-table-column prop="createTime" label="时间" width="170" align="center" />
        <template #empty>
          <el-empty description="该消息还没有处置记录" :image-size="80" />
        </template>
      </el-table>
      <Pagination v-model:page="logQuery.pageNum" v-model:limit="logQuery.pageSize" :total="logTotal" @pagination="getLogList" />
    </AModal>
  </div>
</template>

<script setup name="MqMessage" lang="ts">
import { getMqMessage, MQ_MESSAGE_EXPORT_URL, pageMqActionLogs, pageMqMessages, replayMqMessage } from '@/api/business/mq/message/messageApi'
import {
  canReplayMessage,
  mqBizTypeOptions,
  mqBizTypeTagOptions,
  mqFailReasonOptions,
  mqMessageStatusOptions
} from '@/api/business/mq/message/messageTypes'
import type { MqActionLogQuery, MqActionLogVo, MqMessageQuery, MqMessageVo } from '@/api/business/mq/message/messageTypes'
import { pageMqPipelines } from '@/api/business/mq/pipeline/pipelineApi'
import { showMsgError, showMsgSuccess } from '@/utils/modal'

const { t } = useI18n()
const { tableHeight, queryFormRef, showSearch } = useTableHeight()
const { exportExcel } = useDownload()

/** 单次查询允许的最大跨度（后端校验为 7 天） */
const MAX_QUERY_DAYS = 7

/** 管道下拉（消息筛选按 pipelineId 过滤） */
const pipelineOptions = ref<Array<{ label: string; value: string }>>([])
const messageList = ref<MqMessageVo[]>([])
const total = ref(0)
const isLoading = ref(false)
const buttonLoading = ref(false)

/**
 * 生产时间范围
 * <p>
 * 后端要求 beginTime / endTime 必填，所以默认给最近 7 天，避免首次进页面就报「请选择生产时间范围」。
 */
const formatDate = (date: Date): string => {
  const year = date.getFullYear()
  const month = `${date.getMonth() + 1}`.padStart(2, '0')
  const day = `${date.getDate()}`.padStart(2, '0')
  return `${year}-${month}-${day}`
}

const createDefaultRange = (): [string, string] => {
  const end = new Date()
  const begin = new Date()
  begin.setDate(begin.getDate() - (MAX_QUERY_DAYS - 1))
  return [formatDate(begin), formatDate(end)]
}

const dateRange = ref<[string, string]>(createDefaultRange())

const queryParams = ref<MqMessageQuery>({
  pageNum: 1,
  pageSize: 10,
  orderByColumn: 'produceTime',
  isAsc: 'desc',
  msgKey: undefined,
  bizType: undefined,
  msgStatus: undefined,
  failReason: undefined,
  pipelineId: undefined,
  searchValue: undefined
})

/** 列表导出 / 列设置字段 */
const messageFields = computed<FieldConfig[]>(() => [
  { prop: 'id', label: '消息号' },
  { prop: 'bizType', label: '业务类型' },
  { prop: 'msgKey', label: '业务单号' },
  { prop: 'msgStatus', label: '状态' },
  { prop: 'retryCount', label: '重试次数（次）' },
  { prop: 'failReason', label: '失败原因' },
  { prop: 'produceTime', label: '生产时间' },
  { prop: 'consumeTime', label: '最近消费时间' },
  { prop: 'nextRetryTime', label: '下次重试时间' }
])

const detailDialog = reactive<DialogState>({ visible: false, title: '消息详情' })
const detailLoading = ref(false)
const detailData = ref<Record<string, any>>({})

/** 详情字段：覆盖 MqMessageVo 全字段 + 完整报文插槽 */
const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'id', label: '消息号' },
  { prop: 'bizType', label: '业务类型', type: 'dict', dictOptions: mqBizTypeTagOptions },
  { prop: 'msgStatus', label: '消息状态', type: 'dict', dictOptions: mqMessageStatusOptions },
  { prop: 'consumeNodeName', label: '消费节点' },
  { prop: 'msgKey', label: '业务单号', span: 2 },
  { prop: 'pipelineName', label: '管道' },
  { prop: 'failReason', label: '失败原因', type: 'dict', dictOptions: mqFailReasonOptions },
  { prop: 'topicName', label: 'Topic' },
  { prop: 'consumerGroup', label: '消费组' },
  { prop: 'deviceName', label: '设备名称' },
  { prop: 'deviceCode', label: '设备编码' },
  { prop: 'frameNo', label: '帧号' },
  { prop: 'payloadSize', label: '报文字节数' },
  { prop: 'dispatchCount', label: '投递次数' },
  { prop: 'retryCount', label: '重试次数（次）' },
  { prop: 'consumeNodeName', label: '消费节点' },
  { prop: 'produceTime', label: '生产时间' },
  { prop: 'lastDispatchTime', label: '最近投递时间' },
  { prop: 'consumeStartTime', label: '开始消费时间' },
  { prop: 'consumeTime', label: '消费完成时间' },
  { prop: 'nextRetryTime', label: '下次重试时间' },
  { prop: 'createTime', label: '创建时间' },
  { prop: 'updateTime', label: '更新时间' },
  { prop: 'failDetail', label: '失败详情', span: 2 },
  { prop: 'payloadPreview', label: '报文预览', span: 2 },
  { prop: 'payload', label: '消息体', span: 2, slot: 'payload' },
  { prop: 'remark', label: '备注', span: 2 }
])

const logDialog = reactive<DialogState>({ visible: false })
const logLoading = ref(false)
const logList = ref<MqActionLogVo[]>([])
const logTotal = ref(0)
const logQuery = ref<MqActionLogQuery>({ pageNum: 1, pageSize: 10, msgId: undefined })

const reasonDialog = reactive<{ visible: boolean; title: string; action: 'replay'; msgId?: string | number }>({
  visible: false,
  title: '',
  action: 'replay',
  msgId: undefined
})
const reasonForm = reactive({ reason: '' })

/**
 * 把时间范围直接拼到 beginTime / endTime
 * <p>
 * 后端 MqMessageBo 只读这两个字段，走 addDateRange 塞进 params 会被忽略，
 * 表现为「选了时间范围但结果没变化」。
 */
const applyDateRange = (target: MqMessageQuery): MqMessageQuery => {
  const [begin, end] = dateRange.value || []
  target.beginTime = begin ? `${begin} 00:00:00` : undefined
  target.endTime = end ? `${end} 23:59:59` : undefined
  return target
}

/**
 * 时间范围校验
 * <p>
 * 与后端 validateQueryRange 保持一致：必填、开始不晚于结束、跨度不超过 7 天。
 * 这里先拦一次是为了少发无效请求，后端仍会再校验一遍。
 * @returns 校验失败的提示，通过返回 null
 */
const validateQueryRange = (): string | null => {
  const [begin, end] = dateRange.value || []
  if (!begin || !end) {
    return '请选择生产时间范围后再查询'
  }
  const beginTime = new Date(`${begin} 00:00:00`).getTime()
  const endTime = new Date(`${end} 23:59:59`).getTime()
  if (beginTime > endTime) {
    return '生产时间范围的开始时间不能晚于结束时间'
  }
  if (endTime - beginTime > MAX_QUERY_DAYS * 24 * 60 * 60 * 1000) {
    return `消息明细单次查询跨度不超过 ${MAX_QUERY_DAYS} 天，请缩小时间范围`
  }
  return null
}

/** 查询列表 */
const getList = async () => {
  const rangeError = validateQueryRange()
  if (rangeError) {
    showMsgError(rangeError)
    return
  }
  isLoading.value = true
  const [err, data] = await pageMqMessages(applyDateRange({ ...queryParams.value }))
  isLoading.value = false
  if (err) {
    showMsgError(err.message)
    return
  }
  messageList.value = data?.records ?? []
  total.value = data?.total ?? 0
}

/** 查询（重置到第一页） */
const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

/**
 * 时间范围变化
 * <p>
 * 区间选择过程中可能只选了开始日期，此时不发请求也不弹校验提示，
 * 等两个端点都选好再统一查询。
 */
const handleDateChange = () => {
  const [begin, end] = dateRange.value || []
  if (!begin || !end) {
    return
  }
  handleQuery()
}

/** 重置查询条件（时间范围回到默认最近 7 天） */
const resetQuery = () => {
  queryParams.value.msgKey = undefined
  queryParams.value.bizType = undefined
  queryParams.value.msgStatus = undefined
  queryParams.value.failReason = undefined
  queryParams.value.pipelineId = undefined
  queryParams.value.searchValue = undefined
  queryParams.value.pageNum = 1
  dateRange.value = createDefaultRange()
  queryFormRef.value?.resetFields()
  getList()
}

/** 导出（条件与列表一致，时间同样直接拼字段） */
const handleExport = () => {
  const rangeError = validateQueryRange()
  if (rangeError) {
    showMsgError(rangeError)
    return
  }
  exportExcel(t('消息明细'), MQ_MESSAGE_EXPORT_URL, applyDateRange({ ...queryParams.value }))
}

/** 详情：拉取完整报文 + 留痕，用 ADetail 展示 */
const handleDetail = async (row: MqMessageVo) => {
  detailLoading.value = true
  const [err, data] = await getMqMessage(row.id)
  detailLoading.value = false
  if (err) {
    showMsgError(err.message)
    return
  }
  detailData.value = { ...(data?.message ?? {}), payload: data?.payload ?? '' }
  detailDialog.visible = true
}

/**
 * 打开重投原因弹窗
 * <p>
 * 「取消消息」已在 2026-11-25 整体下线：消息一旦投出去，执行端可能已经在处理，
 * 控制面单方面标「已取消」只会让人误以为它没被执行——真要止损，去执行端摘掉订阅。
 */
const openReasonDialog = (row: MqMessageVo) => {
  reasonDialog.action = 'replay'
  reasonDialog.msgId = row.id
  reasonDialog.title = `重发消息 ${row.msgKey || row.id}`
  reasonForm.reason = ''
  reasonDialog.visible = true
}

/** 关闭原因弹窗 */
const cancelReason = () => {
  reasonDialog.visible = false
  reasonForm.reason = ''
}

/**
 * 提交重投
 * <p>
 * 后端要求原因 trim 后 10~512 字（任务书里的「不少于 5 字」只是下限意图），这里按后端口径校验。
 */
const submitReason = async () => {
  const reason = reasonForm.reason.trim()
  if (reason.length < 10) {
    showMsgError('处置原因不少于 10 个字，请写清处置依据')
    return
  }
  if (reason.length > 512) {
    showMsgError('处置原因不能超过 512 个字')
    return
  }
  if (reasonDialog.msgId === undefined || reasonDialog.msgId === null) {
    showMsgError('缺少消息id，请刷新列表后重试')
    return
  }
  const payload = { msgId: reasonDialog.msgId, reason }
  buttonLoading.value = true
  const [err] = await replayMqMessage(payload)
  buttonLoading.value = false
  if (err) {
    showMsgError(err.message)
    return
  }
  showMsgSuccess('已提交重投，将在下一轮调度中投递')
  reasonDialog.visible = false
  reasonForm.reason = ''
  getList()
}

/** 留痕：分页拉取处置记录 */
const getLogList = async () => {
  logLoading.value = true
  const [err, data] = await pageMqActionLogs(logQuery.value)
  logLoading.value = false
  if (err) {
    showMsgError(err.message)
    return
  }
  logList.value = data?.records ?? []
  logTotal.value = data?.total ?? 0
}

/** 打开留痕弹窗 */
const handleLog = (row: MqMessageVo) => {
  logQuery.value.msgId = row.id
  logQuery.value.pageNum = 1
  logQuery.value.pageSize = 10
  logDialog.visible = true
  getLogList()
}

/** 加载管道下拉（筛选条件用，最多取 200 条，超出部分用关键字搜索） */
const loadPipelineOptions = async () => {
  const [err, data] = await pageMqPipelines({ pageNum: 1, pageSize: 200 })
  if (err) {
    return
  }
  pipelineOptions.value = (data?.records ?? []).map((pipeline) => ({
    label: pipeline.pipelineName || String(pipeline.id),
    value: String(pipeline.id)
  }))
}

onMounted(() => {
  getList()
  loadPipelineOptions()
})
</script>

<style scoped lang="scss">
.mq-message-page {
  .mq-reason-tip {
    margin-bottom: 12px;
    padding: 8px 12px;
    font-size: 13px;
    line-height: 1.6;
    color: var(--el-text-color-secondary);
    background: var(--el-fill-color-light);
    border-radius: 4px;
  }

  .mq-reason-count {
    margin-top: 4px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
    text-align: right;
  }

  .mq-payload {
    max-height: 360px;
    margin: 0;
    padding: 10px 12px;
    overflow: auto;
    font-family: Consolas, Monaco, 'Courier New', monospace;
    font-size: 12px;
    line-height: 1.6;
    color: var(--el-text-color-regular);
    white-space: pre-wrap;
    word-break: break-all;
    background: var(--el-fill-color-lighter);
    border-radius: 4px;
  }
}
</style>

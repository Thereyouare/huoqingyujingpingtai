<!-- 通知记录（FR-11.3） -->
<template>
  <div>
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="模糊搜索" prop="searchValue" v-model="queryParams.searchValue" placeholder="编号/业务编号/接收人/渠道" @input="handleQuery"></AFormInput>
      <AFormSelect label="事件类型" prop="eventType" v-model="queryParams.eventType" :options="eventTypeOptions" @change="handleQuery"></AFormSelect>
      <AFormSelect label="通知方式" prop="channelType" v-model="queryParams.channelType" :options="recordChannelTypeOptions" @change="handleQuery"></AFormSelect>
      <AFormSelect label="发送状态" prop="sendStatus" v-model="queryParams.sendStatus" :options="sendStatusOptions" @change="handleQuery"></AFormSelect>
      <AFormInput label="业务编号" prop="bizNo" v-model="queryParams.bizNo" @input="handleQuery"></AFormInput>
      <AFormDate v-model="dateRangeSendTime" prop="sendTime" type="daterange" label="发送时间" @change="handleQuery"></AFormDate>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5" v-permi="['notify:record:export']">
            <el-tooltip content="按 09 章口径：导出只覆盖火情告警事件" placement="top">
              <el-button type="warning" plain icon="Download" :disabled="!canExport" @click="handleExport">
                {{ t('导出') }}
              </el-button>
            </el-tooltip>
          </el-col>

          <TableToolbar
            v-model:showSearch="showSearch"
            @reset-query="resetQuery"
            @query-table="getList"
            :table-columns="detailFields"
            :table-data="recordList"
          ></TableToolbar>
        </el-row>
      </template>

      <el-table v-loading="isLoading" :data="recordList" :height="tableHeight" stripe>
        <el-table-column label="编号" prop="id" align="center" width="150" show-overflow-tooltip />
        <el-table-column label="事件类型" prop="eventType" align="center" width="110">
          <template #default="{ row }">
            <DictTag :options="eventTypeOptions" :value="row.eventType" />
          </template>
        </el-table-column>
        <el-table-column label="业务编号" prop="bizNo" align="center" min-width="150" show-overflow-tooltip />
        <el-table-column label="通知方式" prop="channelName" align="center" width="130" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.channelName || row.channelTypeName || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="接收人" prop="receiverInfo" align="left" min-width="200" show-overflow-tooltip />
        <el-table-column label="发送状态" prop="sendStatus" align="center" width="110">
          <template #default="{ row }">
            <DictTag :options="sendStatusOptions" :value="row.sendStatus" />
          </template>
        </el-table-column>
        <el-table-column label="失败原因" prop="failReason" align="left" min-width="180" show-overflow-tooltip />
        <el-table-column label="发送次数" prop="sendCount" align="center" width="90" />
        <el-table-column label="发送时间" prop="sendTime" align="center" width="165" />
        <el-table-column label="送达时间" prop="deliverTime" align="center" width="165">
          <template #default="{ row }">
            <span v-if="row.deliverTime">{{ row.deliverTime }}</span>
            <span v-else class="text-gray-400">—</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('操作')" align="center" fixed="right" width="150">
          <template #default="{ row }">
            <el-tooltip :content="t('查看')" placement="top">
              <el-button v-permi="['notify:record:query']" link type="primary" icon="View" @click="handleView(row)"></el-button>
            </el-tooltip>
            <el-tooltip content="只有失败/重发中的记录可以重发" placement="top">
              <el-button
                v-permi="['notify:record:resend']"
                link
                type="warning"
                icon="Refresh"
                :disabled="!row.canResend"
                @click="handleResend(row)"
              ></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <ADetail v-model="viewDialog.visible" :title="viewDialog.title" :data="viewData" :fields="detailFields" />
  </div>
</template>

<script setup lang="ts" name="NotifyRecord">
import { getNotifyRecord, pageNotifyRecords, resendNotifyRecord } from '@/api/business/notify/notifyRecordApi'
import type { NotifyRecordQuery, NotifyRecordVo } from '@/api/business/notify/notifyRecordTypes'
import { eventTypeOptions, recordChannelTypeOptions, sendStatusOptions } from '@/api/business/notify/notifyRecordTypes'
import { useDownload } from '@/composables/useDownload'
import { showConfirm, showMsgSuccess } from '@/utils/modal'

const { t } = useI18n()
const { tableHeight, queryFormRef, showSearch } = useTableHeight()
const { exportExcel } = useDownload()

/** 导出端点：只导火情告警事件，服务端还会强制 eventType=ALARM */
const EXPORT_URL = '/notify/notifyRecord/exportNotifyRecords'

// =========== 查询相关 ===========

const queryParams = ref<NotifyRecordQuery>({
  pageNum: 1,
  pageSize: 10,
  orderByColumn: 'sendTime',
  isAsc: 'desc',
  searchValue: undefined,
  eventType: undefined,
  channelType: undefined,
  sendStatus: undefined,
  bizNo: undefined
})

const dateRangeSendTime = ref<[ElDateModelType, ElDateModelType]>(['', ''])

/**
 * 时间范围直接写进 BO 的 beginSendTime / endSendTime
 * <p>
 * 服务端 DAO 是按这两个字段取值的，走 params 会被忽略（筛选条件会静默失效）
 */
const applyDateRange = (target: NotifyRecordQuery) => {
  const [begin, end] = dateRangeSendTime.value
  target.beginSendTime = begin ? `${begin} 00:00:00` : undefined
  target.endSendTime = end ? `${end} 23:59:59` : undefined
}

/** 只有「看全部」或「看告警」时才能导出：工单等其它事件类型不在导出范围 */
const canExport = computed(() => !queryParams.value.eventType || queryParams.value.eventType === 'ALARM')

const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

const resetQuery = () => {
  dateRangeSendTime.value = ['', '']
  queryFormRef.value?.resetFields()
  handleQuery()
}

// =========== 表格数据相关 ===========

const isLoading = ref(true)
const recordList = ref<NotifyRecordVo[]>([])
const total = ref(0)

const getList = async () => {
  isLoading.value = true
  applyDateRange(queryParams.value)
  const [err, data] = await pageNotifyRecords(queryParams.value)
  if (!err) {
    recordList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

const handleExport = () => {
  const exportQuery: NotifyRecordQuery = { ...queryParams.value, eventType: 'ALARM' }
  applyDateRange(exportQuery)
  exportExcel(t('通知记录'), EXPORT_URL, exportQuery)
}

const handleResend = async (row: NotifyRecordVo) => {
  const [confirmErr] = await showConfirm(
    `是否确认重新发送该通知？渠道：${row.channelName || row.channelTypeName || '—'}，接收人：${row.receiverInfo || '—'}`
  )
  if (confirmErr) return
  const [err, message] = await resendNotifyRecord(row.id)
  if (!err) {
    showMsgSuccess(message)
    await getList()
  }
}

// =========== 详情相关 ===========

const viewDialog = ref<DialogState>({ visible: false, title: '' })
const viewData = ref<NotifyRecordVo>({} as NotifyRecordVo)

const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'id', label: '通知编号' },
  { prop: 'eventTypeName', label: '事件类型' },
  { prop: 'bizNo', label: '业务编号' },
  { prop: 'channelName', label: '通知方式' },
  { prop: 'channelTypeName', label: '渠道类型' },
  { prop: 'receiverInfo', label: '接收人' },
  { prop: 'sendStatusName', label: '发送状态' },
  { prop: 'failReason', label: '失败原因' },
  { prop: 'sendCount', label: '发送次数' },
  { prop: 'sendTime', label: '发送时间' },
  { prop: 'deliverTime', label: '送达时间' },
  { prop: 'resendTime', label: '重发时间' },
  { prop: 'resendUser', label: '重发人' }
])

const handleView = async (row: NotifyRecordVo) => {
  const [err, data] = await getNotifyRecord(row.id)
  if (!err && data) {
    viewData.value = data
    viewDialog.value.title = '通知记录详情'
    viewDialog.value.visible = true
  }
}

onMounted(() => {
  getList()
})
</script>

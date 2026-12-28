<!-- 接口调用记录（FR-10.1）：外部接口调用统一查询，失败红色高亮，详情弹窗 -->
<template>
  <div>
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="模糊搜索" prop="searchValue" v-model="queryParams.searchValue" @input="handleQuery"></AFormInput>
      <AFormSelect
        label="日志类型"
        prop="logType"
        v-model="queryParams.logType"
        :options="logTypeOptions"
        @change="handleQuery"
      ></AFormSelect>
      <AFormSelect
        label="请求方向"
        prop="direction"
        v-model="queryParams.direction"
        :options="directionOptions"
        @change="handleQuery"
      ></AFormSelect>
      <AFormSelect
        label="调用状态"
        prop="success"
        v-model="queryParams.success"
        :options="successOptions"
        @change="handleQuery"
      ></AFormSelect>
      <AFormDate v-model="dateRangeCallTime" prop="callTime" type="daterange" label="调用时间" @change="handleQuery"></AFormDate>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <TableToolbar
            v-model:showSearch="showSearch"
            @reset-query="resetQuery"
            @query-table="getList"
            :table-columns="detailFields"
            :table-data="logList"
          ></TableToolbar>
        </el-row>
      </template>

      <el-table v-loading="isLoading" :data="logList" :height="tableHeight" stripe :row-class-name="rowClass">
        <el-table-column label="日志类型" prop="logType" align="center" width="110">
          <template #default="{ row }">
            <DictTag :options="logTypeOptions" :value="row.logType" />
          </template>
        </el-table-column>
        <el-table-column label="接口名称" prop="apiName" align="center" min-width="170" show-overflow-tooltip />
        <el-table-column label="请求方向" prop="direction" align="center" width="110">
          <template #default="{ row }">
            <DictTag :options="directionOptions" :value="row.direction" />
          </template>
        </el-table-column>
        <el-table-column label="状态码" prop="respCode" align="center" width="90">
          <template #default="{ row }">
            {{ row.respCode || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="耗时" prop="costMs" align="center" width="90">
          <template #default="{ row }">
            {{ row.costMs != null ? row.costMs + 'ms' : '-' }}
          </template>
        </el-table-column>
        <el-table-column label="状态" prop="success" align="center" width="80">
          <template #default="{ row }">
            <DictTag :options="successOptions" :value="row.success" />
          </template>
        </el-table-column>
        <el-table-column label="失败原因" prop="failReason" align="center" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.failReason" class="text-red-500">{{ row.failReason }}</span>
            <span v-else class="text-gray-400">-</span>
          </template>
        </el-table-column>
        <el-table-column label="业务键" prop="bizKey" align="center" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">
            {{ row.bizKey || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="调用时间" prop="callTime" align="center" width="165" />
        <el-table-column :label="t('操作')" align="center" fixed="right" width="80">
          <template #default="{ row }">
            <el-tooltip :content="t('查看')" placement="top">
              <el-button v-permi="['integration:log:query']" link type="primary" icon="View" @click="handleView(row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <ADetail v-model="viewDialog.visible" :title="viewDialog.title" :data="viewData" :fields="detailFields" />
  </div>
</template>

<script setup lang="ts" name="IntegrationLog">
import { pageIntegrationLogs } from '@/api/business/integrationlog/integrationLogApi'
import type { IntegrationLogQuery, IntegrationLogVo } from '@/api/business/integrationlog/integrationLogTypes'
import { logTypeOptions, directionOptions, successOptions } from '@/api/business/integrationlog/integrationLogTypes'
import { addDateRange } from '@/utils/date'

const { t } = useI18n()
const { tableHeight, queryFormRef, showSearch } = useTableHeight()

// =========== 查询相关 ===========

const queryParams = ref<IntegrationLogQuery>({
  pageNum: 1,
  pageSize: 10,
  orderByColumn: 'callTime',
  isAsc: 'desc',
  searchValue: undefined,
  logType: undefined,
  direction: undefined,
  success: undefined,
  bizKey: undefined
})

const dateRangeCallTime = ref<[ElDateModelType, ElDateModelType]>(['', ''])

const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

const resetQuery = () => {
  dateRangeCallTime.value = ['', '']
  queryFormRef.value?.resetFields()
  handleQuery()
}

// =========== 表格数据相关 ===========

const isLoading = ref(true)
const logList = ref<IntegrationLogVo[]>([])
const total = ref(0)

const getList = async () => {
  isLoading.value = true
  queryParams.value.params = {}
  addDateRange(queryParams.value, dateRangeCallTime.value, 'callTime')
  const [err, data] = await pageIntegrationLogs(queryParams.value)
  if (!err) {
    logList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

/** 失败行红色高亮（FR-10.1） */
const rowClass = ({ row }: { row: IntegrationLogVo }) => {
  return row.success === '0' ? 'bg-red-50' : ''
}

// =========== 详情相关 ===========

const viewDialog = ref<DialogState>({ visible: false, title: '' })
const viewData = ref<IntegrationLogVo>({} as IntegrationLogVo)

const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'logType', label: '日志类型', formatter: (value: string) => logTypeOptions.find((o) => o.value === value)?.label || value },
  { prop: 'apiName', label: '接口名称' },
  { prop: 'apiUrl', label: '接口地址', formatter: (value?: string) => value || '（站内广播/无外部接口地址）' },
  { prop: 'direction', label: '请求方向', formatter: (value?: string) => directionOptions.find((o) => o.value === value)?.label || value || '-' },
  { prop: 'reqSummary', label: '请求参数', formatter: (value?: string) => value || '-' },
  { prop: 'respSummary', label: '返回参数', formatter: (value?: string) => value || '-' },
  { prop: 'respCode', label: '响应状态码', formatter: (value?: string) => value || '-' },
  { prop: 'costMs', label: '响应耗时', formatter: (value?: number) => (value != null ? value + 'ms' : '-') },
  { prop: 'success', label: '调用状态', formatter: (value: string) => (value === '1' ? '成功' : '失败') },
  { prop: 'failReason', label: '失败原因', formatter: (value?: string) => value || '-' },
  { prop: 'bizKey', label: '业务关联键', formatter: (value?: string) => value || '-' },
  { prop: 'callTime', label: '调用时间' }
])

const handleView = (row: IntegrationLogVo) => {
  viewData.value = row
  viewDialog.value.title = '接口调用记录详情'
  viewDialog.value.visible = true
}

onMounted(() => {
  getList()
})
</script>

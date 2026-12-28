<!-- 值班记录（FR-7.4：排班投影自动生成 + 复核统计 + 导出 + 交接班登记） -->
<template>
  <div>
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormDate v-model="dateRange" prop="dutyDate" type="daterange" label="值班日期" @change="handleQuery"></AFormDate>
      <el-form-item :label="t('值班区域')" prop="areaId">
        <el-select v-model="queryParams.areaId" :placeholder="t('请选择值班区域')" clearable filterable @change="handleQuery">
          <el-option v-for="area in areaOptions" :key="area.id" :label="area.areaName" :value="area.id" />
        </el-select>
      </el-form-item>
      <AFormInput label="值班人员" prop="userName" v-model="queryParams.userName" @input="handleQuery"></AFormInput>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5">
            <el-button v-permi="['duty:dutyRecord:export']" type="warning" plain icon="Download" @click="handleExport">
              {{ t('导出') }}
            </el-button>
          </el-col>
          <TableToolbar v-model:showSearch="showSearch" @reset-query="resetQuery" @query-table="getList"></TableToolbar>
        </el-row>
      </template>

      <!-- 值班记录列表（排班投影实时聚合） -->
      <el-table v-loading="isLoading" :data="recordList" :height="tableHeight" stripe>
        <el-table-column :label="t('dutyDate', '值班日期')" prop="dutyDate" align="center" width="110" />
        <el-table-column :label="t('areaName', '值班区域')" prop="areaName" align="center" show-overflow-tooltip />
        <el-table-column :label="t('shiftName', '班次')" prop="shiftName" align="center" width="90" />
        <el-table-column :label="t('值班时段')" align="center" width="130">
          <template #default="{ row }">
            <span>{{ row.startTime }} ~ {{ row.endTime }}</span>
            <el-tooltip v-if="row.crossDay === 1" :content="t('跨天班次，结束时间为次日')" placement="top">
              <el-tag size="small" type="info" class="ml-1">跨天</el-tag>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column :label="t('primaryUserName', '主值班人员')" prop="primaryUserName" align="center" width="110">
          <template #default="{ row }">{{ row.primaryUserName || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('backupUserName', '备值班人员')" prop="backupUserName" align="center" width="110">
          <template #default="{ row }">{{ row.backupUserName || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('confirmedCount', '确认数')" prop="confirmedCount" align="center" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.confirmedCount > 0" type="danger" effect="plain">{{ row.confirmedCount }}</el-tag>
            <span v-else>0</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('falseCount', '误报数')" prop="falseCount" align="center" width="80">
          <template #default="{ row }">{{ row.falseCount }}</template>
        </el-table-column>
        <el-table-column :label="t('avgResponseMinutes', '平均复核响应(分钟)')" prop="avgResponseMinutes" align="center" width="150">
          <template #default="{ row }">{{ row.avgResponseMinutes }}</template>
        </el-table-column>
        <el-table-column :label="t('handoverCount', '交接班次数')" prop="handoverCount" align="center" width="100">
          <template #default="{ row }">{{ row.handoverCount }}</template>
        </el-table-column>
        <el-table-column :label="t('操作')" align="center" fixed="right" width="150">
          <template #default="{ row }">
            <el-button v-permi="['duty:dutyRecord:query']" link type="primary" icon="View" @click="handleView(row)">
              {{ t('详情') }}
            </el-button>
            <el-button v-permi="['duty:dutyRecord:handover']" link type="warning" icon="Switch" @click="openHandover(row)">
              {{ t('交接班') }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <!-- 值班记录详情（含交接班记录） -->
    <AModal v-model="viewDialog.visible" :title="viewDialog.title" :show-footer="false" width="720px">
      <el-descriptions :column="2" border>
        <el-descriptions-item :label="t('dutyDate', '值班日期')">{{ viewData.dutyDate }}</el-descriptions-item>
        <el-descriptions-item :label="t('areaName', '值班区域')">{{ viewData.areaName }}</el-descriptions-item>
        <el-descriptions-item :label="t('shiftName', '班次')">{{ viewData.shiftName }}</el-descriptions-item>
        <el-descriptions-item :label="t('值班时段')">{{ viewData.startTime }} ~ {{ viewData.endTime }}</el-descriptions-item>
        <el-descriptions-item :label="t('primaryUserName', '主值班人员')">{{ viewData.primaryUserName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('backupUserName', '备值班人员')">{{ viewData.backupUserName || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('confirmedCount', '确认数')">{{ viewData.confirmedCount }}</el-descriptions-item>
        <el-descriptions-item :label="t('falseCount', '误报数')">{{ viewData.falseCount }}</el-descriptions-item>
        <el-descriptions-item :label="t('avgResponseMinutes', '平均复核响应(分钟)')">{{ viewData.avgResponseMinutes }}</el-descriptions-item>
        <el-descriptions-item :label="t('handoverCount', '交接班次数')">{{ viewData.handoverCount }}</el-descriptions-item>
      </el-descriptions>

      <!-- 交接班记录 -->
      <div v-if="viewData.handovers?.length" class="mt-3">
        <div class="mb-1 font-bold">{{ t('交接班记录') }}</div>
        <el-timeline>
          <el-timeline-item
            v-for="item in viewData.handovers"
            :key="item.id"
            :timestamp="`${item.createTime} · ${item.fromUserName}`"
            type="warning"
          >
            {{ item.handoverRemark }}
          </el-timeline-item>
        </el-timeline>
      </div>
      <el-empty v-else :description="t('暂无交接班记录')" :image-size="60" />
    </AModal>

    <!-- 交接班登记（FR-7.4：交接说明必填） -->
    <AModal v-model="handoverDialog.visible" :title="handoverDialog.title" :loading="buttonLoading" @confirm="submitHandover" @cancel="handoverDialog.visible = false">
      <el-alert :title="t('交接班仅由该班次的主/备值班人员登记，登记后记录展示在该值班记录详情中')" type="info" show-icon class="mb-2" :closable="false" />
      <el-form ref="handoverFormRef" :model="handoverForm" :rules="handoverRules" label-width="auto">
        <AFormInput
          label="交接说明"
          v-model="handoverForm.handoverRemark"
          type="textarea"
          :maxlength="512"
          prop="handoverRemark"
          span="24"
          :placeholder="t('填写待处理事项、注意事项等交接内容')"
        ></AFormInput>
      </el-form>
    </AModal>
  </div>
</template>

<script setup lang="ts" name="DutyRecord">
import {
  pageDutyRecords,
  getDutyRecord,
  exportDutyRecords,
  addDutyHandover
} from '@/api/business/duty/dutyRecordApi'
import { listDutyAreas } from '@/api/business/duty/dutyAreaApi'
import type { DutyAreaVo } from '@/api/business/duty/dutyAreaTypes'
import type { DutyRecordQuery, DutyRecordVo } from '@/api/business/duty/dutyRecordTypes'
import { showMsgSuccess } from '@/utils/modal'

const { t } = useI18n()
const { tableHeight, queryFormRef, showSearch } = useTableHeight()

// =========== 值班记录查询相关 ===========

/** 查询参数 */
const queryParams = ref<DutyRecordQuery>({
  pageNum: 1,
  pageSize: 10,
  beginDutyDate: undefined,
  endDutyDate: undefined,
  areaId: undefined,
  userName: undefined
})

/** 日期范围选择器 */
const dateRange = ref<[ElDateModelType, ElDateModelType]>(['', ''])

/** 区域下拉选项（值班区域管理数据） */
const areaOptions = ref<DutyAreaVo[]>([])

const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

const resetQuery = () => {
  dateRange.value = ['', '']
  queryFormRef.value?.resetFields()
  handleQuery()
}

// =========== 表格数据相关 ===========
const isLoading = ref(true)
const recordList = ref<DutyRecordVo[]>([])
const total = ref(0)

const getList = async () => {
  isLoading.value = true
  const [begin, end] = dateRange.value || ['', '']
  queryParams.value.beginDutyDate = begin || undefined
  queryParams.value.endDutyDate = end || undefined
  const [err, data] = await pageDutyRecords(queryParams.value)
  if (!err) {
    recordList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

const loadAreaOptions = async () => {
  const [err, data] = await listDutyAreas()
  if (!err) {
    areaOptions.value = data || []
  }
}

// =========== 导出相关 ===========
const handleExport = () => {
  const [begin, end] = dateRange.value || ['', '']
  queryParams.value.beginDutyDate = begin || undefined
  queryParams.value.endDutyDate = end || undefined
  useDownload().exportExcel(t('值班记录'), '/duty/dutyRecord/exportDutyRecords', queryParams.value)
}

// =========== 详情相关 ===========
const viewDialog = ref<DialogState>({ visible: false, title: '' })
const viewData = ref<DutyRecordVo>({} as DutyRecordVo)

const handleView = async (row: DutyRecordVo) => {
  const [err, data] = await getDutyRecord(row.scheduleId)
  if (!err) {
    viewData.value = data
    viewDialog.value.title = `${t('值班记录详情')} - ${row.areaName} ${row.dutyDate} ${row.shiftName}`
    viewDialog.value.visible = true
  }
}

// =========== 交接班登记相关 ===========
const buttonLoading = ref(false)
const handoverDialog = ref<DialogState>({ visible: false, title: '' })
const handoverFormRef = ref<ElFormInstance>()
const handoverForm = ref<{ scheduleId?: string | number; handoverRemark?: string }>({})
const handoverRules = ref<ElFormRules>({
  handoverRemark: [{ required: true, message: t('交接说明不能为空'), trigger: 'blur' }]
})

const openHandover = (row: DutyRecordVo) => {
  handoverForm.value = { scheduleId: row.scheduleId, handoverRemark: undefined }
  handoverDialog.value.title = `${t('交接班登记')} - ${row.areaName} ${row.dutyDate} ${row.shiftName}`
  handoverDialog.value.visible = true
}

const submitHandover = async () => {
  buttonLoading.value = true
  const [err] = await addDutyHandover(handoverForm.value as any)
  if (!err) {
    showMsgSuccess(t('交接班登记成功'))
    handoverDialog.value.visible = false
    await getList()
  }
  buttonLoading.value = false
}

// =========== 生命周期 ===========
onMounted(() => {
  getList()
  loadAreaOptions()
})
</script>

<style lang="scss" scoped></style>

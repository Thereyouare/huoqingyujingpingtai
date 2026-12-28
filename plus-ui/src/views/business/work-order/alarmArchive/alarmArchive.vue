<!-- 告警归档 -->
<template>
  <div>
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="模糊搜索" prop="searchValue" v-model="queryParams.searchValue" @input="handleQuery"></AFormInput>
      <AFormInput label="告警编号" v-model="queryParams.ticketNo" prop="ticketNo" @input="handleQuery"></AFormInput>
      <AFormInput label="设备名称" v-model="queryParams.channelName" prop="channelName" @input="handleQuery"></AFormInput>
      <AFormSelect label="设备分组" v-model="queryParams.groupId" prop="groupId" :options="groupOptions" @change="handleQuery"></AFormSelect>
      <AFormSelect label="识别算法" v-model="queryParams.algo" prop="algo" :options="algoOptions" @change="handleQuery"></AFormSelect>
      <AFormSelect label="告警等级" v-model="queryParams.level" prop="level" :options="workorder_alarm_level" @change="handleQuery"></AFormSelect>
      <AFormSelect label="归档类型" v-model="queryParams.archiveType" prop="archiveType" :options="archiveTypeOptions" @change="handleQuery"></AFormSelect>
      <AFormDate v-model="dateRangeAlarmTime" prop="alarmTime" type="daterange" label="告警时间" @change="handleQuery"></AFormDate>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2" align="middle">
          <!-- 归档类型页签：两个结论分开看，避免混在一起 -->
          <el-radio-group v-model="queryParams.archiveType" @change="handleQuery">
            <el-radio-button value="">{{ t('全部') }}</el-radio-button>
            <el-radio-button value="1">{{ t('已闭环') }}</el-radio-button>
            <el-radio-button value="2">{{ t('误报') }}</el-radio-button>
          </el-radio-group>
          <el-col :span="1.5">
            <el-button v-permi="['workorder:alarmArchive:export']" type="warning" plain icon="Download" @click="handleExport">
              {{ t('导出') }}
            </el-button>
          </el-col>
          <TableToolbar
            v-model:showSearch="showSearch"
            @reset-query="resetQuery"
            @query-table="getList"
            :table-columns="detailFields"
            :table-data="archiveList"
          ></TableToolbar>
        </el-row>
      </template>

      <el-alert type="info" :closable="false" show-icon class="mb-3">
        <template #title>
          归档记录由系统在「工单审核通过」和「告警标记误报」时自动写入，不可手工新增、修改或删除。
          归档后数据不再随告警表变动，是一条独立的历史快照。
        </template>
      </el-alert>

      <!-- 归档记录表格 -->
      <el-table ref="archiveTableRef" v-loading="isLoading" :data="archiveList" :height="tableHeight" stripe>
        <el-table-column :label="t('ticketNo', '告警编号')" prop="ticketNo" align="center" width="130" />
        <el-table-column :label="t('归档类型')" prop="archiveType" align="center" width="90">
          <template #default="{ row }">
            <el-tag :type="row.archiveType === '1' ? 'success' : 'info'" effect="plain">
              {{ row.archiveType === '1' ? t('已闭环') : t('误报') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('level', '等级')" prop="level" align="center" width="75">
          <template #default="{ row }">
            <DictTag :options="workorder_alarm_level" :value="row.level" />
          </template>
        </el-table-column>
        <el-table-column :label="t('imageUrl', '命中帧')" prop="imageUrl" align="center" width="80">
          <template #default="{ row }">
            <ImagePreview v-if="row.imageUrl" :src="row.imageUrl" :width="60" :height="40" />
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('channelName', '设备名称')" prop="channelName" align="center" show-overflow-tooltip />
        <el-table-column :label="t('设备分组')" prop="groupName" align="center" show-overflow-tooltip>
          <template #default="{ row }">{{ row.groupName || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('识别算法')" prop="algo" align="center" width="130" show-overflow-tooltip />
        <el-table-column :label="t('识别结果')" align="center" width="100">
          <template #default="{ row }">
            <el-tag type="info" effect="plain">{{ row.alarmTypeName || row.alarmType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('alarmTime', '告警时间')" prop="alarmTime" align="center" width="160" />
        <el-table-column :label="t('处置人')" prop="auditUserName" align="center" width="90">
          <template #default="{ row }">{{ row.auditUserName || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('归档时间')" prop="archiveTime" align="center" width="160" />
        <el-table-column :label="t('关联工单')" prop="workOrderNo" align="center" width="140">
          <template #default="{ row }">
            <span v-if="row.workOrderNo">{{ row.workOrderNo }}</span>
            <span v-else class="text-gray-400">—</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('操作')" align="center" fixed="right" width="90">
          <template #default="{ row }">
            <el-tooltip :content="t('详情')" placement="top">
              <el-button link type="primary" icon="View" @click="handleView(row)"></el-button>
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

    <!-- 归档详情对话框：只读，不提供任何编辑入口 -->
    <AModal v-model="detailDialog.visible" :title="detailDialog.title" :show-footer="false" width="900px">
      <el-descriptions :column="2" border>
        <el-descriptions-item :label="t('告警编号')">{{ detail.ticketNo }}</el-descriptions-item>
        <el-descriptions-item :label="t('归档类型')">
          <el-tag :type="detail.archiveType === '1' ? 'success' : 'info'" effect="plain">
            {{ detail.archiveType === '1' ? t('已闭环') : t('误报') }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('设备名称')">{{ detail.channelName }}</el-descriptions-item>
        <el-descriptions-item :label="t('设备编码')">{{ detail.channelCode }}</el-descriptions-item>
        <el-descriptions-item :label="t('设备分组')">{{ detail.groupName || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('所属区域')">{{ detail.regionName || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('告警时间')">{{ detail.alarmTime }}</el-descriptions-item>
        <el-descriptions-item :label="t('告警等级')">
          <DictTag :options="workorder_alarm_level" :value="detail.level" />
        </el-descriptions-item>
        <el-descriptions-item :label="t('识别算法')">{{ detail.algo || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('识别结果')">{{ detail.alarmTypeName || detail.alarmType || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('最低置信度')">
          {{ detail.aiConfidence != null ? (detail.aiConfidence * 100).toFixed(1) + '%' : '—' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('命中规则')">{{ detail.matchRuleName || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('复核人')">{{ detail.auditUserName || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('归档时间')">{{ detail.archiveTime }}</el-descriptions-item>
        <el-descriptions-item :label="t('关联工单')" :span="2">{{ detail.workOrderNo || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('复核意见')" :span="2">{{ detail.auditOpinion || '—' }}</el-descriptions-item>
        <el-descriptions-item v-if="detail.archiveType === '2'" :label="t('误报原因')" :span="2">
          {{ detail.falseReason || '—' }}
        </el-descriptions-item>
      </el-descriptions>

      <!-- 命中帧：单帧快照，与告警详情的画面窗口口径一致 -->
      <div v-if="detail.imageUrl" class="archive-frame">
        <div class="archive-frame-title">{{ t('命中帧快照') }}</div>
        <el-image :src="detail.imageUrl" :preview-src-list="[detail.imageUrl]" fit="contain" class="archive-frame-image" />
        <el-descriptions :column="2" border size="small" class="mt-2">
          <el-descriptions-item :label="t('帧编号')">{{ detail.frameNo || '—' }}</el-descriptions-item>
          <el-descriptions-item :label="t('抽帧时间')">{{ detail.frameTime || '—' }}</el-descriptions-item>
          <el-descriptions-item :label="t('存储路径')" :span="2">{{ detail.framePath || '—' }}</el-descriptions-item>
          <el-descriptions-item :label="t('识别框位置')" :span="2">{{ detail.bbox || '—' }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </AModal>
  </div>
</template>

<script setup lang="ts" name="AlarmArchive">
import { pageArchivedAlarmTickets, getArchivedAlarm, EXPORT_ARCHIVED_ALARM_URL } from '@/api/business/work-order/alarmArchive/alarmArchiveApi'
import type { AlarmArchiveQuery, AlarmArchiveVo } from '@/api/business/work-order/alarmArchive/alarmArchiveTypes'
import { listDeviceGroups } from '@/api/business/device/deviceGroupApi'
import { optionAlgos } from '@/api/business/algorithmgateway/algo/algoApi'

/** 归档相关字典 */
const { workorder_alarm_level } = useDict('workorder_alarm_level')

const { t } = useI18n()

// 使用表格高度处理钩子
const { tableHeight, queryFormRef, showSearch } = useTableHeight()

/** 归档类型选项，与后端 AlarmArchiveTypeEnum 保持一致 */
const archiveTypeOptions = [
  { label: t('已闭环'), value: '1' },
  { label: t('误报'), value: '2' }
]

/** 设备分组下拉 */
const groupOptions = ref<Array<{ label: string; value: string }>>([])

/** 识别算法下拉 */
const algoOptions = ref<Array<{ label: string; value: string }>>([])

/** 告警时间范围 */
const dateRangeAlarmTime = ref<[ElDateModelType, ElDateModelType]>(['', ''])

// =========== 查询相关 ===========
/** 查询参数对象 */
const queryParams = ref<AlarmArchiveQuery>({
  pageNum: 1,
  pageSize: 10,
  orderByColumn: 'id',
  isAsc: 'desc',
  ticketNo: undefined,
  channelName: undefined,
  groupId: undefined,
  algo: undefined,
  level: undefined,
  archiveType: undefined,
  beginTime: undefined,
  endTime: undefined,
  searchValue: undefined
})

/** 搜索按钮操作 */
const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
const resetQuery = () => {
  dateRangeAlarmTime.value = ['', '']
  queryFormRef.value?.resetFields()
  queryParams.value.archiveType = undefined
  handleQuery()
}

// =========== 表格数据相关 ===========
const isLoading = ref(true)
const archiveList = ref<AlarmArchiveVo[]>([])
const total = ref(0)
const archiveTableRef = ref()

/** 查询归档记录列表 */
const getList = async () => {
  isLoading.value = true
  // beginTime / endTime 是 AlarmArchiveBo 上的直接字段（不是 params），要单独塞进去
  const [begin, end] = dateRangeAlarmTime.value || ['', '']
  queryParams.value.beginTime = begin ? String(begin) : undefined
  queryParams.value.endTime = end ? String(end) : undefined
  const [err, data] = await pageArchivedAlarmTickets(queryParams.value)
  if (!err) {
    archiveList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

// =========== 详情相关 ===========
const detailDialog = ref<DialogState>({ visible: false, title: '' })
const detail = ref<AlarmArchiveVo>({} as AlarmArchiveVo)

/** 查看归档详情 */
const handleView = async (row: AlarmArchiveVo) => {
  const [err, data] = await getArchivedAlarm(row.id)
  if (!err && data) {
    detail.value = data
    detailDialog.value.title = `${t('归档详情')} - ${data.ticketNo}`
    detailDialog.value.visible = true
  }
}

// =========== 导出相关 ===========
const handleExport = () => {
  // 导出条件与列表查询完全一致，直接复用 queryParams：
  // 选择「导出本页」时 exportExcel 用的是其中的 pageNum，选择「导出全部」时会重置分页
  useDownload().exportExcel(t('告警归档'), EXPORT_ARCHIVED_ALARM_URL, queryParams.value)
}

// =========== 下拉选项 ===========
/** 加载设备分组与识别算法下拉 */
const loadOptions = async () => {
  const [groupErr, groupData] = await listDeviceGroups()
  if (!groupErr) {
    groupOptions.value = (groupData || []).map((item: any) => ({ label: item.groupName, value: String(item.id) }))
  }
  const [algoErr, algoData] = await optionAlgos()
  if (!algoErr) {
    algoOptions.value = (algoData || []).map((item: any) => ({ label: item.configName, value: item.configName }))
  }
}

/** 详情字段配置 */
const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'ticketNo', label: t('告警编号') },
  { prop: 'archiveType', label: t('归档类型') },
  { prop: 'channelName', label: t('设备名称') },
  { prop: 'groupName', label: t('设备分组') },
  { prop: 'algo', label: t('识别算法') },
  { prop: 'alarmTypeName', label: t('识别结果') },
  { prop: 'level', label: t('告警等级'), type: 'dict', dictOptions: workorder_alarm_level },
  { prop: 'alarmTime', label: t('告警时间'), type: 'datetime' },
  { prop: 'auditUserName', label: t('处置人') },
  { prop: 'archiveTime', label: t('归档时间'), type: 'datetime' },
  { prop: 'workOrderNo', label: t('关联工单') }
])

// =========== 生命周期 ===========
onMounted(async () => {
  await loadOptions()
  getList()
})
onActivated(() => {
  if (isLoading.value) return
  getList()
})
</script>

<style scoped>
.archive-frame {
  margin-top: 16px;
}

.archive-frame-title {
  font-weight: 600;
  margin-bottom: 8px;
  color: var(--el-text-color-primary);
}

.archive-frame-image {
  width: 420px;
  height: 236px;
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
  background: #000;
}
</style>

<!-- 识别记录（FR-8.2：复用抽帧记录后端 /fire/frameGrab/list，展示AI识别截图与结果） -->
<template>
  <div>
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="设备编号" prop="deviceCode" v-model="queryParams.deviceCode" @input="handleQuery"></AFormInput>
      <el-form-item :label="t('识别结果')" prop="resultType">
        <el-select v-model="resultType" :placeholder="t('全部')" clearable @change="handleResultChange">
          <el-option :label="t('有火情告警')" value="alarm" />
          <el-option :label="t('无火情')" value="normal" />
          <el-option :label="t('识别失败')" value="fail" />
        </el-select>
      </el-form-item>
      <AFormDate v-model="dateRange" prop="grabTime" type="datetimerange" label="抽帧时间" @change="handleQuery"></AFormDate>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5">
            <el-button type="danger" plain icon="Delete" :disabled="selectionItems.length === 0" @click="handleDelete()">
              {{ t('删除') }}
            </el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button type="warning" plain icon="DeleteFilled" @click="handleCleanAll">{{ t('清空全部') }}</el-button>
          </el-col>

          <TableToolbar v-model:showSearch="showSearch" @reset-query="resetQuery" @query-table="getList"></TableToolbar>
        </el-row>
      </template>

      <el-table v-loading="isLoading" :data="recordList" :height="tableHeight" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column :label="t('识别截图')" align="center" width="150">
          <template #default="{ row }">
            <!-- BASE64 识别截图，点击放大查看AI标注 -->
            <el-image
              v-if="row.imageBase64"
              :src="base64Src(row.imageBase64)"
              :preview-src-list="[base64Src(row.imageBase64)]"
              preview-teleported
              fit="cover"
              style="width: 120px; height: 68px; border-radius: 4px"
            />
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('deviceCode', '设备编号')" prop="deviceCode" align="center" show-overflow-tooltip />
        <el-table-column :label="t('grabTime', '抽帧时间')" prop="grabTime" align="center" width="165" />
        <el-table-column :label="t('识别状态')" align="center" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.aiSuccess === 1" type="success" effect="plain">{{ t('识别成功') }}</el-tag>
            <el-tooltip v-else :content="row.aiErrorMsg || t('AI识别失败')" placement="top">
              <el-tag type="info" effect="plain">{{ t('识别失败') }}</el-tag>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column :label="t('识别结果')" align="center" width="100">
          <template #default="{ row }">
            <template v-if="row.aiSuccess === 1">
              <el-tag v-if="row.aiHasAlarm === 1" type="danger" effect="dark">{{ alarmTypeLabel(row.aiAlarmType) }}</el-tag>
              <el-tag v-else type="success" effect="plain">{{ t('无火情') }}</el-tag>
            </template>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('aiConfidence', '置信度')" align="center" width="100">
          <template #default="{ row }">
            <span v-if="row.aiSuccess === 1 && row.aiHasAlarm === 1">{{ (row.aiConfidence * 100).toFixed(1) }}%</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('aiRecognizeTime', '识别时间')" prop="aiRecognizeTime" align="center" width="165">
          <template #default="{ row }">{{ row.aiRecognizeTime || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('关联告警')" align="center" width="100">
          <template #default="{ row }">
            <!-- 有火情告警的识别记录可跳转实时告警页查看对应告警 -->
            <el-button v-if="row.aiHasAlarm === 1" v-permi="['workorder:alarmTicket:query']" link type="danger" icon="Bell" @click="goAlarmList(row)">
              {{ t('查看告警') }}
            </el-button>
            <span v-else>-</span>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
  </div>
</template>

<script setup lang="ts" name="RecognizeRecord">
import { getFrameGrabRecordList, delFrameGrabRecord, cleanFrameGrabRecord } from '@/api/business/fire/frameGrab/frameGrabApi'
import type { FrameGrabRecordQuery, FrameGrabRecordVo } from '@/api/business/fire/frameGrab/frameGrabTypes'
import { showConfirm, showMsgSuccess } from '@/utils/modal'
import { useRouter } from 'vue-router'

const { t } = useI18n()
const { tableHeight, queryFormRef, showSearch } = useTableHeight()
const router = useRouter()

// =========== 查询相关 ===========
const queryParams = ref<FrameGrabRecordQuery>({
  pageNum: 1,
  pageSize: 10,
  deviceCode: undefined,
  aiHasAlarm: undefined,
  aiSuccess: undefined,
  beginGrabTime: undefined,
  endGrabTime: undefined
})

/** 识别结果复合筛选：alarm=有火情 normal=无火情 fail=识别失败 */
const resultType = ref<string>('')
const dateRange = ref<[ElDateModelType, ElDateModelType]>(['', ''])

const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

const handleResultChange = () => {
  queryParams.value.aiHasAlarm = resultType.value === 'alarm' ? 1 : resultType.value === 'normal' ? 0 : undefined
  queryParams.value.aiSuccess = resultType.value === 'fail' ? 0 : resultType.value === 'normal' ? 1 : undefined
  handleQuery()
}

const resetQuery = () => {
  resultType.value = ''
  dateRange.value = ['', '']
  queryFormRef.value?.resetFields()
  handleQuery()
}

// =========== 列表数据 ===========
const isLoading = ref(true)
const recordList = ref<FrameGrabRecordVo[]>([])
const total = ref(0)

const getList = async () => {
  isLoading.value = true
  const [begin, end] = dateRange.value || ['', '']
  queryParams.value.beginGrabTime = begin || undefined
  queryParams.value.endGrabTime = end || undefined
  const [err, data] = await getFrameGrabRecordList(queryParams.value)
  if (!err) {
    recordList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

/** BASE64 转 img src（去掉可能重复的前缀） */
const base64Src = (base64: string) => (base64.startsWith('data:') ? base64 : `data:image/jpeg;base64,${base64}`)

/** 告警类型文案映射 */
const alarmTypeLabel = (type: string) => {
  const map: Record<string, string> = { fire: t('火焰'), smoke: t('烟雾'), light: t('异常光斑') }
  return map[type] || t('火情')
}

/** 跳转实时告警页（按设备预填搜索，FR-8.2 关联告警） */
const goAlarmList = (row: FrameGrabRecordVo) => {
  router.push({ path: '/fireManage/realtimeAlarm', query: { searchValue: row.deviceCode } })
}

// =========== 删除相关（数据量过大时清理，提升页面性能） ===========
const selectionItems = ref<FrameGrabRecordVo[]>([])

const handleSelectionChange = (selection: FrameGrabRecordVo[]) => {
  selectionItems.value = selection
}

/** 批量删除选中记录 */
const handleDelete = async () => {
  const idsToDelete = selectionItems.value.map((item) => item.id)
  if (idsToDelete.length === 0) return
  const [confirmErr] = await showConfirm(`${t('是否确认删除选中的')}${idsToDelete.length}${t('条识别记录？')}`)
  if (confirmErr) return

  const [deleteErr, count] = await delFrameGrabRecord(idsToDelete)
  if (!deleteErr) {
    showMsgSuccess(`${t('删除成功，共')}${count ?? idsToDelete.length}${t('条')}`)
    selectionItems.value = []
    await getList()
  }
}

/** 清空全部识别记录（含截图大字段，不可恢复） */
const handleCleanAll = async () => {
  const [confirmErr] = await showConfirm(t('将删除全部识别记录（含截图数据），操作不可恢复，是否继续？'), t('危险操作'), {
    confirmButtonText: t('确认清空'),
    type: 'warning'
  })
  if (confirmErr) return

  const [deleteErr, count] = await cleanFrameGrabRecord()
  if (!deleteErr) {
    showMsgSuccess(`${t('清空成功，共')}${count ?? 0}${t('条')}`)
    selectionItems.value = []
    await getList()
  }
}

onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped></style>

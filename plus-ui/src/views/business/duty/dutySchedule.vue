<!-- 排班管理：日历视图 + 批量排班 + 复制排班 + 班次定义 + 当前在岗 -->
<template>
  <div>
    <!-- 当前在岗提示条 -->
    <el-card shadow="hover" class="mb-2">
      <div class="flex items-center flex-wrap gap-2">
        <span class="font-bold">当前在岗：</span>
        <template v-if="currentDutyList.length">
          <el-tag v-for="duty in currentDutyList" :key="duty.areaId + '-' + duty.shiftId" type="success" effect="light">
            {{ duty.areaName }}·{{ duty.shiftName }}（{{ duty.dutyUserNames?.join('、') || '未安排' }}）
          </el-tag>
        </template>
        <span v-else class="text-gray-400">当前时段无在岗值班</span>
        <div class="ml-auto flex items-center gap-2">
          <el-select v-model="filterAreaId" placeholder="全部区域" clearable style="width: 180px" @change="reloadAll">
            <el-option v-for="area in areaOptions" :key="area.id" :label="area.areaName" :value="area.id" />
          </el-select>
          <el-button v-permi="['duty:dutySchedule:add']" type="primary" icon="Plus" @click="openFormDialog()">新增排班</el-button>
          <el-button v-permi="['duty:dutySchedule:add']" type="success" icon="Calendar" @click="openBatchDialog">批量排班</el-button>
          <el-button v-permi="['duty:dutySchedule:add']" type="warning" icon="CopyDocument" @click="openCopyDialog">复制排班</el-button>
          <el-button v-permi="['duty:dutyShift:manage']" icon="Setting" @click="openShiftDialog">班次设置</el-button>
        </div>
      </div>
    </el-card>

    <el-row :gutter="12">
      <!-- 日历视图 -->
      <el-col :span="16">
        <el-card shadow="hover">
          <el-calendar v-model="selectedDate">
            <template #date-cell="{ data }">
              <div class="w-full text-left" :class="{ 'is-selected-day': data.isSelected }" @click.stop>
                <div v-for="s in scheduleMap[data.day] || []" :key="s.id" class="cell-duty">
                  <el-tag size="small" :type="shiftTagType(s.shiftId)" class="mr-1">
                    {{ s.areaName }}·{{ s.shiftName }}
                  </el-tag>
                  <span class="cell-duty-user">{{ s.primaryUserName || '-' }}{{ s.backupUserName ? '/' + s.backupUserName : '' }}</span>
                </div>
              </div>
            </template>
          </el-calendar>
        </el-card>
      </el-col>

      <!-- 选中日明细 -->
      <el-col :span="8">
        <el-card shadow="hover">
          <template #header>
            <div class="flex items-center justify-between">
              <span class="font-bold">{{ selectedDayStr }} 排班明细</span>
              <el-button v-permi="['duty:dutySchedule:add']" link type="primary" icon="Plus" @click="openFormDialog()">添加</el-button>
            </div>
          </template>
          <el-empty v-if="selectedDaySchedules.length === 0" description="当日暂无排班" :image-size="80" />
          <div v-else class="flex flex-col gap-2">
            <div v-for="s in selectedDaySchedules" :key="s.id" class="border rounded p-2">
              <div class="flex items-center justify-between">
                <div>
                  <el-tag size="small" :type="shiftTagType(s.shiftId)">{{ s.shiftName }}</el-tag>
                  <span class="ml-2 text-sm">{{ s.areaName }}</span>
                  <span class="ml-2 text-xs text-gray-400">{{ s.startTime }}-{{ s.endTime }}{{ s.crossDay === 1 ? '(跨天)' : '' }}</span>
                </div>
                <div>
                  <el-button v-permi="['duty:dutySchedule:update']" link type="primary" icon="Edit" @click="openFormDialog(s)" />
                  <el-button v-permi="['duty:dutySchedule:delete']" link type="danger" icon="Delete" @click="handleDelete(s)" />
                </div>
              </div>
              <div class="mt-1 text-sm text-gray-600">
                主值：<span class="font-bold">{{ s.primaryUserName || '未安排' }}</span>
                <span class="ml-3">备值：<span class="font-bold">{{ s.backupUserName || '未安排' }}</span></span>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 新增/修改排班弹窗 -->
    <AModal v-model="formDialog.visible" :title="formDialog.title" :loading="buttonLoading" @confirm="submitForm" @cancel="formDialog.visible = false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="值班区域" prop="areaId">
          <el-select v-model="form.areaId" placeholder="选择值班区域" style="width: 100%">
            <el-option v-for="area in areaOptions" :key="area.id" :label="area.areaName" :value="area.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="班次" prop="shiftId">
          <el-select v-model="form.shiftId" placeholder="选择班次" style="width: 100%">
            <el-option
              v-for="shift in shiftOptions"
              :key="shift.id"
              :label="`${shift.shiftName} (${shift.startTime}-${shift.endTime}${shift.crossDay === 1 ? '次日' : ''})`"
              :value="shift.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="值班日期" prop="dutyDate">
          <el-date-picker v-model="form.dutyDate" type="date" value-format="YYYY-MM-DD" placeholder="选择值班日期" style="width: 100%" />
        </el-form-item>
        <el-form-item label="主值班人员" prop="primaryUserId">
          <el-select v-model="form.primaryUserId" placeholder="选择主值班人员" filterable clearable style="width: 100%">
            <el-option v-for="u in userOptions" :key="u.value" :label="u.label" :value="u.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="备值班人员" prop="backupUserId">
          <el-select v-model="form.backupUserId" placeholder="选择备值班人员" filterable clearable style="width: 100%">
            <el-option v-for="u in userOptions" :key="u.value" :label="u.label" :value="u.value" />
          </el-select>
        </el-form-item>
      </el-form>
    </AModal>

    <!-- 批量排班弹窗 -->
    <AModal v-model="batchDialog.visible" title="批量排班" :loading="batchLoading" width="640px" @confirm="submitBatch" @cancel="batchDialog.visible = false">
      <el-alert title="日期范围内按勾选的星期逐日生成排班，同区域同班次已存在的排班将被覆盖" type="info" show-icon :closable="false" class="mb-4" />
      <el-form ref="batchFormRef" :model="batchForm" :rules="batchRules" label-width="100px">
        <el-form-item label="值班区域" prop="areaId">
          <el-select v-model="batchForm.areaId" placeholder="选择值班区域" style="width: 100%">
            <el-option v-for="area in areaOptions" :key="area.id" :label="area.areaName" :value="area.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="班次" prop="shiftId">
          <el-select v-model="batchForm.shiftId" placeholder="选择班次" style="width: 100%">
            <el-option
              v-for="shift in shiftOptions"
              :key="shift.id"
              :label="`${shift.shiftName} (${shift.startTime}-${shift.endTime}${shift.crossDay === 1 ? '次日' : ''})`"
              :value="shift.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="日期范围" prop="dateRange">
          <el-date-picker
            v-model="batchForm.dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="生效星期">
          <el-checkbox-group v-model="batchForm.weekdays">
            <el-checkbox v-for="w in weekdayOptions" :key="w.value" :value="w.value">{{ w.label }}</el-checkbox>
          </el-checkbox-group>
          <div class="text-xs text-gray-400">不勾选表示每天生效</div>
        </el-form-item>
        <el-form-item label="主值班人员" prop="primaryUserId">
          <el-select v-model="batchForm.primaryUserId" placeholder="选择主值班人员" filterable style="width: 100%">
            <el-option v-for="u in userOptions" :key="u.value" :label="u.label" :value="u.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="备值班人员" prop="backupUserId">
          <el-select v-model="batchForm.backupUserId" placeholder="选择备值班人员" filterable clearable style="width: 100%">
            <el-option v-for="u in userOptions" :key="u.value" :label="u.label" :value="u.value" />
          </el-select>
        </el-form-item>
      </el-form>
    </AModal>

    <!-- 复制排班弹窗 -->
    <AModal v-model="copyDialog.visible" title="复制排班" :loading="copyLoading" width="480px" @confirm="submitCopy" @cancel="copyDialog.visible = false">
      <el-alert title="将源日期的排班复制到目标日期（同区域同班次已存在则覆盖），区域不选表示复制全部" type="info" show-icon :closable="false" class="mb-4" />
      <el-form ref="copyFormRef" :model="copyForm" :rules="copyRules" label-width="100px">
        <el-form-item label="源日期" prop="sourceDate">
          <el-date-picker v-model="copyForm.sourceDate" type="date" value-format="YYYY-MM-DD" placeholder="选择源日期" style="width: 100%" />
        </el-form-item>
        <el-form-item label="目标日期" prop="targetDate">
          <el-date-picker v-model="copyForm.targetDate" type="date" value-format="YYYY-MM-DD" placeholder="选择目标日期" style="width: 100%" />
        </el-form-item>
        <el-form-item label="值班区域">
          <el-select v-model="copyForm.areaId" placeholder="全部区域" clearable style="width: 100%">
            <el-option v-for="area in areaOptions" :key="area.id" :label="area.areaName" :value="area.id" />
          </el-select>
        </el-form-item>
      </el-form>
    </AModal>

    <!-- 班次管理弹窗 -->
    <AModal v-model="shiftDialog.visible" title="班次设置" :loading="shiftLoading" width="760px" confirm-text="保存全部" @confirm="saveShifts" @cancel="shiftDialog.visible = false">
      <el-alert title="结束时间小于开始时间视为跨天班次（如夜班 20:00-08:00）；已被排班引用的班次不允许删除" type="info" show-icon :closable="false" class="mb-4" />
      <el-button type="primary" plain icon="Plus" class="mb-2" @click="addShiftRow">添加班次</el-button>
      <el-table :data="shiftEditList" border>
        <el-table-column label="班次名称" width="150">
          <template #default="{ row }">
            <el-input v-model="row.shiftName" placeholder="如 白班" maxlength="50" />
          </template>
        </el-table-column>
        <el-table-column label="开始时间" width="160">
          <template #default="{ row }">
            <el-time-picker v-model="row.startTime" format="HH:mm" value-format="HH:mm" placeholder="开始" style="width: 100%" />
          </template>
        </el-table-column>
        <el-table-column label="结束时间" width="160">
          <template #default="{ row }">
            <el-time-picker v-model="row.endTime" format="HH:mm" value-format="HH:mm" placeholder="结束" style="width: 100%" />
          </template>
        </el-table-column>
        <el-table-column label="跨天" width="70" align="center">
          <template #default="{ row }">{{ isCrossDay(row) ? '是' : '否' }}</template>
        </el-table-column>
        <el-table-column label="排序" width="100">
          <template #default="{ row }">
            <el-input-number v-model="row.sortOrder" :min="0" :max="999" controls-position="right" style="width: 80px" />
          </template>
        </el-table-column>
        <el-table-column :label="t('操作')" width="80" align="center">
          <template #default="{ row, $index }">
            <el-button link type="danger" icon="Delete" @click="removeShiftRow(row, $index)" />
          </template>
        </el-table-column>
      </el-table>
    </AModal>
  </div>
</template>

<script setup lang="ts" name="DutySchedule">
import {
  addDutySchedule,
  batchAddDutySchedules,
  copyDutySchedule,
  deleteDutySchedules,
  getCurrentDutyUsers,
  listDutySchedules,
  updateDutySchedule
} from '@/api/business/duty/dutyScheduleApi'
import type { CurrentDutyVo, DutyScheduleBo, DutyScheduleVo } from '@/api/business/duty/dutyScheduleTypes'
import { addDutyShift, deleteDutyShifts, listDutyShifts, updateDutyShift } from '@/api/business/duty/dutyShiftApi'
import type { DutyShiftBo, DutyShiftVo } from '@/api/business/duty/dutyShiftTypes'
import { listDutyAreas } from '@/api/business/duty/dutyAreaApi'
import type { DutyAreaVo } from '@/api/business/duty/dutyAreaTypes'
import { pageUsers } from '@/api/system/core/user/userApi'
import { showConfirm, showMsgError, showMsgSuccess } from '@/utils/modal'
import { toValidate } from '@/utils/to'

const { t } = useI18n()

// =========== 基础数据 ===========

const areaOptions = ref<DutyAreaVo[]>([])
const shiftOptions = ref<DutyShiftVo[]>([])
const userOptions = ref<Array<{ label: string; value: string | number }>>([])
const filterAreaId = ref<string | number>()

/** 班次标签颜色（按班次顺序循环分配） */
const shiftTagTypes = ['primary', 'success', 'warning', 'danger', 'info'] as const
const shiftIdOrder = computed(() => shiftOptions.value.map((s) => String(s.id)))
const shiftTagType = (shiftId: string | number) => {
  const idx = shiftIdOrder.value.indexOf(String(shiftId))
  return shiftTagTypes[(idx < 0 ? 0 : idx) % shiftTagTypes.length]
}

const weekdayOptions = [
  { label: '周一', value: 1 },
  { label: '周二', value: 2 },
  { label: '周三', value: 3 },
  { label: '周四', value: 4 },
  { label: '周五', value: 5 },
  { label: '周六', value: 6 },
  { label: '周日', value: 7 }
]

const isCrossDay = (row: Partial<DutyShiftBo>) => {
  if (row.crossDay !== undefined && row.crossDay !== null) return row.crossDay === 1
  return !!row.startTime && !!row.endTime && row.endTime < row.startTime
}

const loadBaseData = async () => {
  const [areaRes, shiftRes, userRes] = await Promise.all([listDutyAreas(), listDutyShifts(), loadUserOptions()])
  const [areaErr, areaData] = areaRes
  if (!areaErr) areaOptions.value = areaData || []
  const [shiftErr, shiftData] = shiftRes
  if (!shiftErr) shiftOptions.value = shiftData || []
  const [userErr, userData] = userRes
  if (!userErr) userOptions.value = userData
}

const loadUserOptions = async (): Promise<Result<Array<{ label: string; value: string | number }>>> => {
  const [err, data] = await pageUsers({ pageNum: 1, pageSize: 500 } as any)
  if (err) return [err, null]
  return [null, (data?.records || []).map((u: any) => ({ label: u.nickName ?? String(u.userId), value: u.userId }))]
}

// =========== 日历数据 ===========

const selectedDate = ref<Date>(new Date())
const scheduleMap = ref<Record<string, DutyScheduleVo[]>>({})
const lastLoadedMonth = ref('')
const currentDutyList = ref<CurrentDutyVo[]>([])

const selectedDayStr = computed(() => {
  const d = selectedDate.value
  if (!d) return ''
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
})

const selectedDaySchedules = computed(() => scheduleMap.value[selectedDayStr.value] || [])

const monthRange = (date: Date) => {
  const year = date.getFullYear()
  const month = date.getMonth()
  const start = new Date(year, month, 1)
  const end = new Date(year, month + 1, 0)
  const fmt = (d: Date) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
  return { start: fmt(start), end: fmt(end), key: `${year}-${month}` }
}

const loadMonthSchedules = async () => {
  const { start, end, key } = monthRange(selectedDate.value)
  if (key === lastLoadedMonth.value) return
  lastLoadedMonth.value = key
  const [err, data] = await listDutySchedules(start, end, filterAreaId.value)
  if (!err) {
    const map: Record<string, DutyScheduleVo[]> = {}
    ;(data || []).forEach((s) => {
      if (!map[s.dutyDate]) map[s.dutyDate] = []
      map[s.dutyDate].push(s)
    })
    scheduleMap.value = map
  }
}

const loadCurrentDuty = async () => {
  const [err, data] = await getCurrentDutyUsers(filterAreaId.value)
  if (!err) currentDutyList.value = data || []
}

const reloadAll = async () => {
  lastLoadedMonth.value = ''
  await Promise.all([loadMonthSchedules(), loadCurrentDuty()])
}

watch(selectedDate, () => {
  loadMonthSchedules()
})

// =========== 新增/修改排班 ===========

const initForm: DutyScheduleBo = { id: undefined, areaId: undefined, shiftId: undefined, dutyDate: undefined, primaryUserId: undefined, backupUserId: undefined }
const formRef = ref<ElFormInstance>()
const buttonLoading = ref(false)
const formDialog = ref<DialogState>({ visible: false, title: '' })
const form = ref<DutyScheduleBo>({ ...initForm })

const rules = ref<ElFormRules>({
  areaId: [{ required: true, message: '值班区域不能为空', trigger: 'change' }],
  shiftId: [{ required: true, message: '班次不能为空', trigger: 'change' }],
  dutyDate: [{ required: true, message: '值班日期不能为空', trigger: 'change' }],
  primaryUserId: [
    {
      validator: (_rule: any, value: any, callback: (e?: Error) => void) => {
        if (!value && !form.value.backupUserId) {
          callback(new Error('主值班人员与备值班人员至少填写一人'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ]
})

const openFormDialog = async (row?: DutyScheduleVo) => {
  // 基础数据加载失败（如登录态失效）时自动重试，避免下拉为空
  if (areaOptions.value.length === 0 || shiftOptions.value.length === 0) {
    await loadBaseData()
  }
  form.value = { ...initForm, dutyDate: selectedDayStr.value }
  if (row) {
    Object.assign(form.value, {
      id: row.id,
      areaId: row.areaId,
      shiftId: row.shiftId,
      dutyDate: row.dutyDate,
      primaryUserId: row.primaryUserId,
      backupUserId: row.backupUserId
    })
    formDialog.value.title = t('修改') + '排班'
  } else {
    formDialog.value.title = t('新增') + '排班'
  }
  formDialog.value.visible = true
}

const submitForm = async () => {
  const [validateErr] = await toValidate(formRef)
  if (validateErr) return
  if (form.value.primaryUserId && form.value.primaryUserId === form.value.backupUserId) {
    showMsgError('主值班人员与备值班人员不能相同')
    return
  }

  buttonLoading.value = true
  const [err] = form.value.id ? await updateDutySchedule(form.value) : await addDutySchedule(form.value)
  if (!err) {
    showMsgSuccess(form.value.id ? t('message.updateSuccess') : t('message.addSuccess'))
    formDialog.value.visible = false
    await reloadAll()
  }
  buttonLoading.value = false
}

const handleDelete = async (row: DutyScheduleVo) => {
  const [confirmErr] = await showConfirm(
    `${t('是否确认删除')}「${row.areaName} ${row.shiftName} ${row.dutyDate}」的排班？`
  )
  if (confirmErr) return
  const [err] = await deleteDutySchedules(row.id)
  if (!err) {
    showMsgSuccess(t('message.deleteSuccess'))
    await reloadAll()
  }
}

// =========== 批量排班 ===========

const batchFormRef = ref<ElFormInstance>()
const batchLoading = ref(false)
const batchDialog = ref<DialogState>({ visible: false, title: '' })
const batchForm = ref<{ areaId?: any; shiftId?: any; dateRange?: string[]; weekdays: number[]; primaryUserId?: any; backupUserId?: any }>({
  weekdays: [1, 2, 3, 4, 5, 6, 7]
})

const batchRules = ref<ElFormRules>({
  areaId: [{ required: true, message: '值班区域不能为空', trigger: 'change' }],
  shiftId: [{ required: true, message: '班次不能为空', trigger: 'change' }],
  dateRange: [{ required: true, message: '日期范围不能为空', trigger: 'change' }],
  primaryUserId: [{ required: true, message: '主值班人员不能为空', trigger: 'change' }]
})

const openBatchDialog = async () => {
  if (areaOptions.value.length === 0 || shiftOptions.value.length === 0) {
    await loadBaseData()
  }
  batchForm.value = { weekdays: [1, 2, 3, 4, 5, 6, 7] }
  batchDialog.value.visible = true
}

const submitBatch = async () => {
  const [validateErr] = await toValidate(batchFormRef)
  if (validateErr) return
  const [startDate, endDate] = batchForm.value.dateRange || []
  batchLoading.value = true
  const [err, data] = await batchAddDutySchedules({
    areaId: batchForm.value.areaId,
    shiftId: batchForm.value.shiftId,
    primaryUserId: batchForm.value.primaryUserId,
    backupUserId: batchForm.value.backupUserId,
    startDate,
    endDate,
    weekdays: batchForm.value.weekdays.length === 7 ? undefined : batchForm.value.weekdays
  })
  if (!err) {
    showMsgSuccess(`批量排班完成，共生成 ${data} 天排班`)
    batchDialog.value.visible = false
    await reloadAll()
  }
  batchLoading.value = false
}

// =========== 复制排班 ===========

const copyFormRef = ref<ElFormInstance>()
const copyLoading = ref(false)
const copyDialog = ref<DialogState>({ visible: false, title: '' })
const copyForm = ref<{ sourceDate?: string; targetDate?: string; areaId?: any }>({})

const copyRules = ref<ElFormRules>({
  sourceDate: [{ required: true, message: '源日期不能为空', trigger: 'change' }],
  targetDate: [{ required: true, message: '目标日期不能为空', trigger: 'change' }]
})

const openCopyDialog = () => {
  copyForm.value = { sourceDate: selectedDayStr.value }
  copyDialog.value.visible = true
}

const submitCopy = async () => {
  const [validateErr] = await toValidate(copyFormRef)
  if (validateErr) return
  if (copyForm.value.sourceDate === copyForm.value.targetDate) {
    showMsgError('目标日期不能与源日期相同')
    return
  }
  copyLoading.value = true
  const [err, data] = await copyDutySchedule({
    sourceDate: copyForm.value.sourceDate!,
    targetDate: copyForm.value.targetDate!,
    areaId: copyForm.value.areaId
  })
  if (!err) {
    showMsgSuccess(`复制完成，共复制 ${data} 条排班`)
    copyDialog.value.visible = false
    await reloadAll()
  }
  copyLoading.value = false
}

// =========== 班次管理 ===========

const shiftDialog = ref<DialogState>({ visible: false, title: '' })
const shiftLoading = ref(false)
const shiftEditList = ref<DutyShiftBo[]>([])
const shiftBaseRetried = ref(false)

const openShiftDialog = async () => {
  // 基础数据加载失败时仅重试一次（班次可能本来就为空，不能循环重试）
  if (shiftOptions.value.length === 0 && !shiftBaseRetried.value) {
    shiftBaseRetried.value = true
    await loadBaseData()
  }
  shiftEditList.value = shiftOptions.value.map((s) => ({
    id: s.id,
    shiftName: s.shiftName,
    startTime: s.startTime,
    endTime: s.endTime,
    sortOrder: s.sortOrder,
    remark: s.remark
  }))
  shiftDialog.value.visible = true
}

const addShiftRow = () => {
  shiftEditList.value.push({ shiftName: undefined, startTime: undefined, endTime: undefined, sortOrder: shiftEditList.value.length })
}

const removeShiftRow = async (row: DutyShiftBo, index: number) => {
  if (row.id) {
    const [confirmErr] = await showConfirm(`${t('是否确认删除')}班次「${row.shiftName}」？`)
    if (confirmErr) return
    const [err] = await deleteDutyShifts(row.id)
    if (err) return
    showMsgSuccess(t('message.deleteSuccess'))
  }
  shiftEditList.value.splice(index, 1)
}

const saveShifts = async () => {
  // 校验：名称、时间必填，主备不重复校验交给后端
  for (const row of shiftEditList.value) {
    if (!row.shiftName || !row.startTime || !row.endTime) {
      showMsgError('班次名称与起止时间不能为空')
      return
    }
  }
  const names = shiftEditList.value.map((r) => r.shiftName)
  if (new Set(names).size !== names.length) {
    showMsgError('班次名称不能重复')
    return
  }

  shiftLoading.value = true
  let hasError = false
  for (const row of shiftEditList.value) {
    const payload: DutyShiftBo = {
      ...row,
      // 后端回显时间可能带秒(08:00:00)，统一截断为 HH:mm
      startTime: row.startTime?.slice(0, 5),
      endTime: row.endTime?.slice(0, 5),
      crossDay: isCrossDay(row) ? 1 : 0
    }
    const [err] = row.id ? await updateDutyShift(payload) : await addDutyShift(payload)
    if (err) {
      hasError = true
      break
    }
  }
  if (!hasError) {
    showMsgSuccess('班次保存成功')
    shiftDialog.value.visible = false
    shiftBaseRetried.value = false
    await loadBaseData()
    await reloadAll()
  }
  shiftLoading.value = false
}

// =========== 初始化 ===========

onMounted(async () => {
  await loadBaseData()
  await reloadAll()
})
</script>

<style lang="scss" scoped>
:deep(.el-calendar-table .el-calendar-day) {
  height: auto;
  min-height: 88px;
  padding: 6px;
}

.cell-duty {
  display: flex;
  align-items: center;
  margin-top: 3px;
  line-height: 1.4;
}

.cell-duty-user {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.is-selected-day {
  background-color: var(--el-color-primary-light-9);
  border-radius: 4px;
}
</style>

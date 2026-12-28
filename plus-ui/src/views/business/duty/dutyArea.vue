<!-- 值班区域管理 -->
<template>
  <div>
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="模糊搜索" prop="searchValue" v-model="queryParams.searchValue" @input="handleQuery"></AFormInput>
      <AFormInput label="区域名称" prop="areaName" v-model="queryParams.areaName" @input="handleQuery"></AFormInput>
      <AFormSelect
        label="区域状态"
        prop="areaStatus"
        v-model="queryParams.areaStatus"
        :options="areaStatusOptions"
        @change="handleQuery"
      ></AFormSelect>
      <AFormDate v-model="dateRangeCreateTime" prop="createTime" type="daterange" label="创建时间" @change="handleQuery"></AFormDate>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5" v-permi="['duty:dutyArea:add']">
            <el-button type="primary" plain icon="Plus" @click="handleAdd">{{ t('新增') }}</el-button>
          </el-col>
          <el-col :span="1.5" v-permi="['duty:dutyArea:update']">
            <el-button type="success" plain icon="Edit" :disabled="selectionItems.length !== 1" @click="handleUpdate()">
              {{ t('修改') }}
            </el-button>
          </el-col>
          <el-col :span="1.5" v-permi="['duty:dutyArea:delete']">
            <el-button type="danger" plain icon="Delete" :disabled="selectionItems.length === 0" @click="handleDelete()">
              {{ t('删除') }}
            </el-button>
          </el-col>

          <TableToolbar
            v-model:showSearch="showSearch"
            @reset-query="resetQuery"
            @query-table="getList"
            :table-columns="detailFields"
            :table-data="dutyAreaList"
          ></TableToolbar>
        </el-row>
      </template>

      <el-table
        ref="dutyAreaTableRef"
        v-loading="isLoading"
        :data="dutyAreaList"
        :height="tableHeight"
        stripe
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="区域名称" prop="areaName" align="center" min-width="150" show-overflow-tooltip />
        <el-table-column label="区域状态" prop="areaStatus" align="center" width="110">
          <template #default="{ row }">
            <div class="flex items-center justify-center gap-1">
              <el-switch
                v-permi="['duty:dutyArea:bind']"
                v-model="row.areaStatus"
                :active-value="1"
                :inactive-value="0"
                @change="handleStatusChange(row)"
              />
              <DictTag :options="areaStatusOptions" :value="row.areaStatus" :show-value="false" />
            </div>
          </template>
        </el-table-column>
        <el-table-column label="绑定分组" prop="groupNames" align="center" min-width="180">
          <template #default="{ row }">
            <template v-if="row.groupNames?.length">
              <el-tag v-for="name in row.groupNames" :key="name" type="info" class="mr-1">{{ name }}</el-tag>
            </template>
            <span v-else class="text-gray-400">未绑定</span>
          </template>
        </el-table-column>
        <el-table-column label="设备数" prop="deviceCount" align="center" width="90">
          <template #default="{ row }">
            <el-tag type="primary">{{ row.deviceCount ?? 0 }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="摄像头数" prop="cameraCount" align="center" width="95">
          <template #default="{ row }">
            <el-tag type="warning">{{ row.cameraCount ?? 0 }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="当前值班人员" prop="currentDutyUsers" align="center" width="130">
          <template #default>
            <span class="text-gray-400">排班后显示</span>
          </template>
        </el-table-column>
        <el-table-column label="备注" prop="remark" align="left" min-width="150" show-overflow-tooltip />
        <el-table-column label="创建时间" prop="createTime" align="center" width="165" />
        <el-table-column :label="t('操作')" align="center" fixed="right" width="200">
          <template #default="{ row }">
            <el-tooltip content="绑定设备分组" placement="top">
              <el-button v-permi="['duty:dutyArea:bind']" link type="warning" icon="Connection" @click="handleBindGroups(row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('查看')" placement="top">
              <el-button v-permi="['duty:dutyArea:query']" link type="primary" icon="View" @click="handleView(row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('修改')" placement="top">
              <el-button v-permi="['duty:dutyArea:update']" link type="success" icon="Edit" @click="handleUpdate(row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('删除')" placement="top">
              <el-button v-permi="['duty:dutyArea:delete']" link type="danger" icon="Delete" @click="handleDelete(row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <AModal
      v-model="dialog.visible"
      :title="dialog.title"
      :loading="buttonLoading"
      :show-fullscreen-toggle="true"
      @confirm="submitForm"
      @cancel="cancel"
    >
      <el-form ref="dutyAreaFormRef" :model="form" :rules="rules" label-width="auto">
        <el-row :gutter="10">
          <AFormInput label="区域名称" v-model="form.areaName" :maxlength="100" prop="areaName" span="auto"></AFormInput>
          <AFormSelect label="区域状态" v-model="form.areaStatus" :options="areaStatusOptions" prop="areaStatus" span="auto"></AFormSelect>
          <AFormInput label="备注" v-model="form.remark" type="textarea" :maxlength="255" prop="remark" span="24"></AFormInput>
        </el-row>
      </el-form>
    </AModal>

    <ADetail v-model="viewDialog.visible" :title="viewDialog.title" :data="viewData" :fields="detailFields" />

    <AModal
      v-model="bindDialog.visible"
      :title="bindDialog.title"
      width="640px"
      :loading="bindLoading"
      confirm-text="保存绑定"
      @confirm="submitBind"
      @cancel="bindDialog.visible = false"
    >
      <el-alert
        title="一个设备分组只能归属一个值班区域；被其他区域绑定的分组不可选择。告警复核时按 分组→区域→班次 路由到值班人员。"
        type="info"
        show-icon
        :closable="false"
        class="mb-4"
      />
      <el-form label-width="auto">
        <el-form-item label="区域名称">
          <span class="font-bold">{{ bindTarget?.areaName || '-' }}</span>
        </el-form-item>
        <el-form-item label="设备分组">
          <el-select
            v-model="selectedGroupIds"
            multiple
            filterable
            reserve-keyword
            placeholder="选择该区域绑定的设备分组"
            style="width: 100%"
          >
            <el-option
              v-for="group in bindableGroups"
              :key="group.id"
              :label="`${group.groupName} (${group.deviceCount ?? 0}台设备)`"
              :value="group.id"
              :disabled="isGroupOccupiedByOthers(group)"
            >
              <span>{{ group.groupName }}（{{ group.deviceCount ?? 0 }}台设备）</span>
              <el-tag v-if="isGroupOccupiedByOthers(group)" type="danger" size="small" class="float-right ml-2">
                已被 {{ occupiedAreaName(group.id) }} 绑定
              </el-tag>
            </el-option>
          </el-select>
        </el-form-item>
      </el-form>
    </AModal>
  </div>
</template>

<script setup lang="ts" name="DutyArea">
import {
  addDutyArea,
  bindDeviceGroups,
  changeDutyAreaStatus,
  deleteDutyAreas,
  getDutyArea,
  listDutyAreas,
  pageDutyAreas,
  updateDutyArea
} from '@/api/business/duty/dutyAreaApi'
import type { DutyAreaBo, DutyAreaQuery, DutyAreaVo } from '@/api/business/duty/dutyAreaTypes'
import type { DeviceGroupVo } from '@/api/business/device/deviceGroupTypes'
import { listDeviceGroups } from '@/api/business/device/deviceGroupApi'
import { addDateRange } from '@/utils/date'
import { showConfirm, showMsgSuccess } from '@/utils/modal'
import { toValidate } from '@/utils/to'

const { t } = useI18n()
const { tableHeight, queryFormRef, showSearch } = useTableHeight()

/** 区域状态选项 */
const areaStatusOptions = [
  { label: '启用', value: 1, elTagType: 'success' },
  { label: '禁用', value: 0, elTagType: 'info' }
]

// =========== 查询相关 ===========

const queryParams = ref<DutyAreaQuery>({
  pageNum: 1,
  pageSize: 10,
  orderByColumn: 'updateTime',
  isAsc: 'desc',
  searchValue: undefined,
  areaName: undefined,
  areaStatus: undefined
})

const dateRangeCreateTime = ref<[ElDateModelType, ElDateModelType]>(['', ''])

const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

const resetQuery = () => {
  dateRangeCreateTime.value = ['', '']
  queryFormRef.value?.resetFields()
  handleQuery()
}

// =========== 表格数据相关 ===========

const isLoading = ref(true)
const dutyAreaList = ref<DutyAreaVo[]>([])
const total = ref(0)
const dutyAreaTableRef = ref()
const selectionItems = ref<DutyAreaVo[]>([])

const handleSelectionChange = (selection: DutyAreaVo[]) => {
  selectionItems.value = selection
}

const getList = async () => {
  isLoading.value = true
  queryParams.value.params = {}
  addDateRange(queryParams.value, dateRangeCreateTime.value, 'createTime')
  const [err, data] = await pageDutyAreas(queryParams.value)
  if (!err) {
    dutyAreaList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

const handleDelete = async (row?: DutyAreaVo) => {
  const idsToDelete = row ? [row.id] : selectionItems.value.map((item) => item.id)
  if (idsToDelete.length === 0) return
  const names = row ? row.areaName : selectionItems.value.map((item) => item.areaName).join(', ')
  const [confirmErr] = await showConfirm(`${t('是否确认删除')}「${names}」？删除后将解除该区域的设备分组绑定`)
  if (confirmErr) return

  const [deleteErr] = await deleteDutyAreas(idsToDelete)
  if (!deleteErr) {
    showMsgSuccess(t('message.deleteSuccess'))
    await getList()
  }
}

const handleStatusChange = async (row: DutyAreaVo) => {
  const nextStatus = row.areaStatus
  const [err] = await changeDutyAreaStatus(row.id, nextStatus)
  if (!err) {
    showMsgSuccess(nextStatus === 1 ? '已启用' : '已禁用，不再参与告警路由')
  } else {
    row.areaStatus = nextStatus === 1 ? 0 : 1
  }
}

// =========== 表单相关 ===========

const initFormData: DutyAreaBo = {
  id: undefined,
  areaName: undefined,
  areaStatus: 1,
  remark: undefined
}

const dutyAreaFormRef = ref<ElFormInstance>()
const buttonLoading = ref(false)
const dialog = ref<DialogState>({ visible: false, title: '' })
const form = ref<DutyAreaBo>({ ...initFormData })
const rules = ref<ElFormRules>({
  areaName: [{ required: true, message: '区域名称不能为空', trigger: 'blur' }],
  areaStatus: [{ required: true, message: '区域状态不能为空', trigger: 'change' }]
})

const reset = () => {
  form.value = { ...initFormData }
  dutyAreaFormRef.value?.resetFields()
}

const cancel = () => {
  reset()
  dialog.value.visible = false
}

const handleAdd = () => {
  reset()
  dialog.value.title = `${t('新增')}值班区域`
  dialog.value.visible = true
}

const handleUpdate = async (row?: DutyAreaVo) => {
  reset()
  const itemToEdit = row || selectionItems.value[0]
  const [err, data] = await getDutyArea(itemToEdit.id)
  if (!err) {
    Object.assign(form.value, data)
    dialog.value.title = `${t('修改')}值班区域`
    dialog.value.visible = true
  }
}

const submitForm = async () => {
  const [validateErr] = await toValidate(dutyAreaFormRef)
  if (validateErr) return

  buttonLoading.value = true
  const [err] = form.value.id ? await updateDutyArea(form.value) : await addDutyArea(form.value)
  if (!err) {
    showMsgSuccess(form.value.id ? t('message.updateSuccess') : t('message.addSuccess'))
    dialog.value.visible = false
    await getList()
  }
  buttonLoading.value = false
}

// =========== 详情相关 ===========

const viewDialog = ref<DialogState>({ visible: false, title: '' })
const viewData = ref<DutyAreaVo>({} as DutyAreaVo)

const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'id', label: '主键id', type: 'copyable' },
  { prop: 'areaName', label: '区域名称' },
  { prop: 'areaStatus', label: '区域状态', formatter: (value: any) => (value === 1 ? '启用' : '禁用') },
  { prop: 'groupNames', label: '绑定分组', formatter: (value: any) => (value?.length ? value.join('、') : '未绑定') },
  { prop: 'deviceCount', label: '绑定设备数' },
  { prop: 'cameraCount', label: '摄像头数' },
  { prop: 'createTime', label: '创建时间' },
  { prop: 'updateTime', label: '更新时间' },
  { prop: 'remark', label: '备注' }
])

const handleView = (row: DutyAreaVo) => {
  viewData.value = row
  viewDialog.value.title = '值班区域详情'
  viewDialog.value.visible = true
}

// =========== 绑定设备分组相关 ===========

const bindDialog = ref<DialogState>({ visible: false, title: '' })
const bindTarget = ref<DutyAreaVo>()
const bindLoading = ref(false)
const allGroups = ref<DeviceGroupVo[]>([])
const selectedGroupIds = ref<Array<string | number>>([])

/** 全部区域占用映射：groupId -> areaId（不含当前编辑区域自身的绑定） */
const occupiedAreaIdMap = ref<Record<string, string | number>>({})

/** 可选分组 = 全部分组（已被其他区域绑定的禁用勾选，用于展示提示） */
const bindableGroups = computed(() => allGroups.value)

const isGroupOccupiedByOthers = (group: DeviceGroupVo) => {
  return occupiedAreaIdMap.value[String(group.id)] !== undefined
}

const occupiedAreaName = (groupId: string | number) => {
  return dutyAreaList.value.find((area) => area.id === occupiedAreaIdMap.value[String(groupId)])?.areaName || '其他区域'
}

const handleBindGroups = async (row: DutyAreaVo) => {
  bindTarget.value = row
  selectedGroupIds.value = []
  occupiedAreaIdMap.value = {}

  // 并行加载：区域详情（回显已绑分组id）、全部分组、全部区域（计算占用提示）
  const [detailRes, groupsRes, areasRes] = await Promise.all([
    getDutyArea(row.id),
    listDeviceGroups(),
    listDutyAreas()
  ])

  const [detailErr, detailData] = detailRes
  if (detailErr) return
  selectedGroupIds.value = detailData?.groupIds || []

  const [groupsErr, groupsData] = groupsRes
  if (!groupsErr) {
    allGroups.value = groupsData || []
  }

  const [areasErr, areasData] = areasRes
  if (!areasErr) {
    const map: Record<string, string | number> = {}
    ;(areasData || []).forEach((area) => {
      area.groupIds?.forEach((groupId) => {
        map[String(groupId)] = area.id
      })
    })
    occupiedAreaIdMap.value = map
  }

  bindDialog.value.title = `绑定设备分组 - ${row.areaName}`
  bindDialog.value.visible = true
}

const submitBind = async () => {
  if (!bindTarget.value) return
  bindLoading.value = true
  const [err] = await bindDeviceGroups({
    areaId: bindTarget.value.id,
    groupIds: selectedGroupIds.value
  })
  if (!err) {
    showMsgSuccess('绑定成功')
    bindDialog.value.visible = false
    await getList()
  }
  bindLoading.value = false
}

onMounted(() => {
  getList()
})
</script>

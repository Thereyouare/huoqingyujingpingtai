<!-- 设备信息管理 -->
<template>
  <div>
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="模糊搜索" prop="searchValue" v-model="queryParams.searchValue" @input="handleQuery"></AFormInput>
      <AFormInput label="设备编码" prop="deviceId" v-model="queryParams.deviceId" @input="handleQuery"></AFormInput>
      <AFormInput label="设备名称" prop="deviceName" v-model="queryParams.deviceName" @input="handleQuery"></AFormInput>
      <AFormSelect
        label="设备类型"
        prop="deviceType"
        v-model="queryParams.deviceType"
        :options="deviceTypeOptions"
        @change="handleQuery"
      ></AFormSelect>
      <AFormSelect
        label="在线状态"
        prop="onlineStatus"
        v-model="queryParams.onlineStatus"
        :options="onlineStatusOptions"
        @change="handleQuery"
      ></AFormSelect>
      <AFormSelect
        label="设备状态"
        prop="deviceStatus"
        v-model="queryParams.deviceStatus"
        :options="deviceStatusOptions"
        @change="handleQuery"
      ></AFormSelect>
      <AFormInput label="地区编码" prop="areaCode" v-model="queryParams.areaCode" @input="handleQuery"></AFormInput>
      <AFormDate v-model="dateRangeCreateTime" prop="createTime" type="daterange" label="创建时间" @change="handleQuery"></AFormDate>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5" v-permi="['device:deviceInfo:add']">
            <el-button type="primary" plain icon="Plus" @click="handleAdd">{{ t('新增') }}</el-button>
          </el-col>
          <el-col :span="1.5" v-permi="['device:deviceInfo:update']">
            <el-button type="success" plain icon="Edit" :disabled="selectionItems.length !== 1" @click="handleUpdate()">
              {{ t('修改') }}
            </el-button>
          </el-col>
          <el-col :span="1.5" v-permi="['device:deviceInfo:delete']">
            <el-button type="danger" plain icon="Delete" :disabled="selectionItems.length === 0" @click="handleDelete()">
              {{ t('删除') }}
            </el-button>
          </el-col>
          <!-- FR-4.1 批量操作：批量启用/禁用 -->
          <el-col :span="1.5" v-permi="['device:deviceInfo:update']">
            <el-button type="success" plain icon="Open" :disabled="selectionItems.length === 0" @click="handleBatchStatus(1)">
              {{ t('批量启用') }}
            </el-button>
          </el-col>
          <el-col :span="1.5" v-permi="['device:deviceInfo:update']">
            <el-button type="info" plain icon="TurnOff" :disabled="selectionItems.length === 0" @click="handleBatchStatus(0)">
              {{ t('批量禁用') }}
            </el-button>
          </el-col>

          <TableToolbar
            v-model:showSearch="showSearch"
            @reset-query="resetQuery"
            @query-table="getList"
            :table-columns="detailFields"
            :table-data="deviceInfoList"
          ></TableToolbar>
        </el-row>
      </template>

      <el-table
        ref="deviceInfoTableRef"
        v-loading="isLoading"
        :data="deviceInfoList"
        :height="tableHeight"
        stripe
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="设备编码" prop="deviceId" align="center" min-width="190" show-overflow-tooltip />
        <el-table-column label="设备名称" prop="deviceName" align="center" min-width="150" show-overflow-tooltip />
        <el-table-column label="设备类型" prop="deviceType" align="center" width="120">
          <template #default="{ row }">
            <DictTag :options="deviceTypeOptions" :value="row.deviceType" :show-value="false" />
          </template>
        </el-table-column>
        <el-table-column label="在线状态" prop="onlineStatus" align="center" width="100">
          <template #default="{ row }">
            <!-- FR-4.1 状态实时标识：在线绿/离线灰 -->
            <span class="inline-flex items-center gap-1">
              <span class="inline-block w-2 h-2 rounded-full" :class="row.onlineStatus === 1 ? 'bg-green-500' : 'bg-gray-400'"></span>
              {{ row.onlineStatus === 1 ? t('在线') : t('离线') }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="设备状态" prop="deviceStatus" align="center" width="100">
          <template #default="{ row }">
            <DictTag :options="deviceStatusOptions" :value="row.deviceStatus" :show-value="false" />
          </template>
        </el-table-column>
        <el-table-column label="设备地址" prop="address" align="left" min-width="180" show-overflow-tooltip />
        <el-table-column label="设备型号" prop="deviceModel" align="center" min-width="130" show-overflow-tooltip />
        <el-table-column label="厂家名称" prop="factoryName" align="center" min-width="130" show-overflow-tooltip />
        <el-table-column :label="t('操作')" align="center" fixed="right" width="160">
          <template #default="{ row }">
            <el-tooltip :content="t('查看')" placement="top">
              <el-button v-permi="['device:deviceInfo:query']" link type="primary" icon="View" @click="handleView(row)"></el-button>
            </el-tooltip>
            <!-- FR-4.1：关联视频通道快捷查看 → 跳转视频监控页播放 -->
            <el-tooltip content="实时播放" placement="top">
              <el-button
                v-permi="['device:deviceInfo:query']"
                link
                type="primary"
                icon="VideoPlay"
                :disabled="row.onlineStatus !== 1"
                @click="goVideoMonitor(row)"
              ></el-button>
            </el-tooltip>
            <el-tooltip :content="t('修改')" placement="top">
              <el-button v-permi="['device:deviceInfo:update']" link type="success" icon="Edit" @click="handleUpdate(row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('删除')" placement="top">
              <el-button v-permi="['device:deviceInfo:delete']" link type="danger" icon="Delete" @click="handleDelete(row)"></el-button>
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
      <el-form ref="deviceInfoFormRef" :model="form" :rules="rules" label-width="auto">
        <el-row :gutter="10">
          <AFormInput
            label="memberKey"
            v-model="form.memberKey"
            :maxlength="64"
            prop="memberKey"
            span="auto"
            :disabled="form.id !== undefined"
          ></AFormInput>
          <AFormInput
            label="设备编码"
            v-model="form.deviceId"
            :maxlength="64"
            prop="deviceId"
            span="auto"
            :disabled="form.id !== undefined"
          ></AFormInput>
          <template v-if="form.id">
            <AFormInput label="设备名称" v-model="form.deviceName" :maxlength="200" prop="deviceName" span="auto"></AFormInput>
            <AFormSelect label="设备类型" v-model="form.deviceType" prop="deviceType" :options="deviceTypeOptions" span="auto"></AFormSelect>
            <AFormSelect label="在线状态" v-model="form.onlineStatus" prop="onlineStatus" :options="onlineStatusOptions" span="auto"></AFormSelect>
            <AFormSelect label="设备状态" v-model="form.deviceStatus" prop="deviceStatus" :options="deviceStatusOptions" span="auto"></AFormSelect>
            <AFormInput label="地区编码" v-model="form.areaCode" :maxlength="32" prop="areaCode" span="auto"></AFormInput>
            <AFormInput label="设备地址" v-model="form.address" :maxlength="255" prop="address" span="auto"></AFormInput>
            <AFormInput label="经度" v-model="form.longitude" type="number" prop="longitude" span="auto"></AFormInput>
            <AFormInput label="纬度" v-model="form.latitude" type="number" prop="latitude" span="auto"></AFormInput>
            <AFormInput label="设备型号" v-model="form.deviceModel" :maxlength="100" prop="deviceModel" span="auto"></AFormInput>
            <AFormInput label="厂家编码" v-model="form.factoryCode" :maxlength="64" prop="factoryCode" span="auto"></AFormInput>
            <AFormInput label="厂家名称" v-model="form.factoryName" :maxlength="100" prop="factoryName" span="auto"></AFormInput>
            <AFormInput label="备注" v-model="form.remark" type="textarea" :maxlength="255" prop="remark" span="24"></AFormInput>
          </template>
        </el-row>
      </el-form>
    </AModal>

    <ADetail v-model="viewDialog.visible" :title="viewDialog.title" :data="viewData" :fields="detailFields" />
  </div>
</template>

<script setup lang="ts" name="DeviceInfo">
import {
  addDeviceInfo,
  deleteDeviceInfos,
  getDeviceInfo,
  pageDeviceInfos,
  updateDeviceInfo,
  batchChangeDeviceStatus
} from '@/api/business/device/deviceInfoApi'
import type { DeviceInfoBo, DeviceInfoQuery, DeviceInfoVo } from '@/api/business/device/deviceInfoTypes'
import { addDateRange } from '@/utils/date'
import { showConfirm, showMsgSuccess } from '@/utils/modal'
import { toValidate } from '@/utils/to'
import { useRouter } from 'vue-router'

const { t } = useI18n()
const { tableHeight, queryFormRef, showSearch } = useTableHeight()
const router = useRouter()

/** FR-4.1 关联视频通道快捷查看：跳转视频监控页并自动播放该设备 */
const goVideoMonitor = (row: DeviceInfoVo) => {
  router.push({ path: '/device/videoMonitor', query: { deviceId: row.deviceId } })
}

/** 设备类型选项 */
const deviceTypeOptions = [
  { label: 'IPC', value: 0, elTagType: 'primary' },
  { label: 'Smart', value: 1, elTagType: 'success' },
  { label: 'NVR', value: 4, elTagType: 'warning' },
  { label: '天翼看家IPC', value: 5, elTagType: 'info' }
]

/** 在线状态选项 */
const onlineStatusOptions = [
  { label: '离线', value: 0, elTagType: 'info' },
  { label: '在线', value: 1, elTagType: 'success' }
]

/** 设备启停状态选项 */
const deviceStatusOptions = [
  { label: '禁用', value: 0, elTagType: 'danger' },
  { label: '启用', value: 1, elTagType: 'success' }
]

/** 获取选项显示名称 */
const getOptionLabel = (options: Array<{ label: string; value: number }>, value: unknown) => {
  return options.find((item) => String(item.value) === String(value))?.label || '-'
}

// =========== 查询相关 ===========

const queryParams = ref<DeviceInfoQuery>({
  pageNum: 1,
  pageSize: 10,
  orderByColumn: 'updateTime',
  isAsc: 'desc',
  searchValue: undefined,
  deviceId: undefined,
  deviceName: undefined,
  deviceType: undefined,
  onlineStatus: undefined,
  deviceStatus: undefined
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
const deviceInfoList = ref<DeviceInfoVo[]>([])
const total = ref(0)
const deviceInfoTableRef = ref()
const selectionItems = ref<DeviceInfoVo[]>([])

const handleSelectionChange = (selection: DeviceInfoVo[]) => {
  selectionItems.value = selection
}

/**
 * 批量启用/禁用设备
 * @param deviceStatus 1 启用 0 禁用
 */
const handleBatchStatus = async (deviceStatus: number) => {
  const ids = selectionItems.value.map((item) => item.id as string | number)
  if (!ids.length) return
  const actionText = deviceStatus === 1 ? t('启用') : t('禁用')
  const [confirmErr] = await showConfirm(t('确认要{action}选中的 {count} 台设备吗？', { action: actionText, count: ids.length }))
  if (confirmErr) return
  const [err] = await batchChangeDeviceStatus(ids, deviceStatus)
  if (!err) {
    showMsgSuccess(t('{action}成功', { action: actionText }))
    await getList()
  }
}

const getList = async () => {
  isLoading.value = true
  queryParams.value.params = {}
  addDateRange(queryParams.value, dateRangeCreateTime.value, 'createTime')
  const [err, data] = await pageDeviceInfos(queryParams.value)
  if (!err) {
    deviceInfoList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

const handleDelete = async (row?: DeviceInfoVo) => {
  const idsToDelete = row ? [row.id] : selectionItems.value.map((item) => item.id)
  if (idsToDelete.length === 0) return
  const names = row ? row.deviceName || row.deviceId : selectionItems.value.map((item) => item.deviceName || item.deviceId).join(', ')
  const [confirmErr] = await showConfirm(`${t('是否确认删除')}${names}`)
  if (confirmErr) return

  const [deleteErr] = await deleteDeviceInfos(idsToDelete)
  if (!deleteErr) {
    showMsgSuccess(t('message.deleteSuccess'))
    await getList()
  }
}

// =========== 表单相关 ===========

const initFormData: DeviceInfoBo = {
  id: undefined,
  memberKey: undefined,
  deviceId: undefined,
  deviceName: undefined,
  deviceType: undefined,
  onlineStatus: undefined,
  deviceStatus: undefined,
  areaCode: undefined,
  address: undefined,
  longitude: undefined,
  latitude: undefined,
  deviceModel: undefined,
  factoryCode: undefined,
  factoryName: undefined,
  remark: undefined
}

const deviceInfoFormRef = ref<ElFormInstance>()
const buttonLoading = ref(false)
const dialog = ref<DialogState>({ visible: false, title: '' })
const form = ref<DeviceInfoBo>({ ...initFormData })
const rules = ref<ElFormRules>({
  memberKey: [{ required: true, message: 'memberKey不能为空', trigger: 'blur' }],
  deviceId: [{ required: true, message: '设备编码不能为空', trigger: 'blur' }],
  deviceName: [{ required: true, message: '设备名称不能为空', trigger: 'blur' }],
  deviceType: [{ required: true, message: '设备类型不能为空', trigger: 'change' }],
  onlineStatus: [{ required: true, message: '在线状态不能为空', trigger: 'change' }],
  deviceStatus: [{ required: true, message: '设备状态不能为空', trigger: 'change' }],
  longitude: [{ type: 'number', min: -180, max: 180, message: '经度范围为-180到180', trigger: 'blur' }],
  latitude: [{ type: 'number', min: -90, max: 90, message: '纬度范围为-90到90', trigger: 'blur' }]
})

const reset = () => {
  form.value = { ...initFormData }
  deviceInfoFormRef.value?.resetFields()
}

const cancel = () => {
  reset()
  dialog.value.visible = false
}

const handleAdd = () => {
  reset()
  dialog.value.title = '同步设备信息'
  dialog.value.visible = true
}

const handleUpdate = async (row?: DeviceInfoVo) => {
  reset()
  const itemToEdit = row || selectionItems.value[0]
  const [err, data] = await getDeviceInfo(itemToEdit.id)
  if (!err) {
    Object.assign(form.value, data)
    dialog.value.title = `${t('修改')}设备信息`
    dialog.value.visible = true
  }
}

const submitForm = async () => {
  const [validateErr] = await toValidate(deviceInfoFormRef)
  if (validateErr) return

  buttonLoading.value = true
  const [err] = form.value.id ? await updateDeviceInfo(form.value) : await addDeviceInfo(form.value)
  if (!err) {
    showMsgSuccess(form.value.id ? t('message.updateSuccess') : '设备信息同步成功')
    dialog.value.visible = false
    await getList()
  }
  buttonLoading.value = false
}

// =========== 详情相关 ===========

const viewDialog = ref<DialogState>({ visible: false, title: '' })
const viewData = ref<DeviceInfoVo>({} as DeviceInfoVo)

const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'memberKey', label: 'memberKey', type: 'copyable' },
  { prop: 'deviceId', label: '设备编码', type: 'copyable' },
  { prop: 'deviceName', label: '设备名称' },
  { prop: 'deviceType', label: '设备类型', formatter: (value) => getOptionLabel(deviceTypeOptions, value) },
  { prop: 'onlineStatus', label: '在线状态', formatter: (value) => getOptionLabel(onlineStatusOptions, value) },
  { prop: 'deviceStatus', label: '设备状态', formatter: (value) => getOptionLabel(deviceStatusOptions, value) },
  { prop: 'areaCode', label: '地区编码' },
  { prop: 'address', label: '设备地址' },
  { prop: 'longitude', label: '经度' },
  { prop: 'latitude', label: '纬度' },
  { prop: 'deviceModel', label: '设备型号' },
  { prop: 'factoryCode', label: '厂家编码' },
  { prop: 'factoryName', label: '厂家名称' },
  { prop: 'remark', label: '备注' }
])

const handleView = async (row: DeviceInfoVo) => {
  const [err, data] = await getDeviceInfo(row.id)
  if (!err) {
    viewData.value = data
    viewDialog.value.title = '查看设备信息'
    viewDialog.value.visible = true
  }
}

onMounted(getList)
onActivated(() => {
  if (!isLoading.value) getList()
})
</script>

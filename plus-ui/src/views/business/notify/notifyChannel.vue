<!-- 通知渠道配置（FR-11.1） -->
<template>
  <div>
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="模糊搜索" prop="searchValue" v-model="queryParams.searchValue" @input="handleQuery"></AFormInput>
      <AFormInput label="渠道名称" prop="channelName" v-model="queryParams.channelName" @input="handleQuery"></AFormInput>
      <AFormSelect
        label="渠道类型"
        prop="channelType"
        v-model="queryParams.channelType"
        :options="channelTypeOptions"
        @change="handleQuery"
      ></AFormSelect>
      <AFormSelect
        label="渠道状态"
        prop="channelStatus"
        v-model="queryParams.channelStatus"
        :options="channelStatusOptions"
        @change="handleQuery"
      ></AFormSelect>
      <AFormDate v-model="dateRangeCreateTime" prop="createTime" type="daterange" label="创建时间" @change="handleQuery"></AFormDate>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5" v-permi="['notify:channel:add']">
            <el-button type="primary" plain icon="Plus" @click="handleAdd">{{ t('新增') }}</el-button>
          </el-col>
          <el-col :span="1.5" v-permi="['notify:channel:update']">
            <el-button type="success" plain icon="Edit" :disabled="selectionItems.length !== 1" @click="handleUpdate()">
              {{ t('修改') }}
            </el-button>
          </el-col>
          <el-col :span="1.5" v-permi="['notify:channel:delete']">
            <el-button type="danger" plain icon="Delete" :disabled="selectionItems.length === 0" @click="handleDelete()">
              {{ t('删除') }}
            </el-button>
          </el-col>

          <TableToolbar
            v-model:showSearch="showSearch"
            @reset-query="resetQuery"
            @query-table="getList"
            :table-columns="detailFields"
            :table-data="channelList"
          ></TableToolbar>
        </el-row>
      </template>

      <el-table
        ref="channelTableRef"
        v-loading="isLoading"
        :data="channelList"
        :height="tableHeight"
        stripe
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="渠道名称" prop="channelName" align="center" min-width="140" show-overflow-tooltip />
        <el-table-column label="渠道类型" prop="channelType" align="center" width="110">
          <template #default="{ row }">
            <DictTag :options="channelTypeOptions" :value="row.channelType" />
          </template>
        </el-table-column>
        <el-table-column label="降级顺序" prop="degradeOrder" align="center" width="100">
          <template #default="{ row }">
            <el-tag type="info" effect="plain">{{ row.degradeOrder ?? 0 }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="参数齐全" align="center" width="130">
          <template #default="{ row }">
            <el-tooltip :content="row.missingConfig || '参数与凭证已齐全'" placement="top">
              <el-tag :type="row.configComplete ? 'success' : 'danger'">
                {{ row.configComplete ? '齐全' : '缺失' }}
              </el-tag>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column label="凭证" prop="appKeyMasked" align="center" width="110">
          <template #default="{ row }">
            <span v-if="row.appKeyMasked">{{ row.appKeyMasked }}</span>
            <span v-else class="text-gray-400">未配置</span>
          </template>
        </el-table-column>
        <el-table-column label="渠道状态" prop="channelStatus" align="center" width="110">
          <template #default="{ row }">
            <div class="flex items-center justify-center gap-1">
              <el-switch
                v-permi="['notify:channel:update']"
                v-model="row.channelStatus"
                :active-value="1"
                :inactive-value="0"
                @change="handleStatusChange(row)"
              />
              <DictTag :options="channelStatusOptions" :value="row.channelStatus" :show-value="false" />
            </div>
          </template>
        </el-table-column>
        <el-table-column label="最近连通测试" align="center" width="170">
          <template #default="{ row }">
            <el-tooltip v-if="row.testMessage" :content="`${row.testMessage}（${row.testTime || ''}）`" placement="top">
              <el-tag v-if="row.testStatus === 1" type="success">通过</el-tag>
              <el-tag v-else-if="row.testStatus === 0" type="danger">失败</el-tag>
              <el-tag v-else type="info">未测试</el-tag>
            </el-tooltip>
            <el-tag v-else type="info">未测试</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="备注" prop="remark" align="left" min-width="140" show-overflow-tooltip />
        <el-table-column label="创建时间" prop="createTime" align="center" width="165" />
        <el-table-column :label="t('操作')" align="center" fixed="right" width="230">
          <template #default="{ row }">
            <el-tooltip content="连通测试（会向当前账号真实发一条测试通知）" placement="top">
              <el-button v-permi="['notify:channel:test']" link type="warning" icon="Connection" @click="handleTest(row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('查看')" placement="top">
              <el-button v-permi="['notify:channel:query']" link type="primary" icon="View" @click="handleView(row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('修改')" placement="top">
              <el-button v-permi="['notify:channel:update']" link type="success" icon="Edit" @click="handleUpdate(row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('删除')" placement="top">
              <el-button v-permi="['notify:channel:delete']" link type="danger" icon="Delete" @click="handleDelete(row)"></el-button>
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
      <el-form ref="channelFormRef" :model="form" :rules="rules" label-width="auto">
        <el-row :gutter="10">
          <AFormInput label="渠道名称" v-model="form.channelName" :maxlength="64" prop="channelName" span="auto"></AFormInput>
          <AFormSelect
            label="渠道类型"
            v-model="form.channelType"
            :options="typeSelectOptions"
            :disabled="!!form.id"
            prop="channelType"
            span="auto"
            @change="handleTypeChange"
          ></AFormSelect>
          <AFormInput label="降级顺序" v-model="form.degradeOrder" type="number" prop="degradeOrder" span="auto"></AFormInput>
          <AFormSelect label="渠道状态" v-model="form.channelStatus" :options="channelStatusOptions" prop="channelStatus" span="auto"></AFormSelect>
        </el-row>

        <el-alert type="info" :closable="false" class="mb-2 w-full" show-icon>
          <p class="m-0">
            一种渠道类型只能配置一行；告警派发时按「降级顺序」从小到大逐个尝试，成功即停。
            参数齐全（且需凭证的渠道已配凭证）才会出现在告警规则的「触达方式」下拉里。
          </p>
        </el-alert>

        <el-row v-if="configFields.length" :gutter="10">
          <AFormInput
            v-for="field in configFields"
            :key="field.key"
            :label="field.label"
            v-model="configForm[field.key]"
            :placeholder="field.placeholder"
            :span="fieldSpan"
          ></AFormInput>
        </el-row>
        <el-alert v-else type="success" :closable="false" class="mb-2 w-full" show-icon>
          <p class="m-0">站内消息走 SSE 推送，无需填写接口参数。</p>
        </el-alert>

        <el-row :gutter="10">
          <AFormInput
            v-if="credentialRequired"
            label="凭证"
            v-model="form.appKey"
            type="password"
            :placeholder="form.id && hasCredential ? '已配置，留空表示沿用原凭证' : '服务商提供的账号密钥/签名密钥'"
            span="auto"
          ></AFormInput>
        </el-row>
        <AFormInput label="备注" v-model="form.remark" type="textarea" :maxlength="255" prop="remark" span="24"></AFormInput>
      </el-form>
    </AModal>

    <ADetail v-model="viewDialog.visible" :title="viewDialog.title" :data="viewData" :fields="detailFields" />
  </div>
</template>

<script setup lang="ts" name="NotifyChannel">
import {
  addNotifyChannel,
  changeNotifyChannelStatus,
  deleteNotifyChannels,
  getNotifyChannel,
  pageNotifyChannels,
  testNotifyChannel,
  updateNotifyChannel
} from '@/api/business/notify/notifyChannelApi'
import type { NotifyChannelBo, NotifyChannelQuery, NotifyChannelVo } from '@/api/business/notify/notifyChannelTypes'
import {
  CHANNEL_CONFIG_FIELDS,
  CHANNEL_CREDENTIAL_REQUIRED,
  channelStatusOptions,
  channelTypeOptions
} from '@/api/business/notify/notifyChannelTypes'
import { addDateRange } from '@/utils/date'
import { showConfirm, showMsgError, showMsgSuccess } from '@/utils/modal'
import { toValidate } from '@/utils/to'

const { t } = useI18n()
const { tableHeight, queryFormRef, showSearch } = useTableHeight()

// =========== 查询相关 ===========

const queryParams = ref<NotifyChannelQuery>({
  pageNum: 1,
  pageSize: 10,
  orderByColumn: 'degradeOrder',
  isAsc: 'asc',
  searchValue: undefined,
  channelName: undefined,
  channelType: undefined,
  channelStatus: undefined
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
const channelList = ref<NotifyChannelVo[]>([])
const total = ref(0)
const channelTableRef = ref()
const selectionItems = ref<NotifyChannelVo[]>([])

const handleSelectionChange = (selection: NotifyChannelVo[]) => {
  selectionItems.value = selection
}

const getList = async () => {
  isLoading.value = true
  queryParams.value.params = {}
  addDateRange(queryParams.value, dateRangeCreateTime.value, 'createTime')
  const [err, data] = await pageNotifyChannels(queryParams.value)
  if (!err) {
    channelList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

const handleDelete = async (row?: NotifyChannelVo) => {
  const idsToDelete = row ? [row.id] : selectionItems.value.map((item) => item.id)
  if (idsToDelete.length === 0) return
  const names = row ? row.channelName : selectionItems.value.map((item) => item.channelName).join(', ')
  const [confirmErr] = await showConfirm(`是否确认删除「${names}」？删除后引用该渠道的告警规则将无法通过该渠道下发`)
  if (confirmErr) return

  const [deleteErr] = await deleteNotifyChannels(idsToDelete)
  if (!deleteErr) {
    showMsgSuccess(t('message.deleteSuccess'))
    await getList()
  }
}

const handleStatusChange = async (row: NotifyChannelVo) => {
  const nextStatus = row.channelStatus
  const [err] = await changeNotifyChannelStatus(row.id, nextStatus)
  if (!err) {
    showMsgSuccess(nextStatus === 1 ? '已启用' : '已停用，不参与通知派发')
  } else {
    row.channelStatus = nextStatus === 1 ? 0 : 1
  }
}

const handleTest = async (row: NotifyChannelVo) => {
  const [err, message] = await testNotifyChannel(row.id)
  if (!err) {
    showMsgSuccess(`连通测试通过：${message}`)
  }
  await getList()
}

// =========== 表单相关 ===========

const initFormData: NotifyChannelBo = {
  id: undefined,
  channelName: undefined,
  channelType: undefined,
  channelStatus: 1,
  degradeOrder: 0,
  apiConfig: undefined,
  appKey: undefined,
  remark: undefined
}

const channelFormRef = ref<ElFormInstance>()
const buttonLoading = ref(false)
const dialog = ref<DialogState>({ visible: false, title: '' })
const form = ref<NotifyChannelBo>({ ...initFormData })
/** 动态参数：键为 api_config 的字段名 */
const configForm = ref<Record<string, string>>({})
/** 原记录是否已配置凭证 */
const hasCredential = ref(false)

const rules = ref<ElFormRules>({
  channelName: [{ required: true, message: '渠道名称不能为空', trigger: 'blur' }],
  channelType: [{ required: true, message: '渠道类型不能为空', trigger: 'change' }],
  channelStatus: [{ required: true, message: '渠道状态不能为空', trigger: 'change' }],
  degradeOrder: [{ required: true, message: '降级顺序不能为空', trigger: 'blur' }]
})

/** 当前类型需要的参数定义 */
const configFields = computed(() => CHANNEL_CONFIG_FIELDS[form.value.channelType || ''] || [])

/** 当前类型是否需要凭证 */
const credentialRequired = computed(() => CHANNEL_CREDENTIAL_REQUIRED[form.value.channelType || ''] === true)

/** 参数项一半宽度显示 */
const fieldSpan = computed(() => (configFields.value.length > 2 ? 'auto' : 12))

/** 新增时可选的渠道类型：已经配置过一行的类型不再出现（一种类型只允许一行） */
const typeSelectOptions = computed(() => {
  if (form.value.id) {
    return channelTypeOptions
  }
  return channelTypeOptions.filter((opt) => !channelList.value.some((row) => row.channelType === opt.value))
})

const reset = () => {
  form.value = { ...initFormData }
  configForm.value = {}
  hasCredential.value = false
  channelFormRef.value?.resetFields()
}

const cancel = () => {
  reset()
  dialog.value.visible = false
}

/** 切换类型：清空不属于该类型的参数 */
const handleTypeChange = () => {
  configForm.value = {}
  form.value.appKey = undefined
}

/** apiConfig JSON → 动态表单 */
const parseConfig = (apiConfig?: string) => {
  configForm.value = {}
  if (!apiConfig) return
  try {
    const obj = JSON.parse(apiConfig) as Record<string, unknown>
    const keys = Object.keys(obj)
    keys.forEach((key) => {
      configForm.value[key] = String(obj[key] ?? '')
    })
  } catch {
    showMsgError('参数配置解析失败，已清空，请重新填写')
  }
}

/** 动态表单 → apiConfig JSON（只保留当前类型需要的字段） */
const buildConfigJson = (): string | undefined => {
  if (configFields.value.length === 0) return undefined
  const obj: Record<string, string> = {}
  configFields.value.forEach((field) => {
    const value = (configForm.value[field.key] || '').trim()
    if (value) {
      obj[field.key] = value
    }
  })
  return Object.keys(obj).length ? JSON.stringify(obj) : undefined
}

const handleAdd = () => {
  reset()
  dialog.value.title = `${t('新增')}通知渠道`
  dialog.value.visible = true
}

const handleUpdate = async (row?: NotifyChannelVo) => {
  reset()
  const itemToEdit = row || selectionItems.value[0]
  const [err, data] = await getNotifyChannel(itemToEdit.id)
  if (!err && data) {
    Object.assign(form.value, data)
    hasCredential.value = !!data.appKeyMasked
    form.value.appKey = undefined
    parseConfig(data.apiConfig)
    dialog.value.title = `${t('修改')}通知渠道`
    dialog.value.visible = true
  }
}

const submitForm = async () => {
  const [validateErr] = await toValidate(channelFormRef)
  if (validateErr) return

  // 参数齐全度在提交前先自查一遍，避免存进去之后才发现不可用
  if (configFields.value.length) {
    const missing = configFields.value
      .filter((field) => !(configForm.value[field.key] || '').trim())
      .map((field) => field.label)
    if (missing.length) {
      showMsgError(`以下参数不能为空：${missing.join('、')}`)
      return
    }
  }
  if (credentialRequired.value && !form.value.id && !(form.value.appKey || '').trim()) {
    showMsgError('该渠道类型需要凭证，请填写服务商提供的密钥')
    return
  }

  buttonLoading.value = true
  form.value.apiConfig = buildConfigJson()
  const [err] = form.value.id ? await updateNotifyChannel(form.value) : await addNotifyChannel(form.value)
  if (!err) {
    showMsgSuccess(form.value.id ? t('message.updateSuccess') : t('message.addSuccess'))
    dialog.value.visible = false
    await getList()
  }
  buttonLoading.value = false
}

// =========== 详情相关 ===========

const viewDialog = ref<DialogState>({ visible: false, title: '' })
const viewData = ref<NotifyChannelVo>({} as NotifyChannelVo)

const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'channelName', label: '渠道名称' },
  { prop: 'channelTypeName', label: '渠道类型' },
  { prop: 'degradeOrder', label: '降级顺序' },
  { prop: 'channelStatus', label: '渠道状态', formatter: (value: number) => (value === 1 ? '启用' : '停用') },
  { prop: 'configComplete', label: '参数齐全', formatter: (value: boolean, data: NotifyChannelVo) => (value ? '齐全' : data.missingConfig || '缺失') },
  { prop: 'appKeyMasked', label: '凭证', formatter: (value: string) => (value ? '已配置（掩码 ******）' : '未配置') },
  { prop: 'apiConfig', label: '接口参数' },
  {
    prop: 'testStatus',
    label: '最近测试结果',
    formatter: (value: number, data: NotifyChannelVo) => (value === 1 ? '通过' : value === 0 ? `失败（${data.testMessage || ''}）` : '未测试')
  },
  { prop: 'testTime', label: '最近测试时间' },
  { prop: 'remark', label: '备注' },
  { prop: 'createTime', label: '创建时间' }
])

const handleView = (row: NotifyChannelVo) => {
  viewData.value = row
  viewDialog.value.title = '通知渠道详情'
  viewDialog.value.visible = true
}

onMounted(() => {
  getList()
})
</script>

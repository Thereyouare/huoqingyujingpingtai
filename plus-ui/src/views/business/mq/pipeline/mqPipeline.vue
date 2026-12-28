<!-- 消息中枢 - 消费管道与重投配置 -->
<template>
  <div class="mq-pipeline-page">
    <!-- 口径说明：管道默认停用，启用是不可逆的风险动作（停用即断流），所以必须前置提示 Kafka 侧准备 -->
    <el-alert type="warning" :closable="false" show-icon class="mb-3">
      <template #title>启用管道前请先确认 Kafka 侧已建好 Topic</template>
      <div class="mq-alert-text">
        管道默认全部停用：新建后不会自动消费，需要人工启用。启用前必须确认 Topic 已在 Kafka 侧建好，
        否则消息会投递到没人消费的主题里，只能等 Topic 过期后被清理，属于不可恢复的数据丢失。
        消费组由系统按「Topic + -group」自动生成，页面不绑定、也不需要手工创建与维护。
      </div>
    </el-alert>

    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput
        v-model="pipelineNameKeyword"
        label="管道名称"
        prop="pipelineName"
        placeholder="支持模糊匹配"
        tooltip="后端没有独立的管道名称查询参数，这里会并入关键字，对管道名称 / Topic / 消费组一起做模糊匹配"
        clearable
        @input="handleQuery"
      />
      <AFormSelect v-model="queryParams.bizType" :options="mqBizTypeOptions" label="业务类型" prop="bizType" @change="handleQuery" />
      <AFormSelect v-model="queryParams.status" :options="sys_enable_status" label="状态" prop="status" @change="handleQuery" />
      <AFormInput v-model="queryParams.searchValue" label="关键字" prop="searchValue" placeholder="Topic / 消费组" @input="handleQuery" />
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5">
            <el-button v-permi="['mq:pipeline:add']" type="primary" plain icon="Plus" @click="handleAdd">{{ t('新增管道') }}</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-permi="['mq:pipeline:export']" type="warning" plain icon="Download" @click="handleExport">{{ t('导出') }}</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button plain icon="Refresh" @click="getList">{{ t('刷新') }}</el-button>
          </el-col>
          <TableToolbar
            v-model:showSearch="showSearch"
            :table-columns="pipelineFields"
            :table-data="pipelineList"
            @reset-query="resetQuery"
            @query-table="getList"
          />
        </el-row>
      </template>

      <el-table v-loading="isLoading" :data="pipelineList" :height="tableHeight" stripe>
        <el-table-column prop="pipelineName" label="管道名称" min-width="160" show-overflow-tooltip />
        <el-table-column prop="bizType" label="业务类型" width="150" align="center">
          <template #default="{ row }">
            <DictTag :options="mqBizTypeTagOptions" :value="row.bizType" />
          </template>
        </el-table-column>
        <el-table-column prop="topicName" label="Topic" min-width="170" show-overflow-tooltip />
        <el-table-column prop="lagWarnThreshold" label="积压预警阈值（条）" width="160" align="center" />
        <el-table-column prop="lagWarnIntervalMinutes" label="预警间隔（分钟）" width="140" align="center" />
        <el-table-column prop="warnReceiverNames" label="预警接收人" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ row.warnReceiverNames || '未配置' }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">
            <AFormSwitch v-model="row.status" @change="handleStatusChange(row)" />
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
        <el-table-column label="操作" width="130" fixed="right" align="center">
          <template #default="{ row }">
            <el-tooltip content="修改" placement="top">
              <el-button v-permi="['mq:pipeline:update']" link type="primary" icon="Edit" @click="handleUpdate(row)" />
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button v-permi="['mq:pipeline:delete']" link type="danger" icon="Delete" @click="handleDelete(row)" />
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <AModal v-model="dialog.visible" :title="dialog.title" size="large" :loading="buttonLoading" @confirm="submitForm" @cancel="cancel">
      <el-row :gutter="16">
        <el-col :span="24">
          <el-divider content-position="left">基础信息</el-divider>
        </el-col>
        <AFormInput
          v-model="form.pipelineName"
          label="管道名称"
          prop="pipelineName"
          :span="12"
          :maxlength="100"
          placeholder="如：抽帧任务主通道"
        />
        <AFormSelect
          v-model="form.bizType"
          :options="mqBizTypeOptions"
          label="业务类型"
          prop="bizType"
          :span="12"
          tooltip="一个业务类型只允许一条启用管道，重复启用会导致同一批消息被两套配置消费"
        />
        <AFormInput
          v-model="form.topicName"
          label="Topic 短名"
          prop="topicName"
          :span="12"
          :maxlength="100"
          placeholder="如：frame-task"
          tooltip="与消费组一一对应，启用前必须在 Kafka 侧已存在；消费组按 Topic 自动生成"
        />
        <AFormSelect
          v-model="form.status"
          :options="sys_enable_status"
          label="启用状态"
          prop="status"
          :span="12"
          tooltip="管道默认停用，确认 Kafka 侧建好 Topic 后再启用"
        />
        <el-col :span="24">
          <el-divider content-position="left">积压预警</el-divider>
        </el-col>
        <AFormInput
          v-model="form.lagWarnThreshold"
          label="积压预警阈值（条）"
          prop="lagWarnThreshold"
          :span="8"
          type="number"
          :min="1"
          :controls="false"
          tooltip="待消费条数达到该值时触发积压预警"
        />
        <AFormInput
          v-model="form.lagWarnIntervalMinutes"
          label="预警间隔（分钟）"
          prop="lagWarnIntervalMinutes"
          :span="8"
          type="number"
          :min="1"
          :max="1440"
          :controls="false"
          tooltip="抑制重复告警：同一管道在该间隔内只发一次积压预警"
        />
        <AFormSelect
          v-model="form.warnReceiverIds"
          :options="userOptions"
          label="预警接收人"
          prop="warnReceiverIds"
          :span="8"
          multiple
          tooltip="积压预警的通知接收人，取自系统用户"
        />
        <AFormInput
          v-model="form.remark"
          label="备注"
          prop="remark"
          :span="24"
          type="textarea"
          :rows="2"
          :maxlength="255"
          placeholder="记录这条管道的用途、对接方等"
        />
      </el-row>
    </AModal>
  </div>
</template>

<script setup name="MqPipeline" lang="ts">
import { pageMqPipelines, getMqPipeline, addMqPipeline, updateMqPipeline, deleteMqPipelines, changeMqPipelineStatus, MQ_PIPELINE_EXPORT_URL } from '@/api/business/mq/pipeline/pipelineApi'
import { MQ_PIPELINE_STATUS, mqBizTypeOptions, mqBizTypeTagOptions } from '@/api/business/mq/pipeline/pipelineTypes'
import type { MqPipelineBo, MqPipelineQuery, MqPipelineVo } from '@/api/business/mq/pipeline/pipelineTypes'
import { getUserOptions, pageUsers } from '@/api/system/core/user/userApi'
import { isTrue, toggleStatus } from '@/utils/boolean'
import { showConfirm, showMsgError, showMsgSuccess } from '@/utils/modal'

const { t } = useI18n()
const { tableHeight, queryFormRef, showSearch } = useTableHeight()
const { exportExcel } = useDownload()
const { sys_enable_status } = useDict('sys_enable_status')

/** 管道名称筛选项：后端 MqPipelineQueryBo 没有该字段，单独保存后并入 searchValue */
const pipelineNameKeyword = ref('')
const pipelineList = ref<MqPipelineVo[]>([])
const total = ref(0)
const isLoading = ref(false)
const buttonLoading = ref(false)

const queryParams = ref<MqPipelineQuery>({
  pageNum: 1,
  pageSize: 10,
  orderByColumn: 'id',
  isAsc: 'desc',
  bizType: undefined,
  status: undefined,
  searchValue: undefined
})

const dialog = reactive<DialogState>({ visible: false, title: '' })

/** 新增表单默认值：只在新增时提供合理起点，业务上并未要求这些默认值 */
const initFormData: MqPipelineBo = {
  id: undefined,
  pipelineName: '',
  bizType: '1',
  topicName: '',
  lagWarnThreshold: 1000,
  lagWarnIntervalMinutes: 30,
  warnReceiverIds: '',
  // 管道一律先落停用，避免新配置未经 Kafka 侧确认就开始消费
  status: MQ_PIPELINE_STATUS.DISABLED,
  remark: ''
}

const form = ref<MqPipelineBo>({ ...initFormData })

/** 预警接收人下拉（分页用户 + 编辑回显时补齐已选用户） */
const userOptions = ref<Array<{ label: string; value: string }>>([])

/** 导出/列设置用的字段定义：只保留页面维护的六项 + 状态/备注，内部字段不再露出 */
const pipelineFields = computed<FieldConfig[]>(() => [
  { prop: 'pipelineName', label: '管道名称' },
  { prop: 'bizType', label: '业务类型' },
  { prop: 'topicName', label: 'Topic' },
  { prop: 'lagWarnThreshold', label: '积压预警阈值（条）' },
  { prop: 'lagWarnIntervalMinutes', label: '预警间隔（分钟）' },
  { prop: 'warnReceiverNames', label: '预警接收人' },
  { prop: 'status', label: '状态' },
  { prop: 'remark', label: '备注' }
])

/**
 * 组装查询参数：管道名称优先并入 searchValue，其余走 queryParams
 * <p>
 * 管道名称与关键字同时填写时以管道名称为准，避免生成两个互相冲突的模糊条件。
 */
const buildQuery = (): MqPipelineQuery => {
  const keyword = (pipelineNameKeyword.value || queryParams.value.searchValue || '').trim()
  return { ...queryParams.value, searchValue: keyword || undefined }
}

/** 查询列表 */
const getList = async () => {
  isLoading.value = true
  const [err, data] = await pageMqPipelines(buildQuery())
  isLoading.value = false
  if (err) {
    showMsgError(err.message)
    return
  }
  pipelineList.value = data?.records ?? []
  total.value = data?.total ?? 0
}

/** 查询（重置到第一页） */
const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置查询条件 */
const resetQuery = () => {
  pipelineNameKeyword.value = ''
  queryParams.value.searchValue = undefined
  queryParams.value.bizType = undefined
  queryParams.value.status = undefined
  queryParams.value.pageNum = 1
  queryFormRef.value?.resetFields()
  getList()
}

/** 导出（时间/关键字等条件与列表一致） */
const handleExport = () => {
  exportExcel(t('消费管道'), MQ_PIPELINE_EXPORT_URL, buildQuery())
}

/** 加载用户下拉（预警接收人） */
const loadUserOptions = async () => {
  const [err, data] = await pageUsers({ pageNum: 1, pageSize: 200 })
  if (err) {
    return
  }
  userOptions.value = (data?.records ?? []).map((user) => ({
    label: user.nickName || user.userName || String(user.userId),
    value: String(user.userId)
  }))
}

/**
 * 回显已选中的预警接收人
 * <p>
 * 列表只取前 200 个用户，历史配置里的用户可能不在其中，
 * 因此用 getUserOptions 按 id 补齐，否则选择框会显示成裸 id 或空标签。
 */
const appendSelectedUsers = async (userIds?: string) => {
  const idList = (userIds || '')
    .split(',')
    .map((id) => id.trim())
    .filter(Boolean)
  if (!idList.length) {
    return
  }
  const [err, data] = await getUserOptions(idList)
  if (err) {
    return
  }
  const optionMap = new Map(userOptions.value.map((option) => [option.value, option]))
  ;(data ?? []).forEach((user) => {
    optionMap.set(String(user.userId), {
      label: user.nickName || user.userName || String(user.userId),
      value: String(user.userId)
    })
  })
  userOptions.value = Array.from(optionMap.values())
}

/** 新增 */
const handleAdd = () => {
  form.value = { ...initFormData }
  dialog.title = '新增消费管道'
  dialog.visible = true
}

/** 修改 */
const handleUpdate = async (row: MqPipelineVo) => {
  const [err, data] = await getMqPipeline(row.id)
  if (err) {
    showMsgError(err.message)
    return
  }
  form.value = { ...initFormData, ...data }
  await appendSelectedUsers(form.value.warnReceiverIds)
  dialog.title = '修改消费管道'
  dialog.visible = true
}

/**
 * 表单校验
 * <p>
 * 项目规范禁止使用 el-form，因此不走 el-form 的 rules 校验，
 * 这里按后端 MqPipelineBo 的约束手写校验，保持前后端提示一致。
 * @returns 第一条校验失败的提示，全部通过返回 null
 */
const validateForm = (): string | null => {
  const pipelineName = (form.value.pipelineName || '').trim()
  if (!pipelineName) {
    return '请填写管道名称'
  }
  if (pipelineName.length > 100) {
    return '管道名称不能超过 100 个字符'
  }
  if (!form.value.bizType) {
    return '请选择业务类型'
  }
  const topicName = (form.value.topicName || '').trim()
  if (!topicName) {
    return '请填写 Topic 短名'
  }
  const lagWarnThreshold = Number(form.value.lagWarnThreshold)
  if (!Number.isInteger(lagWarnThreshold) || lagWarnThreshold < 1) {
    return '积压预警阈值需为不小于 1 的整数'
  }
  const lagWarnIntervalMinutes = Number(form.value.lagWarnIntervalMinutes)
  if (!Number.isInteger(lagWarnIntervalMinutes) || lagWarnIntervalMinutes < 1 || lagWarnIntervalMinutes > 1440) {
    return '预警间隔需为 1~1440 分钟'
  }
  return null
}

/**
 * 把多选值收敛成后端需要的逗号串
 * <p>
 * AFormSelect 多选在「原始值为空 / 非字符串」时会回写数组，而后端 MqPipelineBo
 * 的 nodeGroupIds / warnReceiverIds 是 String 字段，直接传数组会被 Jackson 拒绝，
 * 因此提交前统一拼接一次。
 * @param value 多选值（可能是逗号串或数组）
 * @returns 逗号分隔的字符串
 */
const joinIds = (value?: string | string[] | number[]): string => {
  if (Array.isArray(value)) {
    return value
      .map((item) => String(item).trim())
      .filter((item) => item)
      .join(',')
  }
  return (value || '').trim()
}

/** 提交新增 / 修改 */
const submitForm = async () => {
  const message = validateForm()
  if (message) {
    showMsgError(message)
    return
  }
  const payload: MqPipelineBo = {
    ...form.value,
    pipelineName: form.value.pipelineName?.trim(),
    topicName: form.value.topicName?.trim(),
    warnReceiverIds: joinIds(form.value.warnReceiverIds),
    remark: form.value.remark?.trim()
  }
  const isEdit = !!payload.id
  buttonLoading.value = true
  const [err] = isEdit ? await updateMqPipeline(payload) : await addMqPipeline(payload)
  buttonLoading.value = false
  if (err) {
    showMsgError(err.message)
    return
  }
  showMsgSuccess(isEdit ? '修改成功' : '新增成功')
  dialog.visible = false
  getList()
}

/** 关闭弹窗 */
const cancel = () => {
  dialog.visible = false
  form.value = { ...initFormData }
}

/**
 * 状态开关
 * <p>
 * 启用属于高风险动作（Topic 未建好会丢消息），先二次确认；停用直接切换。
 * 接口失败时用后端 message 提示，并把开关回滚到原状态，避免界面与后端不一致。
 */
const handleStatusChange = async (row: MqPipelineVo) => {
  const targetStatus = row.status || MQ_PIPELINE_STATUS.DISABLED
  const enabling = isTrue(targetStatus)
  const targetText = enabling ? '启用' : '停用'
  const confirmContent = enabling
    ? `确认启用管道「${row.pipelineName}」？请先确认 Topic「${row.topicName}」已在 Kafka 侧建好（消费组由系统自动生成），否则消息会滞留在无人消费的主题里。`
    : `确认停用管道「${row.pipelineName}」？停用后该业务类型的消息不再被补投，需重新启用才会继续消费。`
  const [confirmErr] = await showConfirm(confirmContent, `确认${targetText}`)
  if (confirmErr) {
    row.status = toggleStatus(targetStatus)
    return
  }
  const [err] = await changeMqPipelineStatus(row.id, targetStatus)
  if (err) {
    row.status = toggleStatus(targetStatus)
    showMsgError(err.message)
    return
  }
  showMsgSuccess(`已${targetText}管道「${row.pipelineName}」`)
}

/** 删除 */
const handleDelete = async (row: MqPipelineVo) => {
  const [confirmErr] = await showConfirm(`确认删除管道「${row.pipelineName}」？删除后该配置不可恢复。`)
  if (confirmErr) {
    return
  }
  const [err] = await deleteMqPipelines(row.id)
  if (err) {
    showMsgError(err.message)
    return
  }
  showMsgSuccess('删除成功')
  getList()
}

onMounted(() => {
  getList()
  loadUserOptions()
})
</script>

<style scoped lang="scss">
.mq-pipeline-page {
  .mq-alert-text {
    margin-top: 4px;
    line-height: 1.6;
  }
}
</style>

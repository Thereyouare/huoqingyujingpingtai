<!-- 告警规则配置 -->
<template>
  <div>
    <!-- 告警规则搜索栏 -->
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="模糊搜索" prop="searchValue" v-model="queryParams.searchValue" @input="handleQuery"></AFormInput>
      <AFormInput label="规则名称" v-model="queryParams.ruleName" prop="ruleName" @input="handleQuery"></AFormInput>
      <AFormSelect label="识别算法" v-model="queryParams.algoId" prop="algoId" :options="algoOptions" @change="handleQuery"></AFormSelect>
      <AFormSelect label="告警等级" v-model="queryParams.level" prop="level" :options="workorder_alarm_level" @change="handleQuery"></AFormSelect>
      <AFormSelect label="状态" v-model="queryParams.status" prop="status" :options="sys_enable_status" @change="handleQuery"></AFormSelect>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5" v-permi="['workorder:alarmRule:add']">
            <el-button type="primary" plain icon="Plus" @click="handleAdd">
              {{ t('新增') }}
            </el-button>
          </el-col>
          <el-col :span="1.5" v-permi="['workorder:alarmRule:delete']">
            <el-button type="danger" plain icon="Delete" :disabled="selectionItems.length === 0" @click="handleDelete()">
              {{ t('删除') }}
            </el-button>
          </el-col>

          <TableToolbar
            v-model:showSearch="showSearch"
            @reset-query="resetQuery"
            @query-table="getList"
            :table-columns="detailFields"
            :table-data="alarmRuleList"
          ></TableToolbar>
        </el-row>
      </template>

      <!-- 告警规则表格数据 -->
      <el-table ref="alarmRuleTableRef" v-loading="isLoading" :data="alarmRuleList" :height="tableHeight" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column :label="t('ruleName', '规则名称')" prop="ruleName" align="center" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('识别算法')" prop="algoName" align="center" min-width="130" show-overflow-tooltip />
        <el-table-column :label="t('识别结果')" align="center" min-width="110">
          <template #default="{ row }">
            <el-tag type="info" effect="plain">{{ row.alarmTypeName || row.alarmType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('level', '告警等级')" prop="level" align="center" width="90">
          <template #default="{ row }">
            <DictTag :options="workorder_alarm_level" :value="row.level" />
          </template>
        </el-table-column>
        <el-table-column :label="t('最低置信度')" align="center" width="100">
          <template #default="{ row }">
            {{ row.minConfidence != null ? (row.minConfidence * 100).toFixed(0) + '%' : t('不限制') }}
          </template>
        </el-table-column>
        <el-table-column :label="t('连续命中')" align="center" width="90">
          <template #default="{ row }">
            {{ row.consecutiveHits != null ? row.consecutiveHits + t('次') : '—' }}
          </template>
        </el-table-column>
        <el-table-column :label="t('判定窗口（分钟）')" align="center" width="130">
          <template #default="{ row }">
            {{ row.judgeWindowMinutes != null ? row.judgeWindowMinutes + t('分钟') : '—' }}
          </template>
        </el-table-column>
        <el-table-column :label="t('去重窗口（分钟）')" align="center" width="130">
          <template #default="{ row }">
            {{ row.dedupWindowMinutes != null ? row.dedupWindowMinutes + t('分钟') : t('系统默认') }}
          </template>
        </el-table-column>
        <el-table-column :label="t('触达方式')" align="center" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">
            {{ row.notifyChannelNames || t('仅站内消息') }}
          </template>
        </el-table-column>
        <el-table-column :label="t('status', '状态')" prop="status" align="center" width="80">
          <template #default="{ row }">
            <AFormSwitch v-model="row.status" @change="handleStatusChange(row)" />
          </template>
        </el-table-column>
        <el-table-column :label="t('createTime', '创建时间')" prop="createTime" align="center" width="160" />
        <el-table-column :label="t('操作')" align="center" fixed="right" width="120">
          <template #default="{ row }">
            <el-tooltip :content="t('修改')" placement="top">
              <el-button v-permi="['workorder:alarmRule:update']" link type="success" icon="Edit" @click="handleUpdate(row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('删除')" placement="top">
              <el-button v-permi="['workorder:alarmRule:delete']" link type="danger" icon="Delete" @click="handleDelete(row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <!-- 添加或修改告警规则对话框 -->
    <AModal v-model="dialog.visible" :title="dialog.title" :loading="buttonLoading" @confirm="submitForm" @cancel="cancel">
      <el-form ref="alarmRuleFormRef" :model="form" :rules="rules" label-width="auto">
        <el-row :gutter="10">
          <el-col :span="24">
            <el-alert type="info" :closable="false" class="mb-3" show-icon>
              <template #title>
                一条规则独占一个「识别算法 + 识别结果」组合，同一识别结果不能配两条规则。
                规则不绑定设备分组——设备分组与规则的对应关系在「通道抽帧策略」里组合。
              </template>
            </el-alert>
          </el-col>
          <AFormInput label="规则名称" v-model="form.ruleName" :maxlength="64" prop="ruleName" span="auto" />
          <!-- 识别算法：先选算法，识别结果只能从该算法的结果目录里选 -->
          <AFormSelect
            label="识别算法"
            v-model="form.algoId"
            prop="algoId"
            :options="algoOptions"
            span="auto"
            @change="handleAlgoChange"
          />
          <AFormSelect
            label="识别结果"
            v-model="form.alarmType"
            prop="alarmType"
            :options="resultOptions"
            span="auto"
            :placeholder="form.algoId ? t('请选择该算法下的识别结果') : t('请先选择识别算法')"
          />
          <AFormSelect label="告警等级" v-model="form.level" prop="level" :options="workorder_alarm_level" span="auto" />

          <el-col :span="24">
            <el-divider content-position="left">{{ t('判定条件') }}</el-divider>
          </el-col>
          <el-col :span="24">
            <!-- 最低置信度滑块，0=不限制 -->
            <el-form-item :label="t('最低置信度')" class="alarm-rule-slider-item">
              <el-slider v-model="minConfidenceSlider" :min="0" :max="100" :step="5" show-input :marks="{ 0: t('不限制'), 50: '50', 80: '80', 100: '100' }" />
              <div class="alarm-rule-slider-help text-xs text-gray-400">{{ t('AI识别置信度低于该值时不构成告警') }}</div>
            </el-form-item>
          </el-col>
          <AFormInput
            label="连续命中次数（次）"
            v-model.number="form.consecutiveHits"
            type="number"
            :min="1"
            :max="100"
            prop="consecutiveHits"
            span="auto"
          />
          <AFormInput
            label="判定窗口（分钟）"
            v-model.number="form.judgeWindowMinutes"
            type="number"
            :min="1"
            :max="1440"
            prop="judgeWindowMinutes"
            span="auto"
          >
            <template #append>{{ t('分钟') }}</template>
          </AFormInput>
          <el-col :span="24">
            <div class="alarm-rule-help text-xs text-gray-400">
              {{ t('判定窗口内连续命中达到') }} {{ form.consecutiveHits || 1 }} {{ t('次才算正式告警；未达次数的命中只在后台累计，不会出现在告警记录里') }}
            </div>
          </el-col>

          <el-col :span="24">
            <el-divider content-position="left">{{ t('通知设置') }}</el-divider>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('触达方式')">
              <el-checkbox-group v-model="selectedChannelIds">
                <el-checkbox v-for="ch in channelOptions" :key="ch.id" :value="String(ch.id)">
                  {{ ch.channelName }}
                </el-checkbox>
              </el-checkbox-group>
              <div class="alarm-rule-slider-help text-xs text-gray-400">
                {{ t('接收人由设备分组负责人决定；不勾选则只发站内消息') }}
              </div>
            </el-form-item>
          </el-col>

          <el-col :span="24">
            <el-divider content-position="left">{{ t('去重条件') }}</el-divider>
          </el-col>
          <el-col :span="24">
            <!-- 去重时间窗口滑块，0=使用系统默认 -->
            <el-form-item :label="t('去重窗口') + '（分钟）'" class="alarm-rule-slider-item">
              <el-slider v-model="dedupWindowSlider" :min="0" :max="120" :step="5" show-input :marks="{ 0: t('默认'), 30: '30', 60: '60', 120: '120' }" />
              <div class="alarm-rule-slider-help text-xs text-gray-400">{{ t('该窗口内的重复告警将被合并；0 表示使用系统默认窗口') }}</div>
            </el-form-item>
          </el-col>

          <AFormRadio label="状态" v-model="form.status" prop="status" :options="sys_enable_status" span="auto" />
          <AFormInput label="备注" v-model="form.remark" type="textarea" :maxlength="255" prop="remark" span="auto" />
        </el-row>
      </el-form>
    </AModal>
  </div>
</template>

<script setup lang="ts" name="AlarmRule">
import {
  pageAlarmRules,
  getAlarmRule,
  addAlarmRule,
  updateAlarmRule,
  deleteAlarmRules,
  listOccupiedResults,
  getResultOccupant,
  updateRuleStatus
} from '@/api/business/work-order/alarmRule/alarmRuleApi'
import { listAvailableChannels, listEnabledChannels } from '@/api/business/notify/notifyChannelApi'
import type { AlarmRuleQuery, AlarmRuleBo, AlarmRuleVo, NotifyChannelOption } from '@/api/business/work-order/alarmRule/alarmRuleTypes'
import { listAlgoOptions } from '@/api/business/algorithmgateway/algo/algoApi'
import { listEnabledResultsByAlgoId } from '@/api/business/algorithmgateway/algoResult/algoResultApi'
import { isTrue, toggleStatus } from '@/utils/boolean'
import { toValidate } from '@/utils/to'
import { showMsgSuccess, showMsgError, showConfirm } from '@/utils/modal'

/** 告警规则字典数据 */
const { sys_enable_status, workorder_alarm_level } = useDict('sys_enable_status', 'workorder_alarm_level')

const { t } = useI18n()

// 使用表格高度处理钩子
const { tableHeight, queryFormRef, showSearch } = useTableHeight()

/** 算法选项：来自「算法网关 > 算法目录」的启用配置，value=算法ID（存储与查询一律用ID） */
const algoOptions = ref<Array<{ label: string; value: string | number }>>([])

/** 识别结果选项：随所选算法变化，已排除被其他规则占用的编码 */
const resultOptions = ref<Array<{ label: string; value: string }>>([])

/** 触达方式（通知渠道）选项 */
const channelOptions = ref<NotifyChannelOption[]>([])

/** 已勾选的通知渠道ID（字符串数组，提交时转成逗号串） */
const selectedChannelIds = ref<string[]>([])

// =========== 告警规则查询相关 ===========

/**查询参数对象*/
const queryParams = ref<AlarmRuleQuery>({
  pageNum: 1,
  pageSize: 10,
  orderByColumn: 'id',
  isAsc: 'desc',
  ruleName: undefined,
  algoId: undefined,
  alarmType: undefined,
  level: undefined,
  status: undefined,
  searchValue: undefined
})

/** 告警规则搜索按钮操作 */
const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

/** 告警规则重置按钮操作 */
const resetQuery = () => {
  queryFormRef.value?.resetFields()
  handleQuery()
}

// =========== 告警规则表格数据相关 ===========
/**表格加载状态*/
const isLoading = ref(true)
/**数据列表*/
const alarmRuleList = ref<AlarmRuleVo[]>([])
/**总记录数*/
const total = ref(0)
/**表格实例*/
const alarmRuleTableRef = ref()
/**选中的数据项*/
const selectionItems = ref<AlarmRuleVo[]>([])

/** 表格多选事件处理 */
const handleSelectionChange = (selection: AlarmRuleVo[]) => {
  selectionItems.value = selection
}

/** 查询告警规则列表 */
const getList = async () => {
  isLoading.value = true
  const [err, data] = await pageAlarmRules(queryParams.value)
  if (!err) {
    alarmRuleList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

/** 删除告警规则操作 */
const handleDelete = async (row?: AlarmRuleVo) => {
  const idsToDelete = row ? [row.id] : selectionItems.value.map((item) => item.id)
  if (idsToDelete.length === 0) return
  const itemsToDelete = row ? row.ruleName || row.id : selectionItems.value.map((item) => item.ruleName || item.id).join(', ')

  const [confirmErr] = await showConfirm(`${t('是否确认删除')}${itemsToDelete}`)
  if (confirmErr) return

  const [deleteErr] = await deleteAlarmRules(idsToDelete)
  if (!deleteErr) {
    showMsgSuccess(t('message.deleteSuccess'))
    await getList()
  }
}

// =========== 告警规则表单相关 ===========
/**初始表单数据*/
const initFormData: AlarmRuleBo = {
  id: undefined,
  ruleName: undefined,
  algoId: undefined,
  alarmType: undefined,
  level: '2',
  dedupWindowMinutes: undefined,
  minConfidence: undefined,
  consecutiveHits: 2,
  judgeWindowMinutes: 10,
  notifyChannelIds: undefined,
  status: '1',
  remark: undefined
}

/** 去重窗口滑块值（分钟，0=系统默认→提交时转 undefined） */
const dedupWindowSlider = computed<number>({
  get: () => form.value.dedupWindowMinutes ?? 0,
  set: (val) => {
    form.value.dedupWindowMinutes = val > 0 ? val : undefined
  }
})

/** 最低置信度滑块值（百分比 0-100，0=不限制→提交时转 undefined） */
const minConfidenceSlider = computed<number>({
  get: () => (form.value.minConfidence != null ? Math.round(form.value.minConfidence * 100) : 0),
  set: (val) => {
    form.value.minConfidence = val > 0 ? val / 100 : undefined
  }
})

/**表单引用*/
const alarmRuleFormRef = ref<ElFormInstance>()
/**表单提交按钮加载状态*/
const buttonLoading = ref(false)
/**对话框配置对象*/
const dialog = ref<DialogState>({
  visible: false,
  title: ''
})
/**表单数据对象*/
const form = ref<AlarmRuleBo>({ ...initFormData })
/**表单校验规则*/
const rules = ref<ElFormRules>({
  ruleName: [{ required: true, message: t('ruleName cannot be empty', '规则名称不能为空'), trigger: 'blur' }],
  algoId: [{ required: true, message: t('algo cannot be empty', '识别算法不能为空'), trigger: 'change' }],
  alarmType: [{ required: true, message: t('alarmType cannot be empty', '识别结果不能为空'), trigger: 'change' }],
  level: [{ required: true, message: t('level cannot be empty', '告警等级不能为空'), trigger: 'change' }],
  consecutiveHits: [{ required: true, message: t('consecutiveHits cannot be empty', '连续命中次数不能为空'), trigger: 'blur' }],
  judgeWindowMinutes: [{ required: true, message: t('judgeWindowMinutes cannot be empty', '判定窗口不能为空'), trigger: 'blur' }]
})

/**
 * 刷新识别结果下拉项
 * <p>
 * 先取该算法下已被其他规则占用的编码，从目录里剔除，剩下的才是可选项。
 * 编辑存量规则时，自身占用的编码要保留（excludeRuleId 传自身ID）。
 * @param algoId 识别算法ID
 */
const refreshResultOptions = async (algoId: string | number) => {
  resultOptions.value = []
  if (!algoId) return
  // 识别结果来自「算法仓 > 算法结果」里该算法名下已启用的结果（b_ai_result），按算法ID查询。
  const [catalogErr, catalogData] = await listEnabledResultsByAlgoId(algoId)
  const catalog = catalogErr ? [] : catalogData || []
  const [err, occupied] = await listOccupiedResults(algoId, form.value.id)
  const occupiedList = err ? [] : occupied || []
  resultOptions.value = catalog
    .filter((item) => !occupiedList.includes(item.resultCode))
    .map((item) => ({ label: item.resultName || item.resultCode, value: item.resultCode }))
}

/** 切换识别算法：识别结果必须重选，不能留着上一个算法的编码 */
const handleAlgoChange = async (algoId: string | number) => {
  form.value.alarmType = undefined
  await refreshResultOptions(algoId)
}

/** 告警规则表单重置 */
const reset = () => {
  form.value = { ...initFormData }
  resultOptions.value = []
  selectedChannelIds.value = []
  alarmRuleFormRef.value?.resetFields()
}

/** 取消告警规则编辑 */
const cancel = () => {
  reset()
  dialog.value.visible = false
}

/** 加载算法选项与触达方式选项 */
const loadOptions = async () => {
  // 算法下拉直接用后端的启用算法选项（value=算法ID），不再按名称匹配
  const [algoErr, algoData] = await listAlgoOptions()
  if (!algoErr) {
    algoOptions.value = algoData || []
  }
  // 只列「启用且参数齐全」的渠道：参数不齐的渠道选了也发不出去，不能让用户选
  const [channelErr, channelData] = await listAvailableChannels()
  if (!channelErr) {
    channelOptions.value = channelData || []
  }
}

/** 新增告警规则操作 */
const handleAdd = () => {
  reset()
  dialog.value.visible = true
  dialog.value.title = `${t('新增')}${t('告警规则')}`
}

/** 修改告警规则操作 */
const handleUpdate = async (row: AlarmRuleVo) => {
  reset()
  const [err, data] = await getAlarmRule(row.id)
  if (!err && data) {
    Object.assign(form.value, data)
    // 存量规则的算法可能已被停用，不在选项里就补一个，否则下拉框显示空
    if (data.algoId && !algoOptions.value.some((opt) => String(opt.value) === String(data.algoId))) {
      algoOptions.value.unshift({ label: data.algoName || String(data.algoId), value: data.algoId })
    }
    selectedChannelIds.value = data.notifyChannelIds ? data.notifyChannelIds.split(',').filter(Boolean) : []
    // 存量规则引用的渠道可能已被停用或参数被清空，不在「可用」列表里就补上，否则回显空白
    const missingChannelIds = selectedChannelIds.value.filter(
      (id) => !channelOptions.value.some((opt) => String(opt.id) === String(id))
    )
    if (missingChannelIds.length > 0) {
      const [allErr, allData] = await listEnabledChannels()
      if (!allErr) {
        ;(allData || []).forEach((channel) => {
          if (missingChannelIds.includes(String(channel.id))) {
            channelOptions.value.push(channel)
          }
        })
      }
    }
    await refreshResultOptions(data.algoId)
    // 自身占用的结果要能回显（原来从已删除的前端硬编码表里找名字，现在直接按编码补回选项）
    if (data.alarmType && !resultOptions.value.some((opt) => opt.value === data.alarmType)) {
      resultOptions.value.unshift({ label: data.alarmType, value: data.alarmType })
    }
    dialog.value.visible = true
    dialog.value.title = `${t('修改')}${t('告警规则')}`
  }
}

/** 提交告警规则表单 */
const submitForm = async () => {
  const [validateErr] = await toValidate(alarmRuleFormRef)
  if (validateErr) return

  // 保存前先查一次占用，能给出「已被规则 X 占用」而不是等后端抛异常
  const [occupyErr, occupant] = await getResultOccupant(form.value.algoId!, form.value.alarmType!, form.value.id)
  if (!occupyErr && occupant) {
    showMsgError(`${t('该识别结果已被规则')}「${occupant.ruleName}」${t('占用，一个识别结果只能配一条规则')}`)
    return
  }

  form.value.notifyChannelIds = selectedChannelIds.value.length > 0 ? selectedChannelIds.value.join(',') : undefined

  buttonLoading.value = true
  let err: Error | null, data: any
  if (form.value.id) {
    ;[err, data] = await updateAlarmRule(form.value)
  } else {
    ;[err, data] = await addAlarmRule(form.value)
  }
  if (!err) {
    showMsgSuccess(form.value.id ? t('message.updateSuccess') : t('message.addSuccess'))

    dialog.value.visible = false
    await getList()
  }
  buttonLoading.value = false
}

/**
 * 告警规则启用禁用状态修改
 * <p>
 * 走专用接口 updateRuleStatus：后端在启用前会再校验一次
 * 「算法 + 识别结果」是否已被别的规则占用，直接调 updateAlarmRule 会绕过这层校验。
 */
const handleStatusChange = async (row: AlarmRuleVo) => {
  const text = isTrue(row.status) ? t('启用') : t('停用')
  const [confirmErr] = await showConfirm(`${t('是否确认')}${text}${row.ruleName || row.id}?`)
  if (confirmErr) {
    row.status = toggleStatus(row.status)
    return
  }
  const [updateErr] = await updateRuleStatus(row.id, row.status)
  if (!updateErr) {
    showMsgSuccess(`${text}${t('成功')}`)
  } else {
    row.status = toggleStatus(row.status)
  }
}

/**详情字段配置 */
const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'id', label: t('id', '主键id') },
  { prop: 'ruleName', label: t('ruleName', '规则名称') },
  { prop: 'algoName', label: t('识别算法') },
  { prop: 'alarmTypeName', label: t('识别结果') },
  { prop: 'level', label: t('level', '告警等级'), type: 'dict', dictOptions: workorder_alarm_level },
  { prop: 'minConfidence', label: t('最低置信度'), formatter: (row: any) => (row.minConfidence != null ? (row.minConfidence * 100).toFixed(0) + '%' : t('不限制')) },
  { prop: 'consecutiveHits', label: t('连续命中次数（次）') },
  { prop: 'judgeWindowMinutes', label: t('判定窗口(分钟)') },
  { prop: 'dedupWindowMinutes', label: t('去重窗口（分钟）'), formatter: (row: any) => (row.dedupWindowMinutes != null ? row.dedupWindowMinutes + t('分钟') : t('系统默认')) },
  { prop: 'notifyChannelNames', label: t('触达方式') },
  { prop: 'status', label: t('status', '状态'), type: 'dict', dictOptions: sys_enable_status },
  { prop: 'remark', label: t('remark', '备注') },
  { prop: 'createTime', label: t('createTime', '创建时间'), type: 'datetime' }
])

// =========== 生命周期 ===========
/**初始化告警规则数据列表*/
onMounted(async () => {
  await loadOptions()
  getList()
})
/**页面激活时刷新告警规则列表*/
onActivated(() => {
  if (isLoading.value) return
  getList()
})
</script>

<style scoped>
.alarm-rule-slider-item :deep(.el-form-item__content) {
  display: flex;
  flex-direction: column;
  align-items: stretch;
}

.alarm-rule-slider-item :deep(.el-slider) {
  width: 100%;
  /* 刻度文字定位在滑块下方，不占据滑块本身高度；额外留白避免说明文字压住刻度。 */
  margin-bottom: 24px;
}

.alarm-rule-slider-help {
  align-self: flex-start;
  line-height: 1.5;
  white-space: normal;
}

.alarm-rule-help {
  line-height: 1.5;
  white-space: normal;
  padding-left: 8px;
  margin-bottom: 8px;
}
</style>

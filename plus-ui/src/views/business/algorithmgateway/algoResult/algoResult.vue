<!-- 算法网关 - 算法结果（登记算法可返回的结果，与告警等级的对应在告警规则里配） -->
<template>
  <div>
    <!-- 算法结果查询栏（所属算法 / 编码或名称） -->
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormSelect label="所属算法" v-model="queryParams.algoId" prop="algoId" :options="algoSelectOptions" @change="handleQuery"></AFormSelect>
      <AFormInput label="编码或名称" v-model="queryParams.searchValue" prop="searchValue" @input="handleQuery"></AFormInput>
    </ASearchForm>

    <el-alert
      class="mb-2"
      type="info"
      :closable="false"
      show-icon
      :title="
        t(
          'algoResultTip',
          '这里只登记算法能返回哪些结果，不决定告警等级。结果与告警等级的对应关系在「火情告警 > 告警规则配置」中配置；同一算法下结果编码唯一。'
        )
      "
    />

    <el-row :gutter="10">
      <!-- 左侧：算法列表（选中项与查询条件同一状态） -->
      <el-col :span="5">
        <el-card shadow="hover" class="algo-side">
          <template #header>
            <div class="flex justify-between items-center">
              <span>{{ t('算法') }}</span>
              <span class="text-xs text-gray-400">{{ algoList.length }}</span>
            </div>
          </template>
          <div
            v-for="algo in algoList"
            :key="algo.id"
            class="algo-item"
            :class="{ 'algo-item-active': queryParams.algoId === algo.id }"
            @click="handleSelectAlgo(algo.id)"
          >
            <span class="algo-name">{{ algo.configName }}</span>
            <span class="algo-version">{{ algo.version }}</span>
          </div>
          <el-empty v-if="algoList.length === 0" :description="t('暂无算法')" :image-size="60" />
        </el-card>
      </el-col>

      <!-- 右侧：结果表格 -->
      <el-col :span="19">
        <el-card shadow="hover">
          <template #header>
            <el-row :gutter="10" class="mb-2">
              <el-col :span="1.5" v-permi="['fire:algoResult:add']">
                <el-button type="primary" plain icon="Plus" @click="handleAdd">{{ t('新增') }}</el-button>
              </el-col>
              <TableToolbar
                v-model:showSearch="showSearch"
                @reset-query="resetQuery"
                @query-table="getList"
                :table-columns="detailFields"
                :table-data="resultList"
              ></TableToolbar>
            </el-row>
          </template>

          <el-table ref="resultTableRef" v-loading="isLoading" :data="resultList" :height="tableHeight" stripe>
            <el-table-column :label="t('algoName', '所属算法')" prop="algoName" align="center" min-width="130" show-overflow-tooltip />
            <el-table-column :label="t('resultCode', '结果编码')" prop="resultCode" align="center" width="120" />
            <el-table-column :label="t('resultName', '结果名称')" prop="resultName" align="center" width="120" />
            <el-table-column :label="t('meaning', '含义说明')" prop="meaning" align="center" min-width="160" show-overflow-tooltip />
            <el-table-column :label="t('ruleCount', '关联规则数')" prop="ruleCount" align="center" width="100" />
            <el-table-column :label="t('status', '状态')" prop="status" align="center" width="90">
              <template #default="{ row }">
                <DictTag :options="resultStatusOptions" :value="row.status" />
              </template>
            </el-table-column>
            <el-table-column :label="t('操作')" align="center" fixed="right" width="180">
              <template #default="{ row }">
                <el-tooltip :content="t('修改')" placement="top">
                  <el-button v-permi="['fire:algoResult:update']" link type="success" icon="Edit" @click="handleUpdate(row)"></el-button>
                </el-tooltip>
                <el-tooltip :content="isEnabled(row.status) ? t('停用') : t('启用')" placement="top">
                  <el-button
                    v-permi="['fire:algoResult:update']"
                    link
                    :type="isEnabled(row.status) ? 'danger' : 'primary'"
                    :icon="isEnabled(row.status) ? 'CircleClose' : 'CircleCheck'"
                    @click="handleStatusChange(row)"
                  ></el-button>
                </el-tooltip>
                <el-tooltip :content="t('删除')" placement="top">
                  <el-button v-permi="['fire:algoResult:delete']" link type="danger" icon="Delete" @click="handleDelete(row)"></el-button>
                </el-tooltip>
              </template>
            </el-table-column>
          </el-table>

          <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
        </el-card>
      </el-col>
    </el-row>

    <!-- 算法结果登记/修改弹窗 -->
    <AModal v-model="dialog.visible" :title="dialog.title" :loading="buttonLoading" @confirm="submitForm" @cancel="cancel">
      <el-form ref="resultFormRef" :model="form" :rules="rules" label-width="auto">
        <el-row :gutter="10">
          <AFormSelect label="所属算法" v-model="form.algoId" prop="algoId" :options="algoSelectOptions" :disabled="!!form.id" span="auto"></AFormSelect>
          <AFormInput label="结果编码" v-model="form.resultCode" :maxlength="50" prop="resultCode" span="auto"></AFormInput>
          <AFormInput label="结果名称" v-model="form.resultName" :maxlength="50" prop="resultName" span="auto"></AFormInput>
          <AFormRadio label="状态" v-model="form.status" prop="status" :options="resultStatusOptions" span="auto"></AFormRadio>
          <AFormInput label="含义说明" v-model="form.meaning" type="textarea" :maxlength="255" prop="meaning" span="24"></AFormInput>
        </el-row>
        <el-alert
          v-if="form.id"
          class="mt-2"
          type="warning"
          :closable="false"
          :title="t('编辑态不允许更换所属算法，如需换算法请在新算法下重新登记该结果')"
        />
      </el-form>
    </AModal>
  </div>
</template>

<script setup lang="ts" name="AlgoResult">
import {
  pageAlgoResults,
  getAlgoResult,
  addAlgoResult,
  updateAlgoResult,
  deleteAlgoResults,
  changeAlgoResultStatus
} from '@/api/business/algorithmgateway/algoResult/algoResultApi'
import { ALGO_RESULT_STATUS_FALLBACK } from '@/api/business/algorithmgateway/algoResult/algoResultTypes'
import type { AlgoResultQuery, AlgoResultBo, AlgoResultVo } from '@/api/business/algorithmgateway/algoResult/algoResultTypes'
import { optionAlgos } from '@/api/business/algorithmgateway/algo/algoApi'
import type { AlgoVo } from '@/api/business/algorithmgateway/algo/algoTypes'
import { toValidate } from '@/utils/to'
import { showMsgSuccess, showConfirm } from '@/utils/modal'

/** 字典：启用状态 */
const { sys_enable_status } = useDict('sys_enable_status')

const { t } = useI18n()

const { tableHeight, queryFormRef, showSearch } = useTableHeight()

// =========== 查询相关 ===========
/** 查询参数 */
const queryParams = ref<AlgoResultQuery>({
  pageNum: 1,
  pageSize: 10,
  orderByColumn: 'id',
  isAsc: 'desc',
  algoId: undefined,
  status: undefined,
  searchValue: undefined
})

/** 结果状态选项（字典 sys_enable_status 优先，未初始化时用兜底：1启用 0停用） */
const resultStatusOptions = computed<DictItem[]>(() => (sys_enable_status.length ? sys_enable_status : ALGO_RESULT_STATUS_FALLBACK))

/** 左侧算法列表 */
const algoList = ref<AlgoVo[]>([])

/** 算法下拉选项（value=算法ID，存储与查询一律用ID） */
const algoSelectOptions = computed<Array<{ label: string; value: string | number }>>(() =>
  algoList.value.map((algo) => ({ label: `${algo.configName} ${algo.version}`, value: algo.id }))
)

/** 查询 */
const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置 */
const resetQuery = () => {
  queryFormRef.value?.resetFields()
  handleQuery()
}

/** 左侧点击算法：与查询条件同一状态 */
const handleSelectAlgo = (algoId: string | number) => {
  queryParams.value.algoId = queryParams.value.algoId === algoId ? undefined : algoId
  handleQuery()
}

// =========== 列表相关 ===========
/** 加载状态 */
const isLoading = ref(true)
/** 列表数据 */
const resultList = ref<AlgoResultVo[]>([])
/** 总记录数 */
const total = ref(0)
/** 表格实例 */
const resultTableRef = ref()

/** 查询算法结果列表 */
const getList = async () => {
  isLoading.value = true
  const [err, data] = await pageAlgoResults(queryParams.value)
  if (!err) {
    resultList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

/** 查询左侧算法列表 */
const loadAlgos = async () => {
  const [err, data] = await optionAlgos()
  if (!err) {
    algoList.value = data
  }
}

/** 是否启用 */
const isEnabled = (status?: string): boolean => status === '1'

// =========== 表单相关 ===========
/** 初始表单 */
const initFormData: AlgoResultBo = {
  id: undefined,
  algoId: undefined,
  resultCode: undefined,
  resultName: undefined,
  meaning: undefined,
  status: '1'
}

/** 表单引用 */
const resultFormRef = ref<ElFormInstance>()
/** 提交加载 */
const buttonLoading = ref(false)
/** 弹窗状态 */
const dialog = ref<DialogState>({ visible: false, title: '' })
/** 表单数据 */
const form = ref<AlgoResultBo>({ ...initFormData })

/** 校验规则 */
const rules = ref<ElFormRules>({
  algoId: [{ required: true, message: t('所属算法不能为空'), trigger: 'change' }],
  resultCode: [
    { required: true, message: t('结果编码不能为空'), trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_-]+$/, message: t('结果编码只能是字母、数字、下划线或中划线'), trigger: 'blur' }
  ],
  resultName: [{ required: true, message: t('结果名称不能为空'), trigger: 'blur' }],
  status: [{ required: true, message: t('状态不能为空'), trigger: 'change' }]
})

/** 重置表单 */
const reset = () => {
  form.value = { ...initFormData }
  // 默认带上左侧当前选中的算法，减少一次选择
  form.value.algoId = queryParams.value.algoId
  resultFormRef.value?.resetFields()
}

/** 取消 */
const cancel = () => {
  reset()
  dialog.value.visible = false
}

/** 新增 */
const handleAdd = () => {
  reset()
  dialog.value.visible = true
  dialog.value.title = `${t('新增')}${t('算法结果')}`
}

/** 修改 */
const handleUpdate = async (row: AlgoResultVo) => {
  reset()
  const [err, data] = await getAlgoResult(row.id)
  if (!err) {
    Object.assign(form.value, data)
    dialog.value.visible = true
    dialog.value.title = `${t('修改')}${t('算法结果')}`
  }
}

/** 提交 */
const submitForm = async () => {
  const [validateErr] = await toValidate(resultFormRef)
  if (validateErr) return

  buttonLoading.value = true
  let err: Error | null
  if (form.value.id) {
    ;[err] = await updateAlgoResult(form.value)
  } else {
    ;[err] = await addAlgoResult(form.value)
  }
  if (!err) {
    showMsgSuccess(form.value.id ? t('修改成功') : t('新增成功'))
    dialog.value.visible = false
    await getList()
  }
  buttonLoading.value = false
}

// =========== 行操作 ===========
/** 启用/停用（被规则引用时后端拒绝） */
const handleStatusChange = async (row: AlgoResultVo) => {
  const enable = !isEnabled(row.status)
  const actionText = enable ? t('启用') : t('停用')
  const extra = enable ? '' : t('（被告警规则引用时不允许停用）')
  const [confirmErr] = await showConfirm(`${t('是否确认')}${actionText}${row.resultName || row.resultCode}${extra}`)
  if (confirmErr) return

  const [opErr] = await changeAlgoResultStatus(row.id, enable ? '1' : '0')
  if (!opErr) {
    showMsgSuccess(`${actionText}${t('成功')}`)
    await getList()
  }
}

/** 删除（被规则引用时后端拒绝） */
const handleDelete = async (row: AlgoResultVo) => {
  const [confirmErr] = await showConfirm(`${t('是否确认删除结果')}${row.resultName || row.resultCode}?`)
  if (confirmErr) return
  const [deleteErr] = await deleteAlgoResults([row.id])
  if (!deleteErr) {
    showMsgSuccess(t('删除成功'))
    await getList()
  }
}

// =========== 详情字段（供列设置） ===========
const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'algoName', label: t('algoName', '所属算法') },
  { prop: 'resultCode', label: t('resultCode', '结果编码') },
  { prop: 'resultName', label: t('resultName', '结果名称') },
  { prop: 'meaning', label: t('meaning', '含义说明') },
  { prop: 'ruleCount', label: t('ruleCount', '关联规则数') },
  { prop: 'status', label: t('status', '状态') }
])

// =========== 生命周期 ===========
onMounted(() => {
  loadAlgos()
  getList()
})

onActivated(() => {
  if (isLoading.value) return
  getList()
})
</script>

<style scoped>
/* 左侧算法列表：选中项高亮，与查询条件同步 */
.algo-side :deep(.el-card__body) {
  padding: 8px;
  max-height: 520px;
  overflow-y: auto;
}
.algo-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 10px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 13px;
}
.algo-item:hover {
  background: var(--el-fill-color-light);
}
.algo-item-active {
  background: var(--el-color-primary-light-9);
  color: var(--el-color-primary);
  font-weight: 600;
}
.algo-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.algo-version {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  margin-left: 8px;
}
</style>

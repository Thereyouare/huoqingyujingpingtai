<!-- 算法网关 - 算法目录管理（算法名称+版本唯一，不做熔断/备份/配额） -->
<template>
  <div>
    <!-- 算法目录查询栏（算法名称 / 适用场景 / 状态 / 关键词） -->
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="算法名称" v-model="queryParams.configName" prop="configName" @input="handleQuery"></AFormInput>
      <AFormSelect label="适用场景" v-model="queryParams.sceneTags" prop="sceneTags" :options="sceneOptions" @change="handleQuery"></AFormSelect>
      <AFormSelect label="状态" v-model="queryParams.status" prop="status" :options="statusOptions" @change="handleQuery"></AFormSelect>
      <AFormInput label="关键词" v-model="queryParams.searchValue" prop="searchValue" @input="handleQuery"></AFormInput>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5" v-permi="['fire:aiConfig:add']">
            <el-button type="primary" plain icon="Plus" @click="handleAdd">{{ t('新增') }}</el-button>
          </el-col>
          <TableToolbar
            v-model:showSearch="showSearch"
            @reset-query="resetQuery"
            @query-table="getList"
            :table-columns="detailFields"
            :table-data="algoList"
          ></TableToolbar>
        </el-row>

        <!-- 状态页签：只有三个状态，没有「熔断中」 -->
        <el-tabs v-model="activeStatus" @tab-change="handleTabChange">
          <el-tab-pane :label="t('全部')" name="all" />
          <el-tab-pane :label="`${t('启用')} (${statusCount.enabled})`" name="1" />
          <el-tab-pane :label="`${t('停用')} (${statusCount.disabled})`" name="2" />
          <el-tab-pane :label="`${t('草稿')} (${statusCount.draft})`" name="0" />
        </el-tabs>
      </template>

      <el-alert
        class="mb-2"
        type="info"
        :closable="false"
        show-icon
        :title="
          t(
            'algorithmCatalogTip',
            '算法目录：登记平台可用的识别能力（算法名称/版本/适用场景/接口/超时）。同一算法名称下可配置多个版本，但同一时刻只允许一个版本启用；告警规则与抽帧策略按算法ID关联，与版本无关。'
          )
        "
      />

      <!-- 算法目录表格 -->
      <el-table ref="algoTableRef" v-loading="isLoading" :data="algoList" :height="tableHeight" stripe>
        <el-table-column :label="t('configName', '算法名称')" prop="configName" align="center" min-width="150" show-overflow-tooltip />
        <el-table-column :label="t('version', '版本')" prop="version" align="center" width="90" />
        <el-table-column :label="t('platform', '平台')" prop="platform" align="center" width="100">
          <template #default="{ row }">
            <DictTag :options="fire_ai_platform" :value="row.platform" />
          </template>
        </el-table-column>
        <el-table-column :label="t('sceneTags', '适用场景')" prop="sceneTags" align="center" min-width="140">
          <template #default="{ row }">{{ formatSceneTags(row.sceneTags, sceneOptions) || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('timeoutAndRetry', '超时/重试')" align="center" width="110">
          <template #default="{ row }">{{ row.timeout }}s / {{ row.retryTimes }}{{ t('次') }}</template>
        </el-table-column>
        <el-table-column :label="t('resultCount', '结果数')" prop="resultCount" align="center" width="80" />
        <el-table-column :label="t('referenceCount', '被引用')" prop="referenceCount" align="center" width="80" />
        <el-table-column :label="t('status', '状态')" prop="status" align="center" width="90">
          <template #default="{ row }">
            <DictTag :options="statusOptions" :value="row.status" />
          </template>
        </el-table-column>
        <el-table-column :label="t('createTime', '创建时间')" prop="createTime" align="center" width="105" />
        <el-table-column :label="t('操作')" align="center" fixed="right" width="180">
          <template #default="{ row }">
            <el-tooltip :content="t('修改')" placement="top">
              <el-button v-permi="['fire:aiConfig:update']" link type="success" icon="Edit" @click="handleUpdate(row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="isEnabled(row.status) ? t('停用') : t('启用')" placement="top">
              <el-button
                v-permi="['fire:aiConfig:update']"
                link
                :type="isEnabled(row.status) ? 'danger' : 'primary'"
                :icon="isEnabled(row.status) ? 'CircleClose' : 'CircleCheck'"
                @click="handleStatusChange(row)"
              ></el-button>
            </el-tooltip>
            <el-tooltip :content="t('删除')" placement="top">
              <el-button v-permi="['fire:aiConfig:delete']" link type="danger" icon="Delete" @click="handleDelete(row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <!-- 算法登记/修改弹窗：基础信息 + 输入参数 / 鉴权与传输 / 输出参数 三个页签 -->
    <AModal
      v-model="dialog.visible"
      :title="dialog.title"
      :loading="buttonLoading"
      :confirm-disabled="paramJsonInvalid"
      width="1080px"
      @confirm="submitForm"
      @cancel="cancel"
    >
      <el-tabs v-model="activeTab">
        <!-- 基础信息常显：改参数前先确认配的是哪个算法，不必来回切页签 -->
        <el-tab-pane :label="t('基础信息')" name="base">
          <el-form ref="algoFormRef" :model="form" :rules="rules" label-width="auto">
            <el-divider content-position="left">{{ t('算法基础') }}</el-divider>
            <el-row :gutter="10">
              <AFormInput label="算法名称" v-model="form.configName" :maxlength="100" prop="configName" span="auto"></AFormInput>
              <AFormInput label="版本" v-model="form.version" :maxlength="20" prop="version" span="auto"></AFormInput>
              <AFormCheckbox label="适用场景" v-model="sceneArray" :options="sceneOptions" prop="sceneTags" span="24"></AFormCheckbox>
            </el-row>

            <el-divider content-position="left">{{ t('接口与超时') }}</el-divider>
            <el-row :gutter="10">
              <AFormSelect label="AI平台" v-model="form.platform" prop="platform" :options="fire_ai_platform" span="auto"></AFormSelect>
              <AFormInput label="接口地址" v-model="form.apiUrl" :maxlength="500" prop="apiUrl" span="auto"></AFormInput>
              <AFormInput label="应用ID" v-model="form.appId" :maxlength="100" prop="appId" span="auto"></AFormInput>
              <AFormInput label="应用密钥" v-model="form.appKey" type="password" :maxlength="500" prop="appKey" span="auto"></AFormInput>
              <AFormInput
                label="区域"
                v-model="form.region"
                :maxlength="2"
                prop="region"
                span="auto"
                tooltip="两位大写省份拼音缩写，如 BJ、HE（后端必填）"
              ></AFormInput>
              <AFormInput
                v-if="isTelePlatform"
                label="设备UUID"
                v-model="form.deviceUuid"
                :maxlength="100"
                prop="deviceUuid"
                span="auto"
              ></AFormInput>
              <AFormInput label="超时时间(秒)" v-model="form.timeout" type="number" prop="timeout" span="auto"></AFormInput>
              <AFormInput label="重试次数(次)" v-model="form.retryTimes" type="number" prop="retryTimes" span="auto"></AFormInput>
              <AFormRadio label="状态" v-model="form.status" prop="status" :options="statusOptions" span="auto"></AFormRadio>
              <el-col :span="24">
                <el-button v-if="form.id" link type="warning" icon="Connection" :loading="testLoading" @click="handleTest(form.id)">
                  {{ t('测试连接') }}
                </el-button>
                <span v-if="testResult" class="ml-2 text-xs">{{ testResult }}</span>
              </el-col>
            </el-row>

            <el-divider content-position="left">{{ t('备注') }}</el-divider>
            <el-row :gutter="10">
              <AFormInput label="备注" v-model="form.remark" type="textarea" :maxlength="255" prop="remark" span="24"></AFormInput>
            </el-row>
          </el-form>
        </el-tab-pane>

        <!-- 三个配置页签依赖算法主键：新增时先存基础信息，再回来配参数 -->
        <el-tab-pane v-if="form.id" :label="t('输入参数')" name="param">
          <AiParamPanel ref="paramPanelRef" :config-id="configId" :http-method="authMethod" :content-type="authContentType" />
        </el-tab-pane>
        <el-tab-pane v-if="form.id" :label="t('鉴权与传输')" name="auth">
          <AiAuthPanel
            ref="authPanelRef"
            :config-id="configId"
            :config-edit-time="algoUpdateTime"
            :get-param-paths="getAuthParamPaths"
            :get-param-values="getAuthParamValues"
            @changed="handleAuthChanged"
          />
        </el-tab-pane>
        <el-tab-pane v-if="form.id" :label="t('输出参数')" name="output">
          <AiOutputPanel ref="outputPanelRef" :config-id="configId" />
        </el-tab-pane>
      </el-tabs>

      <el-alert
        v-if="!form.id"
        class="mb-2"
        type="info"
        :closable="false"
        show-icon
        :title="t('保存算法基础信息后，才能配置输入参数、鉴权与传输、输出参数')"
      />

      <!-- 底部固定操作区：上传调试图片 + 接口调试（走后端真实调试接口，有未保存修改时置灰） -->
      <div v-if="form.id" class="dialog-action-bar">
        <div class="flex items-center gap-2">
          <input ref="debugFileRef" type="file" accept="image/*" class="hidden" @change="handleDebugFileChange" />
          <el-button icon="Upload" @click="pickDebugFile">{{ t('上传调试图片') }}</el-button>
          <span class="text-xs" :class="debugFileBase64 ? 'text-gray-600' : 'text-orange-500'">{{ debugFileLabel }}</span>
        </div>
        <div class="flex items-center gap-2">
          <span class="text-xs" :class="debugDisabled ? 'text-red-500' : 'text-gray-500'">{{ debugTip }}</span>
          <el-button v-permi="['fire:aiConfig:debug']" type="primary" plain icon="Promotion" :disabled="debugDisabled" @click="openDebug">
            {{ t('接口调试') }}
          </el-button>
        </div>
      </div>
    </AModal>

    <!-- 接口调试结果：与配置分开一个弹窗，免得上屏回显把表单挤得看不出重点；
       弹窗按已落库配置调后端调试接口，回显请求/响应/解析/结论四段真实结果 -->
    <AiDebugDialog
      v-model="debugVisible"
      :config-id="configId"
      :config-edit-time="debugEditTime"
      :file-name="debugFileName"
      :file-base64="debugFileBase64"
    />

    <!-- 算法详情 -->
    <ADetail v-model="viewDialog.visible" :title="viewDialog.title" :data="viewData" :fields="detailFields" />
  </div>
</template>

<script setup lang="ts" name="Algo">
import { pageAlgos, getAlgo, addAlgo, updateAlgo, deleteAlgos, enableAlgo, disableAlgo, testAlgo } from '@/api/business/algorithmgateway/algo/algoApi'
import { formatSceneTags, ALGO_SCENE_FALLBACK, ALGO_STATUS_FALLBACK } from '@/api/business/algorithmgateway/algo/algoTypes'
import type { AlgoQuery, AlgoBo, AlgoVo } from '@/api/business/algorithmgateway/algo/algoTypes'
import { AI_DEBUG_IMAGE_MAX_BYTES } from '@/api/business/algorithmgateway/param/aiParamTypes'
import { getAiAuth, saveParamTree, updateAiAuth, saveOutputConfig } from '@/api/business/algorithmgateway/param/aiParamApi'
import AiParamPanel from './AiParamPanel.vue'
import AiAuthPanel from './AiAuthPanel.vue'
import AiOutputPanel from './AiOutputPanel.vue'
import AiDebugDialog from './AiDebugDialog.vue'
import { toValidate } from '@/utils/to'
import { showMsgSuccess, showConfirm, showAlertSuccess, showAlertWarning, showMsgWarning } from '@/utils/modal'

/** 字典：平台 / 算法状态 / 适用场景 / 调用方式 */
const { fire_ai_platform, algo_status, algo_scene } = useDict('fire_ai_platform', 'algo_status', 'algo_scene')

const { t } = useI18n()

// 表格高度处理
const { tableHeight, queryFormRef, showSearch } = useTableHeight()

// =========== 查询相关 ===========
/** 状态页签：all/0草稿/1启用/2停用 */
const activeStatus = ref<string>('all')

/** 查询参数 */
const queryParams = ref<AlgoQuery>({
  pageNum: 1,
  pageSize: 10,
  orderByColumn: 'id',
  isAsc: 'desc',
  configName: undefined,
  sceneTags: undefined,
  status: undefined,
  searchValue: undefined
})

/** 状态选项（字典优先，字典未初始化时用兜底） */
const statusOptions = computed<DictItem[]>(() => (algo_status.length ? algo_status : ALGO_STATUS_FALLBACK))

/** 场景选项（字典优先，字典未初始化时用兜底） */
const sceneOptions = computed<DictItem[]>(() => (algo_scene.length ? algo_scene : ALGO_SCENE_FALLBACK))

/** 页签上的状态计数 */
const statusCount = reactive({ draft: 0, enabled: 0, disabled: 0 })

/** 查询 */
const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置 */
const resetQuery = () => {
  activeStatus.value = 'all'
  queryParams.value.status = undefined
  queryFormRef.value?.resetFields()
  handleQuery()
}

/** 页签切换：把页签值当作状态过滤条件 */
const handleTabChange = (name: string | number) => {
  queryParams.value.status = name === 'all' ? undefined : String(name)
  handleQuery()
}

// =========== 列表相关 ===========
/** 加载状态 */
const isLoading = ref(true)
/** 列表数据 */
const algoList = ref<AlgoVo[]>([])
/** 总记录数 */
const total = ref(0)
/** 表格实例 */
const algoTableRef = ref()

/** 查询算法列表 */
const getList = async () => {
  isLoading.value = true
  const [err, data] = await pageAlgos(queryParams.value)
  if (!err) {
    algoList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

/**
 * 统计三个状态的数量（页签角标）
 * 用 pageSize=1 只取 total，避免为统计新增接口
 */
const loadStatusCount = async () => {
  const [draftErr, draftData] = await pageAlgos({ pageNum: 1, pageSize: 1, status: '0' })
  if (!draftErr) statusCount.draft = draftData.total
  const [enabledErr, enabledData] = await pageAlgos({ pageNum: 1, pageSize: 1, status: '1' })
  if (!enabledErr) statusCount.enabled = enabledData.total
  const [disabledErr, disabledData] = await pageAlgos({ pageNum: 1, pageSize: 1, status: '2' })
  if (!disabledErr) statusCount.disabled = disabledData.total
}

/** 状态是否为启用（只有 '1' 是启用） */
const isEnabled = (status?: string): boolean => status === '1'

// =========== 表单相关 ===========
/** 初始表单 */
const initFormData: AlgoBo = {
  id: undefined,
  configName: undefined,
  version: '1.0.0',
  sceneTags: undefined,
  platform: 'tele',
  apiUrl: undefined,
  appId: undefined,
  appKey: undefined,
  region: undefined,
  deviceUuid: undefined,
  timeout: 30,
  retryTimes: 0,
  status: '0',
  remark: undefined
}

/** 表单引用 */
const algoFormRef = ref<ElFormInstance>()
/** 提交按钮加载 */
const buttonLoading = ref(false)
/** 测试连接加载 */
const testLoading = ref(false)
/** 测试连接结果文案 */
const testResult = ref('')
/** 弹窗状态 */
const dialog = ref<DialogState>({ visible: false, title: '' })
/** 表单数据 */
const form = ref<AlgoBo>({ ...initFormData })
/** 适用场景多选数组（提交时拼成逗号串） */
const sceneArray = ref<string[]>([])

/** 是否 tele 平台（区域/设备UUID 只有电信星河需要） */
const isTelePlatform = computed<boolean>(() => form.value.platform === 'tele')

// =========== 配置页签 ===========
/** 当前页签：base 基础信息 / param 输入参数 / auth 鉴权与传输 / output 输出参数 */
const activeTab = ref<string>('base')
const paramPanelRef = ref<InstanceType<typeof AiParamPanel>>()
const authPanelRef = ref<InstanceType<typeof AiAuthPanel>>()
const outputPanelRef = ref<InstanceType<typeof AiOutputPanel>>()

/** 算法主键；三个配置页签只在已有主键时渲染，这里给 0 兜底让子组件 props 保持非空 */
const configId = computed<string | number>(() => form.value.id ?? 0)

/** 输入参数的 JSON 文本视图是否有语法错误：有则外层弹窗「确定」置灰，禁止带错误保存 */
const paramJsonInvalid = computed<boolean>(() => paramPanelRef.value?.jsonInvalid === true)

/** 输入的参数树是否已加载过：没加载过时无法判断有没有图片参数，按「需要图片」处理更安全 */
const paramPanelLoaded = ref(false)

// =========== 三个配置页签的回传同步 ===========

/** 鉴权页签回传的请求方法与格式，输入参数页签据此切默认编辑形态 */
const authMethod = ref<string>('2')
const authContentType = ref<string>('application/json')

/**
 * 鉴权页签改动后同步方法与格式，并让输入参数页签重载
 * 请求方法/格式变了，同一份参数该按 JSON 还是表单来编辑、键名该怎么写都不同
 */
const handleAuthChanged = (payload: { httpMethod?: string; contentType?: string }) => {
  authMethod.value = payload.httpMethod || '2'
  authContentType.value = payload.contentType || 'application/json'
  paramPanelRef.value?.load()
}

/**
 * 鉴权页请求头里「引用参数」的候选路径：现场从输入参数页签取
 * 参数树随时在改，不能缓存，所以用 getter 透传而不是传一个数组
 * @returns 参数全路径清单
 */
const getAuthParamPaths = (): string[] => paramPanelRef.value?.getParamPaths?.() || []
const getAuthParamValues = (): Record<string, string> => paramPanelRef.value?.getParamValues?.() || {}

// =========== 接口调试 ===========
const debugVisible = ref(false)
const debugEditTime = ref<string>('')
/** 算法的更新时间：表单里没有这个字段，单独存一份，调试时送后端与库里的 update_time 比对 */
const algoUpdateTime = ref<string>('')

/** 调试图片（父组件负责选图与大小校验，弹窗只负责发起调试与回显结果） */
const debugFileRef = ref<HTMLInputElement>()
const debugFileName = ref('')
const debugFileBase64 = ref('')
const debugFileSize = ref(0)

const debugFileLabel = computed<string>(() =>
  debugFileName.value ? `${debugFileName.value}（${Math.round(debugFileSize.value / 1024)} KB）` : t('未选择图片，调试需要一张图片')
)

/** 基础信息快照：脏数据判断的基准，改动前先存一份，保存成功后刷新 */
const baseSnapshot = ref<string>('')

/** 把参与比较的字段压成字符串；适用场景是数组，按提交时的逗号串参与比较 */
const serializeBase = () => JSON.stringify({ ...form.value, sceneTags: sceneArray.value.join(',') })

/** 刷新脏数据基准 */
const syncBaseSnapshot = () => {
  baseSnapshot.value = serializeBase()
}

/**
 * 是否有未保存的修改：基础信息、输入参数树、鉴权、输出规则任一处有改动都算
 * 调试走后端真实接口，只认已落库的配置；有未保存修改时调试按钮置灰，提示先保存
 */
const hasUnsavedChange = computed(() => {
  if (!form.value.id) return false
  if (baseSnapshot.value && serializeBase() !== baseSnapshot.value) return true
  return !!(paramPanelRef.value?.dirty || authPanelRef.value?.dirty || outputPanelRef.value?.dirty)
})

/** 接口调试按钮是否置灰：没有算法主键、或有未保存修改（后端只认已落库配置）都不能调 */
const debugDisabled = computed(() => !form.value.id || hasUnsavedChange.value)

/** 底部操作区提示：讲清调试按已保存配置执行，以及被置灰的原因 */
const debugTip = computed(() => {
  if (!form.value.id) return t('先保存基础信息，才能调试接口')
  if (hasUnsavedChange.value) return t('有未保存的修改，请先「确定」保存后再调试')
  return t('调试按已保存的配置调用后端接口，返回真实请求/响应/解析结果')
})

/** 选图：只接受图片且不超过 5 MB，转成纯 base64（去掉 data: 前缀） */
const pickDebugFile = () => debugFileRef.value?.click()

const handleDebugFileChange = (event: Event) => {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  if (!file) return
  if (!file.type.startsWith('image/')) {
    showAlertWarning(t('调试图片只能是图片文件'))
    target.value = ''
    return
  }
  if (file.size > AI_DEBUG_IMAGE_MAX_BYTES) {
    showAlertWarning(t('调试图片不能超过 5 MB'))
    target.value = ''
    return
  }
  debugFileName.value = file.name
  debugFileSize.value = file.size
  const reader = new FileReader()
  reader.onload = () => {
    const raw = String(reader.result || '')
    debugFileBase64.value = raw.includes(',') ? raw.slice(raw.indexOf(',') + 1) : raw
  }
  reader.readAsDataURL(file)
  target.value = ''
}

/**
 * 打开接口调试
 * 1 有未保存修改 → 拦下提示先保存（后端只认已落库配置）；
 * 2 有图片参数节点但没传图 → 提示选图；3 图片超 5 MB → 提示；
 * 4 都过 → 打开弹窗，由弹窗调后端调试接口，按库里配置真实调用一次
 */
const openDebug = async () => {
  if (!form.value.id) return
  if (hasUnsavedChange.value) {
    await showAlertWarning(t('有未保存的修改，请先「确定」保存后再调试'))
    return
  }
  // 页面没加载过参数树时判断不了有没有图片参数，按「需要图片」处理
  const needImage = !paramPanelLoaded.value || !!paramPanelRef.value?.hasImageNode()
  if (needImage && !debugFileBase64.value) {
    await showAlertWarning(t('调试需要上传一张图片'))
    return
  }
  if (debugFileSize.value > AI_DEBUG_IMAGE_MAX_BYTES) {
    await showAlertWarning(t('调试图片不能超过 5 MB'))
    return
  }
  debugEditTime.value = algoUpdateTime.value
  debugVisible.value = true
}

/** 校验规则 */
const rules = ref<ElFormRules>({
  configName: [{ required: true, message: t('算法名称不能为空'), trigger: 'blur' }],
  version: [
    { required: true, message: t('版本不能为空'), trigger: 'blur' },
    { pattern: /^[0-9]+(\.[0-9]+){0,3}$/, message: t('版本格式如 1.0.0'), trigger: 'blur' }
  ],
  platform: [{ required: true, message: t('AI平台不能为空'), trigger: 'change' }],
  apiUrl: [
    { required: true, message: t('接口地址不能为空'), trigger: 'blur' },
    { pattern: /^https?:\/\/.+/, message: t('接口地址必须以http://或https://开头'), trigger: 'blur' }
  ],
  appId: [{ required: true, message: t('应用ID不能为空'), trigger: 'blur' }],
  appKey: [{ required: true, message: t('应用密钥不能为空'), trigger: 'blur' }],
  // 后端 AiConfigBo 对区域是无条件 @NotBlank + 两位大写校验，前端此前没有任何校验，
  // 非电信平台会直接提交空值被后端打回（2026-11-26 补）
  region: [
    { required: true, message: t('区域不能为空'), trigger: 'blur' },
    { pattern: /^[A-Z]{2}$/, message: t('区域必须是两位大写省份拼音缩写，如 BJ、HE'), trigger: 'blur' }
  ],
  timeout: [
    { required: true, message: t('超时时间不能为空'), trigger: 'blur' },
    { type: 'number', min: 5, max: 120, message: t('超时时间范围5-120秒'), trigger: 'blur' }
  ],
  retryTimes: [
    { required: true, message: t('重试次数不能为空'), trigger: 'blur' },
    { type: 'number', min: 0, max: 5, message: t('重试次数范围0-5次'), trigger: 'blur' }
  ]
})

/** 重置表单 */
const reset = () => {
  form.value = { ...initFormData }
  sceneArray.value = []
  testResult.value = ''
  activeTab.value = 'base'
  algoUpdateTime.value = ''
  debugVisible.value = false
  paramPanelLoaded.value = false
  debugFileName.value = ''
  debugFileBase64.value = ''
  debugFileSize.value = 0
  syncBaseSnapshot()
  algoFormRef.value?.resetFields()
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
  dialog.value.title = `${t('新增')}${t('算法')}`
}

/**
 * 回读算法的更新时间：调试时作为 configEditTime 送后端与库里比对
 * 每次保存成功都要重新读一次，否则「刚存完就调试」会被判成「配置已变更」
 */
const refreshUpdateTime = async () => {
  if (!form.value.id) return
  const [, fresh] = await getAlgo(form.value.id)
  if (fresh?.updateTime) algoUpdateTime.value = fresh.updateTime
}

/** 修改 */
const handleUpdate = async (row?: AlgoVo) => {
  reset()
  if (!row) return
  const [err, data] = await getAlgo(row.id)
  if (err) return
  Object.assign(form.value, data)
  sceneArray.value = data.sceneTags ? data.sceneTags.split(',').filter((code) => !!code) : []
  algoUpdateTime.value = data.updateTime || ''
  // 鉴权页签的请求方法与格式决定「输入参数」页签的默认编辑形态；查库里已保存的鉴权配置，没保存过用默认值
  const [, authVo] = await getAiAuth(row.id)
  authMethod.value = authVo?.httpMethod || '2'
  authContentType.value = authVo?.contentType || 'application/json'
  dialog.value.visible = true
  dialog.value.title = `${t('修改')}${t('算法')}`
  syncBaseSnapshot()
  // 三个页签并行拉：输入参数树 / 鉴权与传输 / 出参配置，各自 load
  await nextTick()
  await Promise.all([paramPanelRef.value?.load(), authPanelRef.value?.load(), outputPanelRef.value?.load()])
  paramPanelLoaded.value = true
}

/**
 * 提交：基础信息 + 三个配置页签整批落库
 * 保存顺序 参数 → 鉴权 → 出参：任一步失败不关弹窗，回切对应页签让人修完再提交；
 * 「启用但值未配置」等落库校验由后端把关，报错经全局提示透出后回切页签。
 * 前端校验不能省：参数树 JSON 语法错误、必填项缺失等本地规则错了，先拦下并把人带到对应页签。
 */
const submitForm = async () => {
  const [validateErr] = await toValidate(algoFormRef)
  // 基础信息校验不过就把用户带回基础页签，否则提示红在看不见的页签里
  if (validateErr) {
    activeTab.value = 'base'
    return
  }

  // 点「确定」前先把三个页签的本地校验过一遍：参数树 JSON / 鉴权必填 / 出参规则
  const paramCheck = paramPanelRef.value?.validate()
  if (paramCheck && !paramCheck.ok) {
    activeTab.value = 'param'
    showMsgWarning(paramCheck.msg)
    return
  }
  const authCheck = authPanelRef.value?.validate()
  if (authCheck && !authCheck.ok) {
    activeTab.value = 'auth'
    showMsgWarning(authCheck.msg)
    return
  }
  const outputCheck = outputPanelRef.value?.validate()
  if (outputCheck && !outputCheck.ok) {
    activeTab.value = 'output'
    showMsgWarning(outputCheck.msg)
    return
  }

  form.value.sceneTags = sceneArray.value.join(',')
  buttonLoading.value = true

  // 新增：三个配置页签还没渲染，只存基础信息，保存后重新打开才能配参数
  if (!form.value.id) {
    const [addErr] = await addAlgo(form.value)
    buttonLoading.value = false
    if (addErr) return
    showMsgSuccess(t('新增成功，请重新打开「修改」配置参数树、鉴权与输出规则'))
    dialog.value.visible = false
    await getList()
    await loadStatusCount()
    return
  }

  // 第一步：基础信息
  const [baseErr] = await updateAlgo(form.value)
  if (baseErr) {
    buttonLoading.value = false
    activeTab.value = 'base'
    return
  }
  syncBaseSnapshot()
  // 回读更新时间：调试时送后端与库里 update_time 比对，防止拿过期配置调试
  await refreshUpdateTime()

  // 第二步：输入参数，一个写入位置一棵树，逐位置整表替换
  const payloads = paramPanelRef.value?.getSavePayloads() || []
  for (const payload of payloads) {
    const [paramErr] = await saveParamTree({ configId: form.value.id, paramType: payload.paramType, nodes: payload.nodes })
    if (paramErr) {
      buttonLoading.value = false
      activeTab.value = 'param'
      return
    }
  }

  // 第三步：鉴权与传输
  const authPayload = authPanelRef.value?.getAuthPayload()
  if (authPayload) {
    const [authErr] = await updateAiAuth(authPayload)
    if (authErr) {
      buttonLoading.value = false
      activeTab.value = 'auth'
      return
    }
  }

  // 第四步：输出参数
  const outputPayload = outputPanelRef.value?.getOutputConfigPayload()
  if (outputPayload) {
    const [outputErr] = await saveOutputConfig(outputPayload)
    if (outputErr) {
      buttonLoading.value = false
      activeTab.value = 'output'
      return
    }
  }

  buttonLoading.value = false
  dialog.value.visible = false
  showMsgSuccess(t('修改成功，参数/鉴权/出参已保存'))
  await getList()
  await loadStatusCount()
}

/** 测试连接（按 id 指定算法，保存后才能测） */
const handleTest = async (id: string | number) => {
  testLoading.value = true
  const [err, data] = await testAlgo(id)
  if (!err) {
    testResult.value = String(data)
    await showAlertSuccess(`${t('测试连接')}: ${String(data)}`)
  }
  testLoading.value = false
}

// =========== 行操作 ===========
/**
 * 启用/停用
 * 停用允许带引用：后端不再拦，确认框里提示引用影响（任务生成端对停用算法按空占位处理）
 */
const handleStatusChange = async (row: AlgoVo) => {
  const enable = !isEnabled(row.status)
  const actionText = enable ? t('启用') : t('停用')
  const extra = enable
    ? t('（同一算法名称下其它版本会自动停用）')
    : t('（被抽帧策略引用时也可停用；停用后这些策略生成任务时该算法按不可用处理，请及时更换）')
  const [confirmErr] = await showConfirm(`${t('是否确认')}${actionText}${row.configName || row.id}${extra}`)
  if (confirmErr) return

  const [opErr] = enable ? await enableAlgo(row.id) : await disableAlgo(row.id)
  if (!opErr) {
    showMsgSuccess(`${actionText}${t('成功')}`)
    await getList()
    await loadStatusCount()
  }
}

/** 删除（前端不预校验，被引用时由后端提示） */
const handleDelete = async (row?: AlgoVo) => {
  if (!row) return
  const [confirmErr] = await showConfirm(`${t('是否确认删除算法')}${row.configName || row.id}?`)
  if (confirmErr) return
  const [deleteErr] = await deleteAlgos([row.id])
  if (!deleteErr) {
    showMsgSuccess(t('删除成功'))
    await getList()
    await loadStatusCount()
  }
}

// =========== 详情 ===========
/** 查看弹窗 */
const viewDialog = ref<DialogState>({ visible: false, title: '' })
/** 查看数据 */
const viewData = ref<AlgoVo>({} as AlgoVo)

/** 详情字段 */
const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'id', label: t('id', '主键id') },
  { prop: 'configName', label: t('configName', '算法名称') },
  { prop: 'version', label: t('version', '版本') },
  { prop: 'platform', label: t('platform', '平台'), type: 'dict', dictOptions: fire_ai_platform },
  { prop: 'sceneTags', label: t('sceneTags', '适用场景') },
  { prop: 'apiUrl', label: t('apiUrl', '接口地址') },
  { prop: 'appId', label: t('appId', '应用ID') },
  { prop: 'appKey', label: t('appKey', '应用密钥') },
  { prop: 'region', label: t('region', '区域') },
  { prop: 'deviceUuid', label: t('deviceUuid', '设备UUID') },
  { prop: 'timeout', label: t('timeout', '超时(秒)') },
  { prop: 'retryTimes', label: t('retryTimes', '重试次数') },
  { prop: 'resultCount', label: t('resultCount', '结果数') },
  { prop: 'referenceCount', label: t('referenceCount', '被抽帧策略引用') },
  { prop: 'status', label: t('status', '状态'), type: 'dict', dictOptions: statusOptions },
  { prop: 'createTime', label: t('createTime', '创建时间'), type: 'datetime' },
  { prop: 'updateTime', label: t('updateTime', '更新时间'), type: 'datetime' },
  { prop: 'remark', label: t('remark', '备注') }
])

// =========== 生命周期 ===========
onMounted(() => {
  getList()
  loadStatusCount()
})

onActivated(() => {
  if (isLoading.value) return
  getList()
})
</script>

<style scoped>
/* 底部固定操作区：调试图片与调试按钮常驻，切页签不用找 */
.dialog-action-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 4px 0;
  margin-top: 8px;
  border-top: 1px solid var(--el-border-color-lighter);
}
</style>

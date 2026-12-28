<!-- 算法网关 - 鉴权与传输页签 v3：传输方式 + 请求头清单（值可拼装/加密嵌套）+ 签名规则 + 本地预演 -->
<template>
  <div v-loading="loading">
    <el-alert
      class="mb-2"
      type="info"
      :closable="false"
      show-icon
      :title="
        t(
          'aiAuthTip',
          '这一页决定「请求怎么发出去」：用什么方法、什么 Content-Type、要带哪些请求头、签名怎么算。请求头可以按需增删，每个头的值可以是固定值、引用参数、时间戳、随机串、密钥字段、签名结果，也可以把几段拼起来，甚至先拼再加密。保存由弹窗底部「确定」整批提交，这里只配不存。'
        )
      "
    />

    <el-form ref="authFormRef" :model="authForm" label-width="150px">
      <el-divider content-position="left">{{ t('传输方式') }}</el-divider>
      <AFormSelect
        label="请求方法"
        v-model="authForm.httpMethod"
        :options="httpMethodOptions"
        prop="httpMethod"
        span="12"
        tooltip="GET/DELETE 时参数拼在地址后面，不发送请求体"
        @change="handleTransportChange"
      ></AFormSelect>
      <AFormSelect
        label="Content-Type"
        v-model="authForm.contentType"
        :options="AI_CONTENT_TYPE_OPTIONS"
        prop="contentType"
        span="12"
        tooltip="这一项同时决定「输入参数」页签的默认视图；发送时会自动放进请求头，不需要在下面的清单里重复添加"
        @change="handleTransportChange"
      ></AFormSelect>

      <el-divider content-position="left">{{ t('变量（仅参与计算，不发送）') }}</el-divider>
      <div class="mb-2 text-xs text-gray-500">
        {{ t('变量先算、请求头后算，后面的行可以引用它。要复用一个时间戳、一个签名前缀或上一轮摘要（两轮 HMAC）时，先在这里加一行。') }}
      </div>
      <div class="mb-2 flex flex-wrap items-center gap-2">
        <el-button v-permi="['fire:aiConfig:update']" type="primary" plain icon="Plus" @click="openHeaderDialog(-1, false)">{{
          t('新增变量')
        }}</el-button>
        <span class="text-xs text-gray-500">{{ variableCountText }}</span>
      </div>
      <el-table :data="variables" stripe size="small" class="mb-1">
        <el-table-column :label="t('名称')" min-width="170">
          <template #default="{ row }">
            <span class="font-mono">{{ row.name || t('（未命名）') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('值组成')" min-width="260" show-overflow-tooltip>
          <template #default="{ row }">{{ rowSummary(row) }}</template>
        </el-table-column>
        <el-table-column :label="t('占位预览')" min-width="260" show-overflow-tooltip class-name="font-mono">
          <template #default="{ row }">{{ rowPreview(row, ctxFor(row)) }}</template>
        </el-table-column>
        <el-table-column :label="t('示例值')" min-width="260" show-overflow-tooltip class-name="font-mono">
          <template #default="{ row }">{{ rowSample(row, ctxFor(row)) }}</template>
        </el-table-column>
        <el-table-column :label="t('操作')" width="230" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openHeaderDialog(indexOf(row))">{{ t('编辑') }}</el-button>
            <el-button link size="small" @click="copyHeader(indexOf(row))">{{ t('复制') }}</el-button>
            <el-button link size="small" :disabled="!canMove(indexOf(row), -1)" @click="moveHeader(indexOf(row), -1)">{{ t('上移') }}</el-button>
            <el-button link size="small" :disabled="!canMove(indexOf(row), 1)" @click="moveHeader(indexOf(row), 1)">{{ t('下移') }}</el-button>
            <el-button link type="danger" size="small" @click="removeHeader(indexOf(row))">{{ t('删除') }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="!variables.length" class="text-xs text-gray-500">{{ t('还没有变量。只在要复用时才需要，单次使用的值可以直接写在请求头里。') }}</div>

      <el-divider content-position="left">{{ t('请求头') }}</el-divider>
      <div class="mb-2 text-xs text-gray-500">
        {{ t('按从上到下的顺序发送；「引用其他行」的段只能引用变量行与排在它前面的请求头。Content-Type 自动带上，不必重复添加。') }}
      </div>
      <div class="mb-2 flex flex-wrap items-center gap-2">
        <el-button v-permi="['fire:aiConfig:update']" type="primary" plain icon="Plus" @click="openHeaderDialog(-1, true)">{{
          t('新增请求头')
        }}</el-button>
        <el-dropdown trigger="click" @command="applyPreset">
          <el-button plain icon="MagicStick">{{ t('常用模板') }}</el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item v-for="preset in HEADER_PRESETS" :key="preset.key" :command="preset.key">{{ preset.label }}</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <span class="text-xs text-gray-500">{{ headerCountText }}</span>
      </div>

      <el-table :data="headerRows" stripe size="small" class="mb-1">
        <el-table-column :label="t('启用')" width="80" align="center">
          <template #default="{ row }">
            <AFormSwitch v-model="row.enabled" :show-form-item="false" :active-value="true" :inactive-value="false"></AFormSwitch>
          </template>
        </el-table-column>
        <el-table-column :label="t('头名称')" min-width="170">
          <template #default="{ row }">
            <span class="font-mono" :class="row.enabled === false ? 'text-gray-400' : ''">{{ row.name || t('（未命名）') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('值组成')" min-width="260" show-overflow-tooltip>
          <template #default="{ row }">{{ rowSummary(row) }}</template>
        </el-table-column>
        <el-table-column :label="t('占位预览')" min-width="260" show-overflow-tooltip class-name="font-mono">
          <template #default="{ row }">{{ rowPreview(row, ctxFor(row)) }}</template>
        </el-table-column>
        <el-table-column :label="t('示例值')" min-width="260" show-overflow-tooltip class-name="font-mono">
          <template #default="{ row }">{{ rowSample(row, ctxFor(row)) }}</template>
        </el-table-column>
        <el-table-column :label="t('操作')" width="230" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openHeaderDialog(indexOf(row))">{{ t('编辑') }}</el-button>
            <el-button link size="small" @click="copyHeader(indexOf(row))">{{ t('复制') }}</el-button>
            <el-button link size="small" :disabled="!canMove(indexOf(row), -1)" @click="moveHeader(indexOf(row), -1)">{{ t('上移') }}</el-button>
            <el-button link size="small" :disabled="!canMove(indexOf(row), 1)" @click="moveHeader(indexOf(row), 1)">{{ t('下移') }}</el-button>
            <el-button link type="danger" size="small" @click="removeHeader(indexOf(row))">{{ t('删除') }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="!headerRows.length" class="text-xs text-gray-500">
        {{ t('还没有请求头：点「新增请求头」，或从「常用模板」加一组。') }}
      </div>
      <div v-for="issue in headerIssues" :key="issue" class="text-xs text-red-500">{{ issue }}</div>
      <div v-if="unconfiguredCount" class="text-xs text-orange-500">{{ unconfiguredText }}</div>

      <el-divider content-position="left">{{ t('签名规则') }}</el-divider>
      <AFormSwitch
        v-model="signEnabled"
        label="启用签名"
        :show-form-item="true"
        active-text="开"
        inactive-text="关"
        :active-value="true"
        :inactive-value="false"
        span="12"
        tooltip="开启后才能在上面请求头里使用「签名结果」段；摘要算法、参与要素、时间戳与随机串都在这里配"
      ></AFormSwitch>
      <template v-if="signEnabled">
        <AFormSelect label="签名算法" v-model="authForm.signAlg" :options="signAlgOptions" prop="signAlg" span="12"></AFormSelect>
        <AFormSelect label="输出编码" v-model="authForm.signOutput" :options="AI_SIGN_OUTPUT_OPTIONS" prop="signOutput" span="12"></AFormSelect>
        <AFormCheckbox label="参与签名的要素" v-model="signSourceArray" :options="AI_SIGN_SOURCE_OPTIONS" prop="signSource" span="24"></AFormCheckbox>
        <AFormSelect
          label="要素顺序"
          v-model="authForm.signOrder"
          :options="AI_SIGN_ORDER_OPTIONS"
          prop="signOrder"
          span="12"
          tooltip="字典序=按要素名升序；指定顺序=按上面勾选的先后；自定义模板=完全按模板写"
        ></AFormSelect>
        <AFormInput
          v-if="authForm.signOrder === '3'"
          label="签名模板"
          v-model="authForm.signTemplate"
          :maxlength="2000"
          prop="signTemplate"
          span="24"
          :placeholder="'appId=${appId}&timestamp=${ts}&nonce=${nonce}&key=${appKey}'"
          tooltip="用 ${要素名} 引用；要素名取上面勾选的那几个，也可以引用输入参数页签里的参数路径"
        ></AFormInput>
        <AFormSelect label="时间戳单位" v-model="authForm.tsUnit" :options="AI_TS_UNIT_OPTIONS" prop="tsUnit" span="12"></AFormSelect>
        <AFormInput
          label="时间戳偏移(秒)"
          v-model="authForm.tsOffsetSeconds"
          type="number"
          prop="tsOffsetSeconds"
          span="12"
          tooltip="服务器时钟跑快了就填负数，跑慢了填正数"
        ></AFormInput>
        <AFormSelect label="随机串形式" v-model="authForm.nonceMode" :options="AI_NONCE_MODE_OPTIONS" prop="nonceMode" span="12"></AFormSelect>
        <AFormInput
          label="签名摘要预览"
          :model-value="signPreview"
          span="12"
          disabled
          tooltip="按当前规则拼出来的示意串，真实摘要由运行时按签名算法计算"
        ></AFormInput>
      </template>
      <div v-else class="mb-2 text-xs text-gray-500">
        {{ t('不启用签名时，请求头里不能使用「签名结果」段。') }}
      </div>

      <AFormInput label="备注" v-model="authForm.remark" type="textarea" :maxlength="255" prop="remark" span="24"></AFormInput>
    </el-form>

    <!-- 请求预演：把「马上要发出去的请求」摊开看，缺失参数标红 -->
    <div class="mt-2 flex items-center gap-2">
      <el-button v-permi="['fire:aiConfig:update']" type="primary" plain icon="View" @click="handlePreview">
        {{ t('请求预演（本地）') }}
      </el-button>
      <span class="text-xs text-gray-500">{{ t('按当前配置在页面内拼出请求头与签名说明；本地预演（未接后端），不访问真实接口。') }}</span>
    </div>

    <AModal v-model="previewDialog.visible" :title="t('请求预演结果（本地预演，未接后端）')" width="900px" :loading="false" :show-confirm="false">
      <template v-if="previewResult">
        <el-form label-width="110px">
          <AFormInput :model-value="previewResult.httpMethod || ''" label="请求方法" span="12" :disabled="true"></AFormInput>
          <AFormInput :model-value="previewResult.url || ''" label="请求地址" span="12" :disabled="true"></AFormInput>
        </el-form>

        <div v-if="previewResult.missingParams?.length" class="mb-2">
          <span class="text-xs text-red-500">{{ t('待补配置：') }}</span>
          <el-tag v-for="item in previewResult.missingParams" :key="item" size="small" type="danger" class="mr-1">{{ item }}</el-tag>
        </div>

        <el-divider content-position="left">{{ t('请求头（按发送顺序）') }}</el-divider>
        <el-table :data="previewHeaderRows" stripe size="small">
          <el-table-column :label="t('名称')" prop="name" min-width="180" class-name="font-mono" />
          <el-table-column :label="t('占位值')" prop="value" min-width="340" show-overflow-tooltip class-name="font-mono" />
          <el-table-column :label="t('示例值')" prop="sample" min-width="340" show-overflow-tooltip class-name="font-mono" />
          <el-table-column :label="t('状态')" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="row.ready ? 'success' : 'danger'" size="small">{{ row.ready ? t('就绪') : t('待补') }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
        <div v-for="item in previewMissingDetail" :key="item" class="mt-1 text-xs text-red-500">{{ item }}</div>

        <el-divider content-position="left">{{ t('请求体') }}</el-divider>
        <div class="text-xs text-gray-500">
          {{ t('请求体由「输入参数」页签的参数树在运行时拼装，本地预演不展开；如需核对请用「接口调试」页签。') }}
        </div>

        <template v-if="previewResult.signSource || previewResult.signResult">
          <el-divider content-position="left">{{ t('签名原文与结果') }}</el-divider>
          <pre class="code-pre">{{ previewResult.signSource || t('（无签名原文）') }}</pre>
          <pre class="code-pre code-pre-result">{{ previewResult.signResult || t('（无签名结果）') }}</pre>
        </template>
        <div v-else class="mt-2 text-xs text-gray-500">{{ t('当前没有开启签名。') }}</div>
      </template>
    </AModal>

    <!-- 请求头编辑弹窗：值表达式可视化编辑 + 实时占位预览 -->
    <AModal v-model="headerDialog.visible" :title="headerDialog.title" width="1000px" :loading="false" @confirm="submitHeaderDialog">
      <!-- 弹窗内容自己滚动：字段较多，避免在 768p 屏上底部参数被裁在屏外 -->
      <div class="header-dialog-body">
        <el-form :model="headerForm" label-width="130px" @submit.prevent>
          <el-row :gutter="16">
            <AFormInput
              v-model="headerForm.name"
              :label="headerForm.send ? '头名称' : '变量名'"
              :maxlength="100"
              span="12"
              :placeholder="headerForm.send ? 'Authorization' : 'X-SigningKey'"
              tooltip="只能用字母数字和 !#$%&'*+.^_`|~-，不能重复；变量与请求头共用命名空间"
            ></AFormInput>
            <AFormSwitch
              v-model="headerForm.enabled"
              label="启用"
              :show-form-item="true"
              active-text="开"
              inactive-text="关"
              :active-value="true"
              :inactive-value="false"
              span="12"
            ></AFormSwitch>
            <AFormSwitch
              v-model="headerForm.send"
              label="作为请求头发送"
              :show-form-item="true"
              active-text="发送"
              inactive-text="仅计算"
              :active-value="true"
              :inactive-value="false"
              span="12"
              tooltip="关掉后这一行只参与计算、不进 HTTP 请求（变量行），后面的行可以引用它"
            ></AFormSwitch>
            <AFormInput
              v-model="headerForm.sep"
              label="段间分隔符"
              :maxlength="16"
              span="12"
              placeholder="留空 = 直接相连"
              tooltip="各段的值按它拼成这一行的最终值，填什么用什么；留空就是直接相连"
            ></AFormInput>
            <AFormInput v-model="headerForm.remark" label="备注" :maxlength="255" span="24" tooltip="只有自己看的说明，不会发到算法平台"></AFormInput>
          </el-row>

          <div class="mt-2 mb-1 text-xs text-gray-500">
            {{
              t(
                '值组成：点「增加段」逐段拼出值。段类型决定这一段的值从哪来；段类型选「引用其他字段」可在段内放多个来源；任意段可勾选「加密」，勾了先算摘要再拼接。'
              )
            }}
          </div>
          <HeaderSegmentEditor
            v-if="headerForm.segments"
            :segments="headerForm.segments"
            :param-options="dialogParamOptions"
            :row-options="dialogHeaderOptions"
            :sign-enabled="signEnabled"
          />

          <div class="mt-2 flex items-start gap-2">
            <span class="shrink-0 text-xs text-gray-500">{{ t('占位预览：') }}</span>
            <span class="break-all font-mono text-xs">{{ dialogPreview }}</span>
          </div>
          <div class="mt-1 flex items-start gap-2">
            <span class="shrink-0 text-xs text-gray-500">{{ t('示例值：') }}</span>
            <span class="break-all font-mono text-xs">{{ dialogSample }}</span>
          </div>
          <div class="mt-1 text-xs text-gray-400">
            {{
              t(
                '示例值里时间戳/随机串/参数固定值按本地真实值演示，密钥打码显示 ******，勾了加密的段显示 <算法(密钥): 内容样例>——真实摘要在运行时才算。'
              )
            }}
          </div>
          <div v-if="headerDialog.error" class="mt-1 text-xs text-red-500">{{ headerDialog.error }}</div>
        </el-form>
      </div>
    </AModal>
  </div>
</template>

<script setup lang="ts" name="AiAuthPanel">
import {
  AI_CONTENT_TYPE_OPTIONS,
  AI_HTTP_METHOD_FALLBACK,
  AI_NONCE_MODE_OPTIONS,
  AI_SIGN_ALG_FALLBACK,
  AI_SIGN_ORDER_OPTIONS,
  AI_SIGN_OUTPUT_OPTIONS,
  AI_SIGN_SOURCE_OPTIONS,
  AI_TS_UNIT_OPTIONS
} from '@/api/business/algorithmgateway/param/aiParamTypes'
import type { AiAuthBo, AiHeaderBo, AiHeaderSegment, AiPreviewVo } from '@/api/business/algorithmgateway/param/aiParamTypes'
import { headerPreviewRows, isEmptyRowValue, normalizeHeaders, rowPreview, rowSample, rowSummary, validateHeaders } from './headerExprUtils'
import HeaderSegmentEditor from './HeaderSegmentEditor.vue'
import { getAiAuth } from '@/api/business/algorithmgateway/param/aiParamApi'
import { showAlertWarning, showMsgSuccess } from '@/utils/modal'
import { toValidate } from '@/utils/to'

const props = defineProps<{
  /** 算法主键 */
  configId: string | number
  /** 基础信息最后保存时间；本地预演已不再使用，保留该 prop 以兼容父组件现有传参 */
  configEditTime?: string
  /**
   * 取「输入参数」页签里可引用的参数路径
   * 请求头里「引用参数」段的下拉数据源与校验依据都靠它，由 algo.vue 透传
   * @returns 形如 messages[0].content[0].text 的路径
   */
  getParamPaths?: () => string[]
  /**
   * 取「输入参数」页签里叶子的示例值（固定值优先）
   * 「示例值」列用它把引用参数渲染成真实内容样例，由 algo.vue 透传
   * @returns 路径 → 固定值的映射
   */
  getParamValues?: () => Record<string, string>
}>()

const emit = defineEmits<{
  /** 传输方式改动后通知父组件，输入参数页签按新的方法/格式切换默认视图 */
  (e: 'changed', payload: { httpMethod?: string; contentType?: string }): void
}>()

const { t } = useI18n()

/** 本页签不调后端接口：字典与规则全部使用前端内置常量 */
const httpMethodOptions = computed<DictItem[]>(() => AI_HTTP_METHOD_FALLBACK)
const signAlgOptions = computed<DictItem[]>(() => AI_SIGN_ALG_FALLBACK)

const loading = ref(false)
const authFormRef = ref<ElFormInstance>()

const authForm = ref<AiAuthBo>(initAuthForm())
const signSourceArray = ref<string[]>([])
/** 请求头清单 */
const headers = ref<AiHeaderBo[]>([])
/** 上次加载/保存时的快照，用来判断脏数据 */
const snapshot = ref('')

function initAuthForm(): AiAuthBo {
  return {
    id: undefined,
    configId: props.configId,
    httpMethod: '2',
    contentType: 'application/json',
    authType: '1',
    headerName: undefined,
    headerPrefix: undefined,
    tokenExpr: undefined,
    signAlg: '2',
    signSource: 'appId,appKey,ts,nonce',
    signOrder: '1',
    signTemplate: undefined,
    signOutput: '2',
    tsUnit: '1',
    tsOffsetSeconds: 0,
    nonceMode: '1',
    headers: [],
    remark: undefined
  }
}

/** 是否启用签名：复用 authType=6 做后端兼容标记，界面上只暴露一个开关 */
const signEnabled = computed<boolean>({
  get: () => authForm.value.authType === '6',
  set: (value: boolean) => {
    authForm.value.authType = value ? '6' : '1'
  }
})

/** 相对上次加载/保存是否有改动 */
const dirty = computed<boolean>(() => JSON.stringify(getAuthPayload()) !== snapshot.value)

const authRules = computed<ElFormRules>(() => ({
  httpMethod: [{ required: true, message: t('请求方法不能为空'), trigger: 'change' }],
  contentType: [{ required: true, message: t('Content-Type 不能为空'), trigger: 'change' }],
  signAlg: signEnabled.value ? [{ required: true, message: t('签名算法不能为空'), trigger: 'change' }] : [],
  signTemplate: signEnabled.value && authForm.value.signOrder === '3' ? [{ required: true, message: t('自定义模板不能为空'), trigger: 'blur' }] : []
}))

/** 签名摘要预览：给人看的示意，真实摘要由运行时按签名算法计算 */
const signPreview = computed<string>(() => {
  if (!signEnabled.value) return ''
  if (authForm.value.signOrder === '3' && authForm.value.signTemplate) return authForm.value.signTemplate
  const sources = signSourceArray.value.length ? signSourceArray.value : ['appId', 'appKey', 'ts', 'nonce']
  const ordered = authForm.value.signOrder === '2' ? sources : [...sources].sort()
  return ordered.map((item) => `${item}=…`).join('&')
})

/**
 * 取可引用的参数路径：由父组件提供的 getter 现场读取
 * 输入参数树随时在变，不能缓存成快照
 * @returns 参数全路径清单
 */
function paramPaths(): string[] {
  return props.getParamPaths ? props.getParamPaths() || [] : []
}

/**
 * 取输入参数叶子的示例值（固定值优先）
 * 「示例值」预演用：引用参数的段能直接显示参数里配的真实样例
 * @returns 路径 → 固定值的映射（未传 getter 时为空表）
 */
function paramValues(): Record<string, string> {
  return props.getParamValues ? props.getParamValues() || {} : {}
}

/**
 * 加载鉴权与传输配置：从后端拉取（主表一行 + 请求头清单子表，未配置时后端返回默认值）
 * @param configId 算法主键（可覆盖 props）
 */
const load = async (configId?: string | number) => {
  const id = configId ?? props.configId
  if (!id) return
  const [err, vo] = await getAiAuth(id)
  if (err) return
  authForm.value = vo ? { ...initAuthForm(), ...vo, configId: id } : { ...initAuthForm(), configId: id }
  headers.value = normalizeHeaders(vo?.headers)
  reorderRows()
  signSourceArray.value = (authForm.value.signSource || '').split(',').filter((item) => !!item)
  markSaved()
}

/** 保存成功后由父组件调用：重置快照 */
const markSaved = () => {
  snapshot.value = JSON.stringify(getAuthPayload())
}

/**
 * 整批提交时取鉴权载荷（要素多选拼回逗号串；请求头深拷贝，避免草稿与表单共享引用）
 * @returns 可直接进草稿/后端的鉴权配置
 */
const getAuthPayload = (): AiAuthBo => {
  const payload: AiAuthBo = {
    ...authForm.value,
    configId: props.configId,
    signSource: signSourceArray.value.join(','),
    authType: signEnabled.value ? '6' : '1',
    // 输入框给的是字符串：落草稿/后端前转成数字，避免快照里出现 "0" 而不是 0
    tsOffsetSeconds: Number(authForm.value.tsOffsetSeconds || 0),
    // 鉴权方式已并入请求头清单：这三个老字段不再由界面维护，置空避免与清单打架
    headerName: undefined,
    headerPrefix: undefined,
    tokenExpr: undefined,
    headers: headers.value.map((header) => ({
      name: header.name,
      enabled: header.enabled !== false,
      // true=作为请求头发送 / false=仅参与计算（变量行）
      send: header.send !== false,
      remark: header.remark,
      sep: header.sep,
      // 没配值的行 segments 留空，接线时后端按「启用但无值」判为非法
      segments: header.segments ? (JSON.parse(JSON.stringify(header.segments)) as AiHeaderSegment[]) : undefined
    }))
  }
  return payload
}

/** 变量行（仅参与计算，不发送） */
const variables = computed<AiHeaderBo[]>(() => headers.value.filter((item) => item.send === false))
/** 请求头行（真正发送） */
const headerRows = computed<AiHeaderBo[]>(() => headers.value.filter((item) => item.send !== false))

/**
 * 变量行恒排在请求头行之前：变量先求值，请求头才能引用它
 * 每次增删改后都重排一次，保证「只能引用前面的行」这条规则在索引上成立
 */
function reorderRows() {
  const vars = headers.value.filter((item) => item.send === false)
  const sends = headers.value.filter((item) => item.send !== false)
  headers.value = [...vars, ...sends]
}

/** 行在整张清单里的下标（引用顺序与预览上下文都用它） */
function indexOf(row: AiHeaderBo): number {
  return headers.value.indexOf(row)
}

/**
 * 这一行能不能朝某个方向移动：只能在同区（变量区 / 请求头区）内移动
 * @param index 整张清单下标
 * @param offset -1 上移 / 1 下移
 */
function canMove(index: number, offset: number): boolean {
  const row = headers.value[index]
  if (!row) return false
  const target = index + offset
  const targetRow = headers.value[target]
  if (!targetRow) return false
  return (row.send === false) === (targetRow.send === false)
}

/** 请求头的即时校验结果：只报结构问题（空值不算，留到保存/预演时才拦），红字提示不阻断编辑 */
const headerIssues = computed<string[]>(() => {
  const issues: string[] = []
  const result = validateHeaders(getAuthPayload().headers || [], {
    paramPaths: paramPaths(),
    signEnabled: signEnabled.value,
    requireValue: false
  })
  if (!result.ok) issues.push(result.msg)
  return issues
})

/** 请求头表格顶部的数量摘要（变量单独一行统计） */
const headerCountText = computed<string>(() => {
  const total = headerRows.value.length
  const enabled = headerRows.value.filter((item) => item.enabled !== false).length
  return `${t('已配')} ${total} ${t('个，启用')} ${enabled} ${t('个')}`
})

/** 变量区的数量摘要 */
const variableCountText = computed<string>(() => `${t('已配')} ${variables.value.length} ${t('个变量')}`)

/** 启用但还没配值的行数量（变量行与请求头行都算）：只做提示，不阻断编辑与确定 */
const unconfiguredCount = computed<number>(
  () => headers.value.filter((item) => item.enabled !== false && (item.name ?? '').trim() && isEmptyRowValue(item)).length
)

/** 上面那个数字的提示文案 */
const unconfiguredText = computed<string>(() => {
  const count = unconfiguredCount.value
  return `${t('还有')} ${count} ${t('个启用中的变量/请求头没配值：点它们的「编辑」补上值即可；「确定」不会因此阻断（草稿照常保存），但请求预演与落库时会拦。')}`
})

const handleTransportChange = () => {
  emit('changed', { httpMethod: authForm.value.httpMethod, contentType: authForm.value.contentType })
}

// ==================== 请求头列表操作 ====================
/** 构造某个请求头的预览上下文（引用其他行要判断前后顺序；示例值另带方法/Content-Type/参数固定值） */
function ctxFor(row: AiHeaderBo) {
  return {
    paramPaths: paramPaths(),
    paramValues: paramValues(),
    signEnabled: signEnabled.value,
    method: dictLabel(httpMethodOptions.value, authForm.value.httpMethod),
    contentType: authForm.value.contentType,
    headerIndex: headers.value.indexOf(row),
    headers: headers.value
  }
}

/** 常用模板：不覆盖已有同名头，只补缺（值为段列表模型） */
const HEADER_PRESETS: Array<{ key: string; label: string; headers: AiHeaderBo[] }> = [
  {
    key: 'appkey',
    label: 'AppId + AppKey 拼接（直接相连）',
    headers: [
      {
        name: 'X-App-Key',
        enabled: true,
        sep: '',
        segments: [
          { type: '1', text: 'appId=' },
          { type: '5', keyRef: 'appId' },
          { type: '1', text: '&appKey=' },
          { type: '5', keyRef: 'appKey' }
        ]
      }
    ]
  },
  {
    key: 'bearer',
    label: 'Authorization: Bearer <appKey>',
    headers: [
      {
        name: 'Authorization',
        enabled: true,
        sep: '',
        segments: [
          {
            type: '2',
            refSep: ' ',
            refs: [
              { kind: 'text', value: 'Bearer' },
              { kind: 'key', value: 'appKey' }
            ]
          }
        ]
      }
    ]
  },
  {
    key: 'timestamp',
    label: '时间戳头 X-Timestamp（毫秒）',
    headers: [
      {
        name: 'X-Timestamp',
        enabled: true,
        sep: '&',
        segments: [{ type: '3', unit: '2', offset: 0, format: '1' }]
      }
    ]
  },
  {
    key: 'nonce',
    label: '随机串 X-Nonce（32 位十六进制）',
    headers: [
      {
        name: 'X-Nonce',
        enabled: true,
        sep: '&',
        segments: [{ type: '4', mode: '2', length: '32' }]
      }
    ]
  },
  {
    key: 'hmac',
    label: 'HMAC-SHA256 签名头（appId+ts+nonce 拼接后加密）',
    headers: [
      {
        name: 'X-Signature',
        enabled: true,
        sep: '&',
        segments: [
          {
            type: '2',
            refSep: '&',
            refs: [
              { kind: 'text', value: 'appId=' },
              { kind: 'key', value: 'appId' },
              { kind: 'text', value: 'ts=' },
              { kind: 'ts', unit: '2' },
              { kind: 'text', value: 'nonce=' },
              { kind: 'nonce' }
            ],
            encrypt: { alg: '3', output: '1', keySource: '1', secretRef: 'appSecret' }
          }
        ]
      }
    ]
  }
]

/**
 * 应用一个常用模板：同名头已存在就跳过并提示，避免静默覆盖用户配置
 * @param command 模板 key
 */
function applyPreset(command: unknown) {
  const key = String(command ?? '')
  const preset = HEADER_PRESETS.find((item) => item.key === key)
  if (!preset) return
  const existing = new Set(headers.value.map((item) => (item.name || '').toLowerCase()))
  const added: AiHeaderBo[] = []
  preset.headers.forEach((item) => {
    if (existing.has(item.name.toLowerCase())) return
    headers.value.push({ ...item, send: true, segments: JSON.parse(JSON.stringify(item.segments ?? [])) as AiHeaderSegment[] })
    added.push(item)
  })
  reorderRows()
  if (added.length) showMsgSuccess(`${t('已加入')}${added.map((item) => item.name).join('、')}`)
  else showAlertWarning(t('模板里的请求头都已存在，没有覆盖'))
}

/**
 * 删除一行（变量或请求头）
 * @param index 整张清单下标
 */
function removeHeader(index: number) {
  headers.value.splice(index, 1)
}

/**
 * 复制一行：值表达式深拷贝，名字自动加 `-copy` 并避重名（复制完直接能保存）
 * @param index 整张清单下标
 */
function copyHeader(index: number) {
  const source = headers.value[index]
  if (!source) return
  const base = (source.name || (source.send === false ? 'var' : 'X-Header')).trim()
  const used = new Set(headers.value.map((item) => (item.name || '').toLowerCase()))
  let candidate = `${base}-copy`
  for (let tail = 2; used.has(candidate.toLowerCase()); tail += 1) candidate = `${base}-copy${tail}`
  headers.value.splice(index + 1, 0, {
    name: candidate,
    enabled: source.enabled !== false,
    send: source.send !== false,
    remark: source.remark,
    sep: source.sep,
    segments: source.segments ? (JSON.parse(JSON.stringify(source.segments)) as AiHeaderSegment[]) : undefined
  })
  reorderRows()
}

/**
 * 上移/下移一行：只能在同区（变量区 / 请求头区）内移动
 * @param index 整张清单下标
 * @param offset -1 上移 / 1 下移
 */
function moveHeader(index: number, offset: number) {
  if (!canMove(index, offset)) return
  const target = index + offset
  const list = headers.value.slice()
  const [item] = list.splice(index, 1)
  list.splice(target, 0, item)
  headers.value = list
}

// ==================== 请求头编辑弹窗 ====================
const headerDialog = ref<{ visible: boolean; title: string; index: number; error: string }>({
  visible: false,
  title: '',
  index: -1,
  error: ''
})
const headerForm = ref<{
  name: string
  enabled: boolean
  send: boolean
  remark: string
  sep: string
  segments: AiHeaderSegment[]
  id?: string | number
}>({
  name: '',
  enabled: true,
  send: true,
  remark: '',
  // 段间分隔符默认 &（签名头最常用）；直接相连就清空
  sep: '&',
  // 新建行不预置段：值先「未配置」，进弹窗后点「增加段」逐段拼（见 isEmptyRowValue）
  segments: []
})

/** 给请求头/变量起一个不重名的默认名，避免「新增后必须先打字才能保存」的卡顿
 * @param send true 请求头（X-Header-N）/ false 变量（var-N）
 * @returns 默认名
 */
function nextDefaultHeaderName(send: boolean): string {
  const used = new Set(headers.value.map((item) => (item.name || '').toLowerCase()))
  const prefix = send ? 'X-Header-' : 'var-'
  for (let index = 1; index <= 99; index += 1) {
    const candidate = `${prefix}${index}`
    if (!used.has(candidate.toLowerCase())) return candidate
  }
  return `${prefix}${Date.now()}`
}

/** 打开弹窗时现取的参数下拉项 */
const dialogParamOptions = ref<DictItem[]>([])
/**
 * 可引用的前序行：编辑已有行取它前面的（变量区天然在前），新增行取全部已有行
 * 变量与请求头共用命名空间，所以候选里两种都有
 */
const dialogHeaderOptions = computed<DictItem[]>(() => {
  const before = headerDialog.value.index >= 0 ? headers.value.slice(0, headerDialog.value.index) : headers.value.slice()
  return before
    .filter((item) => item.enabled !== false && (item.name || '').trim())
    .map((item) => ({ label: item.name, value: item.name, elTagClass: '' }))
})

/**
 * 打开编辑弹窗
 * @param index 要编辑的整张清单下标；-1 表示新增
 * @param send 新增时这一行的用途：true 请求头 / false 变量
 */
function openHeaderDialog(index: number, send = true) {
  const source = index >= 0 ? headers.value[index] : undefined
  const rowSend = source ? source.send !== false : send
  // 段列表深拷贝，避免编辑中的改动直接写进清单；老草稿没有段就先空着（表格显示「未配置」）
  const segments = source?.segments ? (JSON.parse(JSON.stringify(source.segments)) as AiHeaderSegment[]) : []
  headerForm.value = {
    id: source?.id,
    name: source?.name ?? nextDefaultHeaderName(rowSend),
    enabled: source?.enabled !== false,
    send: rowSend,
    remark: source?.remark ?? '',
    sep: source?.sep ?? '&',
    segments
  }
  dialogParamOptions.value = paramPaths().map((path) => ({ label: path, value: path, elTagClass: '' }))
  headerDialog.value = {
    visible: true,
    title: index >= 0 ? t(rowSend ? '编辑请求头' : '编辑变量') : t(rowSend ? '新增请求头' : '新增变量'),
    index,
    error: ''
  }
}

/** 弹窗里把「正在编辑的内容」替换进清单后得到的候选行与上下文：占位预览与示例值共用 */
const dialogCandidateCtx = computed(() => {
  const candidate: AiHeaderBo = {
    name: headerForm.value.name,
    enabled: headerForm.value.enabled,
    send: headerForm.value.send,
    sep: headerForm.value.sep,
    segments: headerForm.value.segments
  }
  const list = headers.value.slice()
  if (headerDialog.value.index >= 0) list[headerDialog.value.index] = candidate
  else list.push(candidate)
  return {
    candidate,
    ctx: {
      paramPaths: paramPaths(),
      paramValues: paramValues(),
      signEnabled: signEnabled.value,
      method: dictLabel(httpMethodOptions.value, authForm.value.httpMethod),
      contentType: authForm.value.contentType,
      headerIndex: Math.max(headerDialog.value.index, list.length - 1),
      headers: list
    }
  }
})

/** 弹窗里的实时占位预览 */
const dialogPreview = computed<string>(() => {
  const { candidate, ctx } = dialogCandidateCtx.value
  if (isEmptyRowValue(candidate)) return t('（还没有配置值：点「增加段」拼出值）')
  return rowPreview(candidate, ctx)
})

/** 弹窗里的实时示例值（本地能算的算成真实值，密钥打码） */
const dialogSample = computed<string>(() => {
  const { candidate, ctx } = dialogCandidateCtx.value
  if (isEmptyRowValue(candidate)) return t('（还没有配置值：点「增加段」拼出值）')
  return rowSample(candidate, ctx)
})

/** 弹窗保存：只做结构校验（重名/引用顺序/已配值的合法性），空值允许先存、留待稍后补 */
function submitHeaderDialog() {
  const name = (headerForm.value.name || '').trim()
  const candidate: AiHeaderBo = {
    id: headerForm.value.id,
    name,
    enabled: headerForm.value.enabled,
    send: headerForm.value.send,
    remark: headerForm.value.remark,
    sep: headerForm.value.sep,
    segments: headerForm.value.segments
  }
  const list = headers.value.slice()
  if (headerDialog.value.index >= 0) list[headerDialog.value.index] = candidate
  else list.push(candidate)
  const result = validateHeaders(list, { paramPaths: paramPaths(), signEnabled: signEnabled.value, requireValue: false })
  if (!result.ok) {
    headerDialog.value.error = result.msg
    return
  }
  headers.value = list
  // 用途可能从「请求头」切成「变量」，切完重排保证变量区恒在前
  reorderRows()
  headerDialog.value.visible = false
}

// ==================== 请求预演（本地拼装，不调后端） ====================
const previewDialog = ref<{ visible: boolean; title: string }>({ visible: false, title: '' })
const previewResult = ref<AiPreviewVo | null>(null)

/** 按字典取展示文案：请求方法显示 POST 而不是 2 */
function dictLabel(options: DictItem[], value?: string): string {
  return options.find((item) => item.value === value)?.label || value || ''
}

/** 预演里的请求头占位行（含状态与示例值） */
const previewHeaderRows = computed(() => {
  const ctxOpts = {
    paramPaths: paramPaths(),
    paramValues: paramValues(),
    signEnabled: signEnabled.value,
    method: dictLabel(httpMethodOptions.value, authForm.value.httpMethod),
    contentType: authForm.value.contentType
  }
  return [
    {
      name: 'Content-Type',
      value: authForm.value.contentType || '',
      sample: authForm.value.contentType || '',
      ready: !!authForm.value.contentType,
      missing: [] as string[]
    },
    ...headerPreviewRows(headers.value, ctxOpts)
  ]
})

/** 预演里缺配置的明细（按行展开） */
const previewMissingDetail = computed<string[]>(() => {
  const rows = previewHeaderRows.value
  const detail: string[] = []
  rows.forEach((row) => row.missing.forEach((msg) => detail.push(`${row.name}：${msg}`)))
  return detail
})

/**
 * 本地拼装预演结果：只读当前配置，不发任何请求
 * 请求头取自清单（占位预览），签名给原文示意，缺配置收进 missingParams 红标签
 * @returns 与后端预演同形状的结果对象
 */
function buildLocalPreview(): AiPreviewVo {
  const missingParams: string[] = []
  const headersRow = previewHeaderRows.value
  headersRow.forEach((row) => {
    if (!row.ready) missingParams.push(`${row.name}：${row.missing.join('；') || t('未就绪')}`)
  })
  if (!authForm.value.contentType) missingParams.push(t('Content-Type 未填'))
  // 变量行不发送，但变量本身缺值/引用不成立同样要拦，否则请求头里引用到的只是一个空值
  const allIssues = validateHeaders(headers.value, { paramPaths: paramPaths(), signEnabled: signEnabled.value, requireValue: true })
  if (!allIssues.ok) missingParams.push(allIssues.msg)

  let signSource = ''
  let signResult = ''
  if (signEnabled.value) {
    const sources = signSourceArray.value.length ? signSourceArray.value : ['appId', 'appKey', 'ts', 'nonce']
    if (authForm.value.signOrder === '3') {
      const template = (authForm.value.signTemplate || '').trim()
      if (template) {
        signSource = template
      } else {
        missingParams.push(t('签名模板未填'))
        signSource = t('（签名模板未填）')
      }
    } else {
      const ordered = authForm.value.signOrder === '2' ? sources : [...sources].sort()
      signSource = ordered.map((item) => `${item}=…`).join('&')
    }
    const alg = dictLabel(signAlgOptions.value, authForm.value.signAlg) || t('未选算法')
    signResult = `${t('签名算法')}：${alg}。${t('本地预演只展示签名原文，真实摘要由运行时计算。')}`
  }

  const headerMap: Record<string, string> = {}
  headersRow.forEach((row) => {
    // 用示例值而非占位串：预演就是给人看「生成出来的大概内容」
    const text = row.sample || row.value
    if (text) headerMap[row.name] = text
  })

  return {
    httpMethod: dictLabel(httpMethodOptions.value, authForm.value.httpMethod),
    url: t('（本地预演，不访问真实接口；实际地址由运行时按基础信息拼装）'),
    headers: headerMap,
    bodyText: '',
    signSource,
    signResult,
    missingParams
  }
}

/** 预演只用当前配置本地拼装，不请求后端 */
const handlePreview = async () => {
  if (!props.configId) return
  const [validateErr] = await toValidate(authFormRef)
  if (validateErr) return
  previewResult.value = buildLocalPreview()
  previewDialog.value = { visible: true, title: t('请求预演结果（本地预演，未接后端）') }
}

/**
 * 提交前校验：只查结构与必填项（重名/引用参数不存在/签名未开启等）
 * 值是否为空不在这里拦：草稿是半成品状态，空值由「请求预演」与接线后的落库校验点名
 * @returns ok 与第一条错误
 */
const validate = (): { ok: boolean; msg: string } => {
  if (!authForm.value.httpMethod) return { ok: false, msg: t('请求方法不能为空') }
  if (!authForm.value.contentType) return { ok: false, msg: t('Content-Type 不能为空') }
  if (signEnabled.value && !authForm.value.signAlg) return { ok: false, msg: t('签名算法不能为空') }
  if (signEnabled.value && authForm.value.signOrder !== '3' && signSourceArray.value.length === 0) {
    return { ok: false, msg: t('签名要素至少要勾一个') }
  }
  if (signEnabled.value && authForm.value.signOrder === '3' && !authForm.value.signTemplate) {
    return { ok: false, msg: t('自定义模板不能为空') }
  }
  const result = validateHeaders(headers.value, { paramPaths: paramPaths(), signEnabled: signEnabled.value, requireValue: false })
  if (!result.ok) return { ok: false, msg: result.msg }
  return { ok: true, msg: '' }
}

defineExpose({ load, markSaved, getAuthPayload, validate, isDirty: () => dirty.value, dirty })
</script>

<style scoped>
/* 预演结果里的原文/摘要按等宽字体原样展示，保留换行与缩进 */
.code-pre {
  margin: 0 0 8px;
  padding: 10px 12px;
  max-height: 260px;
  overflow: auto;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 4px;
  background: var(--el-fill-color-light);
  font-family: Menlo, Consolas, monospace;
  font-size: 12px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
}

/* 签名结果单独给个强调底色，和签名原文区分开 */
.code-pre-result {
  border-color: var(--el-color-success-light-5);
  background: var(--el-color-success-light-9);
}

/* 请求头名称与值用等宽字体，形似真实报文 */
.font-mono {
  font-family: Menlo, Consolas, monospace;
  font-size: 12px;
}

/* 请求头编辑弹窗内容自己滚动：字段多，屏矮时也要能滚到底部参数 */
.header-dialog-body {
  max-height: calc(100vh - 240px);
  padding-right: 6px;
  overflow-y: auto;
}
</style>

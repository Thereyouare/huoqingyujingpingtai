<!-- 算法网关 - 输入参数页签 v2：参数树（树视图 / 键值列表 / JSON 文本三视图共用一份数据） -->
<template>
  <div v-loading="loading">
    <el-alert
      class="mb-2"
      type="info"
      :closable="false"
      show-icon
      :title="
        t(
          'aiParamTreeTip',
          '参数按树组织：对象/数组是容器节点，只承载子节点；布尔/数字/字符串是叶子节点，配「数据来源」。路径由父链自动拼出，不用手写。粘贴 JSON 可直接把真实请求体展开成树；导入不落库，点弹窗「确定」才整棵树一起保存。'
        )
      "
    />

    <el-row :gutter="10" class="mb-2">
      <el-col :span="5">
        <AFormSelect
          v-model="viewMode"
          label="视图"
          :options="viewSelectOptions"
          tooltip="POST + application/json 默认树视图；GET/DELETE 与表单类默认键值列表；三种视图读写同一份数据，切换不丢配置"
          @change="handleViewChange"
        ></AFormSelect>
      </el-col>
      <el-col :span="5">
        <AFormSelect
          v-model="activeParamType"
          label="写入位置"
          :options="paramTypeOptions"
          tooltip="一个位置一棵参数树：body/header/query/path/form/multipart/cookie 各自保存各自的节点"
          @change="handleParamTypeChange"
        ></AFormSelect>
      </el-col>
      <el-col :span="14">
        <div class="flex items-center justify-end gap-2">
          <span v-if="dirtyTip" class="text-xs text-orange-500">{{ dirtyTip }}</span>
          <el-button v-permi="['fire:aiConfig:update']" type="primary" plain icon="DocumentAdd" @click="openPasteDialog">{{
            t('粘贴 JSON')
          }}</el-button>
          <el-button
            v-permi="['fire:aiConfig:update']"
            icon="Plus"
            :disabled="imageNodeExists"
            :title="imageNodeExists ? t('只能有一个参数承载图片') : undefined"
            @click="openAddRoot"
            >{{ t('新增根节点') }}</el-button
          >
        </div>
      </el-col>
    </el-row>

    <!-- 图例：一眼分清容器 / 叶子 / 图片 -->
    <div class="mb-2 flex flex-wrap items-center gap-2 text-xs text-gray-600">
      <span>{{ t('图例') }}：</span>
      <el-tag size="small" type="primary" effect="plain">{{ t('对象 / 数组 = 容器') }}</el-tag>
      <el-tag size="small" effect="plain">{{ t('字符 / 数字 / 布尔 = 叶子') }}</el-tag>
      <el-tag size="small" type="danger" effect="plain">{{ t('图片参数（全配置至多一条，必须是叶子）') }}</el-tag>
      <span class="ml-2">{{ t('单元总数') }}{{ nodeCount }}</span>
    </div>

    <!-- 树视图 -->
    <el-table v-if="viewMode === 'tree'" :data="treeData" row-key="id" stripe default-expand-all :tree-props="{ children: 'children' }">
      <el-table-column :label="t('键名')" min-width="200">
        <template #default="{ row }">
          <div class="flex items-center gap-1">
            <el-tag v-if="isContainer(row)" size="small" type="primary" effect="plain">{{ row.nodeType === '5' ? '[]' : '{}' }}</el-tag>
            <span class="font-mono">{{ keyLabel(row) }}</span>
            <span v-if="isContainer(row)" class="text-xs text-gray-400">({{ (row.children || []).length }})</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column :label="t('类型')" align="center" width="110">
        <template #default="{ row }">
          <span>{{ aiNodeTypeLabel(row.nodeType) }}</span>
          <span v-if="row.nodeType === '5'" class="ml-1 text-xs text-gray-500">&lt;{{ aiNodeTypeLabel(row.elementType || '1') }}&gt;</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('中文名')" prop="paramName" min-width="130" show-overflow-tooltip />
      <el-table-column :label="t('分类')" align="center" width="110">
        <template #default="{ row }">
          <el-tag v-if="row.paramCategory" size="small" :type="row.paramCategory === '2' ? 'danger' : 'info'">{{
            aiDictLabel(paramCategoryOptions, row.paramCategory)
          }}</el-tag>
          <span v-else class="text-gray-400">-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('数据来源')" align="center" width="120">
        <template #default="{ row }">
          <span v-if="isContainer(row)" class="text-gray-400">{{ t('容器不取值') }}</span>
          <span v-else>{{ aiDictLabel(paramSourceOptions, row.valueSource) || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('值')" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">
          <span v-if="isContainer(row)" class="text-gray-400">-</span>
          <span v-else-if="row.paramCategory === '2'">{{ aiDictLabel(imageModeOptions, row.imageMode) || t('未选图片形态') }}</span>
          <span v-else-if="row.fixedValue">{{ row.fixedValue }}</span>
          <span v-else class="text-gray-400">{{ t('未填') }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('操作')" align="center" fixed="right" width="220">
        <template #default="{ row }">
          <el-button
            v-if="isContainer(row)"
            v-permi="['fire:aiConfig:update']"
            link
            type="primary"
            icon="Plus"
            :title="t('新增子节点')"
            @click="openAddChild(row)"
          ></el-button>
          <el-button
            v-permi="['fire:aiConfig:update']"
            link
            type="primary"
            icon="CirclePlus"
            :title="t('新增同级节点')"
            @click="openAddSibling(row)"
          ></el-button>
          <el-button v-permi="['fire:aiConfig:update']" link type="success" icon="Edit" :title="t('编辑节点')" @click="openEditNode(row)"></el-button>
          <el-button
            v-permi="['fire:aiConfig:delete']"
            link
            type="danger"
            icon="Delete"
            :title="t('删除节点')"
            @click="handleDeleteNode(row)"
          ></el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 键值列表：与树同一份数据，键名与值可直接改；GET/DELETE 的 query 位置标题为「查询参数」 -->
    <div v-if="viewMode === 'keyvalue'" class="mb-1 text-sm font-medium">{{ keyvalueTitle }}</div>
    <el-table v-if="viewMode === 'keyvalue'" :data="flatLeaves" stripe row-key="id">
      <el-table-column :label="t('键名')" min-width="180">
        <template #default="{ row }">
          <AFormInput
            v-model="row.keySegment"
            :show-form-item="false"
            :maxlength="128"
            :disabled="rowParentIsArray(row)"
            :tooltip="rowParentIsArray(row) ? t('数组元素下标由位置决定（0,1,2…），不能改') : undefined"
          ></AFormInput>
        </template>
      </el-table-column>
      <el-table-column :label="t('全路径')" prop="paramKey" min-width="200" show-overflow-tooltip />
      <el-table-column :label="t('中文名')" min-width="130">
        <template #default="{ row }">
          <AFormInput v-model="row.paramName" :show-form-item="false" :maxlength="64"></AFormInput>
        </template>
      </el-table-column>
      <el-table-column :label="t('分类')" align="center" width="150">
        <template #default="{ row }">
          <AFormSelect
            v-model="row.paramCategory"
            :options="categorySelectOptions"
            :show-form-item="false"
            :clearable="true"
            @change="() => resetRowSource(row)"
          ></AFormSelect>
        </template>
      </el-table-column>
      <el-table-column :label="t('数据来源')" align="center" width="160">
        <template #default="{ row }">
          <AFormSelect
            v-model="row.valueSource"
            :options="sourceOptionsFor(row.paramCategory)"
            :show-form-item="false"
            :clearable="true"
            @change="() => handleRowSourceChange(row)"
          ></AFormSelect>
        </template>
      </el-table-column>
      <el-table-column :label="t('值')" min-width="200">
        <template #default="{ row }">
          <!-- 值列按来源联动：固定值/加密值出输入框，图片出形态名，其余来源不收值 -->
          <AFormInput
            v-if="needFixedValue(row)"
            v-model="row.fixedValue"
            :show-form-item="false"
            :maxlength="2000"
            :placeholder="t('固定值')"
          ></AFormInput>
          <span v-else-if="row.paramCategory === '2'" class="text-xs">{{ aiDictLabel(imageModeOptions, row.imageMode) || t('未选图片形态') }}</span>
          <span v-else class="text-gray-400">-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('操作')" align="center" fixed="right" width="130">
        <template #default="{ row }">
          <el-button v-permi="['fire:aiConfig:update']" link type="success" icon="Edit" @click="openEditNode(row)"></el-button>
          <el-button
            v-permi="['fire:aiConfig:delete']"
            link
            type="danger"
            icon="Delete"
            :title="t('删除节点')"
            @click="handleDeleteNode(row)"
          ></el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- JSON 文本视图：直接改整棵树的结构，语法错误时禁止保存与切回 -->
    <div v-if="viewMode === 'json'" class="mt-1">
      <AFormInput
        v-model="jsonText"
        label="参数树 JSON"
        type="textarea"
        :rows="18"
        span="24"
        :maxlength="200000"
        :placeholder="t('把要发出的请求体整段贴进来或直接改结构')"
        tooltip="合法 JSON 会重建整棵树（同一父节点下同名的节点保留原分类、值、外壳等标注）；语法错误时禁止保存、禁止切回树视图"
        @input="handleJsonTextChange"
      ></AFormInput>
      <div class="mt-1 flex items-center gap-2">
        <el-button type="primary" icon="Refresh" :disabled="!!jsonError" @click="handleApplyJson">{{ t('按此 JSON 重建树') }}</el-button>
        <el-button icon="RefreshLeft" @click="resetJsonText">{{ t('重新生成') }}</el-button>
        <span v-if="jsonError" class="text-xs text-red-500">{{ jsonError }}</span>
        <span v-else class="text-xs text-green-600">{{ t('JSON 合法，可保存') }}</span>
      </div>
    </div>

    <!-- 请求预览：json / form-data / param 三种格式，全部本地生成、不调接口 -->
    <div class="mt-4">
      <div class="mb-1 flex flex-wrap items-center gap-2">
        <span class="text-sm font-medium">{{ t('请求预览') }}</span>
        <el-radio-group v-model="previewFormat" size="small">
          <el-radio-button label="json">JSON</el-radio-button>
          <el-radio-button label="form-data">form-data</el-radio-button>
          <el-radio-button label="param">param</el-radio-button>
        </el-radio-group>
        <span class="text-xs text-gray-500">{{ t('取值口径：固定值 → 变量占位；图片显示为占位文本') }}</span>
        <el-button link type="primary" icon="CopyDocument" @click="copyPreview">{{ t('复制') }}</el-button>
      </div>
      <AFormInput
        :model-value="previewText"
        type="textarea"
        :rows="10"
        span="24"
        :maxlength="200000"
        :disabled="true"
        tooltip="按当前写入位置的参数树本地拼出请求内容：JSON 出请求体、form-data 出分段文本、param 出 a=1&b=2 编码串；本预览不调后端接口"
      ></AFormInput>
    </div>

    <!-- 粘贴 JSON 导入 -->
    <AModal v-model="pasteDialog.visible" :title="t('粘贴 JSON 导入')" width="760px" :loading="false" @confirm="handlePasteImport">
      <AFormInput
        v-model="pasteText"
        label="JSON 文本"
        type="textarea"
        :rows="14"
        span="24"
        :maxlength="200000"
        :placeholder="t('把真实请求体或平台示例整段贴进来，对象/数组建容器、布尔/数字/字符串建叶子')"
        tooltip="导入只在当前页面重建树，不调接口、不落库；同名同路径（同父节点下同键名）的节点只补键名与类型，保留原配置"
      ></AFormInput>
      <div v-if="pasteResult" class="mt-2 text-xs" :class="pasteResult.error ? 'text-red-500' : 'text-green-600'">
        {{
          pasteResult.error
            ? pasteResult.error
            : `${t('已导入：新增 ')}${pasteResult.added}${t(' 个节点，沿用 ')}${pasteResult.matched}${t(' 个已有节点')}`
        }}
      </div>
      <div class="mt-2 text-xs text-gray-500">
        {{ t('提示：粘贴后先核对「图片参数」节点是否标成了分类 2、图片形态是否选好，再保存。') }}
      </div>
    </AModal>

    <!-- 新增根节点 / 新增子节点 -->
    <AModal v-model="addDialog.visible" :title="addDialog.title" width="560px" :loading="false" @confirm="submitAddNode">
      <el-form label-width="110px">
        <AFormInput
          v-if="!addDialog.isArrayChild"
          v-model="addDialog.key"
          label="键名"
          :maxlength="128"
          span="24"
          :placeholder="addDialog.parent && isContainer(addDialog.parent) ? t('如 messages、role、imageB64') : t('顶层字段名')"
          tooltip="同一父节点下不能重名；数组节点的子节点键名由系统按 0,1,2… 自动生成"
        ></AFormInput>
        <AFormInput
          v-else
          :model-value="String(addDialog.arrayIndex)"
          label="数组下标"
          span="24"
          :disabled="true"
          tooltip="新增数组元素时下标自动排在最后，删除元素后整段下标会自动重排"
        ></AFormInput>
        <AFormSelect
          v-model="addDialog.nodeType"
          label="节点类型"
          :options="nodeTypeOptions"
          span="24"
          tooltip="对象/数组是容器，可继续加子节点；字符/数字/布尔是叶子，直接配值"
        ></AFormSelect>
        <AFormSelect
          v-if="addDialog.nodeType === '5'"
          v-model="addDialog.elementType"
          label="数组元素类型"
          :options="elementTypeOptions"
          span="24"
          tooltip="数组里每个元素的类型：字符/数字/布尔是标量数组，对象是元素为对象的数组；新增元素时按它建节点"
        ></AFormSelect>
      </el-form>
    </AModal>

    <!-- 节点编辑：字段按分类与类型联动显隐 -->
    <AModal v-model="editDialog.visible" :title="editDialog.title" width="760px" :loading="false" @confirm="submitEditNode">
      <el-form label-width="120px">
        <AFormInput
          v-model="editForm.keySegment"
          label="键名"
          :maxlength="128"
          span="24"
          :disabled="editForm.parentIsArray"
          :tooltip="keySegmentTooltip"
        ></AFormInput>
        <AFormSelect v-model="editForm.nodeType" label="节点类型" :options="nodeTypeOptions" span="12" :disabled="hasChildren"></AFormSelect>
        <AFormSelect
          v-if="editForm.nodeType === '5'"
          v-model="editForm.elementType"
          label="数组元素类型"
          :options="elementTypeOptions"
          span="12"
          :disabled="hasChildren && !!editForm.elementType"
          tooltip="数组里每个元素的类型；已有元素类型且已有子节点时不能改（先删子节点），否则已有元素类型会不一致；元素类型缺失（历史数据）时必须补选"
        ></AFormSelect>
        <AFormSelect
          v-model="editForm.paramCategory"
          label="参数分类"
          :options="categorySelectOptions"
          span="12"
          :clearable="true"
          tooltip="先定这个值从哪来：设备参数=执行端从采集任务带过来；固定参数=人手填一次；自定义参数=平台算出来的。选了分类，下面「数据来源」只列这一类可选的值"
          @change="handleCategoryChange"
        ></AFormSelect>
        <AFormInput v-model="editForm.paramName" label="中文名" :maxlength="64" span="12"></AFormInput>
        <AFormInput
          :model-value="editForm.paramKey"
          label="全路径"
          span="12"
          :disabled="true"
          tooltip="派生列，保存时由后端按父链算，页面只读"
        ></AFormInput>
        <AFormSelect
          v-if="!isContainer(editForm)"
          v-model="editForm.valueSource"
          label="数据来源"
          :options="sourceOptionsFor(editForm.paramCategory)"
          span="12"
        ></AFormSelect>
        <AFormInput
          v-if="needFixedValue(editForm)"
          v-model="editForm.fixedValue"
          label="固定值"
          :maxlength="2000"
          span="24"
          :placeholder="t('来源为固定值/加密值时必须填；其它来源不用填')"
        ></AFormInput>
        <AFormSelect
          v-if="editForm.paramCategory === '2'"
          v-model="editForm.imageMode"
          label="图片形态"
          :options="imageModeOptions"
          span="24"
          tooltip="裸 base64 / data URI / 图片地址 URL / multipart 文件；图片参数全配置只能有一条且必须是叶子"
        ></AFormSelect>
        <AFormInput
          v-if="editForm.valueSource === '32'"
          v-model="editForm.secretRef"
          label="密钥键名"
          :maxlength="64"
          span="12"
          :placeholder="'appKey'"
          tooltip="从密钥容器取值，不落明文"
        ></AFormInput>
        <AFormInput v-model="editForm.remark" label="备注" :maxlength="255" span="24"></AFormInput>
      </el-form>
    </AModal>
  </div>
</template>

<script setup lang="ts" name="AiParamPanel">
import {
  AI_PARAM_VIEW_OPTIONS,
  AI_PARAM_TYPE_BODY,
  AI_PARAM_TYPE_HEADER,
  AI_PARAM_TYPE_QUERY,
  AI_PARAM_TYPE_FORM,
  AI_PARAM_TYPE_MULTIPART,
  AI_PARAM_VIEW_JSON,
  AI_SOURCE_IMAGE,
  AI_SOURCE_NEED_FIXED_VALUE,
  AI_SOURCE_NEED_EXPRESSION,
  AI_SOURCE_SECRET,
  AI_CATEGORY_SOURCE_MAP,
  AI_PARAM_TYPE_FALLBACK,
  AI_PARAM_CATEGORY_FALLBACK,
  AI_PARAM_SOURCE_FALLBACK,
  AI_IMAGE_MODE_FALLBACK,
  AI_NODE_TYPE_FALLBACK,
  aiDictLabel,
  aiNodeTypeLabel
} from '@/api/business/algorithmgateway/param/aiParamTypes'
import {
  buildRequestPreview,
  buildTree,
  createNode,
  findParentNode,
  flattenTree,
  hasImageParamNode,
  importJsonToTree,
  isContainerNode,
  nextTempId,
  recomputeDerived,
  removeNodeFromTree,
  stripContainerValues,
  treeToSampleJson,
  validateParamTrees
} from './paramTreeUtils'
import type { ParamNode, PreviewFormat } from './paramTreeUtils'
import { getParamTree } from '@/api/business/algorithmgateway/param/aiParamApi'
import { showMsgSuccess, showConfirm, showAlertWarning } from '@/utils/modal'

const props = defineProps<{
  /** 算法主键；为空时页签不可编辑（由父组件控制是否渲染） */
  configId: string | number
  /** 请求方法与 Content-Type，用来决定默认写入位置与默认视图 */
  httpMethod?: string
  contentType?: string
}>()

const { t } = useI18n()

/** 本页签不调后端接口：字典、分类、来源、图片形态、节点类型全部使用前端内置常量 */
const paramTypeOptions = computed<DictItem[]>(() => AI_PARAM_TYPE_FALLBACK)
const paramCategoryOptions = computed<DictItem[]>(() => AI_PARAM_CATEGORY_FALLBACK)
const paramSourceOptions = computed<DictItem[]>(() => AI_PARAM_SOURCE_FALLBACK)
const imageModeOptions = computed<DictItem[]>(() => AI_IMAGE_MODE_FALLBACK)
const nodeTypeOptions = computed<DictItem[]>(() => AI_NODE_TYPE_FALLBACK)
/** 数组元素类型和节点类型是同一套编码（1字符 2数字 3布尔 4对象 5数组=二维），复用一个字典 */
const elementTypeOptions = computed<DictItem[]>(() => nodeTypeOptions.value)

/** 容器节点可以留空分类，所以分类下拉带一个「不填」选项 */
const categorySelectOptions = computed<DictItem[]>(() => [{ label: t('不填（容器）'), value: '', elTagClass: '' }, ...paramCategoryOptions.value])

const loading = ref(false)
/** 每个写入位置一棵树：一次只显示当前位置的树，切回来不丢改动 */
const trees = ref<Record<string, ParamNode[]>>({})
/** 已从后端拉过的位置：没拉过的位置切过去时要现拉 */
const loadedTypes = ref<string[]>([])
/** 上次加载/保存时的快照（序列化后比对，判断有没有脏数据） */
const snapshots = ref<Record<string, string>>({})

const viewMode = ref<string>('tree')
const activeParamType = ref<string>(AI_PARAM_TYPE_BODY)
/** 上一个写入位置：位置切换被取消时用于回弹选择框 */
const previousParamType = ref<string>(AI_PARAM_TYPE_BODY)
const jsonText = ref('')
const jsonError = ref('')
/** JSON 文本是否有「编辑过但未按重建树应用」的改动：切走视图/位置前要用它弹确认 */
const jsonDirty = ref(false)
const dirtyTip = ref('')
/** 请求预览格式：body 默认 JSON，表单/查询/头/路径默认 param（编码串） */
const previewFormat = ref<PreviewFormat>('json')

/** 三种格式的预览文本：全部本地计算，不调用后端接口 */
const previewText = computed<string>(() => {
  const preview = buildRequestPreview(trees.value[activeParamType.value] ?? [])
  if (previewFormat.value === 'form-data') return preview.formData
  if (previewFormat.value === 'param') return preview.param
  return preview.json
})

/** 视图选项：JSON 文本有语法错误时置灰「树视图」，禁止在错误未修正时切回（与守卫同一口径） */
const viewSelectOptions = computed<DictItem[]>(() =>
  AI_PARAM_VIEW_OPTIONS.map((item) => (item.value === 'tree' && !!jsonError.value ? { ...item, disabled: true } : item))
)

/** 键值列表标题：query 位置（GET/DELETE）显示「查询参数」，其余显示「键值列表」 */
const keyvalueTitle = computed<string>(() => (activeParamType.value === AI_PARAM_TYPE_QUERY ? t('查询参数') : t('键值列表')))

/** JSON 文本视图是否存在语法错误：供外层弹窗「确定」按钮置灰 */
const jsonInvalid = computed<boolean>(() => viewMode.value === AI_PARAM_VIEW_JSON && !!jsonError.value)

/** 全配置是否已有图片参数节点：有则「新增根节点」置灰（一个配置只能有一个参数承载图片） */
const imageNodeExists = computed<boolean>(() => hasImageParamNode(Object.keys(trees.value).map((type) => trees.value[type])))

/** 复制预览文本：优先走剪贴板 API，失败时退化为提示手工复制 */
async function copyPreview(): Promise<void> {
  try {
    await navigator.clipboard.writeText(previewText.value)
    showMsgSuccess(t('已复制到剪贴板'))
  } catch {
    showAlertWarning(t('浏览器不允许访问剪贴板，请手工选择文本复制'))
  }
}

const treeData = computed<ParamNode[]>(() => trees.value[activeParamType.value] ?? [])
const nodeCount = computed<number>(() => flattenTree(treeData.value).length)
/** 键值列表视图只看叶子；容器的键名在树视图里改 */
const flatLeaves = computed<ParamNode[]>(() => flattenTree(treeData.value).filter((node) => !isContainerNode(node)))

/** 是否有未保存改动：任一已加载位置的树与快照不一致即 dirty */
const dirty = computed<boolean>(() => {
  const types = Object.keys(trees.value)
  return types.some((type) => payloadOf(trees.value[type]) !== (snapshots.value[type] ?? ''))
})

function isContainer(node: any): boolean {
  return isContainerNode(node)
}

/** 树表里数组下标显示成 [0]，对象字段显示成键名 */
function keyLabel(node: ParamNode): string {
  const parent = findParentNode(treeData.value, node.id)
  const isIndex = parent ? parent.nodeType === '5' : false
  return isIndex ? `[${node.keySegment}]` : node.keySegment || ''
}

/** 键值列表里数组元素的键名是否只读：父节点是数组时键名是位置下标，由重算统一编排 */
function rowParentIsArray(row: ParamNode): boolean {
  return findParentNode(treeData.value, row.id)?.nodeType === '5'
}

/** 分类约束后的取值来源：来源必须属于该分类；没有分类时不列来源（先选分类） */
function sourceOptionsFor(category?: string): DictItem[] {
  const allowed = AI_CATEGORY_SOURCE_MAP[category || ''] ?? []
  // 表达式/签名中间值需要「表达式」字段，该字段已不在前端展示，先不给选，避免配出没有值的节点
  return paramSourceOptions.value.filter((item) => allowed.includes(String(item.value)) && !AI_SOURCE_NEED_EXPRESSION.includes(String(item.value)))
}

/** 键值列表里改分类后，旧的来源可能不属于新分类，就地清掉，避免「来源与分类打架」 */
function resetRowSource(row: ParamNode): void {
  const allowed = AI_CATEGORY_SOURCE_MAP[row.paramCategory || ''] ?? []
  if (row.valueSource && !allowed.includes(row.valueSource)) row.valueSource = undefined
  if (row.paramCategory !== '2') row.imageMode = undefined
  if (row.paramCategory !== '3' && row.valueSource !== '55') row.fixedValue = undefined
}

/** 键值列表里改来源后，清掉与新来源不匹配的从属字段（与编辑弹窗 handleCategoryChange 同口径） */
function handleRowSourceChange(row: ParamNode): void {
  if (!AI_SOURCE_NEED_FIXED_VALUE.includes(row.valueSource || '')) row.fixedValue = undefined
  if (row.valueSource !== AI_SOURCE_SECRET) row.secretRef = undefined
}

/** 改分类时把与新分类不匹配的来源及从属字段清空，避免留下「来源与分类打架」的旧值 */
function handleCategoryChange(): void {
  const form = editForm.value
  if (isContainerNode(form)) {
    form.valueSource = undefined
    form.fixedValue = undefined
    form.imageMode = undefined
    form.secretRef = undefined
    return
  }
  const allowed = AI_CATEGORY_SOURCE_MAP[form.paramCategory || ''] ?? []
  if (form.valueSource && !allowed.includes(form.valueSource)) form.valueSource = undefined
  if (form.paramCategory !== '2') form.imageMode = undefined
  if (form.paramCategory !== '3' && form.valueSource !== '55') form.fixedValue = undefined
  if (form.valueSource !== AI_SOURCE_SECRET) form.secretRef = undefined
}

/** 序列化用于比对脏数据：派生列与 children 一并忽略（它们随结构变化自动重算） */
function payloadOf(roots: ParamNode[] | undefined): string {
  return JSON.stringify(flattenTree(roots ?? []).map((node) => flattenNode(node)))
}

function flattenNode(node: ParamNode): Record<string, any> {
  // isBase/varName 已随表达式下线从界面移除；这里不再写出，避免把「隐藏字段」的旧默认值带进草稿与提交体
  return {
    id: node.id,
    parentId: node.parentId,
    keySegment: node.keySegment,
    nodeType: node.nodeType,
    paramCategory: node.paramCategory,
    paramType: node.paramType,
    paramName: node.paramName,
    valueSource: node.valueSource,
    fixedValue: node.fixedValue,
    imageMode: node.imageMode,
    secretRef: node.secretRef,
    remark: node.remark
  }
}

/** 按请求方法与 Content-Type 选默认写入位置（规格第 33 条） */
function defaultParamType(): string {
  const method = props.httpMethod || '2'
  const contentType = props.contentType || 'application/json'
  if (method === '1' || method === '5') return AI_PARAM_TYPE_QUERY
  if (contentType.includes('multipart/form-data')) return AI_PARAM_TYPE_MULTIPART
  if (contentType.includes('x-www-form-urlencoded')) return AI_PARAM_TYPE_FORM
  return AI_PARAM_TYPE_BODY
}

/** 默认视图：body 树；其它位置键值列表更顺手；请求头恒键值列表 */
function defaultView(paramType: string): string {
  if (paramType === AI_PARAM_TYPE_HEADER) return 'keyvalue'
  return paramType === AI_PARAM_TYPE_BODY ? 'tree' : 'keyvalue'
}

/**
 * 初始化某个写入位置的参数树：从后端拉取该位置的整棵树（接线后一个位置一次整表替换保存）
 * @param paramType 写入位置
 * @param configIdOverride 算法主键（可覆盖 props，便于父组件在同一个 tick 里传入）
 */
async function loadType(paramType: string, configIdOverride?: string | number): Promise<void> {
  const cid = configIdOverride ?? props.configId
  const [err, list] = await getParamTree(cid, paramType)
  if (err) return
  const roots = buildTree(list ?? [])
  recomputeDerived(roots)
  trees.value[paramType] = roots
  snapshots.value[paramType] = payloadOf(roots)
  if (!loadedTypes.value.includes(paramType)) loadedTypes.value = [...loadedTypes.value, paramType]
}

/**
 * 打开弹窗时由父组件调用：六个写入位置并行从后端拉取（无配置的位置返回空树）
 * @param configId 算法主键（可覆盖 props，便于父组件在同一个 tick 里传入）
 */
async function load(configId?: string | number): Promise<void> {
  const id = configId ?? props.configId
  if (!id) return
  activeParamType.value = defaultParamType()
  previousParamType.value = activeParamType.value
  viewMode.value = defaultView(activeParamType.value)
  trees.value = {}
  loadedTypes.value = []
  snapshots.value = {}
  jsonError.value = ''
  dirtyTip.value = ''
  previewFormat.value = defaultPreviewFormat(activeParamType.value)
  // 接线后从库内加载：请求头不在输入页签（走鉴权页签），请求头位置(2)不拉
  loading.value = true
  await Promise.all(AI_PARAM_TYPE_FALLBACK.map((item) => loadType(item.value, id)))
  loading.value = false
  if (!trees.value[activeParamType.value]) trees.value[activeParamType.value] = []
  if (!loadedTypes.value.includes(activeParamType.value)) await loadType(activeParamType.value, id)
  if (viewMode.value === AI_PARAM_VIEW_JSON) resetJsonText()
}

/** 默认预览格式：body 出 JSON，其余位置出编码串 */
function defaultPreviewFormat(paramType: string): PreviewFormat {
  return paramType === AI_PARAM_TYPE_BODY ? 'json' : 'param'
}

/** 视图切换守卫：JSON 语法错误时兜底拦切树；有未应用的文本改动时先确认，切走即丢弃 */
async function handleViewChange(value: string | number | boolean): Promise<void> {
  const target = String(value)
  if (target === 'tree' && jsonError.value) {
    viewMode.value = AI_PARAM_VIEW_JSON
    showAlertWarning(`${t('JSON 文本有语法错误，请先修正：')}${jsonError.value}`)
    return
  }
  if (target === AI_PARAM_VIEW_JSON) {
    resetJsonText()
    return
  }
  if (jsonDirty.value) {
    const [confirmErr] = await showConfirm(t('JSON 文本里有未按「重建树」应用的改动，切走将丢弃，是否继续？'))
    if (confirmErr) {
      viewMode.value = AI_PARAM_VIEW_JSON
      return
    }
    jsonDirty.value = false
  }
  if (viewMode.value === 'keyvalue') recomputeDerived(trees.value[activeParamType.value] ?? [])
}

/** 写入位置切换：没初始化过就现建一棵空树，预览格式跟随位置；JSON 文本有未应用改动时先确认 */
async function handleParamTypeChange(value: string | number | boolean): Promise<void> {
  const type = String(value)
  if (jsonDirty.value) {
    const [confirmErr] = await showConfirm(t('JSON 文本里有未应用的改动，切换写入位置将丢弃，是否继续？'))
    if (confirmErr) {
      activeParamType.value = previousParamType.value
      return
    }
    jsonDirty.value = false
  }
  previousParamType.value = type
  viewMode.value = defaultView(type)
  jsonError.value = ''
  previewFormat.value = defaultPreviewFormat(type)
  if (!loadedTypes.value.includes(type)) await loadType(type)
  resetJsonText()
}

/** JSON 文本按当前树重新生成（含固定值与外壳，能直接看出将发出的 body） */
function resetJsonText(): void {
  jsonText.value = treeToSampleJson(trees.value[activeParamType.value] ?? [])
  jsonError.value = ''
  jsonDirty.value = false
}

/** 输入即校验：错误位置尽量算到行号，方便定位；同时标记文本有未应用的改动 */
function handleJsonTextChange(value: string | number | boolean): void {
  const text = String(value ?? '')
  jsonDirty.value = true
  try {
    JSON.parse(text)
    jsonError.value = ''
  } catch (e) {
    const raw = String(e)
    const positionMatch = raw.match(/position\s+(\d+)/i)
    if (positionMatch) {
      const position = Number(positionMatch[1])
      const line = text.slice(0, position).split('\n').length
      jsonError.value = `${t('第')} ${line} ${t('行附近语法错误：')}${raw}`
    } else {
      jsonError.value = raw
    }
  }
}

/** 把 JSON 文本按路径重建整棵树（标注保留），语法错误时不重建 */
function syncJsonToTree(): boolean {
  if (viewMode.value !== AI_PARAM_VIEW_JSON) return true
  if (jsonError.value) return false
  const imported = importJsonToTree(jsonText.value, trees.value[activeParamType.value] ?? [], props.configId, activeParamType.value, 'rebuild')
  if (imported.error) {
    jsonError.value = imported.error
    return false
  }
  trees.value[activeParamType.value] = imported.roots
  trimmedTip(`按 JSON 重建：新增 ${imported.added}，沿用 ${imported.matched}`)
  jsonDirty.value = false
  return true
}

function handleApplyJson(): void {
  if (!syncJsonToTree()) {
    showAlertWarning(jsonError.value)
    return
  }
  showMsgSuccess(t('已按 JSON 重建参数树，记得点弹窗「确定」才落库'))
}

/** 顶部脏数据提示（只在当前有改动时显示） */
function trimmedTip(text: string): void {
  dirtyTip.value = text
}

// ==================== 粘贴 JSON 导入 ====================
const pasteDialog = ref<DialogState>({ visible: false, title: '' })
const pasteText = ref('')
const pasteResult = ref<{ added: number; matched: number; error: string } | null>(null)

const openPasteDialog = () => {
  pasteText.value = ''
  pasteResult.value = null
  pasteDialog.value = { visible: true, title: t('粘贴 JSON 导入') }
}

/** 导入只重建当前位置的树，不调接口、不落库 */
const handlePasteImport = () => {
  if (!pasteText.value.trim()) {
    showAlertWarning(t('请先粘贴一段 JSON'))
    return
  }
  const imported = importJsonToTree(pasteText.value, trees.value[activeParamType.value] ?? [], props.configId, activeParamType.value, 'merge')
  pasteResult.value = { added: imported.added, matched: imported.matched, error: imported.error }
  if (imported.error) return
  trees.value[activeParamType.value] = imported.roots
  trimmedTip(`粘贴导入：新增 ${imported.added}，沿用 ${imported.matched}`)
  showMsgSuccess(t('已导入到参数树，确认无误后点弹窗「确定」保存'))
  pasteDialog.value.visible = false
}

// ==================== 新增节点 ====================
const addDialog = ref({
  visible: false,
  title: '',
  parent: null as ParamNode | null,
  isArrayChild: false,
  arrayIndex: 0,
  key: '',
  nodeType: '1',
  elementType: '1'
})

/** 新增节点默认类型：根节点给容器（对象），数组元素给对象，对象字段给叶子字符 */
const openAddRoot = () => {
  addDialog.value = {
    visible: true,
    title: t('新增根节点'),
    parent: null,
    isArrayChild: false,
    arrayIndex: 0,
    key: '',
    nodeType: '4',
    elementType: '1'
  }
}

const openAddChild = (parent: ParamNode) => {
  const isArrayChild = parent.nodeType === '5'
  addDialog.value = {
    visible: true,
    title: `${t('在')}${keyLabel(parent)}${t('下新增子节点')}`,
    parent,
    isArrayChild,
    // 数组追加取 length：依赖 recomputeDerived 把下标重排成 0..n-1，否则删过元素后会与残留下标撞名
    arrayIndex: isArrayChild ? (parent.children?.length ?? 0) : 0,
    key: '',
    // 数组元素按父节点已定的元素类型建：对象数组加的是对象节点，字符数组加的是字符节点
    nodeType: isArrayChild ? parent.elementType || '1' : '1',
    elementType: '1'
  }
}

/**
 * 新增同级节点：与目标节点同父
 * 目标是数组元素时，同级就是「同一个数组再追加一个元素」（下标取 length，重算时统一前移）
 */
const openAddSibling = (node: ParamNode) => {
  const parent = findParentNode(treeData.value, node.id)
  const isArraySibling = parent ? parent.nodeType === '5' : false
  addDialog.value = {
    visible: true,
    title: parent ? `${t('在')}${keyLabel(parent)}${t('下新增同级节点')}` : t('新增根节点'),
    parent: parent ?? null,
    isArrayChild: isArraySibling,
    arrayIndex: isArraySibling ? (parent?.children?.length ?? 0) : 0,
    key: '',
    // 数组同级按父节点已定的元素类型建；对象字段同级默认叶子字符
    nodeType: isArraySibling ? parent?.elementType || '1' : '1',
    elementType: '1'
  }
}

const submitAddNode = () => {
  const dialog = addDialog.value
  const parent = dialog.parent
  const segment = dialog.isArrayChild ? String(dialog.arrayIndex) : dialog.key.trim()
  if (!segment) {
    showAlertWarning(t('请填键名'))
    return
  }
  const siblings = parent ? (parent.children ?? []) : (trees.value[activeParamType.value] ?? [])
  if (siblings.some((item) => item.keySegment === segment)) {
    showAlertWarning(t('同一层级下已存在同名节点'))
    return
  }
  const node = createNode({
    id: nextTempId(),
    parentId: parent ? parent.id : null,
    keySegment: segment,
    nodeType: dialog.nodeType,
    elementType: dialog.nodeType === '5' ? dialog.elementType || '1' : undefined,
    paramType: activeParamType.value,
    configId: props.configId
  })
  if (parent) {
    parent.children = [...(parent.children ?? []), node]
  } else {
    trees.value[activeParamType.value] = [...(trees.value[activeParamType.value] ?? []), node]
  }
  recomputeDerived(trees.value[activeParamType.value] ?? [])
  addDialog.value.visible = false
  trimmedTip(t('节点已新增（未保存）'))
}

// ==================== 删除节点 ====================
const handleDeleteNode = async (node: ParamNode) => {
  const [confirmErr] = await showConfirm(`${t('是否确认删除节点')}${node.paramKey || node.keySegment}${t('及其子节点？')}`)
  if (confirmErr) return
  const roots = removeNodeFromTree(trees.value[activeParamType.value] ?? [], node.id)
  trees.value[activeParamType.value] = roots
  // 重算会顺带把数组父节点下的下标重排成 0..n-1：删掉首元素后剩下的元素整体前移
  recomputeDerived(roots)
  trimmedTip(t('节点已删除（未保存）'))
}

// ==================== 节点编辑 ====================
const editDialog = ref<DialogState>({ visible: false, title: '' })
const editForm = ref<ParamNode & { parentIsArray?: boolean }>(blankEditForm())
const hasChildren = computed<boolean>(() => !!(editForm.value.children && editForm.value.children.length))

/**
 * 键名提示：数组子节点的键名是位置下标，只读
 * 下标在每次重算时按位置整体重排（删除后前移、追加时取 length），手改会与重排结果打架
 */
const keySegmentTooltip = computed<string>(() =>
  editForm.value.parentIsArray ? t('数组元素下标由位置决定（0,1,2…），删除/新增后自动重排，这里不能改') : t('本段键名；同一父节点下不能重名')
)

function blankEditForm(): ParamNode & { parentIsArray?: boolean } {
  return {
    id: 0,
    parentId: null,
    keySegment: '',
    nodeType: '1',
    paramType: activeParamType.value,
    configId: props.configId,
    // 分类不给默认值：新增一个节点要由配置者回答「这个值从哪来」，默认「固定参数」会让所有新节点都变成固定值
    paramCategory: undefined,
    valueSource: undefined
  }
}

const openEditNode = (node: ParamNode) => {
  const parent = findParentNode(treeData.value, node.id)
  editForm.value = { ...node, children: node.children, parentIsArray: parent ? parent.nodeType === '5' : false }
  editDialog.value = { visible: true, title: `${t('编辑节点')}${node.paramKey || node.keySegment}` }
}

/** 固定值显隐：固定参数必须填；其它分类只在「固定值 / 加密值」来源时出现 */
function needFixedValue(node: any): boolean {
  if (isContainer(node)) return false
  return node.paramCategory === '3' || AI_SOURCE_NEED_FIXED_VALUE.includes(node.valueSource || '')
}

function submitEditNode(): void {
  const form = editForm.value
  const segment = (form.keySegment ?? '').trim()
  if (!segment) {
    showAlertWarning(t('键名不能为空'))
    return
  }
  // 分类与节点类型联动：容器清掉分类与值，图片必须是叶子
  if (isContainerNode(form)) {
    form.elementType = form.nodeType === '5' ? form.elementType || '1' : undefined
    form.paramCategory = undefined
    form.valueSource = undefined
    form.fixedValue = undefined
    form.imageMode = undefined
    form.secretRef = undefined
  } else {
    // 叶子节点的分类决定「数据来源」可选范围（方案 B），保存前再挡一遍，防止切分类后留下旧来源
    const allowed = AI_CATEGORY_SOURCE_MAP[form.paramCategory || ''] ?? []
    if (!allowed.length) {
      showAlertWarning(t('请先选择参数分类（它决定这个值从哪来）'))
      return
    }
    if (!form.valueSource) {
      showAlertWarning(t('请选择数据来源'))
      return
    }
    if (!allowed.includes(form.valueSource)) {
      showAlertWarning(t('数据来源与参数分类不匹配，请重新选择'))
      return
    }
    if (form.paramCategory === '2') {
      form.valueSource = AI_SOURCE_IMAGE
      if (!form.imageMode) form.imageMode = '1'
      form.fixedValue = undefined
    }
    if (!AI_SOURCE_NEED_FIXED_VALUE.includes(form.valueSource)) form.fixedValue = undefined
    if (form.valueSource !== AI_SOURCE_SECRET) form.secretRef = undefined
  }
  const siblings = (findParentNode(trees.value[activeParamType.value] ?? [], form.id)?.children ?? treeData.value).filter(
    (item) => String(item.id) !== String(form.id)
  )
  if (!form.parentIsArray && siblings.some((item) => item.keySegment === segment)) {
    showAlertWarning(t('同一层级下已存在同名节点'))
    return
  }
  // 写回树：按 id 定位就地替换（保留 children）
  const replace = (nodes: ParamNode[]): ParamNode[] =>
    nodes.map((node) => {
      if (String(node.id) === String(form.id)) return { ...form, children: node.children }
      return node.children && node.children.length ? { ...node, children: replace(node.children) } : node
    })
  const roots = replace(trees.value[activeParamType.value] ?? [])
  trees.value[activeParamType.value] = roots
  recomputeDerived(roots)
  editDialog.value.visible = false
  trimmedTip(t('节点已修改（未保存）'))
}

// ==================== 暴露给 algo.vue ====================
/** 汇总各已加载位置的平铺节点：先重算派生列（paramKey/nodeLevel/sortNo、数组下标），保证提交与草稿不带旧路径 */
function buildSections(): Array<{ paramType: string; nodes: ParamNode[] }> {
  return loadedTypes.value.map((type) => {
    const roots = trees.value[type] ?? []
    recomputeDerived(roots)
    // 容器节点剥离值属性：后端拦「对象/数组节点不能配置取值方式」，历史残留的分类/来源在这里清掉
    return { paramType: type, nodes: stripContainerValues(flattenTree(roots)) }
  })
}

/**
 * 取所有已加载位置的保存载荷：一个位置一棵树，整表替换
 * @returns [{paramType, nodes}]
 */
function getSavePayloads(): Array<{ paramType: string; nodes: ParamNode[] }> {
  syncJsonToTree()
  return buildSections()
}

/**
 * 保存前整体校验：JSON 文本错误 + 前端可判定规则
 * @returns ok 与第一条错误信息
 */
function validate(): { ok: boolean; msg: string } {
  if (viewMode.value === AI_PARAM_VIEW_JSON) {
    if (jsonError.value) return { ok: false, msg: `${t('参数树 JSON 语法错误：')}${jsonError.value}` }
    if (!syncJsonToTree()) return { ok: false, msg: `${t('参数树 JSON 无法重建：')}${jsonError.value}` }
  }
  const msg = validateParamTrees(Object.keys(trees.value).map((type) => trees.value[type]))
  return { ok: !msg, msg }
}

/** 是否有图片参数节点：调试前判断「必须上传一张图片」 */
function hasImageNode(): boolean {
  return hasImageParamNode(Object.keys(trees.value).map((type) => trees.value[type]))
}

/**
 * 取所有已加载位置的可引用叶子路径（鉴权页请求头里「引用参数」的下拉数据源）
 * 只给叶子：容器节点本身不产生值，引用它拼进字符串没有意义
 * @returns 形如 messages[0].content[0].text 的路径
 */
function getParamPaths(): string[] {
  const paths: string[] = []
  Object.keys(trees.value).forEach((type) => {
    flattenTree(trees.value[type] ?? [])
      .filter((node) => !isContainerNode(node))
      .forEach((node) => {
        if (node.paramKey) paths.push(node.paramKey)
      })
  })
  return paths
}

/**
 * 取叶子的示例值（鉴权页「示例值预演」用）：配了固定值的叶子直接给固定值，没配的路径不出现在结果里
 * @returns 路径 → 固定值
 */
function getParamValues(): Record<string, string> {
  const values: Record<string, string> = {}
  Object.keys(trees.value).forEach((type) => {
    flattenTree(trees.value[type] ?? [])
      .filter((node) => !isContainerNode(node) && node.paramKey && (node.fixedValue ?? '').trim() !== '')
      .forEach((node) => {
        values[node.paramKey as string] = (node.fixedValue ?? '').trim()
      })
  })
  return values
}

defineExpose({
  load,
  getSavePayloads,
  validate,
  getParamPaths,
  getParamValues,
  isDirty: () => dirty.value,
  dirty,
  hasImageNode,
  jsonInvalid
})

watch(
  () => [props.httpMethod, props.contentType],
  () => {
    // 只在还没加载过时跟随基础信息，避免用户已切换位置后又被重置
    if (!loadedTypes.value.length) {
      activeParamType.value = defaultParamType()
      viewMode.value = defaultView(activeParamType.value)
    }
  }
)
</script>

<style scoped>
/* 树表里键名用等宽字体，路径类字段更易对齐 */
.font-mono {
  font-family: Menlo, Consolas, monospace;
  font-size: 12px;
}
</style>

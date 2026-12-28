<!-- 算法网关 - 输出参数页签 v2：响应样例路径树 + 勾选槽位生成规则 + 整批提交 -->
<template>
  <div v-loading="loading">
    <el-alert
      class="mb-2"
      type="info"
      :closable="false"
      show-icon
      :title="
        t(
          'aiOutputTip',
          '输出参数决定「从响应里读什么、读到之后算什么」。先粘一段真实响应，页面把它拆成路径树；在树上勾槽位就自动生成取数规则，不用手敲路径。固定槽位（告警类型 / 置信度 / 是否告警 / 检测框 / 经度 / 纬度）各只能配一条，其余一律配成附加字段；「解析样例」按结果展示——表头是业务字段，每行一条识别结果。'
        )
      "
    />

    <el-row :gutter="10" class="mb-2">
      <el-col :span="12">
        <div class="flex flex-wrap items-center gap-2 text-xs text-gray-600">
          <span>{{ t('样例：') }}</span>
          <el-tag v-if="sampleJson" size="small" type="success" effect="plain">{{ t('已粘贴') }}{{ sampleNodeCount }}{{ t('条路径') }}</el-tag>
          <el-tag v-else size="small" type="info" effect="plain">{{ t('未粘贴（可先配规则，调试时再回填）') }}</el-tag>
          <span v-if="sampleJson">· {{ aiDictLabel(sampleSourceOptions, sampleSource) }}</span>
          <span>· {{ t('已配规则') }}{{ rules.length }}{{ t('条') }}</span>
        </div>
      </el-col>
      <el-col :span="12">
        <div class="flex items-center justify-end gap-2">
          <el-button v-permi="['fire:aiConfig:update']" type="primary" plain icon="DocumentAdd" @click="openPasteDialog">{{
            t('粘贴响应 JSON')
          }}</el-button>
          <el-button icon="DataAnalysis" @click="handleSimulate">{{ t('解析样例') }}</el-button>
          <el-button v-permi="['fire:aiConfig:update']" icon="Plus" @click="handleAddRule">{{ t('新增输出字段') }}</el-button>
        </div>
      </el-col>
    </el-row>

    <!-- 路径树：勾槽位即生成规则 -->
    <template v-if="sampleTree.length">
      <div class="mb-1 text-xs text-gray-500">
        {{ t('在「设为」列选一个槽位就自动生成规则；再点「输出规则」里的编辑按钮可补候选路径、值类型与判定条件。') }}
      </div>
      <el-table :key="treeRenderKey" :data="sampleTree" row-key="path" stripe default-expand-all :tree-props="{ children: 'children' }">
        <el-table-column :label="t('路径')" min-width="280">
          <template #default="{ row }">
            <el-tag size="small" :type="row.nodeType === '4' || row.nodeType === '5' ? 'primary' : 'info'" effect="plain" class="mr-1">{{
              aiNodeTypeLabel(row.nodeType)
            }}</el-tag>
            <span class="font-mono">{{ row.keySegment }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('当前取值')" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">{{ displaySampleValue(row.path) }}</template>
        </el-table-column>
        <el-table-column :label="t('设为')" align="center" width="170">
          <template #default="{ row }">
            <AFormSelect
              :model-value="slotOfPath(row.path)"
              :options="slotOptions"
              :show-form-item="false"
              :placeholder="t('不设')"
              :clearable="true"
              @change="(value: any) => handleSlotChange(row, value)"
            ></AFormSelect>
          </template>
        </el-table-column>
      </el-table>
    </template>
    <el-empty v-else :description="t('还没有响应样例。先点「粘贴响应 JSON」，页面会把结构拆成路径树。')" :image-size="80" />

    <!-- 四槽位卡片：一眼看出哪个还没配 -->
    <el-divider content-position="left">{{ t('固定槽位') }}</el-divider>
    <el-row :gutter="10">
      <el-col v-for="slot in singleSlots" :key="slot" :span="6">
        <div class="slot-card" :class="{ 'slot-card--empty': !ruleOfSlot(slot) }">
          <div class="slot-card__head">
            <el-tag size="small" :type="ruleOfSlot(slot) ? 'success' : 'info'">{{ aiDictLabel(slotOptions, slot) }}</el-tag>
            <span class="text-xs text-gray-500">{{ aiDictLabel(valueTypeOptions, ruleOfSlot(slot)?.valueType) || '' }}</span>
          </div>
          <div class="slot-card__path font-mono">{{ ruleOfSlot(slot)?.fieldPath || t('未配置') }}</div>
          <div class="slot-card__foot">
            <el-button
              v-permi="['fire:aiConfig:update']"
              link
              type="primary"
              :icon="ruleOfSlot(slot) ? 'Edit' : 'Plus'"
              @click="handleEditRule(ruleOfSlot(slot), slot)"
            >
              {{ ruleOfSlot(slot) ? t('修改') : t('配置') }}
            </el-button>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 输出规则表：四槽位 + 附加字段 -->
    <el-divider content-position="left">{{ t('输出规则') }}</el-divider>
    <el-table :data="rules" stripe row-key="id">
      <el-table-column :label="t('序号')" align="center" width="60">
        <template #default="{ $index }">{{ $index + 1 }}</template>
      </el-table-column>
      <el-table-column :label="t('字段')" min-width="140" show-overflow-tooltip>
        <template #default="{ row }">
          <!-- 配了业务字段名显示字段名；没配的固定槽位回退显示槽位名 -->
          <el-tag v-if="!row.fieldName" :type="row.slot === '9' ? 'info' : 'success'" size="small">{{ aiDictLabel(slotOptions, row.slot) }}</el-tag>
          <span v-else>{{ row.fieldName }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('字段路径')" prop="fieldPath" min-width="200" show-overflow-tooltip />
      <el-table-column :label="t('值类型')" align="center" width="100">
        <template #default="{ row }">{{ aiDictLabel(valueTypeOptions, row.valueType) }}</template>
      </el-table-column>
      <el-table-column :label="t('判定条件')" min-width="150" show-overflow-tooltip>
        <template #default="{ row }">
          <span v-if="row.compareOp">{{ aiDictLabel(compareOpOptions, row.compareOp) }} {{ row.compareValue }}</span>
          <span v-else-if="row.valueMap" class="text-xs text-gray-600">{{ row.valueMap }}</span>
          <span v-else class="text-gray-400">-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('操作')" align="center" fixed="right" width="130">
        <template #default="{ row }">
          <el-button v-permi="['fire:aiConfig:update']" link type="success" icon="Edit" @click="handleEditRule(row)"></el-button>
          <el-button v-permi="['fire:aiConfig:delete']" link type="danger" icon="Delete" @click="handleDeleteRule(row)"></el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 粘贴响应 JSON -->
    <AModal v-model="pasteDialog.visible" :title="t('粘贴响应 JSON')" width="760px" @confirm="handleParseSample">
      <AFormInput
        v-model="pasteText"
        label="响应样例"
        type="textarea"
        :rows="14"
        span="24"
        :maxlength="200000"
        :placeholder="t('把算法真实返回的一段内容贴进来；大模型在 JSON 前后加了解释文字也直接贴')"
        tooltip="只做结构解析，不发真实请求；解析出的路径树用于勾槽位，规则与样例一起在弹窗「确定」时整批保存"
      ></AFormInput>
      <div v-if="parseMessage" class="mt-2 text-xs" :class="parseMessage.error ? 'text-red-500' : 'text-green-600'">{{ parseMessage.text }}</div>
    </AModal>

    <!-- 规则编辑 -->
    <AModal v-model="editDialog.visible" :title="editDialog.title" width="760px" :loading="false" @confirm="submitRule">
      <el-form ref="ruleFormRef" :model="ruleForm" :rules="ruleRules" label-width="120px">
        <AFormSelect v-model="ruleForm.slot" label="槽位" :options="slotOptions" prop="slot" span="12"></AFormSelect>
        <AFormSelect
          v-model="ruleForm.valueType"
          label="值类型"
          :options="valueTypeOptions"
          prop="valueType"
          span="12"
          tooltip="置信度型会自动把 95 / 95% / 0.95 都归一化成 0~1"
        ></AFormSelect>
        <AFormInput
          v-model="ruleForm.fieldName"
          label="字段名"
          :maxlength="100"
          prop="fieldName"
          span="12"
          tooltip="给人看的中文名，留空就用路径末段"
        ></AFormInput>
        <AFormSelect
          v-model="ruleForm.textExtract"
          label="取数方式"
          :options="textExtractOptions"
          prop="textExtract"
          span="12"
          tooltip="大模型爱在 JSON 前后加解释文字，选「从回答里抠 JSON」就能照样解析"
        ></AFormSelect>
        <AFormInput
          v-model="ruleForm.fieldPath"
          label="首选路径"
          :maxlength="500"
          prop="fieldPath"
          span="24"
          :placeholder="'data.objects[0].label'"
          tooltip="从样例路径树点选会自动带出来；路径自动适配集合与对象两种返回：result 是对象就直取，是数组就对每个元素取值再按「多条聚合」合并；老写法里的 [0] 在对象返回时自动跳过"
        ></AFormInput>
        <AFormInput
          v-model="ruleForm.altPaths"
          label="候选路径"
          type="textarea"
          :rows="2"
          :maxlength="2000"
          prop="altPaths"
          span="24"
          tooltip="一行一个；首选取不到时按顺序再试，用来兼容同一算法不同版本的结构差异"
        ></AFormInput>
        <AFormInput
          v-if="ruleForm.textExtract === '3'"
          v-model="ruleForm.regexExpr"
          label="正则"
          :maxlength="500"
          prop="regexExpr"
          span="24"
          :placeholder="'(\\\\d+(?:\\\\.\\\\d+)?)'"
          tooltip="第一个分组为结果"
        ></AFormInput>
        <AFormInput
          v-model="ruleForm.valueMap"
          label="值映射"
          :maxlength="500"
          prop="valueMap"
          span="24"
          :placeholder="VALUE_MAP_PLACEHOLDER"
          tooltip="把算法返回的原始取值翻成本项目的告警类型；不填就原样使用"
        ></AFormInput>
        <AFormSelect
          v-model="ruleForm.compareOp"
          label="比较运算"
          :options="compareOpOptions"
          prop="compareOp"
          span="12"
          :clearable="true"
          tooltip="用于「是否告警」这类布尔槽位，例如置信度 > 0.5"
        ></AFormSelect>
        <AFormInput
          v-if="ruleForm.compareOp"
          v-model="ruleForm.compareValue"
          label="比较值"
          :maxlength="200"
          prop="compareValue"
          span="12"
        ></AFormInput>
        <AFormSelect
          v-model="ruleForm.valueFrom"
          label="取值内容"
          :options="valueFromOptions"
          prop="valueFrom"
          span="12"
          tooltip="默认取命中处的字段值；选「对象键名」时取键名当值——返回形如 fire:{...}、smoke:{...}（键即告警类型）时，告警类型配路径 * 再选这个"
        ></AFormSelect>
        <AFormSelect
          v-model="ruleForm.aggregate"
          label="多条聚合"
          :options="AI_AGGREGATE_OPTIONS"
          prop="aggregate"
          span="12"
          :clearable="true"
          tooltip="路径命中多个元素（集合返回）时怎么合并：取第一个 / 最大 / 最小 / 全部拼接 / 逐条输出（每条各产出一次识别结果）；不配默认按「第一个」"
        ></AFormSelect>
        <AFormInput
          v-model="ruleForm.defaultValue"
          label="默认值"
          :maxlength="200"
          prop="defaultValue"
          span="12"
          tooltip="上面都取不到时用这个值，留空表示按无结果处理"
        ></AFormInput>
        <AFormSelect v-model="ruleForm.required" label="是否必填" :options="AI_YES_NO_OPTIONS" prop="required" span="12"></AFormSelect>
        <AFormInput v-model="ruleForm.remark" label="备注" type="textarea" :maxlength="255" prop="remark" span="24"></AFormInput>
      </el-form>
    </AModal>

    <!-- 本地模拟取值：不发真实请求，结果视图——表头是业务字段，每行一条识别结果 -->
    <AModal v-model="simulateDialog.visible" :title="t('解析样例（本地模拟取值）')" width="900px" :show-confirm="false">
      <div class="mb-2 text-xs text-gray-500">
        {{ t('每列一个业务字段（表头小字为命中路径），每行一条识别结果；除第 1 行外显示「-」的列未配「逐条输出」，多条结果时该字段只取一个值。') }}
      </div>
      <el-table :data="simulateRows" stripe size="small">
        <el-table-column :label="t('结果序号')" align="center" width="80">
          <template #default="{ $index }">{{ $index + 1 }}</template>
        </el-table-column>
        <el-table-column
          v-for="(col, idx) in simulateColumns"
          :key="col.key"
          :prop="`c${idx}`"
          min-width="150"
          show-overflow-tooltip
          class-name="font-mono"
        >
          <template #header>
            <div>{{ col.label }}</div>
            <div class="simulate-header-path">{{ col.hitPath || t('（未命中）') }}</div>
          </template>
        </el-table-column>
      </el-table>
      <div v-for="note in simulateMissingNotes" :key="note" class="mt-1 text-xs text-red-500">{{ note }}</div>
    </AModal>
  </div>
</template>

<script setup lang="ts" name="AiOutputPanel">
import {
  AI_OUTPUT_SLOT_FALLBACK,
  AI_OUTPUT_VALUE_TYPE_FALLBACK,
  AI_COMPARE_OP_OPTIONS,
  AI_TEXT_EXTRACT_OPTIONS,
  AI_AGGREGATE_OPTIONS,
  AI_VALUE_FROM_OPTIONS,
  AI_YES_NO_OPTIONS,
  AI_SAMPLE_SOURCE_OPTIONS,
  AI_OUTPUT_SINGLE_SLOTS,
  AI_OUTPUT_SLOT_ORDER,
  aiDictLabel,
  aiNodeTypeLabel
} from '@/api/business/algorithmgateway/param/aiParamTypes'
import type { AiOutputBo, AiOutputConfigBo, AiSampleNodeVo } from '@/api/business/algorithmgateway/param/aiParamTypes'
import { resolveJsonPath, resolveJsonPathAll } from './paramTreeUtils'
import type { JsonPathHit } from './paramTreeUtils'
import { getOutputConfig } from '@/api/business/algorithmgateway/param/aiParamApi'
import { toValidate } from '@/utils/to'
import { showMsgSuccess, showConfirm, showAlertWarning } from '@/utils/modal'

/**
 * 值映射与正则的示例文案
 * 用常量而不是直接写在模板属性里：属性值里带双引号的 JSON 会被模板解析器截断
 */
const VALUE_MAP_PLACEHOLDER = '{"fire":"明火","smoke":"烟雾"}'

const props = defineProps<{
  /** 算法主键 */
  configId: string | number
}>()

const { t } = useI18n()

/** 本页签不调后端接口：槽位等字典全部使用前端内置常量 */
const slotOptions = computed<DictItem[]>(() => AI_OUTPUT_SLOT_FALLBACK)
const valueTypeOptions = computed<DictItem[]>(() => AI_OUTPUT_VALUE_TYPE_FALLBACK)
const compareOpOptions = computed<DictItem[]>(() => AI_COMPARE_OP_OPTIONS)
const textExtractOptions = computed<DictItem[]>(() => AI_TEXT_EXTRACT_OPTIONS)
const sampleSourceOptions = computed<DictItem[]>(() => AI_SAMPLE_SOURCE_OPTIONS)
const valueFromOptions = computed<DictItem[]>(() => AI_VALUE_FROM_OPTIONS)

/** 固定槽位（附加字段不在卡片里） */
const singleSlots = computed<string[]>(() => AI_OUTPUT_SLOT_ORDER.filter((slot) => AI_OUTPUT_SINGLE_SLOTS.includes(slot)))

const loading = ref(false)
/** 输出规则（整批提交，本地唯一真相） */
const rules = ref<AiOutputBo[]>([])
/** 样例原文与来源，随规则一起整批保存 */
const sampleJson = ref('')
const sampleSource = ref('1')
const sampleTime = ref<string>()
/** 后端（或本地兜底）解析出的平铺路径节点 */
const sampleNodes = ref<AiSampleNodeVo[]>([])
const treeRenderKey = ref(0)
/** 上次加载/保存时的快照 */
const snapshot = ref('')

/** 路径树顶层节点（平铺按 parentPath 组树） */
const sampleTree = computed<Array<AiSampleNodeVo & { children?: any[] }>>(() => buildSampleTree(sampleNodes.value))
const sampleNodeCount = computed<number>(() => sampleNodes.value.length)

const dirty = computed<boolean>(() => JSON.stringify(snapshotPayload()) !== snapshot.value)

function snapshotPayload() {
  return { sampleJson: sampleJson.value, sampleSource: sampleSource.value, rules: rules.value }
}

/** 按 parentPath 组树；path 缺父节点时当根，避免后端返回不全就整棵树消失 */
function buildSampleTree(flat: AiSampleNodeVo[]): Array<AiSampleNodeVo & { children?: any[] }> {
  const map = new Map<string, AiSampleNodeVo & { children?: any[] }>()
  flat.forEach((node) => map.set(node.path, { ...node, children: [] }))
  const roots: Array<AiSampleNodeVo & { children?: any[] }> = []
  map.forEach((node) => {
    const parent = node.parentPath ? map.get(node.parentPath) : undefined
    if (parent) parent.children!.push(node)
    else roots.push(node)
  })
  return roots
}

/** 路径对应的规则（有则返回） */
function ruleOfPath(path: string): AiOutputBo | undefined {
  return rules.value.find((rule) => rule.fieldPath === path)
}

/** 路径对应的槽位：树上「设为」列的回显 */
function slotOfPath(path: string): string {
  return ruleOfPath(path)?.slot || ''
}

/** 槽位对应的规则（四张卡片用） */
function ruleOfSlot(slot: string): AiOutputBo | undefined {
  return rules.value.find((rule) => rule.slot === slot)
}

/** 树上「当前取值」列：样例里这个路径的实际值 */
function displaySampleValue(path: string): string {
  if (!sampleJson.value) return '-'
  const value = resolveJsonPath(parseSampleSafely(), path)
  if (value === undefined) return '-'
  if (value === null) return 'null'
  if (typeof value === 'object') return Array.isArray(value) ? `[${value.length}]` : '{}'
  return String(value)
}

/** 样例 JSON 解析（失败返回 undefined，页面不因此中断） */
function parseSampleSafely(): any {
  try {
    return JSON.parse(sampleJson.value)
  } catch {
    return undefined
  }
}

/** 按节点类型推荐值类型：1字符 2布尔 3数字 4置信度 5数组或对象 */
function valueTypeOfNode(nodeType: string, slot?: string): string {
  if (slot === '2') return '4'
  if (nodeType === '2') return '3'
  if (nodeType === '3') return '2'
  if (nodeType === '4' || nodeType === '5') return '5'
  return '1'
}

/** 路径末段当字段名：label / label[0] 之类 */
function fieldNameOfPath(path: string): string {
  const last =
    path
      .replace(/\[[^\]]*\]/g, '')
      .split('.')
      .pop() || path
  return last
}

/**
 * 树上选槽位：选中即生成一条规则，清空即删除该路径对应的规则
 * @param node 样例节点
 * @param value 选中的槽位编码
 */
function handleSlotChange(node: AiSampleNodeVo, value: string | number | boolean | undefined): void {
  const slot = String(value ?? '')
  const existing = ruleOfPath(node.path)
  if (!slot) {
    if (existing) rules.value = rules.value.filter((rule) => rule.fieldPath !== node.path)
    treeRenderKey.value += 1
    return
  }
  // 固定槽位各只能配一条：被占用就提示并回退选中状态
  if (AI_OUTPUT_SINGLE_SLOTS.includes(slot)) {
    const occupied = rules.value.find((rule) => rule.slot === slot && rule.fieldPath !== node.path)
    if (occupied) {
      showAlertWarning(`${aiDictLabel(slotOptions.value, slot)}${t('已经配给')}${occupied.fieldPath}${t('，一个槽位只能配一条')}`)
      treeRenderKey.value += 1
      return
    }
  }
  if (existing) {
    existing.slot = slot
    if (!existing.fieldName) existing.fieldName = fieldNameOfPath(node.path)
    return
  }
  rules.value = [
    ...rules.value,
    {
      id: `tmp-${Date.now()}-${rules.value.length}`,
      configId: props.configId,
      slot,
      fieldName: fieldNameOfPath(node.path),
      fieldPath: node.path,
      valueType: valueTypeOfNode(node.nodeType, slot),
      textExtract: '1',
      required: AI_OUTPUT_SINGLE_SLOTS.includes(slot) ? '1' : '0',
      sortNo: rules.value.length + 1
    }
  ]
}

// ==================== 粘贴响应 JSON ====================
const pasteDialog = ref<DialogState>({ visible: false, title: '' })
const pasteText = ref('')
const parseMessage = ref<{ text: string; error: boolean } | null>(null)

const openPasteDialog = () => {
  pasteText.value = sampleJson.value
  parseMessage.value = null
  pasteDialog.value = { visible: true, title: t('粘贴响应 JSON') }
}

/**
 * 解析样例结构（纯本地，不调接口）
 * 产品已决定本页签暂不接后端：不再调 parseSample，直接走文件内的本地 JSON 遍历
 * @param text 样例原文
 * @returns 平铺路径节点（nodeType 口径与后端一致：1字符 2数字 3布尔 4对象 5数组）
 */
function parseNodeList(text: string): AiSampleNodeVo[] {
  return localSampleNodes(text)
}

/** 本地解析：自己走一遍 JSON 结构（与后端 nodeType 口径一致：1字符 2数字 3布尔 4对象 5数组） */
function localSampleNodes(text: string): AiSampleNodeVo[] {
  let root: any
  try {
    root = JSON.parse(text)
  } catch {
    return []
  }
  const nodes: AiSampleNodeVo[] = []
  const walk = (value: any, path: string, keySegment: string, parentPath: string, depth: number) => {
    const nodeType = Array.isArray(value)
      ? '5'
      : value === null
        ? '1'
        : typeof value === 'object'
          ? '4'
          : typeof value === 'number'
            ? '2'
            : typeof value === 'boolean'
              ? '3'
              : '1'
    nodes.push({ path, keySegment, parentPath, nodeType, depth })
    if (nodeType === '4') {
      Object.keys(value).forEach((key) => {
        const childPath = path ? `${path}.${key}` : key
        walk(value[key], childPath, key, path, depth + 1)
      })
    } else if (nodeType === '5') {
      value.forEach((item: any, index: number) => {
        const childPath = `${path}[${index}]`
        walk(item, childPath, String(index), path, depth + 1)
      })
    }
  }
  walk(root, '', '', '', 1)
  return nodes
}

/** 确认粘贴：只有样例变了才重解析，尽量保留已配规则引用的路径（本地解析，无请求） */
const handleParseSample = () => {
  if (!pasteText.value.trim()) {
    showAlertWarning(t('请先粘贴一段响应内容'))
    return
  }
  const nodes = parseNodeList(pasteText.value)
  if (!nodes.length) {
    parseMessage.value = { text: t('这段内容不是合法 JSON，也解析不出路径；可以继续保存原文，但树上勾不了槽位。'), error: true }
    sampleJson.value = pasteText.value
    sampleSource.value = '1'
    sampleNodes.value = []
    treeRenderKey.value += 1
    return
  }
  sampleJson.value = pasteText.value
  sampleSource.value = '1'
  sampleTime.value = new Date().toISOString()
  sampleNodes.value = nodes
  treeRenderKey.value += 1
  parseMessage.value = { text: `${t('已解析出')}${nodes.length}${t('条路径')}`, error: false }
  showMsgSuccess(t('样例已解析，勾槽位即可生成规则；记得点弹窗「确定」整批保存'))
  pasteDialog.value.visible = false
}

// ==================== 规则增删改 ====================
const editDialog = ref<DialogState>({ visible: false, title: '' })
const ruleFormRef = ref<ElFormInstance>()
const ruleForm = ref<AiOutputBo>(initRuleForm())

const ruleRules = computed<ElFormRules>(() => ({
  slot: [{ required: true, message: t('槽位不能为空'), trigger: 'change' }],
  fieldPath: [{ required: true, message: t('字段路径不能为空'), trigger: 'blur' }],
  valueType: [{ required: true, message: t('值类型不能为空'), trigger: 'change' }],
  textExtract: [{ required: true, message: t('取数方式不能为空'), trigger: 'change' }],
  regexExpr: ruleForm.value.textExtract === '3' ? [{ required: true, message: t('选了正则取数就要填正则'), trigger: 'blur' }] : [],
  compareValue: ruleForm.value.compareOp ? [{ required: true, message: t('填了比较运算就要填比较值'), trigger: 'blur' }] : []
}))

function initRuleForm(): AiOutputBo {
  return {
    id: undefined,
    configId: props.configId,
    slot: '9',
    fieldName: undefined,
    fieldPath: '',
    altPaths: undefined,
    valueType: '1',
    valueMap: undefined,
    compareOp: undefined,
    compareValue: undefined,
    textExtract: '1',
    regexExpr: undefined,
    aggregate: undefined,
    valueFrom: '1',
    defaultValue: undefined,
    required: '0',
    remark: undefined
  }
}

/** 新增：默认给第一个空着的固定槽位，都占了就给附加字段 */
const handleAddRule = () => {
  const used = rules.value.filter((rule) => AI_OUTPUT_SINGLE_SLOTS.includes(rule.slot || '')).map((rule) => rule.slot)
  const free = AI_OUTPUT_SINGLE_SLOTS.find((slot) => !used.includes(slot))
  ruleForm.value = { ...initRuleForm(), slot: free || '9' }
  editDialog.value = { visible: true, title: t('新增输出字段') }
}

/**
 * 编辑规则：从卡片进来时带槽位，从表格进来时带整行
 * @param row 已有规则（可空）
 * @param slot 预置槽位
 */
const handleEditRule = (row?: AiOutputBo, slot?: string) => {
  if (row) {
    ruleForm.value = { ...initRuleForm(), ...row }
    editDialog.value = { visible: true, title: t('修改输出字段') }
    return
  }
  ruleForm.value = { ...initRuleForm(), slot: slot || '9' }
  editDialog.value = { visible: true, title: t('配置槽位') }
}

const handleDeleteRule = async (row: AiOutputBo) => {
  const [confirmErr] = await showConfirm(`${t('是否确认删除输出字段')}${row.fieldName || row.fieldPath}?`)
  if (confirmErr) return
  // 只删这一条（按 id）；树里对应路径的「设为」回显随 treeRenderKey 刷新而清空
  rules.value = rules.value.filter((rule) => rule.id !== row.id)
  treeRenderKey.value += 1
}

const submitRule = async () => {
  const [validateErr] = await toValidate(ruleFormRef)
  if (validateErr) return
  const form = ruleForm.value
  const slot = form.slot || ''
  // 正在编辑的这条不算占用：有 id（本地临时 id 或草稿 id）按 id 识别；无 id 的新增按「槽位 + 路径」识别
  const isSelf = (rule: AiOutputBo) => (form.id !== undefined ? rule.id === form.id : rule.slot === slot && rule.fieldPath === form.fieldPath)
  if (AI_OUTPUT_SINGLE_SLOTS.includes(slot)) {
    const occupied = rules.value.find((rule) => rule.slot === slot && !isSelf(rule))
    if (occupied) {
      showAlertWarning(t('这个槽位已经配过了，固定槽位各只能配一条'))
      return
    }
  }
  // id 用本地临时串，整批提交时后端会重分配雪花 id
  const localId = form.id || `tmp-${Date.now()}`
  const next: AiOutputBo = { ...form, id: localId, configId: props.configId, sortNo: rules.value.length + 1 }
  // 就地更新正在编辑的这条（改路径、改字段名都允许），其余规则不动
  const exists = rules.value.some(isSelf)
  rules.value = exists ? rules.value.map((rule) => (isSelf(rule) ? { ...next, sortNo: rule.sortNo } : rule)) : [...rules.value, next]
  editDialog.value.visible = false
  treeRenderKey.value += 1
}

// ==================== 本地模拟取值（结果视图：一列一个业务字段，一行一条识别结果） ====================
const simulateDialog = ref<DialogState>({ visible: false, title: '' })

/** 解析样例结果视图的一列（一个业务字段） */
interface SimulateColumn {
  /** 列 key（对应行数据里的 c0/c1/…） */
  key: string
  /** 业务字段名：规则字段名优先，固定槽位回退槽位名，附加字段回退路径 */
  label: string
  /** 命中路径（表头第二行小字） */
  hitPath: string
  /** 是否配了「逐条输出」（未配的字段只在第 1 行取值） */
  perItem: boolean
  /** 每条结果的取值（值映射 + 归一化后） */
  values: string[]
  /** 全部候选都没取到时的说明（表下列红字） */
  missingNote: string
}

/** 每列一个业务字段 */
const simulateColumns = ref<SimulateColumn[]>([])
/** 行数据：键为 c0/c1/…，对应 simulateColumns 的下标 */
const simulateRows = ref<Array<Record<string, string>>>([])

/** 全部候选都没取到的字段，在表格下方点名 */
const simulateMissingNotes = computed<string[]>(() => simulateColumns.value.filter((col) => col.missingNote).map((col) => col.missingNote))

/**
 * 按候选路径取全部命中（集合/对象自动适配 + 通配键）：
 * 首选路径 → 候选路径按顺序试，取第一个有命中的路径；命中的元素可能不止一个（路径展开到数组或对象键）。
 * 取值内容选「对象键名」时，值取命中处的键名/下标（fire/smoke 这类「键即告警类型」的返回形态）
 */
function pickHits(root: any, rule: AiOutputBo): { matchedPath: string; hits: JsonPathHit[] } {
  const paths = [rule.fieldPath, ...(rule.altPaths || '').split('\n')].map((path) => (path || '').trim()).filter((path) => !!path)
  for (const path of paths) {
    const hits = resolveJsonPathAll(root, path)
    if (!hits.length) continue
    if ((rule.valueFrom || '1') === '2') {
      const keyHits = hits.map((hit) => ({ ...hit, value: hit.key ?? hit.path.split('.').pop() ?? '' }))
      return { matchedPath: path, hits: keyHits }
    }
    return { matchedPath: path, hits }
  }
  return { matchedPath: '', hits: [] }
}

/**
 * 多值聚合：先对每个命中值做值映射与归一化，再按聚合方式合成
 * 未配聚合按「第一个」处理（与单对象返回的老行为一致）；「逐条输出」保留数组（运行时按每条产出一条结果）
 */
function aggregateHits(hits: JsonPathHit[], rule: AiOutputBo): { value: any; count: number; mode: string } {
  const mode = rule.aggregate || '1'
  const mapped = hits.map((hit) => normalizeValue(applyValueMap(hit.value, rule), rule))
  if (mode === '5') return { value: mapped, count: mapped.length, mode }
  if (mode === '4') {
    return {
      value: mapped
        .map((item) => (item === undefined || item === null ? '' : typeof item === 'object' ? JSON.stringify(item) : String(item)))
        .join(','),
      count: mapped.length,
      mode
    }
  }
  if (mode === '2' || mode === '3') {
    const nums = mapped.map(Number).filter((num) => !Number.isNaN(num))
    const value = nums.length ? (mode === '2' ? Math.max(...nums) : Math.min(...nums)) : mapped[0]
    return { value, count: mapped.length, mode }
  }
  return { value: mapped[0], count: mapped.length, mode }
}

/** 值类型归一化：置信度把 95 / 95% / 0.95 统一到 0~1 */
function normalizeValue(value: any, rule: AiOutputBo): any {
  if (value === undefined || value === null) return value
  if (rule.valueType === '4') {
    const text = String(value).replace('%', '').trim()
    const num = Number(text)
    if (Number.isNaN(num)) return value
    const ratio = String(value).includes('%') ? num / 100 : num > 1 ? num / 100 : num
    return Number(ratio.toFixed(4))
  }
  if (rule.valueType === '2') return String(value).toLowerCase() === 'true' || value === 1 || value === '1'
  if (rule.valueType === '3') return Number(value)
  return value
}

/** 值映射：valueMap 是 JSON 对象，命中就换成映射值 */
function applyValueMap(value: any, rule: AiOutputBo): any {
  if (!rule.valueMap) return value
  let map: Record<string, string>
  try {
    map = JSON.parse(rule.valueMap)
  } catch {
    return value
  }
  const key = String(value)
  return Object.prototype.hasOwnProperty.call(map, key) ? map[key] : value
}

/** 本地模拟：不调真实接口，只按样例取值；结果按「一列一个字段、一行一条结果」对齐展示 */
const handleSimulate = () => {
  const root = parseSampleSafely()
  if (root === undefined) {
    showAlertWarning(t('还没有可用的样例 JSON，请先粘贴响应内容'))
    return
  }
  if (!rules.value.length) {
    showAlertWarning(t('还没有配置规则，先勾槽位'))
    return
  }
  const text = (value: any) => (value === undefined || value === null ? '' : typeof value === 'object' ? JSON.stringify(value) : String(value))
  // 列序固定按槽位顺序排（告警类型 → 置信度 → 是否告警 → 检测框 → 经度 → 纬度），附加字段在后、保持配置先后（sort 稳定）
  const slotRank = (slot?: string) => {
    const idx = AI_OUTPUT_SLOT_ORDER.indexOf(slot || '')
    return idx >= 0 ? idx : AI_OUTPUT_SLOT_ORDER.length
  }
  const columns: SimulateColumn[] = [...rules.value]
    .sort((a, b) => slotRank(a.slot) - slotRank(b.slot))
    .map((rule, index) => {
      const { matchedPath, hits } = pickHits(root, rule)
      const mapped = hits.map((hit) => normalizeValue(applyValueMap(hit.value, rule), rule))
      const perItem = (rule.aggregate || '1') === '5'
      const multi = hits.length > 1
      // 表头第二行：单命中给具体形态（含下标），多命中给配置路径 + 命中数
      const hitPath = matchedPath ? (multi ? `${matchedPath}（${t('命中')}${mapped.length}${t('条')}）` : hits[0].path) : ''
      let values: string[] = []
      if (matchedPath) {
        if (perItem) values = mapped.map(text)
        else values = [text(aggregateHits(hits, rule).value)]
      }
      return {
        key: `c-${rule.id || index}`,
        label: rule.fieldName || (rule.slot !== '9' ? aiDictLabel(slotOptions.value, rule.slot) : '') || rule.fieldPath,
        hitPath,
        perItem,
        values,
        missingNote: matchedPath
          ? ''
          : rule.defaultValue
            ? `${rule.fieldName || rule.fieldPath}：${t('全部候选都没取到，接线后用默认值')}${rule.defaultValue}`
            : `${rule.fieldName || rule.fieldPath}：${t('全部候选都没取到，按无结果处理')}`
      }
    })
  // 结果条数 = 各字段「逐条输出」命中数的最大值；未配逐条输出的字段按 1 条算
  const rowCount = Math.max(0, ...columns.map((col) => (col.perItem ? col.values.length : col.values.length ? 1 : 0)))
  simulateColumns.value = columns
  simulateRows.value = Array.from({ length: rowCount }, (_, rowIndex) =>
    Object.fromEntries(columns.map((col, idx) => [`c${idx}`, col.values[rowIndex] ?? '-']))
  )
  simulateDialog.value = { visible: true, title: t('解析样例（本地模拟取值）') }
}

// ==================== 加载 / 保存 / 校验 ====================
/**
 * 加载出参配置：从后端拉取（规则整批 + 上次样例原文；未配置时后端返回空规则）
 * @param configId 算法主键（可覆盖 props）
 */
const load = async (configId?: string | number) => {
  const id = configId ?? props.configId
  if (!id) return
  const [err, vo] = await getOutputConfig(id)
  if (err) return
  rules.value = vo?.rules ? JSON.parse(JSON.stringify(vo.rules)) : []
  sampleJson.value = vo?.sampleJson || ''
  sampleSource.value = vo?.sampleSource || '1'
  sampleTime.value = undefined
  // 从已落库的样例原文重建路径树：树原本只在粘贴确认时构建，加载时不重建的话
  // 重新打开只剩文本、树为空，勾槽位与解析样例都没有基础（非法 JSON 时给空树，原文留在粘贴框里）
  sampleNodes.value = sampleJson.value ? parseNodeList(sampleJson.value) : []
  treeRenderKey.value += 1
  markSaved()
}

/** 保存成功后由父组件调用：重置快照 */
const markSaved = () => {
  snapshot.value = JSON.stringify(snapshotPayload())
}

/** 整批提交时取出参配置载荷（规则按当前顺序重排 sortNo） */
const getOutputConfigPayload = (): AiOutputConfigBo => ({
  configId: props.configId,
  sampleJson: sampleJson.value || undefined,
  sampleSource: sampleSource.value,
  rules: rules.value.map((rule, index) => ({
    ...rule,
    // tmp- 临时 id 只作表格行 key：后端整批删旧插新并重分配雪花 id，上送会让 Long 反序列化失败
    id: typeof rule.id === 'string' && rule.id.startsWith('tmp-') ? undefined : rule.id,
    configId: props.configId,
    sortNo: index + 1
  }))
})

/**
 * 保存前校验
 * @returns ok 与第一条错误
 */
const validate = (): { ok: boolean; msg: string } => {
  const singleUsed: string[] = []
  for (const rule of rules.value) {
    if (!rule.fieldPath) return { ok: false, msg: t('有输出字段没有填路径') }
    if (!rule.slot) return { ok: false, msg: t('有输出字段没有选槽位') }
    if (AI_OUTPUT_SINGLE_SLOTS.includes(rule.slot)) {
      if (singleUsed.includes(rule.slot)) {
        return { ok: false, msg: `${aiDictLabel(slotOptions.value, rule.slot)}${t('配了不止一条')}` }
      }
      singleUsed.push(rule.slot)
    }
    if (rule.textExtract === '3' && !rule.regexExpr) return { ok: false, msg: `${rule.fieldPath}${t('选了正则取数但没填正则')}` }
    if (rule.compareOp && !rule.compareValue) return { ok: false, msg: `${rule.fieldPath}${t('填了比较运算但没填比较值')}` }
    if (rule.valueMap) {
      try {
        JSON.parse(rule.valueMap)
      } catch {
        return { ok: false, msg: `${rule.fieldPath}${t('值映射不是合法 JSON')}` }
      }
    }
  }
  return { ok: true, msg: '' }
}

defineExpose({ load, markSaved, getOutputConfigPayload, validate, isDirty: () => dirty.value, dirty })
</script>

<style scoped>
/* 路径与字段名用等宽字体，长路径更易对齐核对 */
.font-mono {
  font-family: Menlo, Consolas, monospace;
  font-size: 12px;
}

/* 解析样例表头第二行的命中路径小字 */
.simulate-header-path {
  font-family: Menlo, Consolas, monospace;
  font-size: 11px;
  font-weight: normal;
  color: var(--el-text-color-secondary);
  word-break: break-all;
}

/* 槽位卡片：已配与未配用不同底色，扫一眼知道缺什么 */
.slot-card {
  padding: 10px 12px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 4px;
  background: var(--el-fill-color-blank);
}

.slot-card--empty {
  border-style: dashed;
  background: var(--el-fill-color-lighter);
}

.slot-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.slot-card__path {
  min-height: 32px;
  color: var(--el-text-color-regular);
  word-break: break-all;
}

.slot-card__foot {
  display: flex;
  justify-content: flex-end;
}
</style>

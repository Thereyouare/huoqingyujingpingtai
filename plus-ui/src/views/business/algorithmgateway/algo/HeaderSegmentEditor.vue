<!-- 变量 / 请求头值的扁平段编辑器（2026-12-11）：值 = 段列表按段间分隔符拼成，没有嵌套容器；
     每段一个段类型，段类型 2 可在段内放多个引用项，任意段可勾选「加密」 -->
<template>
  <div>
    <div v-if="!segments.length" class="mb-2 text-xs text-gray-500">{{ t('还没有段：点下方「增加段」逐段拼出这一行的值。') }}</div>

    <div v-for="(seg, index) in segments" :key="index" class="seg-card">
      <div class="seg-head">
        <el-tag size="small" class="mr-1">{{ t('段') }} {{ index + 1 }}</el-tag>
        <el-select size="small" :model-value="seg.type" style="width: 230px" @update:model-value="(value) => handleTypeChange(index, value)">
          <el-option v-for="opt in AI_HEADER_SEGMENT_TYPE_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value"></el-option>
        </el-select>
        <el-checkbox :model-value="!!seg.encrypt" class="ml-2" @change="(value) => toggleEncrypt(seg, value)">{{ t('加密') }}</el-checkbox>
        <span class="ml-1 text-xs text-gray-400">{{ segHint(seg) }}</span>
        <div class="ml-auto flex items-center gap-1">
          <el-button link size="small" icon="Top" :disabled="index <= 0" @click="move(index, -1)">{{ t('上移') }}</el-button>
          <el-button link size="small" icon="Bottom" :disabled="index >= segments.length - 1" @click="move(index, 1)">{{ t('下移') }}</el-button>
          <el-button link size="small" type="danger" icon="Delete" @click="remove(index)">{{ t('删除') }}</el-button>
        </div>
      </div>

      <div class="seg-body">
        <el-row :gutter="12">
          <AFormInput
            v-if="seg.type === '1'"
            label="固定值"
            v-model="seg.text"
            :maxlength="2000"
            span="12"
            tooltip="原样拼进去的文字，标点也算，例如 `appId=` 或 `&ts=`"
          ></AFormInput>

          <template v-if="seg.type === '3'">
            <AFormSelect label="时间戳单位" v-model="seg.unit" :options="AI_TS_UNIT_OPTIONS" span="12"></AFormSelect>
            <AFormSelect label="时间戳格式" v-model="seg.format" :options="AI_HEADER_TS_FORMAT_OPTIONS" span="12"></AFormSelect>
            <AFormInput
              label="偏移(秒)"
              v-model="seg.offset"
              type="number"
              span="12"
              tooltip="服务器时钟快了填负数，慢了填正数；生成时按这个值加一层偏移"
            ></AFormInput>
          </template>

          <template v-if="seg.type === '4'">
            <AFormSelect label="随机串形态" v-model="seg.mode" :options="AI_HEADER_NONCE_MODE_OPTIONS" span="12"></AFormSelect>
            <AFormInput
              v-if="seg.mode === '2'"
              label="随机串长度"
              v-model="seg.length"
              :maxlength="4"
              span="12"
              tooltip="十六进制位数，留空默认 32 位"
            ></AFormInput>
          </template>

          <AFormSelect
            v-if="seg.type === '5'"
            label="密钥字段"
            v-model="seg.keyRef"
            :options="AI_HEADER_KEY_FIELD_OPTIONS"
            span="12"
            tooltip="只出现键名，不出现明文；真实值在服务端解密注入"
          ></AFormSelect>

          <AFormSelect
            v-if="seg.type === '11'"
            label="摘要算法"
            v-model="seg.digestAlg"
            :options="AI_HEADER_BODY_DIGEST_OPTIONS"
            span="12"
          ></AFormSelect>

          <AFormInput
            v-if="seg.type === '12'"
            label="运行时请求头"
            v-model="seg.runtimeHeader"
            :maxlength="100"
            span="12"
            tooltip="取实际发送的某个请求头的值，如 Content-Type / Host"
          ></AFormInput>
        </el-row>

        <div v-if="seg.type === '6'" class="text-xs" :class="signEnabled ? 'text-gray-500' : 'text-red-500'">
          {{ signEnabled ? t('取上面签名规则算出来的摘要。') : t('签名规则未开启，先开签名再放这一段。') }}
        </div>
        <div v-else-if="seg.type === '7'" class="text-xs text-gray-500">{{ t('运行时取当前请求的方法（GET / POST…）。') }}</div>
        <div v-else-if="seg.type === '8'" class="text-xs text-gray-500">{{ t('运行时取当前请求的路径（不含协议与域名）。') }}</div>
        <div v-else-if="seg.type === '10'" class="text-xs text-gray-500">
          {{ t('运行时取 query 参数按 key 排序并 URL 编码后的串，无参数为空。') }}
        </div>

        <!-- 段类型 2：引用项列表（多来源，按段内连接符拼接） -->
        <div v-if="seg.type === '2'" class="mt-1">
          <div v-for="(refItem, refIndex) in seg.refs" :key="refIndex" class="mb-1 flex flex-wrap items-center gap-1">
            <el-select
              size="small"
              :model-value="refItem.kind"
              style="width: 170px"
              @update:model-value="(value) => handleRefKindChange(refItem, value)"
            >
              <el-option v-for="opt in AI_HEADER_REF_KIND_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value"></el-option>
            </el-select>
            <el-input
              v-if="refItem.kind === 'text'"
              v-model="refItem.value"
              size="small"
              :maxlength="2000"
              style="width: 240px"
              :placeholder="t('原文，如 appId=')"
            ></el-input>
            <el-select
              v-else-if="refItem.kind === 'param'"
              v-model="refItem.value"
              size="small"
              filterable
              style="width: 320px"
              :placeholder="t('选输入参数')"
            >
              <el-option v-for="opt in paramOptions" :key="opt.value" :label="opt.label" :value="opt.value"></el-option>
            </el-select>
            <el-select
              v-else-if="refItem.kind === 'row'"
              v-model="refItem.value"
              size="small"
              style="width: 220px"
              :placeholder="t('选变量或前面的行')"
            >
              <el-option v-for="opt in rowOptions" :key="opt.value" :label="opt.label" :value="opt.value"></el-option>
            </el-select>
            <el-select v-else-if="refItem.kind === 'ts'" v-model="refItem.unit" size="small" style="width: 110px">
              <el-option v-for="opt in AI_TS_UNIT_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value"></el-option>
            </el-select>
            <el-select v-else-if="refItem.kind === 'key'" v-model="refItem.value" size="small" style="width: 130px">
              <el-option v-for="opt in AI_HEADER_KEY_FIELD_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value"></el-option>
            </el-select>
            <el-select v-else-if="refItem.kind === 'digest'" v-model="refItem.digestAlg" size="small" style="width: 130px">
              <el-option v-for="opt in AI_HEADER_BODY_DIGEST_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value"></el-option>
            </el-select>
            <el-input
              v-else-if="refItem.kind === 'runtimeHeader'"
              v-model="refItem.value"
              size="small"
              :maxlength="100"
              style="width: 200px"
              :placeholder="t('头名称，如 Content-Type')"
            ></el-input>
            <span v-else class="text-xs text-gray-400">{{ refKindHint(refItem.kind) }}</span>
            <el-button link size="small" type="danger" icon="Delete" @click="removeRef(seg, refIndex)">{{ t('删除') }}</el-button>
          </div>
          <div class="mt-1 flex flex-wrap items-center gap-2">
            <el-dropdown trigger="click" @command="(command) => addRef(seg, command)">
              <el-button size="small" plain icon="Plus">{{ t('添加引用项') }}</el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item v-for="opt in AI_HEADER_REF_KIND_OPTIONS" :key="opt.value" :command="opt.value">{{ opt.label }}</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
            <span class="text-xs text-gray-500">{{ t('段内连接符') }}</span>
            <el-select
              size="small"
              :model-value="refSepSelect(seg)"
              style="width: 170px"
              @update:model-value="(value) => handleRefSepChange(seg, value)"
            >
              <el-option v-for="opt in AI_HEADER_SEP_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value"></el-option>
            </el-select>
          </div>
        </div>

        <!-- 段级加密：勾选后展开算法 / 输出编码 / 密钥 -->
        <el-row v-if="seg.encrypt" :gutter="12" class="mt-2">
          <AFormSelect label="加密算法" v-model="seg.encrypt.alg" :options="AI_HEADER_ENC_ALG_OPTIONS" span="8"></AFormSelect>
          <AFormSelect label="输出编码" v-model="seg.encrypt.output" :options="AI_HEADER_ENC_OUTPUT_OPTIONS" span="8"></AFormSelect>
          <AFormSelect
            v-if="needSecret(seg.encrypt.alg)"
            label="密钥来源"
            v-model="seg.encrypt.keySource"
            :options="AI_HEADER_KEY_SOURCE_OPTIONS"
            span="8"
            tooltip="密钥字段=用 appId/appKey/appSecret；引用前面的行=把某一行算出来的值当密钥（两轮 HMAC 用这个）"
          ></AFormSelect>
          <AFormSelect
            v-if="needSecret(seg.encrypt.alg) && seg.encrypt.keySource !== '2'"
            label="密钥字段"
            v-model="seg.encrypt.secretRef"
            :options="AI_HEADER_KEY_FIELD_OPTIONS"
            span="8"
            tooltip="HMAC 类算法必须选密钥，MD5/SHA256 不需要"
          ></AFormSelect>
          <AFormSelect
            v-if="needSecret(seg.encrypt.alg) && seg.encrypt.keySource === '2'"
            label="密钥引用行"
            v-model="seg.encrypt.keyRowRef"
            :options="rowOptions"
            span="8"
            tooltip="只能引用排在它前面的行；被引用的行必须先算出来（例如上一轮的摘要）"
          ></AFormSelect>
        </el-row>
      </div>
    </div>

    <div class="mt-2">
      <el-dropdown trigger="click" @command="addSegment">
        <el-button size="small" type="primary" plain icon="Plus">{{ t('增加段') }}</el-button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item v-for="opt in AI_HEADER_SEGMENT_TYPE_OPTIONS" :key="opt.value" :command="opt.value">{{ opt.label }}</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
      <span class="ml-2 text-xs text-gray-500">{{ t('各段的值按上面的段间分隔符拼成这一行的最终值。') }}</span>
    </div>
  </div>
</template>

<script setup lang="ts" name="HeaderSegmentEditor">
import {
  AI_HEADER_BODY_DIGEST_OPTIONS,
  AI_HEADER_ENC_ALG_OPTIONS,
  AI_HEADER_ENC_OUTPUT_OPTIONS,
  AI_HEADER_KEY_FIELD_OPTIONS,
  AI_HEADER_KEY_SOURCE_OPTIONS,
  AI_HEADER_NONCE_MODE_OPTIONS,
  AI_HEADER_REF_KIND_OPTIONS,
  AI_HEADER_SEGMENT_TYPE_OPTIONS,
  AI_HEADER_SEP_OPTIONS,
  AI_HEADER_TS_FORMAT_OPTIONS,
  AI_TS_UNIT_OPTIONS,
  createHeaderSegment,
  createSegmentEncrypt,
  createSegmentRef
} from '@/api/business/algorithmgateway/param/aiParamTypes'
import type { AiSegmentRef, AiSegmentRefKind, AiHeaderSegment } from '@/api/business/algorithmgateway/param/aiParamTypes'

const props = defineProps<{
  /** 段列表（就地修改，父级拿到的是同一份引用） */
  segments: AiHeaderSegment[]
  /** 可引用的输入参数（label=路径，value=路径） */
  paramOptions: DictItem[]
  /** 可引用的前序行（变量行 + 更早的请求头，label=名称，value=名称） */
  rowOptions: DictItem[]
  /** 签名规则是否开启 */
  signEnabled: boolean
}>()

const { t } = useI18n()

/** 需要密钥的加密算法（HMAC 系） */
const needSecret = (alg?: string) => ['3', '4', '5'].includes(alg || '')

/** 每种段类型的提示 */
function segHint(seg: AiHeaderSegment): string {
  if (seg.encrypt) return t('输出摘要后参与拼接')
  switch (seg.type) {
    case '1':
      return t('原样拼接')
    case '2':
      return t('段内多来源拼接')
    case '3':
      return t('按当前时间算出')
    case '4':
      return t('每次求值重新生成')
    case '5':
      return t('键名占位，服务端注入')
    case '7':
    case '8':
    case '10':
      return t('运行时取值')
    case '11':
      return t('对请求体字节求摘要')
    case '12':
      return t('取实际发送的头')
    default:
      return ''
  }
}

function refKindHint(kind: AiSegmentRefKind): string {
  switch (kind) {
    case 'sign':
      return t('取签名规则算出的摘要')
    case 'method':
      return t('当前请求的方法')
    case 'path':
      return t('当前请求的路径')
    case 'query':
      return t('规范化查询串')
    case 'nonce':
      return t('32 位随机串')
    default:
      return ''
  }
}

/** 段列表：父组件传入的同一份引用，增删改就地生效（与旧编辑器就地改 expr 同一模式） */
const list = computed(() => props.segments)

/** 段换类型：重建该段（保留已勾选的加密配置），避免脏字段跟着走 */
function handleTypeChange(index: number, value: string | number | boolean | undefined) {
  const type = String(value ?? '1')
  const keepEncrypt = list.value[index]?.encrypt ?? null
  const fresh = createHeaderSegment(type)
  if (keepEncrypt) fresh.encrypt = keepEncrypt
  list.value.splice(index, 1, fresh)
}

/** 加密勾选：勾上给默认 HMAC-SHA256 配置，取消就清掉 */
function toggleEncrypt(seg: AiHeaderSegment, checked: string | number | boolean | undefined) {
  seg.encrypt = checked ? createSegmentEncrypt() : null
}

function addSegment(command: unknown) {
  list.value.push(createHeaderSegment(String(command ?? '1')))
}

function remove(index: number) {
  list.value.splice(index, 1)
}

function move(index: number, dir: number) {
  const target = index + dir
  if (target < 0 || target >= list.value.length) return
  const items = list.value
  ;[items[index], items[target]] = [items[target], items[index]]
}

function addRef(seg: AiHeaderSegment, command: unknown) {
  if (!seg.refs) seg.refs = []
  seg.refs.push(createSegmentRef(String(command ?? 'text') as AiSegmentRef['kind']))
}

function removeRef(seg: AiHeaderSegment, index: number) {
  seg.refs?.splice(index, 1)
}

/** 引用项换来源：重建该项，避免脏字段跟着走 */
function handleRefKindChange(refItem: AiSegmentRef, value: string | number | boolean | undefined) {
  const kind = String(value ?? 'text') as AiSegmentRef['kind']
  const index = props.segments.findIndex((seg) => seg.refs?.includes(refItem))
  if (index < 0) return
  const list = props.segments[index].refs!
  list.splice(list.indexOf(refItem), 1, createSegmentRef(kind))
}

/** 段内连接符在「快捷项」与「自定义」之间的映射：空串用 __none__ 哨兵（el-select 把空串当未选） */
function refSepSelect(seg: AiHeaderSegment): string {
  const sep = seg.refSep ?? '&'
  if (!sep) return '__none__'
  return AI_HEADER_SEP_OPTIONS.some((item) => item.value === sep) ? sep : '__custom__'
}

/** 连接符改成快捷项时直接写入；选「自定义」时保留原值，让输入框接管 */
function handleRefSepChange(seg: AiHeaderSegment, value: string | number | boolean | undefined) {
  const next = String(value ?? '')
  if (next === '__custom__') return
  seg.refSep = next === '__none__' ? '' : next
}
</script>

<style scoped lang="scss">
/* 每个段一张卡片，从上到下就是拼接顺序 */
.seg-card {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 4px;
  padding: 8px 10px;
  margin-bottom: 8px;
  background: var(--el-fill-color-blank);
}

.seg-head {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-bottom: 4px;
}

.seg-body {
  padding-left: 4px;
}
</style>

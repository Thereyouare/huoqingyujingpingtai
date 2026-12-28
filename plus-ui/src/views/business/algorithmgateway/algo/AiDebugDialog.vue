<!-- 算法网关 - 接口调试弹窗 v4：调后端真实调试接口，按已落库配置真实调用一次，回显请求/响应/解析/结论四段 -->
<template>
  <!-- 结果只读，页脚只留「关闭」：AModal 用 footer-type 而不是 show-confirm（后者组件不支持，会留一个点了没反应的确定按钮） -->
  <AModal v-model="visible" :title="t('接口调试')" width="960px" footer-type="close-only" @cancel="handleClose">
    <el-alert
      class="mb-2"
      type="info"
      :closable="false"
      show-icon
      :title="t('aiDebugTip', '调试按已落库的配置真实调用一次算法接口。密钥一律打码，图片只显示字节数。')"
    />
    <div v-if="invoking" class="mb-2 text-xs text-gray-500">{{ t('正在调用调试接口…') }}</div>

    <div v-if="configEditTime" class="mb-2 text-xs text-gray-500">
      {{ t('本次调试基于') }}{{ configEditTime }}{{ t(' 保存的配置发起；后端会先比对配置更新时间，配置已变更时会拒绝调试。') }}
    </div>

    <div v-if="!fileBase64" class="mb-2">
      <el-alert type="error" :closable="false" show-icon :title="t('还没有可用的调试图片，请先在弹窗底部「上传调试图片」。')"></el-alert>
    </div>

    <template v-if="result">
      <el-alert
        v-if="result.request?.emptyParams?.length"
        class="mb-2"
        type="warning"
        :closable="false"
        show-icon
        :title="`${t('以下参数有键无值，预演结果不代表真实效果')}：${result.request?.emptyParams?.join('、')}`"
      ></el-alert>

      <el-collapse v-model="activePanels">
        <!-- 一、请求段：后端按已落库配置拼出的真实请求（密钥/图片已打码） -->
        <el-collapse-item name="request" :title="t('一、请求段')">
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item :label="t('请求方法')">{{ result.request?.httpMethod || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('请求地址')">
              <span class="font-mono">{{ result.request?.url || '-' }}</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('请求头')">
              <pre class="debug-pre">{{ headerText }}</pre>
            </el-descriptions-item>
            <el-descriptions-item :label="t('请求体')">
              <pre class="debug-pre">{{ requestBodyText }}</pre>
            </el-descriptions-item>
            <el-descriptions-item v-if="result.request?.signSource" :label="t('签名原文')">
              <pre class="debug-pre">{{ result.request?.signSource }}</pre>
            </el-descriptions-item>
            <el-descriptions-item v-if="result.request?.signResult" :label="t('签名结果')">
              <pre class="debug-pre debug-pre-result">{{ result.request?.signResult }}</pre>
            </el-descriptions-item>
          </el-descriptions>
        </el-collapse-item>

        <!-- 二、响应段：真实调用的响应 -->
        <el-collapse-item name="response" :title="t('二、响应段')">
          <el-descriptions :column="3" border size="small">
            <el-descriptions-item :label="t('状态码')">{{ result.response?.statusCode ?? '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('耗时')">{{
              result.response?.costMs != null ? `${result.response?.costMs} ms` : '-'
            }}</el-descriptions-item>
            <el-descriptions-item :label="t('响应字节')">{{ result.response?.bodyLength ?? '-' }}</el-descriptions-item>
          </el-descriptions>
          <pre class="debug-pre mt-2">{{ shortBody }}</pre>
          <div v-if="result.response?.truncated" class="text-xs text-orange-500 mt-1">{{ t('报文过长已截断，完整内容见对接日志') }}</div>
        </el-collapse-item>

        <!-- 三、解析段：按出参规则解析真实响应 -->
        <el-collapse-item name="parse" :title="t('三、解析段')">
          <el-table v-if="result.parse?.slots?.length" :data="result.parse?.slots" stripe size="small" row-key="slot">
            <el-table-column :label="t('槽位')" align="center" width="110">
              <template #default="{ row }">
                <el-tag size="small" :type="row.slot === '9' ? 'info' : 'success'">{{ aiDictLabel(slotOptions, row.slot) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column :label="t('字段名')" min-width="110" show-overflow-tooltip>
              <template #default="{ row }">{{ row.fieldName || '-' }}</template>
            </el-table-column>
            <el-table-column :label="t('首选路径')" min-width="170" show-overflow-tooltip class-name="font-mono">
              <template #default="{ row }">{{ row.fieldPath || '-' }}</template>
            </el-table-column>
            <el-table-column :label="t('命中路径')" min-width="170" show-overflow-tooltip class-name="font-mono">
              <template #default="{ row }">
                <span v-if="row.hitPath">{{ row.hitPath }}</span>
                <span v-else class="text-red-500">{{ t('未取到') }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('原始值')" min-width="110" show-overflow-tooltip>
              <template #default="{ row }">{{ row.rawValue ?? '-' }}</template>
            </el-table-column>
            <el-table-column :label="t('归一化')" min-width="100" show-overflow-tooltip>
              <template #default="{ row }">{{ row.normalizedValue ?? '-' }}</template>
            </el-table-column>
            <el-table-column :label="t('命中')" align="center" width="90">
              <template #default="{ row }">
                <el-tag v-if="row.hasAlarm === true" size="small" type="danger">{{ t('命中') }}</el-tag>
                <span v-else-if="row.hasAlarm === false" class="text-gray-500">{{ t('未命中') }}</span>
                <span v-else class="text-gray-400">-</span>
              </template>
            </el-table-column>
          </el-table>
          <div v-else class="text-xs text-gray-500">{{ t('本次响应没有解析出结果。') }}</div>

          <div v-if="result.parse?.missing?.length" class="mt-2 text-xs">
            <span class="text-red-500">{{ t('必填槽位缺失：') }}{{ result.parse?.missing?.join('、') }}</span>
          </div>
          <div v-if="result.parse?.message" class="mt-2 text-xs text-orange-500">{{ result.parse?.message }}</div>
        </el-collapse-item>

        <!-- 四、结论段：后端给出的调试结论 -->
        <el-collapse-item name="conclusion" :title="t('四、结论段')">
          <div class="mb-2 text-sm font-medium">{{ result.conclusion?.text || t('（后端未给出结论）') }}</div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item :label="t('是否有结果')">
              <el-tag size="small" :type="result.conclusion?.hasResult ? 'success' : 'info'">{{
                result.conclusion?.hasResult ? t('有') : t('无')
              }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('是否命中')">
              <el-tag size="small" :type="result.conclusion?.hasAlarm ? 'danger' : 'info'">{{
                result.conclusion?.hasAlarm ? t('命中') : t('未命中')
              }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('告警类型')">{{ result.conclusion?.alarmType || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('置信度')">{{ result.conclusion?.confidence ?? '-' }}</el-descriptions-item>
            <el-descriptions-item v-if="result.conclusion?.reason" :label="t('失败原因')" :span="2">
              <span class="text-orange-500">{{ result.conclusion?.reason }}</span>
            </el-descriptions-item>
            <el-descriptions-item v-if="result.conclusion?.parseFailed" :label="t('解析')" :span="2">
              <span class="text-red-500">{{ t('解析失败，本次结果不可用于判定规则是否正确') }}</span>
            </el-descriptions-item>
          </el-descriptions>
        </el-collapse-item>
      </el-collapse>
    </template>

    <el-empty v-else :description="t('还没有调试结果。')" :image-size="70" />
  </AModal>
</template>

<script setup lang="ts" name="AiDebugDialog">
import {
  AI_DEBUG_IMAGE_MAX_BYTES,
  AI_OUTPUT_SLOT_FALLBACK,
  AI_RESPONSE_DISPLAY_LIMIT,
  aiDictLabel
} from '@/api/business/algorithmgateway/param/aiParamTypes'
import type { AiDebugVo } from '@/api/business/algorithmgateway/param/aiParamTypes'
import { debugInvoke } from '@/api/business/algorithmgateway/param/aiParamApi'
import { showAlertWarning } from '@/utils/modal'

const props = defineProps<{
  /** 算法主键 */
  configId: string | number
  /** 算法配置最后保存时间：送后端与 b_ai_config.update_time 比对，防止拿过期配置调试 */
  configEditTime?: string
  /** 调试图片文件名（由父组件底部操作区选定） */
  fileName?: string
  /** 调试图片 base64（不含 data: 前缀，父组件已校验 ≤5 MB） */
  fileBase64?: string
}>()

const visible = defineModel<boolean>({ default: false })

const { t } = useI18n()

/** 槽位字典使用前端内置常量（与出参页签同一套） */
const slotOptions = computed<DictItem[]>(() => AI_OUTPUT_SLOT_FALLBACK)

const result = ref<AiDebugVo | null>(null)
const activePanels = ref<string[]>(['request', 'response', 'parse', 'conclusion'])
/** 调试接口调用中：给顶部一行加载提示 */
const invoking = ref(false)

/** 请求头：Record 转多行文本，形似真实报文 */
const headerText = computed<string>(() => {
  const headers = result.value?.request?.headers
  if (!headers) return '-'
  const keys = Object.keys(headers)
  if (!keys.length) return '-'
  return keys.map((key) => `${key}: ${headers[key]}`).join('\n')
})

/** 请求体：GET/DELETE 没有体时给明确提示 */
const requestBodyText = computed<string>(() => {
  const body = result.value?.request?.bodyText
  return body && body.trim() ? body : t('（该请求没有请求体）')
})

/** 响应文本再兜一层展示上限，免得异常内容把渲染卡住 */
const shortBody = computed<string>(() => {
  const body = result.value?.response?.bodyText || ''
  if (body.length <= AI_RESPONSE_DISPLAY_LIMIT) return body || t('（空响应）')
  return `${body.slice(0, AI_RESPONSE_DISPLAY_LIMIT)}\n…`
})

/**
 * 调用后端调试接口：按已落库配置真实发起一次调用，回显请求/响应/解析/结论四段
 * 图片与 configEditTime 由父组件备好，这里只负责发起与回显；失败清空旧结果，依赖全局错误提示
 */
const handleInvoke = async () => {
  if (!props.configId) return
  if (!props.fileBase64) {
    showAlertWarning(t('调试需要上传一张图片'))
    return
  }
  invoking.value = true
  const [err, data] = await debugInvoke({
    configId: props.configId,
    fileName: props.fileName,
    fileBase64: props.fileBase64,
    configEditTime: props.configEditTime
  })
  invoking.value = false
  result.value = err ? null : (data ?? null)
}

const handleClose = () => {
  visible.value = false
}

/** 对外暴露入口：父组件可主动打开（open），或重跑一次调试（preview） */
defineExpose({
  open: () => {
    visible.value = true
  },
  preview: handleInvoke
})

/** 打开即调试：每次打开先清空上一次回显，避免看到别的算法的结果 */
watch(visible, (value) => {
  if (!value) return
  result.value = null
  if (props.fileBase64 && props.fileBase64.length * 3 > AI_DEBUG_IMAGE_MAX_BYTES) {
    showAlertWarning(t('调试图片不能超过 5 MB'))
    return
  }
  handleInvoke()
})
</script>

<style scoped>
/* 报文与摘要按等宽字体原样展示，保留换行与缩进 */
.debug-pre {
  margin: 0;
  max-height: 240px;
  overflow: auto;
  font-family: Menlo, Consolas, monospace;
  font-size: 12px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
}

/* 签名结果单独强调，和请求体区分开 */
.debug-pre-result {
  border-left: 2px solid var(--el-color-success);
  padding-left: 6px;
}

/* 路径类字段等宽字体，便于逐字符核对 */
.font-mono {
  font-family: Menlo, Consolas, monospace;
  font-size: 12px;
}
</style>

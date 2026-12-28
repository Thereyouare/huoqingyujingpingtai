<!-- 设备自动巡检策略编辑弹窗 -->
<template>
  <AModal
    v-model="visible"
    :title="title"
    :loading="loading"
    :show-fullscreen-toggle="true"
    width="940px"
    @confirm="handleConfirm"
    @cancel="handleCancel"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="132px" label-position="right" class="policy-form">
      <!-- 基础信息 -->
      <section class="form-section">
        <header class="section-head">
          <span class="section-title">基础信息</span>
        </header>
        <el-row :gutter="16">
          <el-col :span="12">
            <AFormInput
              label="策略名称"
              v-model="form.policyName"
              :maxlength="100"
              prop="policyName"
              placeholder="例如：厂区白班巡检"
              :show-form-item="true"
            />
          </el-col>
          <el-col :span="12">
            <AFormSelect
              label="启用状态"
              v-model="form.status"
              :options="statusOptions"
              prop="status"
              :show-form-item="true"
            />
          </el-col>
        </el-row>
      </section>

      <!-- 判定条件 -->
      <section class="form-section">
        <header class="section-head">
          <span class="section-title">判定条件</span>
        </header>
        <el-row :gutter="16">
          <el-col :span="24">
            <AFormSelect
              label="判定方式"
              v-model="form.judgeMode"
              :options="judgeModeOptions"
              prop="judgeMode"
              tooltip="选「两者满足其一」时任一条件达标即判定异常"
              :show-form-item="true"
            />
          </el-col>
          <el-col v-if="needFailThreshold" :span="12">
            <AFormInput
              label="连续失败次数阈值（次）"
              v-model.number="form.failThreshold"
              type="number"
              :min="1"
              :max="999"
              prop="failThreshold"
              tooltip="设得过小会被网络抖动误触发"
              :show-form-item="true"
            >
              <template #append>次</template>
            </AFormInput>
          </el-col>
          <el-col v-if="needOfflineMinutes" :span="12">
            <AFormInput
              label="离线持续时长阈值（分钟）"
              v-model.number="form.offlineMinutes"
              type="number"
              :min="1"
              :max="43200"
              prop="offlineMinutes"
              :show-form-item="true"
            >
              <template #append>分钟</template>
            </AFormInput>
          </el-col>
        </el-row>
      </section>

      <!-- 巡检时间 -->
      <section class="form-section">
        <header class="section-head">
          <span class="section-title">巡检时间</span>
        </header>
        <el-row :gutter="16">
          <!-- 项目没有 AFormTime：用 AFormDate 的 time 模式（已在 AFormDate 里补了 time 的格式分支）。
               value-format 与后端 LocalTime 对齐成 HH:mm:ss，format 只影响输入框里的显示。 -->
          <el-col :span="8">
            <AFormDate
              label="巡检开始时间"
              v-model="form.inspectStartTime"
              type="time"
              format="HH:mm"
              value-format="HH:mm:ss"
              prop="inspectStartTime"
              :show-form-item="true"
            />
          </el-col>
          <el-col :span="8">
            <AFormInput
              label="巡检间隔（分钟）"
              v-model.number="form.inspectIntervalMinutes"
              type="number"
              :min="1"
              :max="1440"
              prop="inspectIntervalMinutes"
              tooltip="两轮巡检之间的间隔"
              :show-form-item="true"
            >
              <template #append>分钟</template>
            </AFormInput>
          </el-col>
          <el-col :span="8">
            <AFormInput
              label="巡检次数（次）"
              v-model.number="form.inspectTimes"
              type="number"
              :min="1"
              :max="144"
              prop="inspectTimes"
              :show-form-item="true"
            >
              <template #append>次</template>
            </AFormInput>
          </el-col>
        </el-row>
        <div class="times-preview">当天执行：{{ scheduleTip.replace(/^当天执行时刻：/, '') }}</div>
      </section>

      <!-- 重复抑制与关单 -->
      <section class="form-section">
        <header class="section-head">
          <span class="section-title">重复抑制与关单</span>
        </header>
        <el-row :gutter="16">
          <el-col :span="12">
            <AFormInput
              label="重复抑制窗口（小时）"
              v-model.number="form.suppressHours"
              type="number"
              :min="0"
              :max="168"
              prop="suppressHours"
              :show-form-item="true"
            >
              <template #append>小时</template>
              <template #suffix>
                <el-tooltip
                  content="同一台设备在窗口内再次被判定异常时只记录、不再生成工单，避免同一处故障反复刷单。填 0 表示不抑制，每次命中都建单。"
                  placement="top"
                >
                  <el-icon class="field-help"><QuestionFilled /></el-icon>
                </el-tooltip>
              </template>
            </AFormInput>
            <div class="field-note">
              同一台设备在 {{ form.suppressHours || 0 }} 小时内重复命中只记 1 张工单；填 0 表示每次都建单
            </div>
          </el-col>
          <el-col :span="12">
            <AFormSelect
              label="恢复后自动关单"
              v-model="form.autoClose"
              :options="yesNoOptions"
              prop="autoClose"
              tooltip="默认否，避免设备抖动导致误关单"
              :show-form-item="true"
            />
          </el-col>
        </el-row>
      </section>

      <!-- 关联分组 -->
      <section class="form-section">
        <header class="section-head">
          <span class="section-title">关联分组</span>
        </header>
        <div v-loading="groupLoading" class="group-panel">
          <div v-if="availableGroups.length" class="group-grid">
            <div
              v-for="group in availableGroups"
              :key="group.id"
              class="group-card"
              :class="{ 'is-checked': selectedGroupIds.includes(group.id) }"
              @click="toggleGroup(group.id)"
            >
              <el-checkbox :model-value="selectedGroupIds.includes(group.id)" @click.stop @change="toggleGroup(group.id)" />
              <span class="group-name">{{ group.groupName }}</span>
              <span class="group-count">{{ group.deviceCount ?? 0 }} 台</span>
            </div>
          </div>
          <div v-else-if="!groupLoading" class="group-empty">没有可用分组，请先到「设备分组」新建</div>
          <div class="group-summary">已选 {{ selectedGroupIds.length }} 个分组</div>
        </div>
      </section>

      <!-- 备注 -->
      <section class="form-section">
        <header class="section-head">
          <span class="section-title">备注</span>
        </header>
        <AFormInput
          label="备注"
          v-model="form.remark"
          type="textarea"
          :maxlength="255"
          prop="remark"
          placeholder="选填，例如说明该策略的适用范围"
          :show-form-item="true"
        />
      </section>

      <div class="form-footnote">巡检命中后统一生成设备类工单（工单来源 = 设备异常），不再区分严重程度分档。</div>
    </el-form>
  </AModal>
</template>

<script setup lang="ts" name="InspectPolicyForm">
import {
  addInspectPolicy,
  getInspectPolicy,
  listInspectAvailableGroups,
  updateInspectPolicy
} from '@/api/business/device/inspectPolicyApi'
import type { DeviceInspectPolicyBo } from '@/api/business/device/inspectPolicyTypes'
import type { DeviceGroupVo } from '@/api/business/device/deviceGroupTypes'
import { showMsgSuccess } from '@/utils/modal'
import { toValidate } from '@/utils/to'

const props = defineProps<{
  /** 编辑的策略ID，为空表示新增 */
  policyId?: string | number
}>()

const emit = defineEmits<{
  (e: 'saved'): void
}>()

const { t } = useI18n()

const visible = ref(false)
const loading = ref(false)
const title = computed(() => (form.value.id ? `${t('修改')}巡检策略` : `${t('新增')}巡检策略`))

/** 判定方式选项 */
const judgeModeOptions = [
  { label: '连续失败次数', value: '1' },
  { label: '离线持续时长', value: '2' },
  { label: '两者满足其一', value: '3' }
]

/** 启用状态选项 */
const statusOptions = [
  { label: '启用', value: '1' },
  { label: '停用', value: '0' }
]

/** 是否选项 */
const yesNoOptions = [
  { label: '是', value: '1' },
  { label: '否', value: '0' }
]

// =========== 表单数据 ===========

const formRef = ref<ElFormInstance>()

const initFormData: DeviceInspectPolicyBo = {
  id: undefined,
  policyName: undefined,
  judgeMode: '1',
  failThreshold: 5,
  offlineMinutes: 30,
  inspectStartTime: '08:00:00',
  inspectIntervalMinutes: 60,
  inspectTimes: 3,
  suppressHours: 2,
  autoClose: '0',
  status: '1',
  remark: undefined,
  groupIds: []
}

const form = ref<DeviceInspectPolicyBo>({ ...initFormData })

const rules = ref<ElFormRules>({
  policyName: [{ required: true, message: '策略名称不能为空', trigger: 'blur' }],
  judgeMode: [{ required: true, message: '判定方式不能为空', trigger: 'change' }],
  inspectStartTime: [{ required: true, message: '巡检开始时间不能为空', trigger: 'change' }],
  inspectIntervalMinutes: [{ required: true, message: '巡检间隔不能为空', trigger: 'blur' }],
  inspectTimes: [{ required: true, message: '巡检次数不能为空', trigger: 'blur' }],
  suppressHours: [{ required: true, message: '重复抑制窗口不能为空', trigger: 'blur' }]
})

/** 判定方式含「连续失败次数」时才需要该阈值 */
const needFailThreshold = computed(() => ['1', '3'].includes(form.value.judgeMode || ''))

/** 判定方式含「离线时长」时才需要该阈值 */
const needOfflineMinutes = computed(() => ['2', '3'].includes(form.value.judgeMode || ''))

/** 巡检时刻预览：让用户直观确认「08:00 + 60 分 × 3 次」到底在几点执行 */
const scheduleTip = computed(() => {
  const start = form.value.inspectStartTime
  const interval = Number(form.value.inspectIntervalMinutes)
  const times = Number(form.value.inspectTimes)
  if (!start || !interval || !times || times < 1 || times > 12) {
    return '每次从开始时间起执行多少轮'
  }
  const parts = start.split(':')
  const baseMinutes = Number(parts[0]) * 60 + Number(parts[1])
  const points: string[] = []
  for (let i = 0; i < times; i++) {
    const total = (baseMinutes + interval * i) % (24 * 60)
    const hh = String(Math.floor(total / 60)).padStart(2, '0')
    const mm = String(total % 60).padStart(2, '0')
    points.push(`${hh}:${mm}`)
  }
  return `当天执行时刻：${points.join(' / ')}`
})

// =========== 分组选择 ===========

const availableGroups = ref<DeviceGroupVo[]>([])
const selectedGroupIds = ref<Array<string | number>>([])
const groupLoading = ref(false)

const loadGroups = async (policyId?: string | number) => {
  groupLoading.value = true
  const [err, data] = await listInspectAvailableGroups(policyId)
  if (!err) {
    availableGroups.value = data || []
  }
  groupLoading.value = false
}

/**
 * 勾选 / 取消勾选某个分组
 * @param groupId 分组主键
 */
const toggleGroup = (groupId: string | number) => {
  const index = selectedGroupIds.value.indexOf(groupId)
  if (index >= 0) {
    selectedGroupIds.value.splice(index, 1)
  } else {
    selectedGroupIds.value.push(groupId)
  }
}

// =========== 打开与保存 ===========

const reset = () => {
  form.value = { ...initFormData, groupIds: [] }
  selectedGroupIds.value = []
  formRef.value?.resetFields()
}

/**
 * 打开弹窗
 * @param policyId 传入主键为编辑，不传为新增
 */
const open = async (policyId?: string | number) => {
  reset()
  const currentId = policyId
  if (currentId) {
    loading.value = true
    const [err, data] = await getInspectPolicy(currentId)
    loading.value = false
    if (err || !data) return
    Object.assign(form.value, {
      ...data,
      // 后端 LocalTime 序列化带秒，这里补全成时间输入框能识别的格式
      inspectStartTime: normaliseTime(data.inspectStartTime)
    })
    selectedGroupIds.value = [...(data.groupIds || [])]
  }
  // 先带 policyId 拉可用分组：编辑时本策略已关联的分组必须留在候选里，否则保存会被当成解绑
  await loadGroups(currentId)
  visible.value = true
}

const handleConfirm = async () => {
  const [validateErr] = await toValidate(formRef)
  if (validateErr) return

  loading.value = true
  form.value.groupIds = [...selectedGroupIds.value]
  const [err] = form.value.id ? await updateInspectPolicy(form.value) : await addInspectPolicy(form.value)
  loading.value = false
  if (!err) {
    showMsgSuccess(form.value.id ? t('message.updateSuccess') : t('message.addSuccess'))
    visible.value = false
    emit('saved')
  }
}

const handleCancel = () => {
  reset()
  visible.value = false
}

/**
 * 把 HH:mm 或 HH:mm:ss 统一成 HH:mm:ss
 * @param value 原始时间字符串
 * @returns 时间输入框可用的字符串
 */
const normaliseTime = (value?: string) => {
  if (!value) return '08:00:00'
  const parts = value.split(':')
  if (parts.length === 3) return value
  if (parts.length === 2) return `${value}:00`
  return value
}

defineExpose({ open })
</script>

<style scoped>
.policy-form {
  max-height: 62vh;
  padding-right: 4px;
  overflow-y: auto;
}

.form-section {
  padding: 12px 16px 4px;
  margin-bottom: 12px;
  background: var(--el-fill-color-lighter);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
}

.section-head {
  display: flex;
  gap: 12px;
  align-items: baseline;
  padding-bottom: 8px;
  margin-bottom: 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.section-title {
  color: var(--el-text-color-primary);
  font-size: 14px;
  font-weight: 600;
}

.section-desc {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.field-help {
  color: var(--el-text-color-secondary);
  cursor: help;
}

.field-note {
  padding: 0 0 12px 132px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
  line-height: 18px;
}

.times-preview {
  padding: 6px 10px;
  margin: -4px 0 10px;
  color: var(--el-color-primary);
  font-size: 12px;
  background: var(--el-color-primary-light-9);
  border-radius: 4px;
}

.group-panel {
  min-height: 60px;
  padding-bottom: 4px;
}

.group-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 8px;
}

.group-card {
  display: flex;
  gap: 8px;
  align-items: center;
  padding: 8px 12px;
  cursor: pointer;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color);
  border-radius: 6px;
  transition: all 0.2s;

  &:hover {
    border-color: var(--el-color-primary-light-5);
  }

  &.is-checked {
    background: var(--el-color-primary-light-9);
    border-color: var(--el-color-primary);
  }
}

.group-name {
  flex: 1;
  overflow: hidden;
  font-size: 13px;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.group-count {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  white-space: nowrap;
}

.group-empty {
  padding: 16px 0;
  color: var(--el-text-color-secondary);
  font-size: 13px;
  text-align: center;
}

.group-summary {
  margin-top: 8px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.form-footnote {
  padding: 8px 12px;
  color: var(--el-color-warning);
  font-size: 12px;
  line-height: 18px;
  background: var(--el-color-warning-light-9);
  border-left: 3px solid var(--el-color-warning);
  border-radius: 4px;
}
</style>

<!-- 设备分组管理：左侧分组列表 + 右侧分组详情（基本信息 / 抽帧策略 / 成员设备 / 巡检执行） -->
<template>
  <div class="app-container device-group" v-loading="listLoading">
    <div class="group-layout">
      <!-- 左：分组列表 -->
      <el-card shadow="never" class="group-list-card">
        <template #header>
          <div class="card-header">
            <span class="card-title">分组列表</span>
            <el-button type="primary" plain size="small" icon="Plus" v-permi="['device:deviceGroup:add']" @click="handleAdd">
              {{ t('新增') }}
            </el-button>
          </div>
        </template>
        <el-input v-model="keyword" :placeholder="t('搜索分组名称')" clearable prefix-icon="Search" class="mb-2" />
        <el-scrollbar class="group-scroll">
          <div v-if="!filteredGroups.length" class="group-empty">{{ t('暂无分组，点击右上角新增') }}</div>
          <div
            v-for="item in filteredGroups"
            :key="item.id"
            class="group-item"
            :class="{ 'is-active': String(item.id) === String(currentId) }"
            @click="handleSwitchGroup(item)"
          >
            <div class="group-name">{{ item.groupName }}</div>
            <div class="group-meta">
              {{ item.deviceCount }} {{ t('台设备') }} · {{ item.ownerUserNames || t('未设置责任人') }}
            </div>
          </div>
        </el-scrollbar>
      </el-card>

      <!-- 右：分组详情 -->
      <el-card shadow="never" class="group-detail-card">
        <template #header>
          <div class="card-header">
            <span class="card-title">{{ currentGroup?.groupName || t('请选择分组') }}</span>
            <div class="card-actions">
              <el-button size="small" icon="Edit" :disabled="!currentGroup" v-permi="['device:deviceGroup:update']" @click="handleEdit">
                {{ t('修改基本信息') }}
              </el-button>
              <el-button
                size="small"
                type="danger"
                plain
                icon="Delete"
                :disabled="!currentGroup"
                v-permi="['device:deviceGroup:delete']"
                @click="handleDelete"
              >
                {{ t('删除分组') }}
              </el-button>
            </div>
          </div>
        </template>

        <el-empty v-if="!currentGroup" :description="t('请先在左侧选择一个分组')" />
        <el-tabs v-else v-model="activeTab" class="group-tabs">
          <!-- 基本信息 -->
          <el-tab-pane :label="t('基本信息')" name="basic">
            <el-descriptions :column="2" border>
              <el-descriptions-item :label="t('分组名称')">{{ currentGroup.groupName }}</el-descriptions-item>
              <el-descriptions-item :label="t('关联责任人')">{{ currentGroup.ownerUserNames || '—' }}</el-descriptions-item>
              <el-descriptions-item :label="t('启用状态')">
                <el-tag :type="currentGroup.status === '1' ? 'success' : 'info'">
                  {{ currentGroup.status === '1' ? t('启用') : t('停用') }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item :label="t('成员设备数')">{{ currentGroup.deviceCount }} {{ t('台') }}</el-descriptions-item>
              <el-descriptions-item :label="t('订阅 Topic')" :span="2">
          <el-tag v-if="currentGroup.topics" type="info">{{ currentGroup.topics }}</el-tag>
          <span v-else class="cell-muted">—</span>
          <span class="cell-muted topic-hint">{{ t('一个分组只订阅一个 Topic，由「消息中枢」的消费管道提供候选') }}</span>
        </el-descriptions-item>
              <el-descriptions-item :label="t('备注')" :span="2">{{ currentGroup.remark || '—' }}</el-descriptions-item>
            </el-descriptions>
          </el-tab-pane>

          <!-- 抽帧策略 -->
          <el-tab-pane name="strategy">
            <template #label>
              <span>{{ t('抽帧策略') }}</span>
              <el-tag v-if="frameStrategy" size="small" :type="frameStrategy.covered ? 'success' : 'warning'" class="tab-tag">
                {{ frameStrategy.covered ? t('已覆盖') : t('未覆盖') }}
              </el-tag>
            </template>
            <el-alert
              :title="t('抽帧策略在「通道抽帧策略 > 抽帧策略配置」里按设备分组配置，一条策略可覆盖多个分组。本页只展示该分组当前被哪条策略覆盖，抽帧参数请到策略配置页修改。')"
              type="info"
              :closable="false"
              show-icon
              class="mb-3"
            />
            <el-descriptions :column="2" border>
              <el-descriptions-item :label="t('覆盖本分组的策略')">
                {{ frameStrategy?.covered ? frameStrategy.strategyName : t('未被任何分组策略覆盖，按全局默认执行') }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('策略来源')">{{ frameStrategy?.sourceName || '—' }}</el-descriptions-item>
              <el-descriptions-item :label="t('抽帧间隔 / 张数')">
                {{ frameStrategy?.covered ? intervalText : '—' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('生效时段')">
                {{ frameStrategy?.timeStart ? frameStrategy.timeStart + t(' 起持续 24 小时') : '—' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('识别算法')">{{ frameStrategy?.algos || '—' }}</el-descriptions-item>
              <el-descriptions-item :label="t('绑定告警规则')">
                {{ frameStrategy?.ruleNames || t('未绑定（只识别不告警）') }}
              </el-descriptions-item>
            </el-descriptions>
          </el-tab-pane>

          <!-- 成员设备 -->
          <el-tab-pane :label="`${t('成员设备')}（${devices.length}）`" name="devices">
            <div class="mb-2">
              <el-button type="primary" plain size="small" icon="Plus" v-permi="['device:deviceGroup:assign']" @click="handleAssign">
                {{ t('管理设备') }}
              </el-button>
            </div>
            <el-table :data="devices" :height="tableHeight" border>
              <el-table-column :label="t('设备编码')" prop="deviceId" min-width="140" show-overflow-tooltip />
              <el-table-column :label="t('设备名称')" prop="deviceName" min-width="160" show-overflow-tooltip />
              <el-table-column :label="t('在线状态')" align="center" width="110">
                <template #default="{ row }">
                  <el-tag :type="onlineTagType(row.onlineStatus)">
                    {{ onlineText(row.onlineStatus) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column :label="t('生效策略')" prop="effectiveStrategyName" min-width="180" show-overflow-tooltip>
                <template #default="{ row }">{{ row.effectiveStrategyName || '—' }}</template>
              </el-table-column>
              <el-table-column :label="t('策略来源')" align="center" width="110">
                <template #default="{ row }">{{ row.effectiveStrategySource || '—' }}</template>
              </el-table-column>
              <template #empty>{{ t('该分组暂无设备') }}</template>
            </el-table>
          </el-tab-pane>

          <!-- 巡检执行 -->
          <el-tab-pane :label="t('巡检执行')" name="inspect">
            <el-alert
              :title="t('一个分组只能关联一条巡检策略（策略与分组是一对多：一条策略可被多个分组关联）。巡检按策略设定的开始时间、间隔与次数执行，命中后统一生成设备类工单。')"
              type="info"
              :closable="false"
              show-icon
              class="mb-3"
            />
            <el-form label-width="120px" class="inspect-bind">
              <el-form-item :label="t('关联巡检策略')">
                <el-select v-model="bindPolicyId" clearable :placeholder="t('不关联（不参与自动巡检）')" class="bind-select">
                  <el-option v-for="p in policyOptions" :key="p.id" :label="p.policyName" :value="String(p.id)" />
                </el-select>
                <el-button type="primary" :loading="bindSaving" class="ml-2" v-permi="['device:deviceGroup:update']" @click="handleSaveBind">
                  {{ t('保存关联') }}
                </el-button>
                <span class="bind-hint">{{ t('策略在「设备自动巡检」中创建与管理') }}</span>
              </el-form-item>
            </el-form>
            <template v-if="currentPolicy">
              <el-descriptions :column="3" border class="mb-3">
                <el-descriptions-item :label="t('判定方式')">{{ currentPolicy.judgeModeName || '—' }}</el-descriptions-item>
                <el-descriptions-item :label="t('巡检时间')">{{ inspectScheduleText }}</el-descriptions-item>
                <el-descriptions-item :label="t('重复抑制窗口')">{{ currentPolicy.suppressHours }} {{ t('小时') }}</el-descriptions-item>
              </el-descriptions>
              <el-row :gutter="12" class="stat-row">
                <el-col :span="8">
                  <div class="stat-card">
                    <div class="stat-label">{{ t('关联策略') }}</div>
                    <div class="stat-value">{{ currentPolicy.policyName }}</div>
                  </div>
                </el-col>
                <el-col :span="8">
                  <div class="stat-card">
                    <div class="stat-label">{{ t('今日巡检轮次') }}</div>
                    <div class="stat-value">{{ inspectSummary?.latestStartTime ? records.length : 0 }}</div>
                  </div>
                </el-col>
                <el-col :span="8">
                  <div class="stat-card" :class="{ 'is-danger': (inspectSummary?.abnormalCount || 0) > 0 }">
                    <div class="stat-label">{{ t('命中设备数') }}</div>
                    <div class="stat-value">{{ inspectSummary?.abnormalCount ?? 0 }}</div>
                  </div>
                </el-col>
              </el-row>
            </template>
            <el-empty v-else :description="t('未关联巡检策略，该分组不参与自动巡检')" />

            <!--
              执行记录按设备维度看：记录属于「当时执行的策略」，换策略后历史不丢。
              未关联策略的分组也可能有历史（曾有成员设备被别的策略巡检过），所以这块与上面分开显示。
            -->
            <div class="device-record-bar">
              <span class="bar-label">{{ t('查看设备执行记录') }}</span>
              <el-select
                v-model="recordDeviceId"
                clearable
                filterable
                :placeholder="t('选择本分组内的设备')"
                class="bar-select"
              >
                <el-option
                  v-for="d in devices"
                  :key="d.id"
                  :label="`${d.deviceName || d.deviceId}（${d.deviceId}）`"
                  :value="String(d.id)"
                />
              </el-select>
              <span class="bar-hint">{{ t('巡检记录按设备维度展示，与当前绑定的策略无关') }}</span>
            </div>
            <InspectRecordTable
              v-if="recordDeviceId"
              :key="`device-${recordDeviceId}`"
              mode="device"
              :device-id="recordDeviceId"
              :title="t('设备执行记录')"
              @select="handleRecordSelect"
            />
            <InspectDetailTable v-if="recordDeviceId" :record="selectedRecord" />
            <el-empty v-else :description="t('请先选择一台设备查看它的巡检执行记录')" :image-size="70" />
          </el-tab-pane>
        </el-tabs>
      </el-card>
    </div>

    <!-- 新增 / 修改分组 -->
    <AModal v-model="formVisible" :title="formTitle" :loading="formSaving" @confirm="submitForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <AFormInput :label="t('分组名称')" v-model="form.groupName" prop="groupName" :maxlength="100" span="24" :placeholder="t('分组名称唯一')" />
        <el-form-item :label="t('关联责任人')">
          <UserSelect
            v-model="ownerUserIds"
            multiple
            show-inline-tags
            default-return-type="id"
            :button-text="t('选择责任人')"
            @confirm-call-back="handleOwnerSelect"
          />
          <div class="form-hint">{{ t('工单派单时优先匹配该责任人') }}</div>
        </el-form-item>
        <AFormSelect :label="t('启用状态')" v-model="form.status" prop="status" :options="statusOptions" span="24" />
        <AFormSelect
          :label="t('订阅 Topic')"
          v-model="form.topics"
          prop="topics"
          :options="topicOptions"
          :placeholder="t('请选择该分组订阅的 Topic')"
          span="24"
          tooltip="一个分组只订阅一个 Topic；候选来自「消息中枢 > 消费管道与重投配置」里已启用的管道"
        />
        <AFormInput :label="t('备注')" v-model="form.remark" type="textarea" :maxlength="255" span="24" />
      </el-form>
    </AModal>

    <!-- 管理设备 -->
    <AModal v-model="assignVisible" :title="t('管理设备')" width="800px" @confirm="submitAssign">
      <el-form label-width="100px">
        <el-form-item :label="t('添加设备')">
          <el-select v-model="pendingDeviceIds" multiple filterable clearable :placeholder="t('选择要加入本分组的设备')" class="w-full">
            <el-option
              v-for="d in candidateDevices"
              :key="d.id"
              :label="`${d.deviceName}（${d.deviceId}）${d.groupNames ? ' - 当前：' + d.groupNames : ''}`"
              :value="String(d.id)"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <el-table :data="devices" border max-height="320">
        <el-table-column :label="t('设备编码')" prop="deviceId" min-width="140" />
        <el-table-column :label="t('设备名称')" prop="deviceName" min-width="160" />
        <el-table-column :label="t('所属分组')" prop="groupNames" min-width="140">
          <template #default="{ row }">{{ row.groupNames || '—' }}</template>
        </el-table-column>
        <!-- 移出操作放在表格最后一列，避免误点 -->
        <el-table-column :label="t('操作')" align="center" width="90" fixed="right">
          <template #default="{ row }">
            <el-button link type="danger" :loading="removingId === row.id" @click="handleRemoveDevice(row)">{{ t('移出') }}</el-button>
          </template>
        </el-table-column>
        <template #empty>{{ t('该分组暂无设备') }}</template>
      </el-table>
    </AModal>
  </div>
</template>

<script setup name="DeviceGroup" lang="ts">
import { getCurrentInstance, reactive, ref, computed } from 'vue'
import { listDeviceGroups, listGroupDevices, getDeviceGroup, addDeviceGroup, updateDeviceGroup, deleteDeviceGroups, addGroupDevices, removeGroupDevices, getGroupFrameStrategy } from '@/api/business/device/deviceGroupApi'
import type { DeviceGroupBo, DeviceGroupVo, GroupFrameStrategyVo } from '@/api/business/device/deviceGroupTypes'
import { pageDeviceInfos } from '@/api/business/device/deviceInfoApi'
import type { DeviceInfoVo } from '@/api/business/device/deviceInfoTypes'
import { pageMqPipelines } from '@/api/business/mq/pipeline/pipelineApi'
import type { MqPipelineVo } from '@/api/business/mq/pipeline/pipelineTypes'
import { pageInspectPolicies, getInspectSummary, listInspectRecords } from '@/api/business/device/inspectPolicyApi'
import type {
  DeviceInspectPolicyVo,
  DeviceInspectPolicySummaryVo,
  DeviceInspectRecordVo
} from '@/api/business/device/inspectPolicyTypes'
import InspectRecordTable from './inspectPolicy/InspectRecordTable.vue'
import InspectDetailTable from './inspectPolicy/InspectDetailTable.vue'
import { toValidate } from '@/utils/to'
import { showConfirm, showMsgError, showMsgSuccess } from '@/utils/modal'

const { t } = useI18n()
const { tableHeight } = useTableHeight()

const listLoading = ref(false)
const groups = ref<DeviceGroupVo[]>([])
const keyword = ref('')
const currentId = ref<string | number>('')
const activeTab = ref('basic')

const frameStrategy = ref<GroupFrameStrategyVo>()
const devices = ref<DeviceInfoVo[]>([])
const policyOptions = ref<DeviceInspectPolicyVo[]>([])
const bindPolicyId = ref<string>('')
const bindSaving = ref(false)
const inspectSummary = ref<DeviceInspectPolicySummaryVo>()
const records = ref<DeviceInspectRecordVo[]>([])
const selectedRecord = ref<DeviceInspectRecordVo>()
/** 巡检执行页签里「按设备看执行记录」选中的设备 */
const recordDeviceId = ref<string>('')

const currentGroup = computed(() => groups.value.find((g) => String(g.id) === String(currentId.value)))
const filteredGroups = computed(() => {
  const kw = keyword.value.trim()
  return kw ? groups.value.filter((g) => g.groupName.includes(kw)) : groups.value
})
const currentPolicy = computed(() => policyOptions.value.find((p) => String(p.id) === String(bindPolicyId.value)))
const intervalText = computed(() => {
  const s = frameStrategy.value
  if (!s) {
    return '—'
  }
  const count = s.grabCount ? `${s.grabCount} ${t('张')}` : t('持续')
  return `${s.intervalSeconds} ${t('秒')} / ${count}`
})
const inspectScheduleText = computed(() => {
  const p = currentPolicy.value
  if (!p) {
    return '—'
  }
  return `${p.inspectStartTime || ''} ${t('起 · 每')} ${p.inspectIntervalMinutes} ${t('分 ·')} ${p.inspectTimes} ${t('次')}`
})

const statusOptions = computed(() => [
  { value: '1', label: t('启用') },
  { value: '0', label: t('停用') }
])

/** 查询分组列表 */
async function loadGroups(preserveCurrent = true) {
  listLoading.value = true
  try {
    const [err, data] = await listDeviceGroups()
    if (!err) {
      groups.value = (data as DeviceGroupVo[]) || []
      const stillExists = groups.value.some((g) => String(g.id) === String(currentId.value))
      if (!preserveCurrent || !stillExists) {
        currentId.value = groups.value.length ? groups.value[0].id : ''
      }
      if (currentId.value) {
        await loadGroupDetail()
      }
    }
  } finally {
    listLoading.value = false
  }
}

/** 切换分组：回到基本信息页签，避免停在别的分组的「巡检执行」上产生错觉 */
async function handleSwitchGroup(item: DeviceGroupVo) {
  if (String(item.id) === String(currentId.value)) {
    return
  }
  currentId.value = item.id
  activeTab.value = 'basic'
  await loadGroupDetail()
}

/** 只重新拉当前分组的成员设备（移出/加入后调用，不重置页签与巡检数据） */
async function loadDevices() {
  if (!currentId.value) {
    return
  }
  const [devicesErr, deviceData] = await listGroupDevices(currentId.value)
  devices.value = devicesErr ? [] : (deviceData as DeviceInfoVo[]) || []
}

/** 加载当前分组的四段数据 */
async function loadGroupDetail() {
  if (!currentId.value) {
    return
  }
  await loadDevices()
  const [strategyErr, strategyData] = await getGroupFrameStrategy(currentId.value)
  frameStrategy.value = strategyErr ? undefined : (strategyData as GroupFrameStrategyVo)
  bindPolicyId.value = currentGroup.value?.inspectPolicyId ? String(currentGroup.value.inspectPolicyId) : ''
  await loadInspectData()
}

/** 加载巡检策略下拉、汇总与执行记录 */
async function loadInspectData() {
  if (!policyOptions.value.length) {
    const [err, data] = await pageInspectPolicies({ pageSize: 200, pageNum: 1 })
    if (!err) {
      policyOptions.value = (data as any)?.records || []
    }
  }
  selectedRecord.value = undefined
  records.value = []
  // 换分组后原来选中的设备不属于本分组了，清掉避免串数据
  recordDeviceId.value = ''
  inspectSummary.value = undefined
  const policyId = currentGroup.value?.inspectPolicyId
  if (!policyId) {
    return
  }
  const [sumErr, sumData] = await getInspectSummary(policyId)
  if (!sumErr) {
    inspectSummary.value = sumData as DeviceInspectPolicySummaryVo
  }
  const [recErr, recData] = await listInspectRecords(policyId, 1)
  if (!recErr) {
    records.value = (recData as DeviceInspectRecordVo[]) || []
    selectedRecord.value = records.value[0]
  }
}

/** 保存巡检策略关联；取消选择＝解绑，该分组不再参与自动巡检 */
async function handleSaveBind() {
  const group = currentGroup.value
  if (!group) {
    return
  }
  bindSaving.value = true
  try {
    const [err] = await updateDeviceGroup({
      id: group.id,
      groupName: group.groupName,
      ownerUserIds: group.ownerUserIds,
      topics: group.topics,
      status: group.status,
      inspectPolicyId: bindPolicyId.value || null,
      remark: group.remark
    } as DeviceGroupBo)
    if (!err) {
      showMsgSuccess(bindPolicyId.value ? t('已关联巡检策略') : t('已解除关联，该分组不再参与自动巡检'))
      await loadGroups()
    }
  } finally {
    bindSaving.value = false
  }
}

function handleRecordSelect(row: DeviceInspectRecordVo) {
  selectedRecord.value = row
}

// ---------------- 表单 ----------------
const formVisible = ref(false)
const formSaving = ref(false)
const formTitle = ref('')
const formRef = ref()
const ownerUserIds = ref<Array<string | number>>([])
const form = reactive<DeviceGroupBo>({
  id: undefined,
  groupName: '',
  ownerUserIds: '',
  topics: '',
  status: '1',
  remark: ''
})
const rules = {
  groupName: [{ required: true, message: t('分组名称不能为空'), trigger: 'blur' }]
}

/**
 * 订阅 Topic 候选：取自「消息中枢 > 消费管道与重投配置」里已启用的管道。
 * 一个分组只订阅一个 Topic，所以这里是单选下拉不是多选；
 * 老数据里若存了逗号拼接的多个 Topic，会整串回显成一个选项，提示用户改成单个。
 */
const topicOptions = ref<Array<{ label: string; value: string }>>([])

async function loadTopicOptions() {
  const [err, data] = await pageMqPipelines({ pageSize: 200, pageNum: 1, status: '1' })
  if (err) {
    topicOptions.value = []
    return
  }
  const records = ((data as any)?.records || []) as MqPipelineVo[]
  topicOptions.value = records
    .filter((p) => !!p.topicName)
    .map((p) => ({ label: `${p.topicName}（${p.pipelineName}）`, value: p.topicName }))
  // 当前分组已存的 Topic 若不在候选里（管道被停用/改名），补一个选项，否则下拉打开后是空的
  const current = form.topics
  if (current && !topicOptions.value.some((o) => o.value === current)) {
    topicOptions.value.unshift({ label: current, value: current })
  }
}

function handleAdd() {
  formTitle.value = t('新增分组')
  Object.assign(form, { id: undefined, groupName: '', ownerUserIds: '', topics: '', status: '1', remark: '' })
  ownerUserIds.value = []
  loadTopicOptions()
  formVisible.value = true
}

function handleEdit() {
  const group = currentGroup.value
  if (!group) {
    return
  }
  formTitle.value = t('修改基本信息')
  Object.assign(form, {
    id: group.id,
    groupName: group.groupName,
    ownerUserIds: group.ownerUserIds || '',
    topics: group.topics || '',
    status: group.status || '1',
    remark: group.remark || ''
  })
  ownerUserIds.value = (group.ownerUserIds || '')
    .split(',')
    .map((v) => v.trim())
    .filter((v) => v)
  loadTopicOptions()
  formVisible.value = true
}

function handleOwnerSelect(users: any) {
  const list = Array.isArray(users) ? users : users ? [users] : []
  ownerUserIds.value = list.map((u: any) => u?.userId ?? u?.id ?? u).filter((v: any) => v !== undefined && v !== null)
  form.ownerUserIds = ownerUserIds.value.join(',')
}

async function submitForm() {
  const [validateErr] = await toValidate(formRef)
  if (validateErr) {
    return
  }
  formSaving.value = true
  try {
    const payload = { ...form, ownerUserIds: ownerUserIds.value.join(',') }
    const [err] = form.id ? await updateDeviceGroup(payload) : await addDeviceGroup(payload)
    if (!err) {
      showMsgSuccess(form.id ? t('修改成功') : t('新增成功'))
      formVisible.value = false
      await loadGroups()
    }
  } finally {
    formSaving.value = false
  }
}

async function handleDelete() {
  const group = currentGroup.value
  if (!group) {
    return
  }
  // 分组下还有设备时后端也会拒绝，这里提前拦一下，省一次请求
  if ((group.deviceCount || 0) > 0) {
    showMsgError(t('分组下还有设备，请先解绑'))
    return
  }
  const [confirmErr] = await showConfirm(`${t('确定删除分组')}「${group.groupName}」${t('吗？')}`)
  if (confirmErr) {
    return
  }
  const [err] = await deleteDeviceGroups(group.id)
  if (!err) {
    showMsgSuccess(t('删除成功'))
    currentId.value = ''
    await loadGroups(false)
  }
}

// ---------------- 管理设备 ----------------
const assignVisible = ref(false)
const pendingDeviceIds = ref<string[]>([])
const allDevices = ref<DeviceInfoVo[]>([])
const removingId = ref<string | number | undefined>(undefined)
const candidateDevices = computed(() => allDevices.value)

async function handleAssign() {
  const [err, data] = await pageDeviceInfos({ pageSize: 500, pageNum: 1 })
  allDevices.value = err ? [] : ((data as any)?.records as DeviceInfoVo[]) || []
  pendingDeviceIds.value = []
  assignVisible.value = true
}

async function submitAssign() {
  if (!pendingDeviceIds.value.length) {
    assignVisible.value = false
    return
  }
  const [err] = await addGroupDevices({ groupId: currentId.value, deviceIds: pendingDeviceIds.value })
  if (!err) {
    showMsgSuccess(t('已加入分组'))
    pendingDeviceIds.value = []
    assignVisible.value = false
    await loadGroups()
  }
}

async function handleRemoveDevice(row: DeviceInfoVo) {
  const [confirmErr] = await showConfirm(`${t('确定把设备')}「${row.deviceName}」${t('移出本分组吗？')}`)
  if (confirmErr) {
    return
  }
  removingId.value = row.id
  try {
    const [err] = await removeGroupDevices({ groupId: currentId.value, deviceIds: [row.id] })
    if (err) {
      return
    }
    showMsgSuccess(t('已移出分组'))
    // 三段都要刷新：成员表、左列表的设备数、右详情的「成员设备（N）」
    await loadDevices()
    await loadGroups()
  } finally {
    removingId.value = undefined
  }
}

// ---------------- 展示辅助 ----------------
function onlineText(status?: number) {
  if (status === 1) {
    return t('在线')
  }
  if (status === 3) {
    return t('异常')
  }
  return t('离线')
}

function onlineTagType(status?: number) {
  if (status === 1) {
    return 'success'
  }
  if (status === 3) {
    return 'warning'
  }
  return 'info'
}

loadGroups(false)
</script>

<style scoped lang="scss">
.device-group {
  .group-layout {
    display: grid;
    grid-template-columns: 320px 1fr;
    gap: 16px;
    align-items: start;
  }

  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .card-title {
    font-size: 15px;
    font-weight: 600;
  }

  .card-actions {
    display: flex;
    gap: 8px;
  }

  .group-scroll {
    height: calc(100vh - 260px);
    min-height: 320px;
  }

  .group-empty {
    padding: 24px 8px;
    color: var(--el-text-color-secondary);
    font-size: 13px;
    text-align: center;
  }

  .group-item {
    padding: 10px 12px;
    margin-bottom: 6px;
    cursor: pointer;
    border-radius: 6px;
    transition: background-color 0.2s;

    &:hover {
      background: var(--el-fill-color-light);
    }

    &.is-active {
      background: var(--el-color-primary-light-9);
      color: var(--el-color-primary);
    }
  }

  .group-name {
    font-weight: 500;
    line-height: 20px;
  }

  .group-meta {
    margin-top: 2px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
    line-height: 18px;
  }

  .tab-tag {
    margin-left: 4px;
  }

  .inspect-bind {
    margin-bottom: 4px;
  }

  .bind-select {
    width: 260px;
  }

  .bind-hint {
    margin-left: 12px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }

  .stat-row {
    margin-bottom: 16px;
  }

  .device-record-bar {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 12px 0 4px;
    margin-top: 8px;
    border-top: 1px solid var(--el-border-color-lighter);

    .bar-label {
      font-size: 13px;
      font-weight: 600;
    }

    .bar-select {
      width: 260px;
    }

    .bar-hint {
      color: var(--el-text-color-secondary);
      font-size: 12px;
    }
  }

  .stat-card {
    padding: 12px 16px;
    background: var(--el-fill-color-lighter);
    border-radius: 6px;

    &.is-danger .stat-value {
      color: var(--el-color-danger);
    }
  }

  .stat-label {
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }

  .stat-value {
    margin-top: 4px;
    font-size: 20px;
    font-weight: 600;
    line-height: 28px;
  }

  .form-hint {
    margin-top: 2px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
    line-height: 18px;
  }

  .w-full {
    width: 100%;
  }

  .mb-2 {
    margin-bottom: 8px;
  }

  .mb-3 {
    margin-bottom: 12px;
  }

  .ml-2 {
    margin-left: 8px;
  }
}
</style>

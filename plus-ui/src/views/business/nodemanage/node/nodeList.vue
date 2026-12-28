!-- 节点登记与启停（列表 / 新增 / 编辑 / 启停 / 任务迁移 / 删除；删除与停用前都会校验在途任务） -->
<template>
  <div>
    <!-- 顶部指标卡：节点数量与资源占用，点击按运行状态筛选 -->
    <el-row :gutter="10" class="mb-2">
      <el-col v-for="card in statCards" :key="card.key" :xs="12" :sm="8" :md="4">
        <el-card shadow="hover" class="cursor-pointer" :class="{ 'stats-active': queryParams.runStatus === card.key }" @click="clickStatCard(card.key)">
          <div class="flex items-center justify-between">
            <div>
              <div class="text-2xl font-bold" :class="card.cls">{{ card.value }}</div>
              <div class="text-xs text-gray-500 mt-1">{{ t(card.label) }}</div>
            </div>
            <el-icon :size="28" :class="card.cls"><component :is="card.icon" /></el-icon>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="节点名称" prop="nodeName" v-model="queryParams.nodeName" @input="handleQuery"></AFormInput>
      <AFormInput label="主机IP" prop="hostIp" v-model="queryParams.hostIp" @input="handleQuery"></AFormInput>
      <AFormSelect label="启用状态" v-model="queryParams.enableStatus" prop="enableStatus" :options="sys_enable_status" clearable @change="handleQuery"></AFormSelect>
      <AFormSelect label="运行状态" v-model="queryParams.runStatus" prop="runStatus" :options="runStatusOptions" clearable @change="handleQuery"></AFormSelect>
      <!-- 1207 R1：按过载保护策略筛选，可选具体策略或「未绑定」（未绑定节点在升级后不做过载判定） -->
      <AFormSelect
        label="过载保护策略"
        v-model="policyFilter"
        prop="policyFilter"
        :options="policyFilterOptions"
        clearable
        @change="handlePolicyFilterChange"
      ></AFormSelect>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5">
            <el-button v-permi="['node:node:add']" type="primary" plain icon="Plus" @click="openAdd">{{ t('新增节点') }}</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button type="primary" plain icon="Refresh" @click="getList">{{ t('刷新') }}</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-permi="['node:node:export']" type="warning" plain icon="Download" @click="handleExport">
              {{ t('导出') }}
            </el-button>
          </el-col>
          <TableToolbar
            v-model:showSearch="showSearch"
            @reset-query="resetQuery"
            @query-table="getList"
            :table-columns="detailFields"
            :table-data="nodeList"
          ></TableToolbar>
        </el-row>
      </template>

      <el-table v-loading="isLoading" :data="nodeList" :height="tableHeight" stripe>
        <el-table-column :label="t('nodeCode', '节点编码')" prop="nodeCode" align="center" width="100" />
        <el-table-column :label="t('nodeName', '节点名称')" prop="nodeName" align="center" min-width="140" show-overflow-tooltip />
        <el-table-column :label="t('hostIp', '主机地址')" align="center" width="160">
          <template #default="{ row }">{{ row.hostIp ? row.hostIp + (row.hostPort ? ':' + row.hostPort : '') : '—' }}</template>
        </el-table-column>
        <el-table-column :label="t('metricItemsName', '采集项')" prop="metricItemsName" align="center" min-width="130" show-overflow-tooltip />
        <el-table-column :label="t('guardPolicyName', '过载策略')" prop="guardPolicyName" align="center" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">
            <!-- 未绑定策略的节点不再做过载判定，用红标签显式提示，避免运营以为它在受保护 -->
            <el-tag v-if="!row.guardPolicyId" type="danger" size="small">{{ t('未绑定（无保护）') }}</el-tag>
            <span v-else>{{ row.guardPolicyName || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('maxConcurrency', '并发上限')" prop="maxConcurrency" align="center" width="90" />
        <el-table-column :label="t('runningTasks', '运行任务')" prop="runningTasks" align="center" width="90">
          <template #default="{ row }">{{ row.runningTasks ?? 0 }}</template>
        </el-table-column>
        <!-- 资源占用只有采集到才有值，没采到显示 — -->
        <el-table-column :label="t('resource', 'CPU / 内存')" align="center" width="120">
          <template #default="{ row }">
            <span :class="resourceClass(row)">{{ row.cpuUsage ?? '—' }}% / {{ row.memUsage ?? '—' }}%</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('runStatus', '运行状态')" prop="runStatus" align="center" width="150">
          <template #default="{ row }">
            <DictTag :options="runStatusOptions" dict-type="node_run_status" :value="row.runStatus" />
            <div v-if="row.runStatus === '4' && row.offlineSeconds != null" class="text-xs text-gray-500 mt-1">
              {{ t('已失联') }} {{ formatOffline(row.offlineSeconds) }}
            </div>
          </template>
        </el-table-column>
        <el-table-column :label="t('lastHeartbeatTime', '最后心跳')" prop="lastHeartbeatTime" align="center" width="160">
          <template #default="{ row }">{{ row.lastHeartbeatTime || '—' }}</template>
        </el-table-column>
        <!-- 磁盘剩余直接决定「这个节点还能不能接新任务」：低于阈值执行端自己会拒收 -->
        <el-table-column :label="t('diskFree', '磁盘剩余')" prop="diskFree" align="center" width="110">
          <template #default="{ row }">
            <span :class="diskClass(row)">{{ row.diskFree == null ? '—' : `${row.diskFree} GB` }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('agentVersion', '执行端版本')" prop="agentVersion" align="center" width="110">
          <template #default="{ row }">{{ row.agentVersion || '—' }}</template>
        </el-table-column>
        <!-- 订阅对账：实际订的与要求订的不一致时，控制面会自动补发一次 switchTopic -->
        <el-table-column :label="t('subscribeCheck', '订阅对账')" align="center" width="110">
          <template #default="{ row }">
            <el-tag v-if="topicMatched(row)" type="success" size="small">{{ t('一致') }}</el-tag>
            <el-tag v-else type="warning" size="small">{{ t('待对齐') }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('操作')" align="center" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-permi="['node:node:query']" link type="primary" icon="View" @click="openDetail(row)">{{ t('详情') }}</el-button>
            <el-button v-permi="['node:node:update']" link type="primary" icon="Edit" @click="openEdit(row)">{{ t('修改') }}</el-button>
            <el-button
              v-permi="['node:node:changeStatus']"
              link
              type="primary"
              :icon="row.enableStatus === '1' ? 'VideoPause' : 'VideoPlay'"
              @click="handleChangeStatus(row)"
            >
              {{ row.enableStatus === '1' ? t('停用') : t('启用') }}
            </el-button>
            <el-button v-permi="['node:node:update']" link type="warning" icon="Promotion" @click="openSubscribe(row)">
              {{ t('下发订阅') }}
            </el-button>
            <el-button v-permi="['node:node:delete']" link type="danger" icon="Delete" @click="handleDelete(row)">{{ t('删除') }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <!-- 新增 / 编辑 -->
    <AModal v-model="dialog.visible" :title="dialog.title" :loading="buttonLoading" @confirm="submitForm" @cancel="cancel">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-divider content-position="left">{{ t('基础信息') }}</el-divider>
        <el-row :gutter="10">
          <AFormInput v-model="form.nodeName" label="节点名称" prop="nodeName" span="auto" :disabled="isEdit" placeholder="同一台机器上唯一，心跳上报时按名称认领" />
          <AFormInput v-model="form.hostIp" label="主机IP" prop="hostIp" span="auto" :disabled="isEdit" placeholder="如 192.168.2.31" />
          <AFormInput v-model="form.hostPort" label="主机端口" prop="hostPort" span="auto" :disabled="isEdit" placeholder="默认 5500" />
          <AFormSelect v-model="form.enableStatus" label="启用状态" prop="enableStatus" :options="sys_enable_status" span="auto" :disabled="isEdit" />
        </el-row>

        <el-divider content-position="left">{{ t('过载保护') }}</el-divider>
        <el-row :gutter="10">
          <AFormSelect
            v-model="form.guardPolicyId"
            label="过载保护策略"
            prop="guardPolicyId"
            :options="guardPolicyOptions"
            span="24"
            clearable
            tooltip="不选则使用平台默认策略；选了就按该策略的阈值判定熔断，策略里不再自带走效范围"
          />
        </el-row>

        <el-divider content-position="left">{{ t('订阅与并发') }}</el-divider>
        <el-row :gutter="10">
          <AFormSelect
            v-model="subscribeArray"
            label="订阅Topic"
            prop="subscribeTopics"
            :options="topicOptions"
            span="auto"
            multiple
            tooltip="候选值取自消息中枢里启用中的抽帧任务管道，只能从固定清单里选，不允许手填"
          />
          <AFormInput v-model="(form.maxConcurrency as any)" label="并发上限" prop="maxConcurrency" span="auto" placeholder="1~512，恢复中会自动折半" />
        </el-row>

        <el-divider content-position="left">{{ t('性能采集') }}</el-divider>
        <el-row :gutter="10">
          <AFormCheckbox v-model="metricArray" label="采集项" prop="metricItems" :options="METRIC_ITEM_FALLBACK" span="24" />
          <AFormInput v-model="(form.metricInterval as any)" label="采集间隔(秒)" prop="metricInterval" span="auto" placeholder="10~300" />
          <AFormInput v-model="(form.metricKeepDays as any)" label="保留天数" prop="metricKeepDays" span="auto" placeholder="1~365" />
        </el-row>
        <AFormInput v-model="form.remark" label="备注" prop="remark" type="textarea" span="24" :rows="2" />
      </el-form>
    </AModal>

    <!-- 下发订阅清单 -->
    <AModal v-model="subscribeDialog.visible" :title="t('下发订阅清单')" :loading="buttonLoading" @confirm="submitSubscribe" @cancel="subscribeDialog.visible = false">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        class="mb-2"
        :title="t('会把下方 Topic 清单整体下发给执行端（不是增量）；执行端切换完成后心跳回带的实际订阅清单会与本表的订阅Topic自动对账')"
      />
      <AFormSelect
        v-model="subscribeDialog.topicList"
        label="订阅Topic"
        prop="topics"
        :options="topicOptions"
        span="24"
        multiple
        :placeholder="t('全部清空表示停止订阅')"
      />
      <AFormInput v-model="subscribeDialog.reason" label="下发原因" prop="reason" span="24" :placeholder="t('会记入节点事件，便于回溯')" />
    </AModal>
  </div>
</template>

<script setup name="NodeList" lang="ts">
  import {
    addNode,
    changeNodeStatus,
    deleteNodes,
    getNodeStatistics,
    listNodeGuardOptions,
    listTopicOptions,
    pageNodes,
    pushNodeSubscribe,
    updateNode
  } from '@/api/business/nodemanage/node/nodeApi'
  import type { NodeBo, NodeId, NodeQuery, NodeStatVo, NodeTopicOptionVo, NodeVo } from '@/api/business/nodemanage/node/nodeTypes'
  import { METRIC_ITEM_FALLBACK, NODE_RUN_STATUS_FALLBACK } from '@/api/business/nodemanage/node/nodeTypes'
  import { useDownload } from '@/composables/useDownload'
  import { useTableHeight } from '@/composables/useTableHeight'
  import { toValidate } from '@/utils/to'
  import { showConfirm, showMsgError, showMsgSuccess } from '@/utils/modal'

  const { t } = useI18n()
  const { tableHeight, queryFormRef, showSearch } = useTableHeight()
  const { exportExcel } = useDownload()
  const router = useRouter()
  const { sys_enable_status, node_run_status } = useDict('sys_enable_status', 'node_run_status')

  /**
   * 运行状态选项：字典接口返回空（字典没初始化、或后端字典被清）时用兜底清单，
   * 保证列表永远显示中文标签，而不是把 1/2/3 这样的码值直接摊在页面上
   */
  /**
   * 运行状态选项：字典接口返回空（字典没初始化、或后端字典被清）时用兜底清单，
   * 保证列表永远显示中文标签，而不是把 1/2/3 这样的码值直接摊在页面上。
   * useDict() 内部用 toRefs 返回，解构出来的 node_run_status 本身已经是数组（DictArray），
   * 响应式由 proxyRefs 自动解包，再写 .value 反而拿不到值。
   */
  const runStatusOptions = computed(() =>
    node_run_status && node_run_status.length > 0 ? node_run_status : NODE_RUN_STATUS_FALLBACK
  )

  const isLoading = ref(true)
  const buttonLoading = ref(false)
  const nodeList = ref<NodeVo[]>([])
  const total = ref(0)
  const statistics = ref<NodeStatVo>()
  /** Topic 候选：只能从消息中枢的启用管道里选，手填会订到不存在的主题 */
  const topicOptions = ref<{ label: string; value: string }[]>([])
  /** 表单里选中的 Topic 集合，提交前拼回逗号串 */
  const subscribeArray = ref<string[]>([])
  /** 可关联的过载保护策略：只列启用中的，停用的选不了；value 保留字符串，避免雪花 ID 精度丢失 */
  const guardPolicyOptions = ref<{ label: string; value: string }[]>([])
  const metricArray = ref<string[]>([])
  const formRef = ref()


  const queryParams = ref<NodeQuery>({
    pageNum: 1,
    pageSize: 10,
    nodeName: undefined,
    hostIp: undefined,
    enableStatus: undefined,
    runStatus: undefined
  })

  /** 1207 R1：过载保护策略筛选值，「none」表示只看未绑定的节点；后端主键可能是字符串，统一按 string 收 */
  const policyFilter = ref<string | undefined>(undefined)
  const POLICY_FILTER_NONE = 'none'
  /** 筛选下拉：启用中的策略 + 「未绑定」一项；停用策略不在候选中，避免选了查不到 */
  const policyFilterOptions = computed<{ label: string; value: string }[]>(() => [
    { label: t('未绑定（无保护）'), value: POLICY_FILTER_NONE },
    ...guardPolicyOptions.value.map((item) => ({ label: item.label, value: item.value }))
  ])

  /**
   * 策略筛选变化：把「未绑定」翻译成 unboundOnly，把具体策略写回 guardPolicyId
   * 两个字段互斥，同时传后端会以 unboundOnly 为准，这里先清干净再赋值
   */
  const handlePolicyFilterChange = () => {
    if (policyFilter.value === POLICY_FILTER_NONE) {
      queryParams.value.unboundOnly = true
      queryParams.value.guardPolicyId = undefined
    } else if (policyFilter.value) {
      queryParams.value.unboundOnly = false
      queryParams.value.guardPolicyId = policyFilter.value
    } else {
      queryParams.value.unboundOnly = undefined
      queryParams.value.guardPolicyId = undefined
    }
    handleQuery()
  }

  const detailFields = computed<FieldConfig[]>(() => [
    { label: t('节点编码'), prop: 'nodeCode' },
    { label: t('节点名称'), prop: 'nodeName' },
    { label: t('主机地址'), prop: 'hostIp' },
    { label: t('采集项'), prop: 'metricItemsName' },
    { label: t('并发上限'), prop: 'maxConcurrency' },
    { label: t('运行任务'), prop: 'runningTasks' },
    { label: t('运行状态'), prop: 'runStatus' },
    { label: t('最后心跳'), prop: 'lastHeartbeatTime' }
  ])

  const statCards = computed(() => [
    { key: '', label: '节点总数', value: statistics.value?.totalCount ?? 0, cls: 'text-primary', icon: 'Cpu' },
    { key: '1', label: '正常', value: statistics.value?.onlineCount ?? 0, cls: 'text-green-600', icon: 'CircleCheck' },
    { key: '4', label: '失联', value: statistics.value?.offlineCount ?? 0, cls: 'text-gray-500', icon: 'Connection' },
    { key: '2', label: '告警', value: statistics.value?.alarmCount ?? 0, cls: 'text-orange-500', icon: 'Warning' },
    { key: '3', label: '熔断', value: statistics.value?.fuseCount ?? 0, cls: 'text-red-600', icon: 'CircleClose' },
    { key: '', label: '在跑任务', value: statistics.value?.totalRunningTasks ?? 0, cls: 'text-primary', icon: 'Operation' }
  ])

  const dialog = reactive<DialogState>({ visible: false, title: '' })
  // 下发订阅清单：不是「迁移任务」——节点之间不搬任务，只换它订阅哪个 Topic
  const subscribeDialog = reactive<{ visible: boolean; nodeId?: NodeId; topicList: string[]; reason: string }>({
    visible: false,
    nodeId: undefined,
    topicList: [],
    reason: ''
  })

  const form = reactive<NodeBo>({})

  /**
   * 是否处于「修改」态
   * <p>
   * 基础信息（名称/IP/端口/分组/启用状态）登记后不允许在页面上改：
   * 节点按主机地址与名称认领心跳，改了会让控制面与执行端对不上，
   * 真要换地址只能走「删除后重新登记」。
   */
  const isEdit = computed(() => !!form.id)

  const rules = computed<ElFormRules>(() => ({
    nodeName: [{ required: true, message: t('节点名称不能为空'), trigger: 'blur' }],
    hostIp: [
      { required: true, message: t('主机IP不能为空'), trigger: 'blur' },
      { pattern: /^[0-9a-zA-Z.:_-]+$/, message: t('主机IP格式不正确'), trigger: 'blur' }
    ],
    metricItems: [{ required: true, message: t('请至少选择一个采集项'), trigger: 'change' }]
  }))

  /** 资源占用超过告警线时标色，阈值来自过载保护策略（此处只做视觉提示） */
  const resourceClass = (row: NodeVo) => {
    if (row.cpuUsage == null && row.memUsage == null) return 'text-gray-400'
    const cpu = row.cpuUsage ?? 0
    const mem = row.memUsage ?? 0
    if (cpu >= 90 || mem >= 90) return 'text-red-600 font-bold'
    if (cpu >= 80 || mem >= 80) return 'text-orange-500'
    return ''
  }

  const formatOffline = (seconds?: number) => {
    if (seconds == null) return ''
    if (seconds < 60) return `${seconds}${t('秒')}`
    if (seconds < 3600) return `${Math.floor(seconds / 60)}${t('分钟')}`
    return `${Math.floor(seconds / 3600)}${t('小时')}`
  }

  /** 磁盘剩余低于 10GB 标红：执行端默认在 15% 水位拒收新任务，红色是提前预警 */
  const diskClass = (row: NodeVo) => {
    if (row.diskFree == null) return 'text-gray-400'
    if (row.diskFree < 10) return 'text-red-600 font-bold'
    if (row.diskFree < 30) return 'text-orange-500'
    return ''
  }

  /** 订阅对账：两边都为空也算一致（没配订阅的节点没有对账问题） */
  const topicMatched = (row: NodeVo) => {
    const normalize = (text?: string) =>
      (text ?? '')
        .split(/[,，;；\s]+/)
        .map((item) => item.trim())
        .filter(Boolean)
        .sort()
        .join(',')
    return normalize(row.subscribeTopics) === normalize(row.actualTopics)
  }

  const getList = async () => {
    isLoading.value = true
    const [err, data] = await pageNodes(queryParams.value)
    if (!err && data) {
      nodeList.value = data.records ?? []
      total.value = data.total ?? 0
    }
    isLoading.value = false
  }

  const loadStatistics = async () => {
    const [err, data] = await getNodeStatistics()
    if (!err && data) statistics.value = data
  }

  /** 订阅清单在库里是逗号串，页面用复选数组，这里统一做一次拆分 */
  const splitTopics = (topics?: string): string[] => {
    return (topics ?? '')
      .split(/[,，;；\s]+/)
      .map((item) => item.trim())
      .filter(Boolean)
  }

  const handleQuery = () => {
    queryParams.value.pageNum = 1
    getList()
  }

  const resetQuery = () => {
    queryFormRef.value?.resetFields()
    queryParams.value.nodeName = undefined
    queryParams.value.hostIp = undefined
    queryParams.value.enableStatus = undefined
    queryParams.value.runStatus = undefined
    // 1207 R1：策略筛选也要一起清，否则重置后列表仍被上一次的策略条件卡着
    policyFilter.value = undefined
    queryParams.value.guardPolicyId = undefined
    queryParams.value.unboundOnly = undefined
    handleQuery()
  }

  const clickStatCard = (key: string) => {
    queryParams.value.runStatus = key || undefined
    handleQuery()
  }

  const resetForm = () => {
    Object.keys(form).forEach((k) => delete (form as any)[k])
    metricArray.value = []
    subscribeArray.value = []
    formRef.value?.resetFields()
  }

  /** 加载 Topic 候选：标签带上管道名，便于分辨同一个 Topic 的不同用途 */
  const loadTopicOptions = async () => {
    const [err, data] = await listTopicOptions()
    if (err) {
      topicOptions.value = []
      return
    }
    topicOptions.value = (data ?? [])
      .filter((item: NodeTopicOptionVo) => item.topicName)
      .map((item: NodeTopicOptionVo) => ({
        label: item.pipelineName ? `${item.pipelineName}（${item.topicName}）` : String(item.topicName),
        value: String(item.topicName)
      }))
  }

  /** 加载可关联的过载保护策略：停用中的策略不允许选，后端也会再校验一次 */
  const loadGuardPolicyOptions = async () => {
    const [err, data] = await listNodeGuardOptions()
    guardPolicyOptions.value = err || !data
      ? []
      // 主键是雪花 ID，超出 JS 安全整数：转成 Number 会丢精度，传到后端就变成另一个值，
      // 这里必须原样保留字符串（与节点 id 的处理口径一致）
      : data.map((item) => ({ label: String(item.policyName ?? ''), value: String(item.id ?? '') }))
  }

  const openAdd = () => {
    resetForm()
    form.enableStatus = '1'
    form.metricItems = '1,2,3,4,5'
    form.metricInterval = 30
    form.metricKeepDays = 30
    form.maxConcurrency = 48
    metricArray.value = ['1', '2', '3', '4', '5']
    dialog.title = t('新增节点')
    dialog.visible = true
  }

  const openEdit = (row: NodeVo) => {
    resetForm()
    Object.assign(form, {
      id: row.id,
      nodeCode: row.nodeCode,
      nodeName: row.nodeName,
      hostIp: row.hostIp,
      hostPort: row.hostPort,
      subscribeTopics: row.subscribeTopics,
      maxConcurrency: row.maxConcurrency,
      metricItems: row.metricItems,
      metricInterval: row.metricInterval,
      metricKeepDays: row.metricKeepDays,
      guardPolicyId: row.guardPolicyId == null ? undefined : String(row.guardPolicyId),
      enableStatus: row.enableStatus,
      remark: row.remark
    })
    metricArray.value = row.metricItems ? row.metricItems.split(',') : []
    subscribeArray.value = splitTopics(row.subscribeTopics)
    dialog.title = t('修改节点')
    dialog.visible = true
  }

  const submitForm = async () => {
    form.metricItems = metricArray.value.join(',')
    form.subscribeTopics = subscribeArray.value.join(',')
    const [validateErr] = await toValidate(formRef)
    if (validateErr) return
    // 卸载指标不能为空，空串会被后端当成「不采集任何指标」
    if (!form.metricItems) {
      showMsgError(t('请至少选择一个采集项'))
      return
    }
    buttonLoading.value = true
    const [err] = form.id ? await updateNode(form) : await addNode(form)
    buttonLoading.value = false
    if (err) return
    showMsgSuccess(form.id ? t('修改成功') : t('新增成功'))
    dialog.visible = false
    getList()
    loadStatistics()
  }

  const cancel = () => {
    dialog.visible = false
    resetForm()
  }

  const handleChangeStatus = async (row: NodeVo) => {
    const next = row.enableStatus === '1' ? '0' : '1'
    const message = next === '0' ? t('停用后该节点不再接新任务，确定停用吗？') : t('确定启用该节点吗？')
    const [confirmErr] = await showConfirm(message)
    if (confirmErr) return
    const [err] = await changeNodeStatus(row.id, next)
    if (err) return
    showMsgSuccess(t('操作成功'))
    getList()
    loadStatistics()
  }

  const handleDelete = async (row: NodeVo) => {
    const [confirmErr] = await showConfirm(t('确定删除节点「') + row.nodeName + t('」吗？'))
    if (confirmErr) return
    const [err] = await deleteNodes(row.id)
    if (err) return
    showMsgSuccess(t('删除成功'))
    getList()
    loadStatistics()
  }

  /** 详情是隐藏路由（/nodemanage/nodeDetail），带上 id 过去 */
  const openDetail = (row: NodeVo) => {
    router.push({ path: '/nodemanage/nodeDetail', query: { id: row.id } })
  }

  /**
   * 打开「下发订阅清单」
   * <p>
   * 默认填当前表里配的订阅 Topic：多数情况是执行端没订阅上，点进来确认一下直接下发即可。
   */
  const openSubscribe = (row: NodeVo) => {
    subscribeDialog.nodeId = row.id
    subscribeDialog.topicList = splitTopics(row.subscribeTopics)
    subscribeDialog.reason = ''
    subscribeDialog.visible = true
  }

  const submitSubscribe = async () => {
    buttonLoading.value = true
    // 留空即「停止订阅」：执行端收到空清单会退掉全部分区，这是有意允许的操作
    const topics = subscribeDialog.topicList.join(',')
    const [err] = await pushNodeSubscribe(subscribeDialog.nodeId as number, topics, subscribeDialog.reason)
    buttonLoading.value = false
    if (err) return
    showMsgSuccess(t('订阅清单已下发，执行端下一次心跳会回带实际生效清单'))
    subscribeDialog.visible = false
    getList()
  }

  const handleExport = () => {
    const exportQuery: NodeQuery = { ...queryParams.value, pageNum: 1, pageSize: 2147483647 }
    exportExcel(t('节点列表'), '/node/node/exportNodes', exportQuery)
  }

  onMounted(() => {
    getList()
    loadStatistics()
    loadTopicOptions()
    loadGuardPolicyOptions()
  })

  onActivated(() => {
    getList()
    loadStatistics()
  })
</script>

<style scoped lang="scss">
  .stats-active {
    border-color: var(--el-color-primary);
  }
</style>
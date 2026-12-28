<!-- 节点详情（性能采样 / 订阅关系 / 事件时间轴；阈值线来自过载保护策略） -->
<template>
  <div>
    <el-card v-loading="isLoading" shadow="hover" class="mb-2">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="12">
            <span class="text-base font-bold">{{ detail?.node?.nodeName || t('节点详情') }}</span>
            <DictTag v-if="detail?.node?.runStatus" :options="node_run_status" dict-type="node_run_status" :value="detail.node.runStatus" class="ml-2" />
          </el-col>
          <el-col :span="12" class="text-right">
            <el-button icon="Back" @click="goBack">{{ t('返回') }}</el-button>
            <el-button type="primary" plain icon="Refresh" @click="refreshAll">{{ t('刷新') }}</el-button>
          </el-col>
        </el-row>
      </template>
      <el-descriptions :column="3" border>
        <el-descriptions-item :label="t('节点编码')">{{ detail?.node?.nodeCode || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('主机地址')">
          {{ detail?.node?.hostIp ? detail.node.hostIp + (detail.node.hostPort ? ':' + detail.node.hostPort : '') : '—' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('所属分组')">{{ detail?.node?.groupName || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('采集项')">{{ detail?.node?.metricItemsName || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('采集间隔')">{{ detail?.node?.metricInterval ?? '—' }} {{ t('秒') }}</el-descriptions-item>
        <el-descriptions-item :label="t('并发上限')">{{ detail?.node?.maxConcurrency ?? '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('恢复中有效并发')">{{ detail?.effectiveConcurrency ?? '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('运行任务')">{{ detail?.node?.runningTasks ?? 0 }}</el-descriptions-item>
        <el-descriptions-item :label="t('最后心跳')">{{ detail?.node?.lastHeartbeatTime || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('CPU / 内存 / 磁盘')">
          {{ detail?.node?.cpuUsage ?? '—' }}% / {{ detail?.node?.memUsage ?? '—' }}% / {{ detail?.node?.diskUsage ?? '—' }}%
        </el-descriptions-item>
        <el-descriptions-item :label="t('当前生效策略')">{{ detail?.policy?.policyName || t('默认分组策略') }}</el-descriptions-item>
        <el-descriptions-item :label="t('策略阈值(CPU/内存)')">
          {{ detail?.policy?.cpuWarn ?? '—' }} / {{ detail?.policy?.memWarn ?? '—' }}（告警）
          {{ detail?.policy?.cpuFuse ?? '—' }} / {{ detail?.policy?.memFuse ?? '—' }}（熔断）
          {{ detail?.policy?.cpuRecover ?? '—' }} / {{ detail?.policy?.memRecover ?? '—' }}（恢复）
        </el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card shadow="hover">
      <el-tabs v-model="activeTab">
        <!-- 性能采样：分页查询，30 秒一条、24 小时近三千行，不做全量查询 -->
        <el-tab-pane :label="t('性能采集')" name="metric">
          <el-row :gutter="10" class="mb-2">
            <el-col :span="6">
              <AFormSelect v-model="metricQuery.hours" :options="hourOptions" :label="t('时间范围')" @change="handleHoursChange" />
            </el-col>
          </el-row>
          <!-- 列宽用 min-width 而不是 width：固定宽度会在表格右侧留白，和下方分页的右边界对不齐 -->
          <el-table v-loading="metricLoading" :data="metricRows" :height="420" stripe>
            <el-table-column :label="t('采集时间')" prop="collectTime" align="center" min-width="170" />
            <el-table-column :label="t('CPU(%)')" align="center" min-width="120">
              <template #default="{ row }">
                <span :class="lineClass(row.cpuUsage, row.cpuWarnLine, row.cpuFuseLine)">{{ row.cpuUsage ?? '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('内存(%)')" align="center" min-width="120">
              <template #default="{ row }">
                <span :class="lineClass(row.memUsage, row.memWarnLine, row.memFuseLine)">{{ row.memUsage ?? '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('磁盘(%)')" prop="diskUsage" align="center" min-width="110">
              <template #default="{ row }">{{ row.diskUsage ?? '—' }}</template>
            </el-table-column>
            <el-table-column :label="t('网络(入/出 kbps)')" align="center" min-width="170">
              <template #default="{ row }">{{ row.netInKbps ?? '—' }} / {{ row.netOutKbps ?? '—' }}</template>
            </el-table-column>
            <el-table-column :label="t('运行任务')" prop="runningTasks" align="center" min-width="110">
              <template #default="{ row }">{{ row.runningTasks ?? '—' }}</template>
            </el-table-column>
          </el-table>
          <Pagination
            v-model:page="metricQuery.pageNum"
            v-model:limit="metricQuery.pageSize"
            :total="metricTotal"
            :page-sizes="[10, 20, 50, 100]"
            @pagination="loadMetrics"
          />
        </el-tab-pane>

        <!-- 订阅关系：现在采集逻辑还没接 Kafka，所以为空时给出提示而不是空白表 -->
        <el-tab-pane :label="t('订阅关系')" name="topic">
          <el-empty v-if="!(detail?.topics || []).length" :description="t('还没有订阅位点数据（等「消息中枢」落地后接入）')" />
          <el-table v-else :data="detail?.topics || []" stripe>
            <el-table-column :label="t('主题')" prop="topicName" align="center" min-width="180" />
            <el-table-column :label="t('消费组')" prop="consumerGroup" align="center" min-width="140" />
            <el-table-column :label="t('分区数')" prop="partitionCount" align="center" width="90" />
            <el-table-column :label="t('当前位点')" prop="currentOffset" align="center" width="110" />
            <el-table-column :label="t('最新位点')" prop="latestOffset" align="center" width="110" />
            <el-table-column :label="t('积压')" prop="backlogCount" align="center" width="100" />
            <el-table-column :label="t('最近消费时间')" prop="lastConsumeTime" align="center" width="170" />
            <el-table-column :label="t('状态')" prop="topicState" align="center" width="120">
              <template #default="{ row }">
                <DictTag :options="node_topic_state" :value="row.topicState" />
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane :label="t('事件')" name="event">
          <el-timeline v-if="(detail?.events || []).length">
            <el-timeline-item
              v-for="item in detail?.events || []"
              :key="item.id"
              :timestamp="item.createTime"
              :type="eventType(item.eventLevel)"
            >
              <div class="text-sm">{{ item.eventContent }}</div>
              <div class="text-xs text-gray-500 mt-1">{{ item.operatorName || '—' }}</div>
            </el-timeline-item>
          </el-timeline>
          <el-empty v-else :description="t('没有事件记录')" />
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup name="NodeDetail" lang="ts">
  import { getNodeDetail, pageNodeMetrics } from '@/api/business/nodemanage/node/nodeApi'
  import type { NodeDetailVo, NodeMetricVo } from '@/api/business/nodemanage/node/nodeTypes'

  const { t } = useI18n()
  const { node_run_status, node_topic_state } = useDict('node_run_status', 'node_topic_state')
  const route = useRoute()
  const router = useRouter()

  const isLoading = ref(false)
  const detail = ref<NodeDetailVo>()
  const activeTab = ref('metric')

  /**
   * 性能采样分页状态
   * <p>
   * 采样表格不能全量拉取：采集间隔常见 30 秒，24 小时近三千行。
   * 这里按页向后端要，页大小上限 100（后端还会再兜到 200）。
   */
  const metricLoading = ref(false)
  const metricRows = ref<NodeMetricVo[]>([])
  const metricTotal = ref(0)
  const metricQuery = ref({ hours: 24, pageNum: 1, pageSize: 20 })
  const hourOptions = [
    { label: '近 1 小时', value: 1 },
    { label: '近 6 小时', value: 6 },
    { label: '近 24 小时', value: 24 },
    { label: '近 72 小时', value: 72 }
  ]

  /**
   * 节点主键
   * <p>
   * 雪花 ID 有 19 位，超出 JavaScript 安全整数范围（9007199254740991），
   * 后端已将其序列化为字符串，此处必须保持字符串，不能转 Number，
   * 否则末位精度丢失会导致详情接口查不到记录。
   */
  const nodeId = computed(() => String(route.params.id || route.query.id || ''))

  /** 超过熔断线标红、超过告警线标橙，否则正常 */
  const lineClass = (value?: number, warn?: number, fuse?: number) => {
    if (value == null) return 'text-gray-400'
    if (fuse != null && value >= fuse) return 'text-red-600 font-bold'
    if (warn != null && value >= warn) return 'text-orange-500'
    return ''
  }

  const eventType = (level?: string) => {
    if (level === '3') return 'danger'
    if (level === '2') return 'warning'
    if (level === '1') return 'success'
    return 'primary'
  }

  const loadDetail = async () => {
    if (!nodeId.value) return
    isLoading.value = true
    const [err, data] = await getNodeDetail(nodeId.value)
    isLoading.value = false
    if (err || !data) return
    detail.value = data
  }

  /** 拉取当前页的性能采样点 */
  const loadMetrics = async () => {
    if (!nodeId.value) return
    metricLoading.value = true
    const [err, data] = await pageNodeMetrics(nodeId.value, metricQuery.value)
    metricLoading.value = false
    if (err || !data) {
      metricRows.value = []
      metricTotal.value = 0
      return
    }
    metricRows.value = data.records ?? []
    metricTotal.value = data.total ?? 0
  }

  /** 切换时间范围要回到第一页，否则会停在旧窗口的空页上 */
  const handleHoursChange = () => {
    metricQuery.value.pageNum = 1
    loadMetrics()
  }

  const refreshAll = () => {
    loadDetail()
    loadMetrics()
  }

  const goBack = () => {
    router.push('/nodemanage/nodeList')
  }

  onMounted(() => {
    refreshAll()
  })
</script>

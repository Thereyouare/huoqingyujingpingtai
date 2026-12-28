<!-- 工作台（首页看板，FR-3：核心指标卡片/趋势图表/待办事项/超时高亮） -->
<template>
  <div v-loading="isLoading">
    <!-- 欢迎卡片 -->
    <el-row :gutter="16" class="mb-4">
      <el-col :span="24">
        <el-card shadow="hover">
          <div class="flex justify-between items-center flex-wrap gap-5 p-2">
            <div class="flex-1 min-w-200px">
              <h2 class="text-6 font-bold m-0 mb-2">{{ greeting }}，{{ userName }}</h2>
              <p class="text-3.5 opacity-90 m-0 mb-1">欢迎使用火情智能预警平台工作台</p>
              <p class="text-3.5 opacity-80 m-0">守护园区安全 · 防患于未"燃"</p>
            </div>
            <div class="flex gap-3 flex-wrap">
              <el-button type="primary" @click="router.push('/fireManage/realtimeAlarm')">实时告警</el-button>
              <el-button @click="router.push('/workOrder/list')">工单列表</el-button>
              <el-button @click="router.push('/screen')">可视化大屏</el-button>
              <el-button circle icon="Refresh" @click="loadData" />
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 核心指标卡片（FR-3.1） -->
    <el-row :gutter="16">
      <el-col class="mb-4" :xs="24" :sm="12" :md="8" :lg="6">
        <AStatsCard
          title="今日告警总数"
          :value="indicators.todayAlarmTotal"
          icon="alert"
          :description="`紧急 ${indicators.urgentCount} / 重要 ${indicators.importantCount} / 一般 ${indicators.normalCount} / 提示 ${indicators.noticeCount}`"
        />
      </el-col>
      <el-col class="mb-4" :xs="24" :sm="12" :md="8" :lg="6">
        <AStatsCard
          title="待处理工单"
          :value="indicators.pendingWorkOrderCount"
          icon="form"
          description="待接单 + 处理中"
        />
      </el-col>
      <el-col class="mb-4" :xs="24" :sm="12" :md="8" :lg="6">
        <AStatsCard
          title="设备在线率"
          :value="indicators.deviceOnlineRate"
          suffix="%"
          :decimals="1"
          icon="device"
          :description="`在线 ${indicators.deviceOnlineCount} / 总数 ${indicators.deviceTotalCount}`"
        />
      </el-col>
      <el-col class="mb-4" :xs="24" :sm="12" :md="8" :lg="6">
        <AStatsCard title="AI识别调用次数" :value="indicators.aiCallCount" icon="robot" description="今日" />
      </el-col>
    </el-row>

    <!-- 趋势图表（FR-3.2） -->
    <el-row :gutter="16">
      <el-col class="mb-4" :xs="24" :lg="12">
        <el-card shadow="hover">
          <template #header>
            <span class="font-bold">近7天告警趋势</span>
          </template>
          <ALineChart v-if="wb" :data="alarmSeries" :x-axis-data="wb.alarmTrend.dates" :show-legend="true" legend-position="top" height="14rem" />
        </el-card>
      </el-col>
      <el-col class="mb-4" :xs="24" :lg="12">
        <el-card shadow="hover">
          <template #header>
            <span class="font-bold">近7天工单处置效率</span>
          </template>
          <ABarChart v-if="wb" :data="orderSeries" :x-axis-data="wb.orderTrend.dates" :show-legend="true" legend-position="top" height="14rem" />
        </el-card>
      </el-col>
    </el-row>

    <!-- 设备状态分布 + 待办事项（FR-3.3） -->
    <el-row :gutter="16">
      <el-col class="mb-4" :xs="24" :md="24" :lg="8">
        <el-card shadow="hover">
          <template #header>
            <span class="font-bold">设备状态分布</span>
          </template>
          <APieChart v-if="wb" :data="wb.deviceStatusPie" :show-legend="true" legend-position="bottom" height="14rem" />
        </el-card>
      </el-col>
      <el-col class="mb-4" :xs="24" :md="12" :lg="8">
        <el-card shadow="hover">
          <template #header>
            <div class="flex justify-between items-center">
              <span class="font-bold">待复核告警</span>
            </div>
          </template>
          <div v-if="wb && wb.todoReviews.length > 0" class="flex flex-col gap-1">
            <div
              v-for="item in wb.todoReviews"
              :key="item.ticketId"
              class="flex items-center justify-between gap-2 px-2 py-1.5 rounded cursor-pointer hover:bg-[var(--el-fill-color-light)]"
              @click="router.push('/fireManage/realtimeAlarm')"
            >
              <div class="flex items-center gap-2 min-w-0">
                <DictTag :options="workorder_alarm_level" :value="item.level" />
                <span class="truncate text-13px">{{ item.channelName }}</span>
                <el-tag v-if="item.poolFlag === 1" type="warning" size="small">公共池</el-tag>
              </div>
              <div class="flex items-center gap-2 shrink-0">
                <span class="text-12px opacity-70">{{ item.alarmTime }}</span>
              </div>
            </div>
          </div>
          <el-empty v-else description="暂无待复核告警" :image-size="60" />
        </el-card>
      </el-col>
      <el-col class="mb-4" :xs="24" :md="12" :lg="8">
        <el-card shadow="hover">
          <template #header>
            <span class="font-bold">待处理工单</span>
          </template>
          <div v-if="wb && wb.todoWorkOrders.length > 0" class="flex flex-col gap-1">
            <div
              v-for="item in wb.todoWorkOrders"
              :key="item.orderId"
              class="flex items-center justify-between gap-2 px-2 py-1.5 rounded cursor-pointer hover:bg-[var(--el-fill-color-light)]"
              @click="router.push('/workOrder/list')"
            >
              <div class="flex items-center gap-2 min-w-0">
                <DictTag :options="workorder_alarm_level" :value="item.level" />
                <span class="truncate text-13px">{{ item.orderNo }}</span>
                <DictTag :options="workorder_order_status" :value="item.status" />
              </div>
              <div class="flex items-center gap-2 shrink-0">
                <span class="text-12px opacity-70">{{ item.dispatchTime }}</span>
              </div>
            </div>
          </div>
          <el-empty v-else description="暂无待处理工单" :image-size="60" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts" name="Index">
import { getWorkbenchData } from '@/api/business/workbench/workbenchApi'
import type { WorkbenchVo, WorkbenchChartSeries } from '@/api/business/workbench/workbenchTypes'

const router = useRouter()
const userStore = useUserStore()

/** 当前登录用户名 */
const userName = computed(() => userStore.userInfo?.userName || '用户')

/** 根据当前时间返回问候语 */
const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '凌晨好'
  if (hour < 12) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

/** 告警等级/工单状态字典 */
const { workorder_alarm_level, workorder_order_status } = useDict('workorder_alarm_level', 'workorder_order_status')

/** 看板数据 */
const wb = ref<WorkbenchVo>()
const isLoading = ref(false)

/** 空指标兜底 */
const indicators = computed(
  () =>
    wb.value?.indicators ?? {
      todayAlarmTotal: 0,
      urgentCount: 0,
      importantCount: 0,
      normalCount: 0,
      noticeCount: 0,
      pendingWorkOrderCount: 0,
      timeoutWorkOrderCount: 0,
      deviceTotalCount: 0,
      deviceOnlineCount: 0,
      deviceOnlineRate: 0,
      aiCallCount: 0
    }
)

/** 告警趋势多系列（紧急/重要/一般/提示） */
const alarmSeries = computed<WorkbenchChartSeries[]>(() => wb.value?.alarmTrend.series ?? [])

/** 工单处置效率多系列（已处置/平均处置时长） */
const orderSeries = computed<WorkbenchChartSeries[]>(() => [
  { name: '已处置', data: wb.value?.orderTrend.finishedCounts ?? [] },
  { name: '平均处置时长(分钟)', data: wb.value?.orderTrend.avgDisposalMinutes ?? [] }
])

/** 加载看板数据 */
const loadData = async () => {
  isLoading.value = true
  const [err, data] = await getWorkbenchData()
  if (!err) {
    wb.value = data
  }
  isLoading.value = false
}

onMounted(() => {
  loadData()
})
</script>

<style lang="scss" scoped>
</style>

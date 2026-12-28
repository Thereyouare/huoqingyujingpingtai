<!-- 设备自动巡检 · 设备级明细表（策略详情第四段） -->
<template>
  <div>
    <div class="section-head">
      <h4>设备级明细</h4>
      <span v-if="record" class="section-sub">
        来自「第 {{ record.roundNo || '-' }} 轮 · {{ record.startTime || '-' }}」这次巡检
      </span>
    </div>

    <el-table
      ref="detailTableRef"
      v-loading="loading"
      :data="details"
      :height="tableHeight"
      stripe
      :empty-text="emptyText"
    >
      <el-table-column label="设备名称" prop="deviceName" align="left" min-width="150" show-overflow-tooltip>
        <template #default="{ row }">{{ row.deviceName || row.deviceCode || '-' }}</template>
      </el-table-column>
      <el-table-column label="设备编码" prop="deviceCode" align="center" min-width="150" show-overflow-tooltip />
      <el-table-column label="所属分组" prop="groupName" align="center" min-width="120" show-overflow-tooltip />
      <el-table-column label="巡检时状态" prop="onlineStatus" align="center" width="110">
        <template #default="{ row }">
          <el-tag :type="onlineStatusTag(row.onlineStatus)" size="small">
            {{ onlineStatusText(row.onlineStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="连续失败" prop="continuousFail" align="center" width="100">
        <template #default="{ row }">{{ row.continuousFail ?? 0 }} 次</template>
      </el-table-column>
      <el-table-column label="已离线" prop="offlineMinutes" align="center" width="100">
        <template #default="{ row }">
          <span v-if="(row.offlineMinutes ?? 0) > 0">{{ row.offlineMinutes }} 分钟</span>
          <span v-else class="cell-muted">—</span>
        </template>
      </el-table-column>
      <el-table-column label="是否命中" prop="abnormal" align="center" width="100">
        <template #default="{ row }">
          <el-tag :type="row.abnormal === '1' ? 'danger' : 'success'" size="small">
            {{ row.abnormal === '1' ? '命中' : '正常' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="命中原因" prop="hitReason" align="left" min-width="200" show-overflow-tooltip />
      <el-table-column label="处理结果" prop="suppressed" align="center" width="120">
        <template #default="{ row }">
          <el-tooltip v-if="row.suppressed === '1'" content="该设备在重复抑制窗口内已生成过工单，本轮跳过" placement="top">
            <el-tag type="warning" size="small">抑制跳过</el-tag>
          </el-tooltip>
          <span v-else-if="row.abnormal === '1' && row.workOrderNo" class="cell-success">已生成工单</span>
          <span v-else-if="row.abnormal === '1'" class="cell-muted">未生成工单</span>
          <span v-else class="cell-muted">无需处理</span>
        </template>
      </el-table-column>
      <el-table-column label="工单号" prop="workOrderNo" align="center" min-width="150">
        <template #default="{ row }">
          <span v-if="row.workOrderNo">{{ row.workOrderNo }}</span>
          <span v-else class="cell-muted">—</span>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts" name="InspectDetailTable">
import { listInspectDetails } from '@/api/business/device/inspectPolicyApi'
import type { DeviceInspectDetailVo, DeviceInspectRecordVo } from '@/api/business/device/inspectPolicyTypes'

const props = defineProps<{
  /** 当前选中的巡检记录，为空表示记录表还没选中任何一行 */
  record?: DeviceInspectRecordVo
}>()

const { tableHeight } = useTableHeight()

const loading = ref(false)
const details = ref<DeviceInspectDetailVo[]>([])
const detailTableRef = ref()

const emptyText = computed(() =>
  props.record ? '这次巡检没有产生设备级明细' : '请先在上方执行记录中选中一轮巡检'
)

const loadDetails = async () => {
  if (!props.record?.id) {
    details.value = []
    return
  }
  loading.value = true
  const [err, data] = await listInspectDetails(props.record.id)
  loading.value = false
  if (!err) {
    details.value = data || []
  }
}

/**
 * 巡检时在线状态文案
 * 注意：这是巡检那一刻的快照，不是设备当前状态
 * @param status 1在线 2离线 3异常
 * @returns 中文状态
 */
const onlineStatusText = (status?: number) => {
  if (status === 1) return '在线'
  if (status === 2) return '离线'
  if (status === 3) return '异常'
  return '未知'
}

/**
 * 巡检时在线状态标签色
 * @param status 1在线 2离线 3异常
 * @returns el-tag 类型
 */
const onlineStatusTag = (status?: number) => {
  if (status === 1) return 'success'
  if (status === 3) return 'danger'
  return 'warning'
}

watch(
  () => props.record?.id,
  () => {
    loadDetails()
  },
  { immediate: true }
)
</script>

<style scoped>
.section-head {
  display: flex;
  align-items: baseline;
  padding: 18px 0 8px;
}

.section-head h4 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
}

.section-sub {
  margin-left: 10px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.cell-muted {
  color: var(--el-text-color-secondary);
}

.cell-success {
  color: var(--el-color-success);
}

.cell-danger {
  color: var(--el-color-danger);
}
</style>

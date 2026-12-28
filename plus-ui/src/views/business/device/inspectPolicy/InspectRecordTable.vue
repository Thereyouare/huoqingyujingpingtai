<!-- 设备自动巡检 · 执行记录表（策略详情第三段 / 分组巡检执行页签） -->
<template>
  <div>
    <div class="section-head">
      <h4>{{ title || t('执行记录') }}</h4>
      <span v-if="mode === 'device'" class="head-hint">
        {{ t('按设备反查：这台设备被哪些轮次巡检过，与当前绑定的策略无关') }}
      </span>
      <span class="spacer"></span>
      <el-radio-group v-model="days" size="small" @change="loadRecords">
        <el-radio-button :value="1">{{ t('当天') }}</el-radio-button>
        <el-radio-button :value="3">{{ t('近 3 天') }}</el-radio-button>
        <el-radio-button :value="7">{{ t('近 7 天') }}</el-radio-button>
      </el-radio-group>
    </div>

    <el-table
      ref="recordTableRef"
      v-loading="loading"
      :data="records"
      :height="tableHeight"
      highlight-current-row
      stripe
      :empty-text="emptyText"
      @current-change="handleCurrentChange"
    >
      <el-table-column :label="t('策略')" prop="policyName" align="left" min-width="150" show-overflow-tooltip>
        <template #default="{ row }">
          <span v-if="row.policyName">{{ row.policyName }}</span>
          <span v-else class="cell-muted">—</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('轮次')" prop="roundNo" align="center" width="90">
        <template #default="{ row }">
          <span v-if="row.roundNo">{{ t('第') }} {{ row.roundNo }} {{ t('轮') }}</span>
          <span v-else class="cell-muted">—</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('执行开始')" prop="startTime" align="center" width="165" />
      <el-table-column :label="t('执行结束')" prop="endTime" align="center" width="165">
        <template #default="{ row }">
          <span v-if="row.endTime">{{ row.endTime }}</span>
          <el-tag v-else type="warning" size="small">{{ t('执行中') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('巡检设备')" prop="totalCount" align="center" width="100">
        <template #default="{ row }">{{ row.totalCount ?? 0 }} {{ t('台') }}</template>
      </el-table-column>
      <el-table-column :label="t('异常设备')" prop="abnormalCount" align="center" width="100">
        <template #default="{ row }">
          <span :class="{ 'cell-danger': (row.abnormalCount ?? 0) > 0 }">{{ row.abnormalCount ?? 0 }} {{ t('台') }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('生成工单')" prop="hitCount" align="center" width="100">
        <template #default="{ row }">{{ row.hitCount ?? 0 }} {{ t('张') }}</template>
      </el-table-column>
      <el-table-column :label="t('抑制跳过')" prop="suppressCount" align="center" width="100">
        <template #default="{ row }">
          <el-tooltip
            v-if="(row.suppressCount ?? 0) > 0"
            :content="t('这些设备在重复抑制窗口内已生成过工单，本轮不再重复建单')"
            placement="top"
          >
            <span>{{ row.suppressCount }} {{ t('台') }}</span>
          </el-tooltip>
          <span v-else class="cell-muted">0 {{ t('台') }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('耗时')" prop="costMs" align="center" width="100">
        <template #default="{ row }">
          <span v-if="row.costMs != null">{{ formatCost(row.costMs) }}</span>
          <span v-else class="cell-muted">—</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('结果')" prop="result" align="center" width="100">
        <template #default="{ row }">
          <el-tag :type="row.result === '1' ? 'success' : 'danger'" size="small">
            {{ row.result === '1' ? t('成功') : t('失败') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('失败原因')" prop="failReason" align="left" min-width="180" show-overflow-tooltip />
    </el-table>
  </div>
</template>

<script setup lang="ts" name="InspectRecordTable">
import { listInspectRecords, listInspectRecordsByDevice } from '@/api/business/device/inspectPolicyApi'
import type { DeviceInspectRecordVo } from '@/api/business/device/inspectPolicyTypes'

const props = withDefaults(
  defineProps<{
    /** 当前策略主键（策略维度必传） */
    policyId?: string | number
    /** 设备主键（设备维度必传） */
    deviceId?: string | number
    /**
     * 查询维度：
     * - policy：按策略查该策略下的全部轮次（设备自动巡检详情页用）
     * - device：按设备查这台设备被巡检过的轮次（分组巡检执行页签用，换策略后历史不丢）
     */
    mode?: 'policy' | 'device'
    /** 区块标题，不传时显示「执行记录」 */
    title?: string
  }>(),
  { mode: 'policy', policyId: undefined, deviceId: undefined, title: '' }
)

const emit = defineEmits<{
  /** 选中某条记录，父组件据此加载设备级明细 */
  (e: 'select', record?: DeviceInspectRecordVo): void
}>()

const { t } = useI18n()
const { tableHeight } = useTableHeight()

const loading = ref(false)
const days = ref(1)
const records = ref<DeviceInspectRecordVo[]>([])
const recordTableRef = ref()

const queryKey = computed<string>(() =>
  props.mode === 'device' ? `d:${props.deviceId ?? ''}` : `p:${props.policyId ?? ''}`
)

const emptyText = computed(() =>
  props.mode === 'device' ? t('该设备在所选时间段内还没有巡检记录') : t('该策略在所选时间段内还没有执行记录')
)

const loadRecords = async () => {
  // 维度切换或主体（策略/设备）切换时先清空，避免旧数据留在表格里被误认成新主体的
  if (props.mode === 'device' ? !props.deviceId : !props.policyId) {
    records.value = []
    emit('select', undefined)
    return
  }
  loading.value = true
  const [err, data] =
    props.mode === 'device'
      ? await listInspectRecordsByDevice(props.deviceId as string | number, days.value)
      : await listInspectRecords(props.policyId as string | number, days.value)
  loading.value = false
  if (err) return
  records.value = data || []
  // 默认选中第一条（最近一次），让下面的明细区一打开就有内容
  const first = records.value[0]
  if (first) {
    recordTableRef.value?.setCurrentRow(first)
    emit('select', first)
  } else {
    emit('select', undefined)
  }
}

const handleCurrentChange = (row?: DeviceInspectRecordVo) => {
  emit('select', row)
}

/**
 * 耗时格式化：毫秒转成人能读的秒
 * @param ms 毫秒
 * @returns 形如 1.2 秒
 */
const formatCost = (ms: number) => {
  if (ms < 1000) return `${ms} ${t('毫秒')}`
  return `${(ms / 1000).toFixed(1)} ${t('秒')}`
}

watch(
  queryKey,
  () => {
    records.value = []
    recordTableRef.value?.setCurrentRow(undefined)
    loadRecords()
  },
  { immediate: true }
)
</script>

<style scoped>
.section-head {
  display: flex;
  align-items: center;
  padding: 18px 0 8px;
}

.section-head h4 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
}

.head-hint {
  margin-left: 10px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.cell-muted {
  color: var(--el-text-color-secondary);
}

.cell-danger {
  color: var(--el-color-danger);
  font-weight: 600;
}
</style>

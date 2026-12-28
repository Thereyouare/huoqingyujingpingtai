<!-- 通道抽帧策略：策略列表 + 六分区新增/修改弹窗（停用需填原因、删除展示后端拦截原因） -->
<template>
  <div class="app-container">
    <!-- 查询条件：策略名称 / 设备分组 / 识别算法 / 状态 / 关键字 -->
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput v-model="queryParams.strategyName" label="策略名称" prop="strategyName" :placeholder="t('请输入策略名称')" @input="handleQuery" />
      <AFormSelect
        v-model="queryParams.groupName"
        label="设备分组"
        prop="groupName"
        :options="groupFilterOptions"
        filterable
        clearable
        :placeholder="t('请选择设备分组')"
        @change="handleQuery"
      />
      <AFormSelect
        v-model="queryParams.algoId"
        label="识别算法"
        prop="algoId"
        :options="algoOptions"
        filterable
        clearable
        :placeholder="t('请选择识别算法')"
        @change="handleQuery"
      />
      <AFormSelect
        v-model="queryParams.status"
        label="状态"
        prop="status"
        :options="frameStrategyStatusOptions"
        clearable
        :placeholder="t('请选择状态')"
        @change="handleQuery"
      />
      <AFormInput
        v-model="queryParams.searchValue"
        label="关键字"
        prop="searchValue"
        :placeholder="t('搜索策略名称/分组/算法')"
        @input="handleQuery"
      />
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5">
            <el-button v-permi="['frame:frameStrategy:add']" type="primary" plain icon="Plus" @click="handleAdd">
              {{ t('新增策略') }}
            </el-button>
          </el-col>
          <el-col :span="10" class="strategy-stats">{{ statsText }}</el-col>
          <TableToolbar
            v-model:showSearch="showSearch"
            :table-columns="detailFields"
            :table-data="strategyRows"
            @reset-query="resetQuery"
            @query-table="getList"
          />
        </el-row>
      </template>

      <el-table v-loading="isLoading" :data="strategyRows" :height="tableHeight" stripe>
        <el-table-column :label="t('策略名称')" prop="strategyName" align="center" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.strategyName }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('覆盖分组')" align="center" min-width="180">
          <template #default="{ row }">
            <el-tooltip v-if="groupListOf(row).length" :content="groupListOf(row).join('、')" placement="top">
              <span class="cell-text">{{ groupSummary(row) }}</span>
            </el-tooltip>
            <span v-else class="text-gray-400">{{ t('未指定') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('识别算法')" align="center" min-width="160">
          <template #default="{ row }">
            <el-tooltip v-if="algoListOf(row).length" :content="algoListOf(row).join('、')" placement="top">
              <span>{{ algoSummary(row) }}</span>
            </el-tooltip>
            <span v-else class="text-gray-400">-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('绑定告警规则')" align="center" min-width="170">
          <template #default="{ row }">
            <el-tooltip v-if="ruleNameListOf(row).length" :content="ruleNameListOf(row).join('、')" placement="top">
              <span>{{ ruleSummary(row) }}</span>
            </el-tooltip>
            <span v-else class="unbound-text">{{ t('未绑定') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('抽帧间隔（秒）')" align="center" width="130">
          <template #default="{ row }">
            <span>{{ row.intervalSeconds ?? '-' }} {{ t('秒') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('每次张数')" align="center" width="100">
          <template #default="{ row }">
            <span>{{ row.grabCount ?? '-' }} {{ t('张') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('生效开始时刻')" align="center" width="120">
          <template #default="{ row }">
            <span>{{ row.timeStart || t('全天') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('图片规格')" align="center" min-width="150">
          <template #default="{ row }">
            <span>{{ imageSpecText(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('复用')" align="center" min-width="150">
          <template #default="{ row }">
            <span v-if="(row.reuseWindowHours ?? 0) > 0">{{ row.reuseWindowHours }}{{ t('小时') }}</span>
            <span v-else class="text-gray-400">{{ t('不复用') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('状态')" align="center" width="100">
          <template #default="{ row }">
            <DictTag :options="frameStrategyStatusOptions" :value="row.status" />
          </template>
        </el-table-column>
        <el-table-column :label="t('操作')" align="center" width="290" fixed="right">
          <template #default="{ row }">
            <el-button type="info" link icon="View" @click="handleDrillDown(row)">
              {{ t('抽帧详情') }}
            </el-button>
            <el-button
              v-if="row.status === '1'"
              v-permi="['frame:frameStrategy:grab']"
              type="primary"
              link
              icon="Camera"
              @click="handleManualGrab(row)"
            >
              {{ t('抽帧') }}
            </el-button>
            <el-button v-permi="['frame:frameStrategy:update']" type="primary" icon="Edit" @click="handleUpdate(row)">
              {{ t('修改') }}
            </el-button>
            <el-button
              v-permi="['frame:frameStrategy:status']"
              :type="row.status === '1' ? 'warning' : 'success'"
              link
              :icon="row.status === '1' ? 'VideoPause' : 'VideoPlay'"
              @click="handleStatusChange(row)"
            >
              {{ row.status === '1' ? t('停用') : t('启用') }}
            </el-button>
            <el-button v-permi="['frame:frameStrategy:remove']" type="danger" link icon="Delete" @click="handleDelete(row)">
              {{ t('删除') }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <!-- 新增/修改弹窗：900px，六个分区；全局策略只显示参数分区 -->
    <AModal v-model="dialog.visible" :title="dialog.title" :loading="buttonLoading" width="900px" @confirm="submitForm" @cancel="cancel">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="auto">
        <el-row :gutter="10">
          <!-- ① 策略基础：策略名称 + 覆盖的设备分组 -->
          <el-col :span="24">
            <el-divider content-position="left">{{ t('① 策略基础') }}</el-divider>
          </el-col>
          <AFormInput
            label="策略名称"
            v-model="form.strategyName"
            prop="strategyName"
            :maxlength="64"
            span="auto"
            :placeholder="t('请输入策略名称')"
          />
          <AFormSelect
            label="设备分组"
            v-model="form.groupIds"
            prop="groupIds"
            :options="groupOptions"
            multiple
            filterable
            collapse-tags
            collapse-tags-tooltip
            span="auto"
            :placeholder="t('请选择覆盖的设备分组，可多选')"
          />
          <el-col :span="24">
            <div class="form-help text-xs text-gray-400">
              {{ t('同一分组可被多条策略覆盖，调度按「命中多条取最早创建」的规则执行') }}
            </div>
          </el-col>

          <!-- ② 抽帧参数 -->
          <el-col :span="24">
            <el-divider content-position="left">{{ t('② 抽帧参数') }}</el-divider>
          </el-col>
          <AFormInput
            label="抽帧间隔（秒）"
            v-model.number="form.intervalSeconds"
            type="number"
            prop="intervalSeconds"
            :min="5"
            :max="3600"
            span="auto"
          >
            <template #append>{{ t('秒') }}</template>
          </AFormInput>
          <AFormInput label="每次抽帧张数（张）" v-model.number="form.grabCount" type="number" prop="grabCount" :min="1" :max="10" span="auto">
            <template #append>{{ t('张') }}</template>
          </AFormInput>

          <!-- ③ 生效时段：只有开始时刻，没有结束时刻。AFormDate 的 time 模式，不要再手写 HH:mm -->
          <el-col :span="24">
            <el-divider content-position="left">{{ t('③ 生效时段') }}</el-divider>
          </el-col>
          <AFormDate
            label="生效开始时刻"
            v-model="form.timeStart"
            prop="timeStart"
            type="time"
            format="HH:mm"
            value-format="HH:mm"
            span="auto"
            :placeholder="t('留空表示全天')"
          />
          <el-col :span="24">
            <div class="form-help text-xs text-gray-400">
              {{ t('从该时刻起持续生效，不设结束时刻；留空表示全天生效') }}
            </div>
          </el-col>

          <!-- ④ 图片规格 -->
          <el-col :span="24">
            <el-divider content-position="left">{{ t('④ 图片规格') }}</el-divider>
          </el-col>
          <AFormInput label="图片宽度（像素）" v-model.number="form.imageWidth" type="number" prop="imageWidth" :min="0" :max="4096" span="auto">
            <template #append>{{ t('像素') }}</template>
          </AFormInput>
          <AFormInput label="图片高度（像素）" v-model.number="form.imageHeight" type="number" prop="imageHeight" :min="0" :max="4096" span="auto">
            <template #append>{{ t('像素') }}</template>
          </AFormInput>
          <AFormInput label="图片质量（%）" v-model.number="form.imageQuality" type="number" prop="imageQuality" :min="1" :max="100" span="auto">
            <template #append>%</template>
          </AFormInput>
          <AFormInput
            label="图片保留天数（天）"
            v-model.number="form.imageKeepDays"
            type="number"
            prop="imageKeepDays"
            :min="1"
            :max="365"
            span="auto"
          >
            <template #append>{{ t('天') }}</template>
          </AFormInput>
          <el-col :span="24">
            <div class="form-help text-xs text-gray-400">{{ t('宽/高填 0 表示保持原始分辨率') }}</div>
            <div class="form-help text-xs text-gray-400">
              {{ t('图片暂存执行端本地磁盘，超过保留天数由执行端自行清理；取证要求高的场景可调大') }}
            </div>
          </el-col>

          <!-- ⑤ 识别与告警：规则列表跟着算法走 -->
          <el-col :span="24">
            <el-divider content-position="left">{{ t('⑤ 识别与告警') }}</el-divider>
          </el-col>
          <AFormSelect
            label="识别算法"
            v-model="algoValues"
            :options="algoOptions"
            multiple
            filterable
            collapse-tags
            collapse-tags-tooltip
            span="auto"
            :placeholder="t('请选择识别算法，可多选')"
            @change="handleAlgoChange"
          />
          <AFormSelect
            label="绑定告警规则"
            v-model="ruleValues"
            :options="ruleOptions"
            multiple
            filterable
            clearable
            collapse-tags
            collapse-tags-tooltip
            span="auto"
            :disabled="!algoValues.length"
            :placeholder="algoValues.length ? t('请选择该算法下的告警规则') : t('请先选择识别算法')"
          />
          <el-col :span="24">
            <div class="call-count">
              {{ callCountText }}
              <span v-if="!ruleValues.length" class="call-count-warn">{{ t('（未绑定告警规则时识别结果不会产生告警）') }}</span>
            </div>
          </el-col>

          <!-- ⑥ 拉流与重试 + 复用 -->
          <el-col :span="24">
            <el-divider content-position="left">{{ t('⑥ 拉流与重试 / 复用') }}</el-divider>
          </el-col>
          <AFormSelect label="拉流协议" v-model="form.streamType" prop="streamType" :options="frameStreamTypeOptions" span="auto" />
          <AFormInput label="连接超时（秒）" v-model.number="form.connectTimeout" type="number" prop="connectTimeout" span="auto">
            <template #append>{{ t('毫秒') }}</template>
          </AFormInput>
          <AFormInput label="读取超时（秒）" v-model.number="form.readTimeout" type="number" prop="readTimeout" span="auto">
            <template #append>{{ t('毫秒') }}</template>
          </AFormInput>
          <!-- 单位必须写进 label：AFormInput 的 number 分支渲染 el-input-number，没有 append 插槽 -->
          <AFormInput
            label="算法建连超时（秒）"
            v-model.number="form.aiConnectTimeoutSeconds"
            type="number"
            prop="aiConnectTimeoutSeconds"
            :min="1"
            :max="60"
            span="auto"
            :tooltip="t('调算法网关的建连等待上限，超过即判本次识别失败；默认 5 秒')"
          />
          <AFormInput label="失败重试次数（次）" v-model.number="form.retryCount" type="number" prop="retryCount" :min="0" :max="10" span="auto">
            <template #append>{{ t('次') }}</template>
          </AFormInput>
          <AFormInput
            label="重试退避（秒）"
            v-model.number="form.retryBackoffSeconds"
            type="number"
            prop="retryBackoffSeconds"
            :min="1"
            :max="600"
            span="auto"
          >
            <template #append>{{ t('秒') }}</template>
          </AFormInput>
          <AFormInput
            label="AI 最小间隔（秒）"
            v-model.number="form.aiMinIntervalSeconds"
            type="number"
            prop="aiMinIntervalSeconds"
            :min="0"
            :max="3600"
            span="auto"
          >
            <template #append>{{ t('秒') }}</template>
          </AFormInput>
          <AFormInput label="AI 并发数（个）" v-model.number="form.aiConcurrency" type="number" prop="aiConcurrency" :min="1" :max="100" span="auto">
            <template #append>{{ t('个') }}</template>
          </AFormInput>
          <AFormInput
            label="退避触发阈值（次）"
            v-model.number="form.backoffThreshold"
            type="number"
            prop="backoffThreshold"
            :min="1"
            :max="100"
            span="auto"
          >
            <template #append>{{ t('次') }}</template>
          </AFormInput>
          <AFormInput
            label="AI 退避时长（秒）"
            v-model.number="form.backoffSeconds"
            type="number"
            prop="backoffSeconds"
            :min="10"
            :max="3600"
            span="auto"
          >
            <template #append>{{ t('秒') }}</template>
          </AFormInput>
          <AFormInput
            label="连续失败暂停阈值（次）"
            v-model.number="form.pauseAfterFail"
            type="number"
            prop="pauseAfterFail"
            :min="1"
            :max="100"
            span="auto"
          >
            <template #append>{{ t('次') }}</template>
          </AFormInput>
          <!-- 是否复用：1222 起是有效开关，直接落 b_frame_strategy.reuse_enabled（1 开 / 0 关） -->
          <AFormSwitch
            label="是否复用"
            v-model="form.reuseEnabled"
            active-text="复用"
            inactive-text="不复用"
            span="auto"
            :show-form-item="true"
            :active-value="'1'"
            :inactive-value="'0'"
            :tooltip="t('开=本策略的抽帧任务「复用取图」，不拉流，直接复用库内已抓的图；关=「取流抽帧」，正常拉流取图')"
          />
          <!-- 复用时间是「本策略产出的图还能被别人复用多久」的供给时效，与上面的开关相互独立，始终可填 -->
          <AFormInput
            label="复用时间（小时）"
            v-model.number="form.reuseWindowHours"
            type="number"
            prop="reuseWindowHours"
            :min="0"
            :max="168"
            span="auto"
            :tooltip="t('本策略产出的图在多少小时内可被「是否复用=开」的任务复用；0 表示我的图不被复用。它不影响本次任务是否复用别人')"
          >
            <template #append>{{ t('小时') }}</template>
          </AFormInput>
          <el-col :span="24">
            <div class="form-help text-xs text-gray-400">
              {{
                t(
                  '连续失败达到暂停阈值后该通道自动暂停。是否复用只决定任务类型（开=复用取图、关=取流抽帧），可复用哪张图由数据采集端自行判断；复用时间只表示本策略产出的图可被别人复用多久，与开关独立：开关关但复用时间大于 0 时，本策略产出的图仍可被复用'
                )
              }}
            </div>
          </el-col>

          <AFormInput label="备注" v-model="form.remark" type="textarea" prop="remark" :maxlength="500" span="auto" />
        </el-row>
      </el-form>
    </AModal>

    <!-- 抽帧详情：一级任务列表、二级帧内容 -->
    <StrategyDrillDown v-model="drillDownVisible" :strategy-id="drillDownStrategy.id" :strategy-name="drillDownStrategy.name" />
  </div>
</template>

<script setup lang="ts" name="FrameStrategy">
import {
  pageStrategies,
  getStrategy,
  addStrategy,
  updateStrategy,
  deleteStrategy,
  changeStrategyStatus,
  listAlgoReferences,
  manualGrabStrategy
} from '@/api/business/framestrategy/strategy/strategyApi'
import type { FrameStrategyQuery, FrameStrategyBo, FrameStrategyVo } from '@/api/business/framestrategy/strategy/strategyTypes'
import { frameStrategyStatusOptions, frameStreamTypeOptions } from '@/api/business/framestrategy/strategy/strategyTypes'
import { listDeviceGroups } from '@/api/business/device/deviceGroupApi'
import { listAlgoOptions } from '@/api/business/algorithmgateway/algo/algoApi'
import { pageAlarmRules } from '@/api/business/work-order/alarmRule/alarmRuleApi'
import StrategyDrillDown from './strategyDrillDown.vue'
import { toValidate } from '@/utils/to'
import { showMsgSuccess, showMsgError, showMsgWarning, showConfirm, showPrompt, showAlertError } from '@/utils/modal'

const { t } = useI18n()

/**
 * 表格列定义
 * <p>
 * TableToolbar 的列筛选与「重置列」要能拿到列清单，所以这里和下方 el-table-column 保持同名同序；
 * 只是工具栏用，不参与表格渲染。
 */
const detailFields = computed<FieldConfig[]>(() => [
  { prop: 'strategyName', label: t('策略名称') },
  { prop: 'groupNames', label: t('覆盖分组'), formatter: (row: any) => joinList(row.groupNames) },
  { prop: 'algoNames', label: t('识别算法'), formatter: (row: any) => joinList(row.algoNames) },
  { prop: 'ruleNames', label: t('绑定告警规则'), formatter: (row: any) => joinList(row.ruleNames) },
  {
    prop: 'intervalSeconds',
    label: t('抽帧间隔（秒）'),
    formatter: (row: any) => (row.intervalSeconds != null ? row.intervalSeconds + t('秒') : '')
  },
  { prop: 'grabCount', label: t('每次张数（张）') },
  { prop: 'timeStart', label: t('生效开始时刻') },
  { prop: 'imageWidth', label: t('图片规格（像素）'), formatter: (row: any) => `${row.imageWidth ?? ''}×${row.imageHeight ?? ''}` },
  { prop: 'reuseEnabled', label: t('是否复用'), formatter: (row: any) => (row.reuseEnabled === '1' ? t('复用') : t('不复用')) },
  {
    prop: 'reuseWindowHours',
    label: t('复用时间'),
    // 1222：这里表示「本策略产出的图可被别人复用多久」，0 = 我的图不被复用（不代表本策略任务不复用）
    formatter: (row: any) => ((row.reuseWindowHours ?? 0) > 0 ? `${row.reuseWindowHours}${t('小时')}` : t('不被复用'))
  },
  { prop: 'statusName', label: t('状态') }
])

/** 把字符串数组拼成顿号分隔的展示串（列定义与表格共用） */
function joinList(value: unknown): string {
  if (Array.isArray(value)) {
    return value.length > 0 ? value.join('、') : ''
  }
  return value == null ? '' : String(value)
}

// 表格高度、查询表单引用、搜索栏显隐
const { tableHeight, queryFormRef, showSearch } = useTableHeight()

/** 列表数据（已剔除全局策略行，全局策略只在顶部卡片展示） */
const strategyRows = ref<FrameStrategyVo[]>([])
/** 分页总数 */
const total = ref(0)
/** 列表加载状态 */
const isLoading = ref(true)
/** 弹窗确认按钮加载状态 */
const buttonLoading = ref(false)
/** 全量策略（用于聚合「覆盖分组/未配置分组」统计，不分页） */
const allStrategyRows = ref<FrameStrategyVo[]>([])
/** 设备分组选项 */
const groupList = ref<Array<{ id: string | number; groupName: string }>>([])
/** 识别算法选项（value 即算法ID，存储与查询一律用ID） */
const algoOptions = ref<Array<{ label: string; value: string | number }>>([])
/** 当前已选算法下的告警规则选项 */
const allRuleOptions = ref<Array<{ id: string | number; ruleName: string; algoId?: string | number }>>([])

/** 查询条件 */
const queryParams = ref<FrameStrategyQuery>({
  pageNum: 1,
  pageSize: 10,
  strategyName: '',
  groupName: '',
  algoId: '',
  status: '',
  searchValue: ''
})

/** 抽帧详情弹窗 */
const drillDownVisible = ref(false)
/** 抽帧详情目标策略 */
const drillDownStrategy = ref<{ id: number | string; name: string }>({ id: '', name: '' })
/** 打开策略抽帧详情 */
const handleDrillDown = (row: FrameStrategyVo) => {
  drillDownStrategy.value = { id: row.id, name: row.strategyName }
  drillDownVisible.value = true
}

/** 弹窗状态 */
const dialog = ref<{ visible: boolean; title: string }>({
  visible: false,
  title: ''
})

/** 表单引用 */
const formRef = ref()

/** 表单默认值：只包含后端 FrameStrategyBo 允许的字段 */
const defaultForm = (): FrameStrategyBo => ({
  id: undefined,
  strategyName: '',
  groupIds: [],
  algoIds: '',
  ruleIds: '',
  streamType: 'flv',
  intervalSeconds: 30,
  grabCount: 3,
  timeStart: '',
  imageWidth: 1280,
  imageHeight: 720,
  imageQuality: 85,
  imageKeepDays: 7,
  connectTimeout: 10000,
  readTimeout: 15000,
  // 算法建连超时（秒）：与后端 b_frame_strategy.ai_connect_timeout_seconds 的建表默认值一致
  aiConnectTimeoutSeconds: 5,
  retryCount: 2,
  retryBackoffSeconds: 5,
  aiMinIntervalSeconds: 10,
  aiConcurrency: 4,
  backoffThreshold: 3,
  backoffSeconds: 60,
  pauseAfterFail: 10,
  // 是否复用：1 开（复用取图）/ 0 关（取流抽帧）。1222 起是有效开关，直接落 reuse_enabled 列
  reuseEnabled: '0',
  reuseWindowHours: 0,
  remark: ''
})

/** 表单数据 */
const form = reactive<FrameStrategyBo>(defaultForm())

/** 已选识别算法（多选数组，值为算法ID，提交时拼成逗号串） */
const algoValues = ref<string[]>([])
/** 已选告警规则（多选数组，提交时拼成逗号串） */
const ruleValues = ref<string[]>([])
/** 表单校验规则 */
const rules = {
  strategyName: [
    { required: true, message: t('请输入策略名称'), trigger: 'blur' },
    { max: 64, message: t('策略名称不能超过 64 个字符'), trigger: 'blur' }
  ],
  intervalSeconds: [{ required: true, message: t('请输入抽帧间隔'), trigger: 'blur' }],
  grabCount: [{ required: true, message: t('请输入每次抽帧张数'), trigger: 'blur' }],
  streamType: [{ required: true, message: t('请选择拉流协议'), trigger: 'change' }],
  timeStart: [{ pattern: /^([01]\d|2[0-3]):[0-5]\d$/, message: t('时间格式为 HH:mm，例如 08:00'), trigger: 'change' }]
}

/** 是否为全局策略行 */
const isGlobalRow = (row: FrameStrategyVo): boolean => Number(row.isGlobal) === 1

/** 逗号串转数组 */
const splitCsv = (value?: string | string[]): string[] => {
  if (!value) return []
  if (Array.isArray(value)) return value.filter(Boolean).map(String)
  return value
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)
}

/** 覆盖分组名称集合 */
const groupListOf = (row: FrameStrategyVo): string[] => splitCsv(row.groupNames)

/** 覆盖分组摘要：超过 3 个折叠成「A、B、C 等N个」 */
const groupSummary = (row: FrameStrategyVo): string => {
  const names = groupListOf(row)
  if (names.length <= 3) return names.join('、')
  return `${names.slice(0, 3).join('、')} 等${names.length}个`
}

/** 识别算法名称集合 */
const algoListOf = (row: FrameStrategyVo): string[] => (row.algoNames && row.algoNames.length ? row.algoNames.filter(Boolean) : splitCsv(row.algoIds))

/** 识别算法摘要 */
const algoSummary = (row: FrameStrategyVo): string => {
  const names = algoListOf(row)
  if (names.length <= 2) return names.join('、')
  return `${names.slice(0, 2).join('、')} 等${names.length}个`
}

/** 告警规则名称集合 */
const ruleNameListOf = (row: FrameStrategyVo): string[] => (row.ruleNames && row.ruleNames.length ? row.ruleNames.filter(Boolean) : [])

/** 告警规则摘要 */
const ruleSummary = (row: FrameStrategyVo): string => {
  const names = ruleNameListOf(row)
  if (names.length <= 2) return names.join('、')
  return `${names.slice(0, 2).join('、')} 等${names.length}个`
}

/** 图片规格文案 */
const imageSpecText = (row: FrameStrategyVo): string => {
  const width = row.imageWidth ? String(row.imageWidth) : t('原始')
  const height = row.imageHeight ? String(row.imageHeight) : t('原始')
  return `${width} × ${height}（${row.imageQuality ?? '-'}%）`
}

/** 工具条右侧统计：共 N 条策略（覆盖 M 个分组 / K 个分组未配置），全部由列表数据聚合 */
const statsText = computed(() => {
  const rows = allStrategyRows.value.filter((row) => !isGlobalRow(row))
  const coveredIds = new Set<string>()
  rows.forEach((row) => {
    ;(row.groupIds || []).forEach((id) => coveredIds.add(String(id)))
  })
  const existingIds = groupList.value.map((group) => String(group.id))
  const covered = existingIds.filter((id) => coveredIds.has(id)).length
  const uncovered = Math.max(existingIds.length - covered, 0)
  return `共 ${rows.length} 条策略（覆盖 ${covered} 个分组 / ${uncovered} 个分组未配置）`
})

/** 分组下拉选项 */
const groupOptions = computed(() => groupList.value.map((group) => ({ label: group.groupName, value: String(group.id) })))

/** 查询栏的设备分组选项（按名称过滤，值用分组名称对齐后端 groupName 查询字段） */
const groupFilterOptions = computed(() => groupList.value.map((group) => ({ label: group.groupName, value: group.groupName })))

/** 告警规则下拉选项：随已选算法过滤 */
const ruleOptions = computed(() => {
  if (!algoValues.value.length) return []
  return allRuleOptions.value
    .filter((rule) => !rule.algoId || algoValues.value.some((algoId) => String(algoId) === String(rule.algoId)))
    .map((rule) => ({ label: rule.ruleName, value: String(rule.id) }))
})

/** 识别调用量提示：本轮将产生 N 次识别调用（X 张 × Y 算法） */
const callCountText = computed(() => {
  const shots = Number(form.grabCount || 0)
  const algoCount = algoValues.value.length
  return `本轮将产生 ${shots * algoCount} 次识别调用（${shots} 张 × ${algoCount} 算法）`
})

/** 加载设备分组 */
const loadGroups = async () => {
  const [err, data] = await listDeviceGroups()
  if (!err && data) {
    groupList.value = data.map((group) => ({ id: group.id, groupName: group.groupName }))
  }
}

/** 加载识别算法 */
const loadAlgos = async () => {
  const [err, data] = await listAlgoOptions()
  if (!err && data) {
    algoOptions.value = data.map((item) => ({ label: item.label, value: item.value }))
  }
}

/** 加载全量策略（用于统计） */
const loadAllStrategies = async () => {
  const [err, data] = await pageStrategies({ pageNum: 1, pageSize: 500 })
  if (!err && data) {
    allStrategyRows.value = (data.records || []).filter((row) => !isGlobalRow(row))
  }
}

/** 查询列表 */
const getList = async () => {
  isLoading.value = true
  const [err, data] = await pageStrategies(queryParams.value)
  if (!err && data) {
    strategyRows.value = (data.records || []).filter((row) => !isGlobalRow(row))
    total.value = data.total || 0
  }
  isLoading.value = false
}

/** 刷新页面全部数据 */
const reloadAll = async () => {
  await Promise.all([getList(), loadAllStrategies()])
}

/** 搜索：重置到第一页 */
const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置查询 */
const resetQuery = () => {
  queryParams.value.strategyName = ''
  queryParams.value.groupName = ''
  queryParams.value.algoId = ''
  queryParams.value.status = ''
  queryParams.value.searchValue = ''
  queryFormRef.value?.resetFields()
  handleQuery()
}

/** 重置表单 */
const resetForm = () => {
  formRef.value?.resetFields()
  Object.assign(form, defaultForm())
  form.groupIds = []
  algoValues.value = []
  ruleValues.value = []
  allRuleOptions.value = []
}

/** 按算法加载告警规则（规则列表跟着算法走，按算法ID查询） */
const loadRules = async (algoIds: string[]) => {
  if (!algoIds.length) {
    allRuleOptions.value = []
    ruleValues.value = []
    return
  }
  const merged: Array<{ id: string | number; ruleName: string; algoId?: string | number }> = []
  for (const algoId of algoIds) {
    const [err, data] = await pageAlarmRules({ algoId, pageNum: 1, pageSize: 200 })
    if (!err && data?.records) {
      data.records.forEach((rule) => {
        merged.push({ id: rule.id, ruleName: rule.ruleName, algoId: rule.algoId })
      })
    }
  }
  allRuleOptions.value = merged
  // 已选且仍属于当前算法范围的规则保留，其余剔除
  ruleValues.value = ruleValues.value.filter((id) => merged.some((rule) => String(rule.id) === String(id)))
}

/** 切换算法：过滤规则列表，已选且仍匹配的保留 */
const handleAlgoChange = async () => {
  await loadRules(algoValues.value)
  // 顺带提示算法被其他策略引用的情况，便于判断影响面
  if (algoValues.value.length === 1) {
    const [err, data] = await listAlgoReferences(algoValues.value[0])
    if (!err && data && (data.strategyCount ?? 0) > 1) {
      showMsgWarning(`算法「${data.algoName || algoValues.value[0]}」已被 ${data.strategyCount} 条策略引用：${(data.strategyNames || []).join('、')}`)
    }
  }
}

/** 新增 */
const handleAdd = () => {
  resetForm()
  dialog.value.title = t('新增抽帧策略')
  dialog.value.visible = true
}

/** 详情转表单（只取 BO 允许的字段） */
const toFormBo = (vo: FrameStrategyVo): FrameStrategyBo => ({
  id: vo.id,
  strategyName: vo.strategyName,
  groupIds: vo.groupIds ? [...vo.groupIds] : [],
  algoIds: vo.algoIds || '',
  ruleIds: vo.ruleIds || '',
  streamType: vo.streamType || 'flv',
  intervalSeconds: vo.intervalSeconds ?? 30,
  grabCount: vo.grabCount ?? 3,
  timeStart: vo.timeStart || '',
  imageWidth: vo.imageWidth ?? 1280,
  imageHeight: vo.imageHeight ?? 720,
  imageQuality: vo.imageQuality ?? 85,
  imageKeepDays: vo.imageKeepDays ?? 7,
  connectTimeout: vo.connectTimeout ?? 10000,
  readTimeout: vo.readTimeout ?? 15000,
  aiConnectTimeoutSeconds: vo.aiConnectTimeoutSeconds ?? 5,
  retryCount: vo.retryCount ?? 2,
  retryBackoffSeconds: vo.retryBackoffSeconds ?? 5,
  aiMinIntervalSeconds: vo.aiMinIntervalSeconds ?? 10,
  aiConcurrency: vo.aiConcurrency ?? 4,
  backoffThreshold: vo.backoffThreshold ?? 3,
  backoffSeconds: vo.backoffSeconds ?? 60,
  pauseAfterFail: vo.pauseAfterFail ?? 10,
  reuseEnabled: vo.reuseEnabled ?? '0',
  reuseWindowHours: vo.reuseWindowHours ?? 0,
  remark: vo.remark || ''
})

/** 修改 */
const handleUpdate = async (row: FrameStrategyVo) => {
  resetForm()
  const [err, data] = await getStrategy(row.id)
  if (err || !data) return
  dialog.value.title = t('修改抽帧策略')
  Object.assign(form, toFormBo(data))
  algoValues.value = splitCsv(data.algoIds)
  await loadRules(algoValues.value)
  ruleValues.value = splitCsv(data.ruleIds)
  dialog.value.visible = true
}

/** 提交表单 */
const submitForm = async () => {
  const [validateErr] = await toValidate(formRef)
  if (validateErr) return
  if (!algoValues.value.length) {
    showMsgWarning(t('请至少选择一个识别算法'))
    return
  }
  if (form.timeStart && !/^([01]\d|2[0-3]):[0-5]\d$/.test(form.timeStart)) {
    showMsgError(t('生效开始时刻格式为 HH:mm，例如 08:00'))
    return
  }

  // 算法ID串与规则ID串以逗号提交，状态变更只走专用接口。
  // 1222：是否复用与复用时间各管一件事，不再互相归一——开关决定任务类型，时间只表示本策略产出的图可被复用多久
  const payload: FrameStrategyBo = {
    ...form,
    reuseEnabled: form.reuseEnabled === '1' ? '1' : '0',
    reuseWindowHours: Math.max(0, Math.min(168, form.reuseWindowHours ?? 0)),
    algoIds: algoValues.value.join(','),
    ruleIds: ruleValues.value.join(','),
    status: undefined
  }

  buttonLoading.value = true
  const [err] = payload.id ? await updateStrategy(payload) : await addStrategy(payload)
  buttonLoading.value = false
  if (err) return
  showMsgSuccess(payload.id ? t('修改成功') : t('新增成功'))
  dialog.value.visible = false
  await reloadAll()
}

/** 取消弹窗 */
const cancel = () => {
  dialog.value.visible = false
  resetForm()
}

/** 按策略手动抽帧：确认后按当前配置为覆盖设备各生成一条抽帧任务并投递采集端 */
const handleManualGrab = async (row: FrameStrategyVo) => {
  const [confirmErr] = await showConfirm(`确定按策略「${row.strategyName}」立即抽帧一次吗？将按当前配置为覆盖设备各生成一条抽帧任务`)
  if (confirmErr) return
  const [err, data] = await manualGrabStrategy(row.id)
  if (err || !data) return
  const failText = (data.failCount ?? 0) > 0 ? `，失败 ${data.failCount} 条${data.failSummary ? `（${data.failSummary}）` : ''}` : ''
  const counts = `生成 ${data.generatedCount ?? 0} 条任务，投递 ${data.deliveredCount ?? 0} 条${failText}`
  if ((data.failCount ?? 0) > 0 || data.message) {
    showMsgWarning(data.message ? `${data.message}（${counts}）` : counts)
  } else {
    showMsgSuccess(counts)
  }
}

/** 启用/停用：停用必须填原因（不少于 5 个字） */
const handleStatusChange = async (row: FrameStrategyVo) => {
  if (row.status === '1') {
    const [err, data] = await showPrompt({
      message: `停用后策略「${row.strategyName}」将不再产生抽帧任务，请填写停用原因（不少于 5 个字）`,
      title: t('停用策略'),
      inputPlaceholder: t('请输入停用原因'),
      inputValidator: (value: string) => (value && value.trim().length >= 5 ? true : '停用原因不少于 5 个字')
    })
    if (err) return
    const reason = String((data as unknown as { value?: string } | null)?.value ?? '').trim()
    if (reason.length < 5) {
      showMsgError(t('停用原因不少于 5 个字'))
      return
    }
    const [statusErr] = await changeStrategyStatus(row.id, 2, reason)
    if (statusErr) return
    showMsgSuccess(t('策略已停用'))
  } else {
    const [confirmErr] = await showConfirm(`确定启用策略「${row.strategyName}」吗？启用后将立即参与设备抢锁`, t('启用策略'))
    if (confirmErr) return
    const [statusErr] = await changeStrategyStatus(row.id, 1)
    if (statusErr) return
    showMsgSuccess(t('策略已启用'))
  }
  await reloadAll()
}

/** 删除：被引用时直接展示后端返回的拦截原因 */
const handleDelete = async (row: FrameStrategyVo) => {
  const [confirmErr] = await showConfirm(`确定删除策略「${row.strategyName}」吗？删除后不可恢复`, t('删除策略'))
  if (confirmErr) return
  const [err] = await deleteStrategy(row.id)
  if (err) {
    // 后端会说明被哪些设备通道/任务引用，这里不自行编造文案
    await showAlertError(err.message || t('删除失败'), t('无法删除该策略'))
    return
  }
  showMsgSuccess(t('删除成功'))
  await reloadAll()
}

/** 初始化 */
onMounted(async () => {
  await Promise.all([loadGroups(), loadAlgos()])
  await reloadAll()
})

/** 页签缓存唤醒时刷新 */
onActivated(() => {
  if (isLoading.value) return
  reloadAll()
})
</script>

<style scoped lang="scss">
.strategy-stats {
  display: flex;
  align-items: center;
  font-size: 0.8125rem;
  color: var(--el-text-color-regular);
}

.unbound-text {
  font-weight: 700;
  color: var(--el-color-danger);
}

.cell-text {
  cursor: default;
}

.form-help {
  margin-bottom: 0.5rem;
  line-height: 1.4;
}

.call-count {
  margin: 0.25rem 0 0.5rem;
  font-size: 0.8125rem;
  font-weight: 600;
  color: var(--el-color-primary);
}

.call-count-warn {
  font-weight: 400;
  color: var(--el-color-warning);
}
</style>

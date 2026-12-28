<!-- 节点过载保护（策略不再自带生效范围：由节点登记时选定一条策略） -->
<template>
  <div>
    <!-- 1207 R3：内置兜底策略已下线，未绑定策略的节点不再做过载判定，页面上说清楚 -->
    <el-alert
      type="warning"
      :closable="false"
      show-icon
      class="mb-2"
      :title="t('未绑定过载保护策略的节点不做 CPU / 内存过载判定；被节点绑定的策略不允许停用或删除，请先在那些节点上改绑。')"
    />
    <ASearchForm ref="queryFormRef" v-model="queryParams" :visible="showSearch">
      <AFormInput label="策略名称" prop="policyName" v-model="queryParams.policyName" @input="handleQuery"></AFormInput>
      <AFormSelect label="状态" v-model="queryParams.status" prop="status" :options="sys_enable_status" clearable @change="handleQuery"></AFormSelect>
    </ASearchForm>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb-2">
          <el-col :span="1.5">
            <el-button v-permi="['node:guard:add']" type="primary" plain icon="Plus" @click="openAdd">{{ t('新增策略') }}</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button type="warning" plain icon="Pointer" @click="handleTriggerJudge">{{ t('立即判定一次') }}</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button type="primary" plain icon="Refresh" @click="getList">{{ t('刷新') }}</el-button>
          </el-col>
          <TableToolbar
            v-model:showSearch="showSearch"
            @reset-query="resetQuery"
            @query-table="getList"
            :table-columns="detailFields"
            :table-data="policyList"
          ></TableToolbar>
        </el-row>
      </template>

      <el-table v-loading="isLoading" :data="policyList" :height="tableHeight" stripe>
        <el-table-column :label="t('策略名称')" prop="policyName" align="center" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('关联节点')" prop="boundNodeNames" align="center" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <el-tag v-if="!row.boundNodeNames" type="info" size="small">{{ t('未绑定') }}</el-tag>
            <span v-else>{{ row.boundNodeNames }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('CPU（告警 / 熔断 / 恢复）')" align="center" width="200">
          <template #default="{ row }">{{ row.cpuWarn }} / {{ row.cpuFuse }} / {{ row.cpuRecover }}</template>
        </el-table-column>
        <el-table-column :label="t('内存（告警 / 熔断 / 恢复）')" align="center" width="200">
          <template #default="{ row }">{{ row.memWarn }} / {{ row.memFuse }} / {{ row.memRecover }}</template>
        </el-table-column>
        <el-table-column :label="t('连续次数')" prop="continuousCount" align="center" width="100" />
        <el-table-column :label="t('命中节点')" align="center" width="110">
          <template #default="{ row }">
            <span :class="row.hasFusingNode ? 'text-red-600 font-bold' : ''">{{ row.hitNodeCount ?? 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('状态')" prop="status" align="center" width="100">
          <template #default="{ row }">
            <DictTag :options="sys_enable_status" :value="row.status" />
          </template>
        </el-table-column>
        <el-table-column :label="t('操作')" align="center" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-permi="['node:guard:update']" link type="primary" icon="Edit" @click="openEdit(row)">{{ t('修改') }}</el-button>
            <el-button
              v-permi="['node:guard:update']"
              link
              type="primary"
              :icon="row.status === '1' ? 'VideoPause' : 'VideoPlay'"
              @click="handleChangeStatus(row)"
            >
              {{ row.status === '1' ? t('停用') : t('启用') }}
            </el-button>
            <el-button v-permi="['node:guard:delete']" link type="danger" icon="Delete" @click="handleDelete(row)">{{ t('删除') }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <AModal v-model="dialog.visible" :title="dialog.title" :loading="buttonLoading" @confirm="submitForm" @cancel="cancel">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        class="mb-2"
        :title="t('熔断要连续命中才生效，避免一次抖动就停任务；恢复要求 CPU 与内存同时低于各自的恢复阈值')"
      />
      <el-form ref="formRef" :model="form" :rules="rules" label-width="140px">
        <AFormInput v-model="form.policyName" label="策略名称" prop="policyName" span="24" />

        <el-divider content-position="left">{{ t('阈值') }}</el-divider>
        <el-row :gutter="10">
          <AFormInput v-model="(form.cpuWarn as any)" label="CPU 告警(%)" prop="cpuWarn" span="auto" />
          <AFormInput v-model="(form.cpuFuse as any)" label="CPU 熔断(%)" prop="cpuFuse" span="auto" />
          <AFormInput v-model="(form.cpuRecover as any)" label="CPU 恢复(%)" prop="cpuRecover" span="auto" />
        </el-row>
        <el-row :gutter="10">
          <AFormInput v-model="(form.memWarn as any)" label="内存 告警(%)" prop="memWarn" span="auto" />
          <AFormInput v-model="(form.memFuse as any)" label="内存 熔断(%)" prop="memFuse" span="auto" />
          <AFormInput v-model="(form.memRecover as any)" label="内存 恢复(%)" prop="memRecover" span="auto" />
        </el-row>

        <el-divider content-position="left">{{ t('动作') }}</el-divider>
        <el-row :gutter="10">
          <AFormInput v-model="(form.continuousCount as any)" label="连续次数" prop="continuousCount" span="auto" />
          <AFormSelect v-model="form.status" label="状态" prop="status" :options="sys_enable_status" span="auto" />
        </el-row>
        <AFormInput v-model="form.remark" label="备注" prop="remark" type="textarea" span="24" :rows="2" />
      </el-form>
    </AModal>
  </div>
</template>

<script setup name="NodeGuard" lang="ts">
  import {
    addNodeGuardPolicy,
    changeNodeGuardStatus,
    deleteNodeGuardPolicies,
    pageNodeGuardPolicies,
    triggerNodeGuardJudge,
    updateNodeGuardPolicy
  } from '@/api/business/nodemanage/node/nodeApi'
  import type { NodeGuardPolicyBo, NodeGuardPolicyVo, NodeGuardQuery } from '@/api/business/nodemanage/node/nodeTypes'
  import { useTableHeight } from '@/composables/useTableHeight'
  import { toValidate } from '@/utils/to'
  import { showConfirm, showMsgError, showMsgSuccess } from '@/utils/modal'

  const { t } = useI18n()
  const { tableHeight, queryFormRef, showSearch } = useTableHeight()
  const { sys_enable_status } = useDict('sys_enable_status')

  const isLoading = ref(true)
  const buttonLoading = ref(false)
  const policyList = ref<NodeGuardPolicyVo[]>([])
  const total = ref(0)
  const formRef = ref()

  const queryParams = ref<NodeGuardQuery>({
    pageNum: 1,
    pageSize: 10,
    policyName: undefined,
    status: undefined
  })

  const detailFields = computed<FieldConfig[]>(() => [
    { label: t('策略名称'), prop: 'policyName' },
    { label: t('关联节点'), prop: 'boundNodeNames' },
    { label: t('连续次数'), prop: 'continuousCount' },
    { label: t('命中节点'), prop: 'hitNodeCount' },
    { label: t('状态'), prop: 'status' }
  ])

  const dialog = reactive<DialogState>({ visible: false, title: '' })
  const form = reactive<NodeGuardPolicyBo>({ policyName: '' })

  const rules = computed<ElFormRules>(() => ({
    policyName: [{ required: true, message: t('策略名称不能为空'), trigger: 'blur' }]
  }))

  const getList = async () => {
    isLoading.value = true
    const [err, data] = await pageNodeGuardPolicies(queryParams.value)
    if (!err && data) {
      policyList.value = data.records ?? []
      total.value = data.total ?? 0
    }
    isLoading.value = false
  }

  const handleQuery = () => {
    queryParams.value.pageNum = 1
    getList()
  }

  const resetQuery = () => {
    queryFormRef.value?.resetFields()
    queryParams.value.policyName = undefined
    queryParams.value.status = undefined
    handleQuery()
  }

  const resetForm = () => {
    Object.keys(form).forEach((k) => delete (form as any)[k])
    formRef.value?.resetFields()
  }

  const openAdd = () => {
    resetForm()
    form.policyName = ''
    form.cpuWarn = 80
    form.cpuFuse = 90
    form.cpuRecover = 60
    form.memWarn = 80
    form.memFuse = 90
    form.memRecover = 60
    form.continuousCount = 3
    form.status = '1'
    dialog.title = t('新增策略')
    dialog.visible = true
  }

  const openEdit = (row: NodeGuardPolicyVo) => {
    resetForm()
    Object.assign(form, row)
    dialog.title = t('修改策略')
    dialog.visible = true
  }

  const submitForm = async () => {
    const [validateErr] = await toValidate(formRef)
    if (validateErr) return
    // 阈值关系在后端也会校验，这里先拦一次减少往返
    if ((form.cpuFuse ?? 0) <= (form.cpuWarn ?? 0) || (form.memFuse ?? 0) <= (form.memWarn ?? 0)) {
      showMsgError(t('熔断阈值必须大于告警阈值'))
      return
    }
    if ((form.cpuRecover ?? 0) >= (form.cpuWarn ?? 0) || (form.memRecover ?? 0) >= (form.memWarn ?? 0)) {
      showMsgError(t('恢复阈值必须小于告警阈值'))
      return
    }
    const payload: NodeGuardPolicyBo = { ...form }
    buttonLoading.value = true
    const [err] = payload.id ? await updateNodeGuardPolicy(payload) : await addNodeGuardPolicy(payload)
    buttonLoading.value = false
    if (err) return
    showMsgSuccess(payload.id ? t('修改成功') : t('新增成功'))
    dialog.visible = false
    getList()
  }

  const cancel = () => {
    dialog.visible = false
    resetForm()
  }

  const handleChangeStatus = async (row: NodeGuardPolicyVo) => {
    const next = row.status === '1' ? '0' : '1'
    // 1207 R2：停用前必须确认没有节点仍绑着它，后端也会拦，这里提前说清楚影响面
    const [confirmErr] = await showConfirm(
      next === '0'
        ? t('停用后绑定该策略的节点将不再做 CPU / 内存过载判定；若仍有节点绑定，系统会拒绝停用。确定停用吗？')
        : t('确定启用该策略吗？')
    )
    if (confirmErr) return
    const [err] = await changeNodeGuardStatus(row.id as number, next)
    if (err) return
    showMsgSuccess(t('操作成功'))
    getList()
  }

  const handleDelete = async (row: NodeGuardPolicyVo) => {
    // 1207 R2：被节点绑定的策略不允许删除，提示语里说明要先改绑
    const [confirmErr] = await showConfirm(
      t('确定删除策略「') + row.policyName + t('」吗？若仍有节点绑定该策略，系统会拒绝删除，请先在那些节点上改绑其它策略。')
    )
    if (confirmErr) return
    const [err] = await deleteNodeGuardPolicies(row.id as number)
    if (err) return
    showMsgSuccess(t('删除成功'))
    getList()
  }

  const handleTriggerJudge = async () => {
    const [err, data] = await triggerNodeGuardJudge()
    if (err) return
    showMsgSuccess(t('已判定') + ` ${data ?? 0} ` + t('个节点'))
    getList()
  }

  onMounted(() => {
    getList()
  })
</script>

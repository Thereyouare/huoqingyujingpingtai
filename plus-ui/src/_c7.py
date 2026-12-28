import io, re
def rd(p): return io.open(p, encoding="utf-8").read()
def wr(p, t):
    io.open(p, "w", encoding="utf-8", newline="\n").write(t)
    print("W %-60s %d" % (p, len(t)))
def sub(t, old, new, tag, cnt=1):
    assert old in t, tag + " NOT FOUND"
    assert t.count(old) == cnt, "%s COUNT=%d" % (tag, t.count(old))
    return t.replace(old, new)
def drop_ts_field(t, name, tag):
    pat = re.compile(r"(?:^[ \t]*/\*\*[^\n]*\*/\n)?^[ \t]*" + name + r"\??: [^\n]*\n", re.M)
    n = len(pat.findall(t))
    assert n >= 1, tag + " NOT FOUND"
    return pat.sub("", t)

# ---------------- ticketList.vue ----------------
p = r"views\business\work-order\ticketList\ticketList.vue"
t = rd(p)
t = sub(t, "<!-- 统计卡片：状态数量与超时未完成，点击按状态筛选 -->", "<!-- 统计卡片：状态数量，点击按状态筛选 -->", "TL.comment")
t = sub(t, """      <AFormSelect label="是否超时" v-model="queryParams.closeOverdue" prop="closeOverdue" :options="sys_boolean_flag" @change="handleQuery"></AFormSelect>
""", "", "TL.filter")
t = sub(t, """        <!-- 超时标记：接单超时 / 办结超时各一格，命中即红 -->
        <el-table-column :label="t('overdue', '是否超时')" align="center" width="130">
          <template #default="{ row }">
            <el-tag v-if="row.acceptOverdue === '1'" type="warning" size="small" class="mr-1">{{ t('接单超时') }}</el-tag>
            <el-tag v-if="row.closeOverdue === '1'" type="danger" size="small">{{ t('办结超时') }}</el-tag>
            <span v-if="row.acceptOverdue !== '1' && row.closeOverdue !== '1'">—</span>
          </template>
        </el-table-column>
""", "", "TL.column")
t = sub(t, """        <el-descriptions-item :label="t('responseDeadline', '接单时限')">{{ detail.workOrder?.responseDeadline || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('closeDeadline', '办结时限')">{{ detail.workOrder?.closeDeadline || '-' }}</el-descriptions-item>
""", "", "TL.desc")
t = sub(t, """  groupId: undefined,
  closeOverdue: undefined
})""", """  groupId: undefined
})""", "TL.params")
t = sub(t, """  { prop: 'dispatchTime', label: t('dispatchTime', '派发时间'), type: 'datetime' },
  { prop: 'closeDeadline', label: t('closeDeadline', '办结时限'), type: 'datetime' }
])""", """  { prop: 'dispatchTime', label: t('dispatchTime', '派发时间'), type: 'datetime' }
])""", "TL.fields")
t = sub(t, """    { key: '3', label: t('已完成'), value: sc['3'] || 0, icon: 'CircleCheck', cls: 'text-success' },
    { key: 'timeout', label: t('超时未办结'), value: statistics.value?.timeoutCount || 0, icon: 'AlarmClock', cls: 'text-danger' }
  ]""", """    { key: '3', label: t('已完成'), value: sc['3'] || 0, icon: 'CircleCheck', cls: 'text-success' }
  ]""", "TL.cards")
t = sub(t, """/** 点击统计卡片：按状态筛选（超时卡片按「办结超时=是」筛选） */
const clickStatCard = (key: string) => {
  if (key === 'timeout') {
    queryParams.value.closeOverdue = queryParams.value.closeOverdue === '1' ? undefined : '1'
    handleQuery()
    return
  }
""", """/** 点击统计卡片：按状态筛选 */
const clickStatCard = (key: string) => {
""", "TL.click")
wr(p, t)

# ---------------- ticketTodo.vue ----------------
p = r"views\business\work-order\ticketTodo\ticketTodo.vue"
t = rd(p)
t = sub(t, """        <!-- 剩余时限：按办结时限（派发→审核通过）计算，超时整行标红 -->
        <el-table-column :label="t('remainDeadline', '剩余时限')" align="center" width="130">
          <template #default="{ row }">
            <span v-if="remainInfo(row).text" :class="remainInfo(row).cls">{{ remainInfo(row).text }}</span>
            <span v-else>—</span>
          </template>
        </el-table-column>
""", "", "TT.column")
t = sub(t, """        <el-descriptions-item :label="t('closeDeadline', '办结时限')">{{ detail.workOrder?.closeDeadline || '-' }}</el-descriptions-item>
""", "", "TT.desc")
i = t.index("/**\n * 剩余时限展示（按办结时限算；已办结的显示是否超时办结）")
j = t.index("\n}\n", t.index("const remainInfo")) + 3
t = t[:i] + t[j:]
t = sub(t, """  { prop: 'dispatchTime', label: t('dispatchTime', '派发时间'), type: 'datetime' },
  { prop: 'closeDeadline', label: t('closeDeadline', '办结时限'), type: 'datetime' }
])""", """  { prop: 'dispatchTime', label: t('dispatchTime', '派发时间'), type: 'datetime' }
])""", "TT.fields")
wr(p, t)

# ---------------- workbenchTypes.ts ----------------
p = r"api\business\workbench\workbenchTypes.ts"
t = rd(p)
t = drop_ts_field(t, "timeoutWorkOrderCount", "WB.indicator")
t = drop_ts_field(t, "reviewTimeoutCount", "WB.reviewCount")
t = drop_ts_field(t, "poolFlag", "WB.poolKeep") if False else t
for name in ["timeoutFlag", "timeoutFlag"]:
    t = drop_ts_field(t, name, "WB.timeoutFlag")
t = drop_ts_field(t, "deadline", "WB.deadline")
wr(p, t)

# ---------------- workbench index.vue ----------------
p = r"views\common\index.vue"
t = rd(p)
t = sub(t, """              <el-tag v-if="(wb?.reviewTimeoutCount ?? 0) > 0" type="danger" size="small"> 超时 {{ wb?.reviewTimeoutCount }} </el-tag>
""", "", "WBV.tag")
t = sub(t, """              :class="{ 'review-timeout': item.timeoutFlag === 1 }"
""", "", "WBV.class1", 2)
t = sub(t, """                <el-tag v-if="item.timeoutFlag === 1" type="danger" size="small" effect="dark">超时</el-tag>
""", "", "WBV.badge", 2)
t = sub(t, """/* 超时未复核/超时未完成红色高亮（FR-3.3 / FR-6.4） */
.review-timeout {
  color: var(--el-color-danger);
  background-color: var(--el-color-danger-light-9);
}
""", "", "WBV.style")
wr(p, t)

# ---------------- workOrderTypes.ts ----------------
p = r"api\business\work-order\workOrder\workOrderTypes.ts"
t = rd(p)
for name in ["responseDeadline", "acceptOverdue", "closeDeadline", "closeOverdue", "timeoutCount"]:
    t = drop_ts_field(t, name, "WOT." + name)
wr(p, t)

# ---------------- callLogApi.ts / callLogTypes.ts ----------------
p = r"api\business\algorithmgateway\callLog\callLogApi.ts"
t = rd(p)
i = t.index("/** 按保留期清理调用记录")
j = t.index("\n}\n", t.index("export const cleanCallLogs")) + 3
t = t[:i] + t[j:]
wr(p, t)

p = r"api\business\algorithmgateway\callLog\callLogTypes.ts"
t = rd(p)
t = sub(t, " * 说明：调用记录由系统写入，页面只读（不提供新增、修改），只允许按保留期清理。",
        " * 说明：调用记录由系统写入，页面只读（不提供新增、修改、删除）。", "CLT.comment")
wr(p, t)

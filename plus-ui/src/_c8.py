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
    print("  drop %-26s ×%d" % (name, n))
    return pat.sub("", t)

p = r"api\business\workbench\workbenchTypes.ts"
t = rd(p)
t = drop_ts_field(t, "timeoutWorkOrderCount", "WB.indicator")
t = drop_ts_field(t, "reviewTimeoutCount", "WB.reviewCount")
t = drop_ts_field(t, "timeoutFlag", "WB.timeoutFlag")
t = drop_ts_field(t, "deadline", "WB.deadline")
wr(p, t)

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

p = r"api\business\work-order\workOrder\workOrderTypes.ts"
t = rd(p)
for name in ["responseDeadline", "acceptOverdue", "closeDeadline", "closeOverdue", "timeoutCount"]:
    t = drop_ts_field(t, name, "WOT." + name)
wr(p, t)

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

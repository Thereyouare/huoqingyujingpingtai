# -*- coding: utf-8 -*-
"""从功能清单.xlsx 生成 HTML 功能原型图（自包含单文件）

数据全部取自 xlsx，不臆造任何功能 / 流程 / 规则。
用法：python build_prototype.py
"""
import io
import json
import os
import re
import sys
from collections import Counter, OrderedDict, defaultdict

from openpyxl import load_workbook

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")

TOOLS = os.path.dirname(os.path.abspath(__file__))
OUT_DIR = os.path.abspath(os.path.join(TOOLS, ".."))
XLSX = os.path.join(OUT_DIR, "..", "功能模块", "功能清单.xlsx")
TEMPLATE = os.path.join(TOOLS, "template.html")
OUT_HTML = os.path.join(OUT_DIR, "功能模块原型图.html")

DEP_ORDER = ["控制管理面", "数据采集面", "双侧共用", "外部系统"]
ST_ORDER = ["已具备", "部分具备", "待建设", "外部提供"]

wb = load_workbook(XLSX, data_only=True)


def cell(v):
    return "" if v is None else str(v).strip()


# ---------------- 说明表：元信息 ----------------
notes = {}
for r in wb["说明"].iter_rows(values_only=True):
    k, v = cell(r[0]), cell(r[1])
    if k and v:
        notes[k] = v

# ---------------- 功能清单主表 + 支撑机制区 ----------------
# 主表列（V4.0 起在「界面形态」之后新增需求四列）：
#   0 服务归属 | 1 一级模块 | 2 一级模块定位 | 3 二级模块 | 4 界面形态
#   5 目标描述 | 6 结果描述 | 7 需求描述 | 8 详细要求
#   9 功能说明 | 10 入口与页面要素 | 11 关键字段与取值 | 12 业务规则与校验
#   13 状态流转 | 14 关联功能 | 15 状态
ws = wb["功能清单"]
features = []
supports = []
l1_pos = {}
l1_order = []
in_support = False


def split_goal(text):
    """目标描述 → (目标, 核心约束)"""
    t = (text or "").strip()
    if "核心约束：" in t:
        g, c = t.split("核心约束：", 1)
        return g.strip().rstrip("。"), c.strip()
    return t, ""


def split_result(text):
    """结果描述 → (状态结果, 关键数据, 下游使用方)"""
    out = {"state": "", "data": "", "down": ""}
    for line in (text or "").split("\n"):
        line = line.strip()
        if line.startswith("状态结果："):
            out["state"] = line[len("状态结果："):].strip()
        elif line.startswith("产生或更新的关键数据："):
            out["data"] = line[len("产生或更新的关键数据："):].strip()
        elif line.startswith("下游使用方："):
            out["down"] = line[len("下游使用方："):].strip()
    return out["state"], out["data"], out["down"]


def split_req(text):
    """需求描述 → (入口, 操作与响应条目列表)"""
    t = (text or "").strip()
    entry, acts = t, []
    if "操作与响应：" in t:
        head, tail = t.split("操作与响应：", 1)
        head = head.strip()
        entry = head[len("入口："):].strip() if head.startswith("入口：") else head
        for line in tail.split("\n"):
            line = line.strip().lstrip("·").strip()
            if line:
                acts.append(line)
    elif t.startswith("入口："):
        entry = t[len("入口："):].strip()
    return entry, acts


def split_detail(text):
    """详细要求 → 三段式规格：字段要求 / 校验与规则 / 状态流转

    原文形如：
        【字段要求】共 7 项：
        <字段行…>
        【校验与规则】共 1 条：
        1. …
        【状态流转】启用 / 停用
    """
    t = (text or "").strip()
    sec = {"fieldHead": "", "fieldN": 0, "fieldLines": [],
           "ruleHead": "", "ruleN": 0, "ruleLines": [], "flow": ""}
    cur = None
    for raw in t.split("\n"):
        line = raw.strip()
        if not line:
            continue
        if line.startswith("【字段要求】"):
            cur = "field"
            sec["fieldHead"] = line
            m = re.search(r"共\s*(\d+)\s*项", line)
            sec["fieldN"] = int(m.group(1)) if m else 0
            continue
        if line.startswith("【校验与规则】"):
            cur = "rule"
            sec["ruleHead"] = line
            m = re.search(r"共\s*(\d+)\s*条", line)
            sec["ruleN"] = int(m.group(1)) if m else 0
            continue
        if line.startswith("【状态流转】"):
            cur = "flow"
            sec["flow"] = line[len("【状态流转】"):].strip()
            continue
        if cur == "field":
            sec["fieldLines"].append(line)
        elif cur == "rule":
            sec["ruleLines"].append(re.sub(r"^\d+[.、]\s*", "", line))
    return sec


for idx, r in enumerate(ws.iter_rows(min_row=2, values_only=True), start=2):
    dep, l1, pos, l2 = cell(r[0]), cell(r[1]), cell(r[2]), cell(r[3])
    if dep.startswith("数据采集面 · 支撑机制"):
        in_support = True
        continue
    if in_support:
        # 支撑机制区列布局：服务归属|一级模块|二级模块|支撑机制名称|界面形态|机制说明|保障的功能|业务规则要点|…|状态
        name = cell(r[3])
        if not name or name == "支撑机制名称":
            continue
        supports.append(OrderedDict(
            name=name, desc=cell(r[5]), cover=cell(r[6]), rules=cell(r[7]),
            status=cell(r[11])))
        continue
    if not dep or not l2:
        continue
    if l1 not in l1_pos:
        l1_pos[l1] = pos
        l1_order.append(OrderedDict(l1=l1, dep=dep, pos=pos))
    # 关键字段与取值：每行「字段名｜类型,可选｜默认值｜说明」
    fields = []
    for line in (cell(r[11]) or "").split("\n"):
        line = line.strip()
        if not line:
            continue
        seg = [x.strip() for x in line.split("｜")]
        while len(seg) < 4:
            seg.append("")
        fields.append([seg[0], seg[1], seg[2], seg[3]])
    related = [x.strip() for x in re.split(r"[、,，]", cell(r[14]) or "") if x.strip()]
    goal, constraint = split_goal(cell(r[5]))
    st_state, st_data, st_down = split_result(cell(r[6]))
    req_entry, req_acts = split_req(cell(r[7]))
    detail = split_detail(cell(r[8]))
    features.append(OrderedDict(
        id="f%d" % len(features), dep=dep, l1=l1, l1pos=pos, l2=l2,
        shape=cell(r[4]),
        goal=goal, constraint=constraint,
        resState=st_state, resData=st_data, resDown=st_down,
        reqEntry=req_entry, reqActs=req_acts,
        detail=detail,
        desc=cell(r[9]), entry=cell(r[10]),
        fields=fields, rules=cell(r[12]), flow=cell(r[13]),
        related=related, status=cell(r[15]),
    ))

# ---------------- 业务流程 ----------------
flows = []
cur = None
for r in wb["业务流程"].iter_rows(values_only=True):
    a = [cell(x) for x in r]
    if a[0].startswith("流程") and "·" in a[0]:
        cur = OrderedDict(title=a[0], trigger="", steps=[], branch="", end="")
        flows.append(cur)
        continue
    if cur is None:
        continue
    if a[0] == "触发条件":
        cur["trigger"] = a[1]
        continue
    if a[0] in ("分支", "终点"):
        # 注意：a[0] 是中文标签，写入时必须映射到英文键，否则内容落到无效键上
        cur["branch" if a[0] == "分支" else "end"] = a[2] or a[1]
        continue
    if a[0] == "序":
        continue
    if not a[0].isdigit():
        continue
    cur["steps"].append(OrderedDict(
        no=a[0], func=a[2], action=a[3], output=a[4], exception=a[5]))

# ---------------- 实体关系与绑定（原型设计的依据） ----------------
# 一~六区：编号|关系名称|关系形态|绑定链路|中间实体|基数|绑定键|建立方式|解除与冲突规则|影响的功能|状态
# 七区：编号|关系名称|关系形态|界面体现（原型上怎么体现这条绑定）
bindings = []
bmap = {}
section = ""
for r in wb["实体关系与绑定"].iter_rows(min_row=1, values_only=True):
    a = [cell(x) for x in r]
    if not a[0]:
        continue
    if a[0].startswith("R-"):
        no = a[0]
        if section.startswith("七"):
            b = bmap.get(no)
            if b is not None:
                b["ui"] = a[3] if len(a) > 3 else ""
            continue
        if len(a) < 11:
            continue
        b = OrderedDict(no=no, name=a[1], form=a[2], chain=a[3], mid=a[4],
                        card=a[5], key=a[6], how=a[7], rule=a[8], impact=a[9],
                        status=a[10], ui="", section=section)
        bindings.append(b)
        bmap[no] = b
        continue
    if a[0].startswith(("一、", "二、", "三、", "四、", "五、", "六、", "七、")):
        section = a[0]
        continue

# ---------------- 规则总览 ----------------
rules = []
for r in wb["规则总览"].iter_rows(min_row=5, values_only=True):
    if not cell(r[0]).isdigit():
        continue
    rules.append(OrderedDict(no=int(cell(r[0])), name=cell(r[1]), content=cell(r[2]),
                              loc=cell(r[3]), dep=cell(r[4])))

# ---------------- 统计（独立重算，与工作簿公式口径一致） ----------------
st_stat = Counter(f["status"] for f in features)
l1_detail = defaultdict(Counter)
l1_total = Counter()
l1_dep = {}
for f in features:
    l1_detail[f["l1"]][f["status"]] += 1
    l1_total[f["l1"]] += 1
    l1_dep[f["l1"]] = f["dep"]
dep_module_stat = {}
for g in l1_order:
    dep_module_stat[g["dep"]] = dep_module_stat.get(g["dep"], 0) + 1

DATA = OrderedDict(
    meta=OrderedDict(
        title="智能视觉火情预警平台 · 业务功能清单（可实现版）",
        version=notes.get("版本", ""),
        date=notes.get("日期", ""),
        basedOn=notes.get("依据", ""),
        position=notes.get("文档定位", ""),
    ),
    features=features,
    supports=supports,
    flows=flows,
    rules=rules,
    bindings=bindings,
    depOrder=DEP_ORDER,
    stOrder=ST_ORDER,
    l1Order=l1_order,
    l1Pos=l1_pos,
    stStat={k: st_stat.get(k, 0) for k in ST_ORDER},
    depModuleStat=dep_module_stat,
    l1Detail={k: dict(v) for k, v in l1_detail.items()},
    l1Stat=[OrderedDict(l1=g["l1"], total=l1_total[g["l1"]], dep=g["dep"]) for g in l1_order],
    totals=OrderedDict(
        features=len(features), modules=len(l1_order),
        flows=len(flows), flowSteps=sum(len(f["steps"]) for f in flows),
        rules=len(rules), supports=len(supports),
        todo=st_stat.get("待建设", 0),
    ),
)

with open(os.path.join(TOOLS, "_prototype_data.json"), "w", encoding="utf-8") as f:
    json.dump(DATA, f, ensure_ascii=False, indent=1)

# ---------------- 注入模板 ----------------
html = open(TEMPLATE, encoding="utf-8").read()
payload = json.dumps(DATA, ensure_ascii=False, separators=(",", ":")).replace("</", "<\\/")
html = html.replace("__DATA__", payload)
with open(OUT_HTML, "w", encoding="utf-8", newline="\n") as f:
    f.write(html)

print("二级功能:", len(features), "| 一级模块:", len(l1_order), "| 流程:", len(flows),
      "| 流程步骤:", DATA["totals"]["flowSteps"], "| 规则:", len(rules),
      "| 支撑机制:", len(supports), "| 实体关系:", len(bindings))
print("状态分布:", dict(st_stat))
print("输出:", OUT_HTML, os.path.getsize(OUT_HTML), "字节")

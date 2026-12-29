# -*- coding: utf-8 -*-
"""校验原型生成器里的**功能名映射**是否与《功能清单》现行名称一致。

背景：清单改版会重命名二级功能（如 设备监控策略 → 设备自动巡检）。
生成器里 BIND_PAGE / BIND_EXTRA / GROUP_SPEC 都是按功能名硬编码的，
一旦名字对不上，相关关系会被 `if page not in F_NAMES: continue` 静默丢弃，
界面上看不出任何异常，只能靠本脚本兜住。

用法：python check_bind_names.py
"""
import io
import json
import os
import re
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")

TOOLS = os.path.dirname(os.path.abspath(__file__))
DATA = os.path.join(TOOLS, "_prototype_data.json")
SRC = os.path.join(TOOLS, "build_app.py")

if not os.path.exists(DATA):
    print("缺少 _prototype_data.json，请先执行 python build_prototype.py")
    sys.exit(2)

data = json.load(io.open(DATA, encoding="utf-8"))
names = set(f["l2"] for f in data["features"])
src = open(SRC, encoding="utf-8").read()

# 分组名不是功能名，单独放行
GROUP_NAMES = {
    "基础信息", "基础参数", "生效时段", "图片规格", "识别算法", "识别与告警", "拉流与重试",
    "判定条件", "算法结果映射", "分级条件", "去重条件", "生效范围",
    "算法基础", "接口与超时", "备份与熔断", "调用配额",
    "通知方式", "通知范围", "管道基础", "绑定关系", "失败处理", "预警",
}

bad = []
legacy = []


def scan(label, pattern, text, pick):
    for m in re.finditer(pattern, text, re.S):
        for ref in pick(m):
            if ref not in names:
                bad.append((label, ref))


# —— BIND_PAGE: ("页面指向词", "二级功能名") ——
bp = re.search(r"BIND_PAGE = \[(.*?)\n\]", src, re.S)
if bp:
    scan("BIND_PAGE", r"\(\s*\"[^\"]+\"\s*,\s*\"([^\"]+)\"\s*\)", bp.group(1),
         lambda m: [m.group(1)])

# —— BIND_EXTRA: "R-xx": ["功能名", ...] ——
be = re.search(r"BIND_EXTRA = \{(.*?)\n\}", src, re.S)
if be:
    def _extra(m):
        return re.findall(r"\"([^\"]+)\"", m.group(2))
    scan("BIND_EXTRA", r"\"(R-\d+)\"\s*:\s*\[([^\]]*)\]", be.group(1), _extra)

# —— GROUP_SPEC 的分组名：必须是清单里出现过的分组名（不是功能名）——
gs = re.search(r"GROUP_SPEC = \{(.*?)\n    \}", src, re.S)
if gs:
    for m in re.finditer(r"\"([^\"]+)\"\s*:\s*\(\d+\s*,", gs.group(1)):
        g = m.group(1)
        if g in GROUP_NAMES:
            continue
        bad.append(("GROUP_SPEC", g))

# —— NONE_UI：键是功能名；现行清单已无「无独立界面」形态时，这些键属于历史遗留 ——
nu = re.search(r"NONE_UI = \{(.*?)\n\}", src, re.S)
if nu:
    for m in re.finditer(r"\"([^\"]+)\"\s*:\s*\(", nu.group(1)):
        if m.group(1) not in names:
            legacy.append(("NONE_UI", m.group(1)))

print("清单现行二级功能:", len(names), "个")
if bad:
    print("发现失效引用 %d 处：" % len(bad))
    for label, ref in bad:
        print("   [%s] %s  —— 清单中无此功能名" % (label, ref))
else:
    print("功能名映射：全部命中现行清单 ✓")
if legacy:
    print("历史遗留 %d 处（当前清单已无「无独立界面」形态，不影响生成，可择机清理）：" % len(legacy))
    for label, ref in legacy:
        print("   [%s] %s" % (label, ref))
sys.exit(0 if not bad else 1)

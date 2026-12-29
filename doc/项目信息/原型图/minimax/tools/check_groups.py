# -*- coding: utf-8 -*-
"""校验系统原型的表单分组归属。

检查项：
1. 同一表单内，同一字段不得出现在多个分组（无重复）
2. 分组名称与结构必须与《功能清单》原文「（分组：X / Y）」一致
3. 未被任何分组命中的字段须落在「基础信息」兜底组，不得丢失
"""
import json
import os
import re
import io
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")

TOOLS = os.path.dirname(os.path.abspath(__file__))
OUT_DIR = os.path.abspath(os.path.join(TOOLS, ".."))
HTML = os.path.join(OUT_DIR, "火情预警平台原型.html")

src = open(HTML, encoding="utf-8").read()
data = json.loads(re.search(r"const APP\s*=\s*(\{.*?\});\s*\n", src, re.S).group(1))

dup_forms = []
lost_forms = []
mismatch_forms = []
checked = 0

for app in data["apps"]:
    entry = app["entry"] or ""
    if "分组：" not in entry:
        continue
    src_groups = [g.strip() for g in re.split(r"[/、]", re.search(r"分组[：:]\s*([^）]+)", entry).group(1)) if g.strip()]
    for t in app["tabs"]:
        if t["kind"] != "form":
            continue
        checked += 1
        groups = t.get("groups") or []
        names = [g["name"] for g in groups]
        # 原文分组必须全部出现且顺序一致（允许前置「基础信息」兜底组）
        body = [n for n in names if n != "基础信息"]
        if body != src_groups:
            mismatch_forms.append((app["l2"], src_groups, names))

        seen = {}
        dup = []
        for g in groups:
            for f in g["fields"]:
                if f[0] in seen:
                    dup.append((f[0], seen[f[0]], g["name"]))
                else:
                    seen[f[0]] = g["name"]
        if dup:
            dup_forms.append((app["l2"], dup))

        # 字段总数 = 各分组字段数之和，且不得少于该功能的原始字段数
        total = sum(len(g["fields"]) for g in groups)
        if total < (app.get("nfields") or 0):
            lost_forms.append((app["l2"], total, app.get("nfields")))

print("校验表单数:", checked)
print("分组名与原文不一致:", len(mismatch_forms))
for m in mismatch_forms:
    print("   ", m)
print("字段重复归属:", len(dup_forms))
for m in dup_forms:
    print("   ", m)
print("字段数量缺失:", len(lost_forms))
for m in lost_forms:
    print("   ", m)

ok = not (mismatch_forms or dup_forms or lost_forms)
print("结果:", "通过" if ok else "未通过")
sys.exit(0 if ok else 1)

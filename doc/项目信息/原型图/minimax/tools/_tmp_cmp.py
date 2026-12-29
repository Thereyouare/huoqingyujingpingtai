# -*- coding: utf-8 -*-
"""临时脚本：比对 xlsx 解析结果与中间 JSON 的实体关系 ui 字段"""
import json, sys, os, time
from pathlib import Path
sys.stdout.reconfigure(encoding="utf-8")

from openpyxl import load_workbook

TOOLS = Path(__file__).resolve().parent
XLSX = TOOLS.parent.parent / "功能模块" / "功能清单.xlsx"
print("xlsx:", XLSX)
print("xlsx mtime:", time.strftime("%Y-%m-%d %H:%M:%S", time.localtime(XLSX.stat().st_mtime)))

wb = load_workbook(XLSX, data_only=True)
bmap = {}
section = ""
for r in wb["实体关系与绑定"].iter_rows(min_row=1, values_only=True):
    a = ["" if x is None else str(x).strip() for x in r]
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
        bmap[no] = {"ui": "", "name": a[1]}
        continue
    if a[0].startswith(("一、", "二、", "三、", "四、", "五、", "六、", "七、")):
        section = a[0]
print("\n== 直接解析 xlsx ==")
for no in ("R-08", "R-03", "R-12"):
    print(no, "|", bmap[no]["ui"][:80])

d = json.loads((TOOLS / "_prototype_data.json").read_text(encoding="utf-8"))
print("\n== 中间 JSON ==")
for b in d["bindings"]:
    if b["no"] in ("R-08", "R-03", "R-12"):
        print(b["no"], "|", (b.get("ui") or "")[:80])
print("\nJSON mtime:", time.strftime("%Y-%m-%d %H:%M:%S",
      time.localtime((TOOLS / "_prototype_data.json").stat().st_mtime)))

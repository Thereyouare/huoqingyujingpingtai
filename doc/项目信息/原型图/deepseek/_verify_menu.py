# -*- coding: utf-8 -*-
"""最终核对：原型菜单层级 == 功能清单层级"""
import io
import re
import sys
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")

from openpyxl import load_workbook

XLSX = r"D:\code\backend\火情预警平台\火情预警平台\.doc\项目信息\功能模块\功能清单.xlsx"
MENU = r"D:\code\backend\火情预警平台\火情预警平台\.doc\项目信息\原型图-deepseek\assets\menu.js"

wb = load_workbook(XLSX, data_only=True)
ws = wb["功能清单"]
l1_map = {}
for r in ws.iter_rows(min_row=2, values_only=True):
    if r[0] and "支撑机制" in str(r[0]):
        break
    if not r[3]:
        continue
    if r[1] == "使用入口":
        continue
    l1_map.setdefault(r[1], []).append(r[3])

src = open(MENU, encoding="utf-8").read()
blocks = re.findall(r"\{ group: '([^']*)', items: \[(.*?)\]\s*\},", src, re.S)
menu = []
for g, b in blocks:
    names = re.findall(r"name: '([^']+)'", b)
    menu.append((g, names))

print("=" * 62)
print("层级核对")
print("=" * 62)
print("清单一级模块: %d 个（不含使用入口）" % len(l1_map))
print("菜单一级分组: %d 个（含工作台空分组）" % len([m for m in menu if m[0]]))
print("清单二级模块: %d 个" % sum(len(v) for v in l1_map.values()))
print("菜单二级项:   %d 个（含工作台）" % sum(len(n) for g, n in menu))
print()

# 一级模块逐一核对
print("【一级模块 → 二级模块】逐组核对：")
ok = True
for g, names in menu:
    if not g:
        print("\n  （无分组）: " + "、".join(names))
        continue
    expect = l1_map.get(g, [])
    got = list(names)
    flag = "✓" if expect == got else "✗"
    if expect != got:
        ok = False
    print("\n  %s %s（%d）" % (flag, g, len(got)))
    if expect != got:
        only_menu = [x for x in got if x not in expect]
        only_list = [x for x in expect if x not in got]
        if only_menu:
            print("      菜单多出: " + "、".join(only_menu))
        if only_list:
            print("      菜单缺少: " + "、".join(only_list))

menu_groups = {g for g, _ in menu if g}
missing_groups = [g for g in l1_map if g not in menu_groups]
print()
print("清单中但菜单没有的一级模块: " + ("、".join(missing_groups) if missing_groups else "无 ✓"))
print()
print("=" * 62)
print("结论: " + ("层级完全一致 ✓" if ok and not missing_groups else "存在差异 ✗"))

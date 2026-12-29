# -*- coding: utf-8 -*-
"""从 1207需求开发.md 提取落点清单与后端/前端改造步骤，用于驱动开发。

用法：python -X utf8 _extract_plan.py <模块名> [--loc|--plan]
"""
import os
import sys

BASE = r'D:\code\backend\火情预警平台\火情预警平台\.doc\项目信息\需求管理\设计'
mod = sys.argv[1]
mode = sys.argv[2] if len(sys.argv) > 2 else '--loc'
p = os.path.join(BASE, mod, '1207需求开发.md')
lines = open(p, encoding='utf-8').read().splitlines()

cur_req = None
cur_head = None
buf = []

def flush():
    if not buf:
        return
    print('\n'.join(buf))
    print('-' * 60)
    buf.clear()

for i, l in enumerate(lines):
    s = l.strip()
    if s.startswith('## 四') or s.startswith('## 五'):
        break
    if s.startswith('### '):
        # 需求标题，例如 "### R1 删除..."
        if s.startswith('### R'):
            flush()
            cur_req = s[4:60]
            print('#### %s' % cur_req)
    if mode == '--loc' and '涉及代码位置' in s:
        cur_head = True
        buf.append('[%d] %s' % (i + 1, s))
        for j in range(i + 1, min(i + 40, len(lines))):
            t = lines[j]
            if t.strip().startswith('#') or t.strip().startswith('**5') or t.strip().startswith('5. 验收'):
                break
            if t.strip().startswith('|') or t.strip().startswith('-') or t.strip().startswith('*'):
                buf.append('    ' + t.strip()[:150])
    if mode == '--plan' and ('**后端**' in s or '**前端**' in s or s.startswith('**数据层')):
        buf.append('[%d] %s' % (i + 1, s))
        for j in range(i + 1, min(i + 26, len(lines))):
            t = lines[j]
            if t.strip().startswith('**') or t.strip().startswith('5. 验收') or t.strip().startswith('【'):
                break
            if t.strip():
                buf.append('    ' + t.strip()[:170])
flush()

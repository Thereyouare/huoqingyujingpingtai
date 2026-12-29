# 六份需求开发文档的结构复核：章节齐全、需求条数、表头完整、残留占位
import io
import os
import re

ROOT = os.path.join(r'D:\code\backend\火情预警平台\火情预警平台', '.doc', '项目信息', '需求管理', '设计')
DIRS = ['告警管理', '工单管理', '算法仓', '节点管理', '设备管理', '通道抽帧策略']
EXPECT = {'告警管理': 2, '工单管理': 3, '算法仓': 1, '节点管理': 3, '设备管理': 2, '通道抽帧策略': 3}
CHAP = ['## 零、', '## 一、', '## 二、', '## 三、', '## 四、', '## 五、',
        '## 六、', '## 七、', '## 八、', '## 九、']

fails = []
for d in DIRS:
    p = os.path.join(ROOT, d, '1207需求开发.md')
    if not os.path.exists(p):
        fails.append('%s | missing file' % d)
        continue
    raw = open(p, 'rb').read()
    if raw[:3] == b'\xef\xbb\xbf':
        fails.append('%s | BOM' % d)
    t = raw.decode('utf-8')
    if '\r' in t:
        fails.append('%s | CRLF' % d)
    for c in CHAP:
        if c not in t:
            fails.append('%s | missing chapter %s' % (d, c))
    # 需求详情小节：### R1 / ### R2 …
    reqs = re.findall(r'^### R\d+', t, re.M)
    if len(reqs) != EXPECT[d]:
        fails.append('%s | req count %d != %d' % (d, len(reqs), EXPECT[d]))
    # 每条需求的七小节
    for m in re.finditer(r'^### R(\d+)', t, re.M):
        start = m.start()
        nxt = t.find('\n### R', start + 1)
        blk = t[start:nxt if nxt > 0 else len(t)]
        for k in range(1, 8):
            if re.search(r'\n#### %d\.' % k, blk) is None and re.search(r'\n##### %d\.' % k, blk) is None:
                fails.append('%s | R%s missing section %d' % (d, m.group(1), k))
    # 台账行数
    led = re.findall(r'^\| R\d+ \|', t, re.M)
    if len(led) < EXPECT[d]:
        fails.append('%s | ledger rows %d < %d' % (d, len(led), EXPECT[d]))
    # 残留占位符与转义
    for bad in ['@@', '\\n', '\\t', "\\'"]:
        if bad in t:
            fails.append('%s | residual %r count %d' % (d, bad, t.count(bad)))
    # 表格块列数一致
    lines = t.split('\n')
    in_tbl = False
    cols = 0
    for i, ln in enumerate(lines, 1):
        s = ln.strip()
        if s.startswith('|'):
            n = s.count('|')
            if not in_tbl:
                in_tbl, cols, colsline = True, n, i
            elif n != cols:
                fails.append('%s | table col mismatch line %d %d vs %d (block from %d)' % (d, i, n, cols, colsline))
        else:
            in_tbl = False
    # 代码围栏成对
    if t.count('```') % 2:
        fails.append('%s | code fence odd' % d)

print('CHECKED %d docs' % len(DIRS))
if fails:
    print('FAILS %d' % len(fails))
    for f in fails:
        print('  ' + f)
else:
    print('FAILS 0')

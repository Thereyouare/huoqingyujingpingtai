# 需求开发文档校验：编码/章节/表格列数/转义残留
import io, os, re, sys, collections

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                '..', '..', '..', '..'))
OUT = os.path.join(ROOT, '.doc', '项目信息', '需求管理', '设计')

REQUIRED = ['## 零、', '## 一、', '## 二、', '## 三、', '## 四、', '## 五、', '## 六、', '## 七、', '## 八、', '## 九、']

fails = []

def check(path):
    name = os.path.relpath(path, OUT)
    raw = open(path, 'rb').read()
    if raw[:3] == b'\xef\xbb\xbf':
        fails.append((name, 'BOM', 'file starts with BOM'))
    if b'\r\n' in raw:
        fails.append((name, 'CRLF', 'contains CRLF'))
    text = raw.decode('utf-8')
    lines = text.split('\n')
    # 转义残留
    for pat, label in [("\\'", 'escape-quote'), ('\\n', 'escape-n'), ('\\t', 'escape-t'), ('@@', 'placeholder')]:
        n = text.count(pat)
        if n:
            fails.append((name, label, 'count=%d' % n))
    # 章节
    for h in REQUIRED:
        if not any(l.startswith(h) for l in lines):
            fails.append((name, 'missing-section', h))
    # 表格列数一致（同一表格块内）
    header_cols = None
    in_table = False
    for i, l in enumerate(lines, 1):
        s = l.strip()
        if s.startswith('|') and s.endswith('|') and len(s) > 2:
            cols = len(s.split('|')) - 2
            if not in_table:
                in_table = True
                header_cols = cols
                prev_was_table = False
            elif s.replace('|', '').replace('-', '').replace(':', '').strip() == '':
                # 分隔行
                if cols != header_cols:
                    fails.append((name, 'col-mismatch', 'line %d sep %d vs %d' % (i, cols, header_cols)))
            else:
                if cols != header_cols:
                    fails.append((name, 'col-mismatch', 'line %d %d vs %d' % (i, cols, header_cols)))
        else:
            in_table = False
            header_cols = None
    # 代码块成对
    if text.count('```') % 2:
        fails.append((name, 'fence', 'unbalanced code fences: %d' % text.count('```')))
    return len(text.encode('utf-8')), len(lines)

targets = sys.argv[1:]
if targets:
    paths = [os.path.join(OUT, t, '1207需求开发.md') for t in targets]
else:
    paths = []
    for d in sorted(os.listdir(OUT)):
        p = os.path.join(OUT, d, '1207需求开发.md')
        if os.path.exists(p):
            paths.append(p)

for p in paths:
    if not os.path.exists(p):
        fails.append((p, 'missing', 'file not found'))
        continue
    size, nl = check(p)
    print('CHECKED %-16s %8d B %5d lines' % (os.path.basename(os.path.dirname(p)), size, nl))

print()
if fails:
    print('FAILS %d' % len(fails))
    for f in fails[:60]:
        print('  ' + ' | '.join(str(x) for x in f))
else:
    print('FAILS 0')

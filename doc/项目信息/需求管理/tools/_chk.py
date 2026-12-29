# -*- coding: utf-8 -*-
"""校验生成的说明书与权限矩阵：占位符、表格列数、编码、章节序列。"""
import io, os, re, sys

sys.stdout.reconfigure(encoding='utf-8')
ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                '..', '..', '..', '..'))
OUT = os.path.join(ROOT, '.doc', '项目信息', '需求管理', '设计')
CN = ['零', '一', '二', '三', '四', '五', '六', '七', '八', '九', '十']
fails = []


def check_codec(path):
    raw = open(path, 'rb').read()
    if raw[:3] == b'\xef\xbb\xbf':
        fails.append(path + ' 有 BOM')
    if b'\r\n' in raw:
        fails.append(path + ' 含 CRLF')
    t = raw.decode('utf-8')
    if '\ufffd' in t:
        fails.append(path + ' 含替换字符')
    return t


def check_table(t, path):
    lines = t.split('\n')
    i = 0
    while i < len(lines):
        if lines[i].startswith('|') and i + 1 < len(lines) and re.match(r'^\| *---', lines[i + 1]):
            hdr = lines[i].count('|')
            j = i + 1
            while j < len(lines) and lines[j].startswith('|'):
                if lines[j].count('|') != hdr:
                    fails.append('%s:%d 列数不一致 (%d vs %d)' % (path, j + 1, lines[j].count('|'), hdr))
                j += 1
            i = j
        else:
            i += 1


for name in sorted(os.listdir(OUT)):
    d = os.path.join(OUT, name)
    if not os.path.isdir(d):
        continue
    spec = os.path.join(d, '功能说明书.md')
    if os.path.exists(spec):
        t = check_codec(spec)
        if re.search(r'{[A-Z0-9_]{3,}}', t):
            fails.append('%s 有残留占位符 %s' % (name, re.findall(r'{[A-Z0-9_]{3,}}', t)[:3]))
        check_table(t, name + '/功能说明书')
        heads = [l for l in t.split('\n') if l.startswith('## ')]
        seq = [l[3:4] for l in heads]
        want = [CN[k] for k in range(len(seq))]
        if seq != want:
            fails.append('%s 章序异常 %s' % (name, seq))
        for h in ('零、', '一、', '二、', '三、', '四、', '五、', '六、', '七、', '八、', '九、'):
            if not any(l.startswith('## ' + h) for l in heads):
                fails.append('%s 缺章节 %s' % (name, h))
        if t.count('### 5.') == 0:
            fails.append(name + ' 五章无小节')
    perm = os.path.join(d, '权限矩阵.md')
    if os.path.exists(perm):
        t = check_codec(perm)
        check_table(t, name + '/权限矩阵')
        for h in ('## 后端接口鉴权', '## 角色与权限码的对应关系', '## 一致性核对记录'):
            if h not in t:
                fails.append('%s/权限矩阵 缺 %s' % (name, h))

print('FAILS', len(fails))
for f in fails:
    print(' -', f)

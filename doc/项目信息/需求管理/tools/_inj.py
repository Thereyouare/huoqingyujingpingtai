# -*- coding: utf-8 -*-
"""把模块片段注入 _gen_spec.py（插到 def main() 之前；已存在则原地替换）。"""
import io, os, sys

sys.stdout.reconfigure(encoding='utf-8')
ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                '..', '..', '..', '..'))
# 生成器与本脚本同目录（迁到 tools/ 之后），不能再指向仓库根
GEN = os.path.join(os.path.dirname(os.path.abspath(__file__)), '_gen_spec.py')


def inject(fragment_path, marker):
    frag = io.open(fragment_path, encoding='utf-8').read()
    t = io.open(GEN, encoding='utf-8').read()
    tag = '# <<<INJ:%s>>>' % marker
    body = '%s\n%s\n\n' % (tag, frag.rstrip('\n'))
    if tag in t:
        start = t.index(tag)
        # 结束位置：下一个注入标记，若没有则到 def main(
        nxt = t.find('# <<<INJ:', start + len(tag))
        end = nxt if nxt != -1 else t.index('def main(')
        t = t[:start] + body + t[end:]
        io.open(GEN, 'w', encoding='utf-8', newline='\n').write(t)
        print('OK replaced:', marker, '->', t.count('\n') + 1, 'lines')
        return
    lines = t.split('\n')
    idx = next(i for i, s in enumerate(lines) if s.startswith('def main('))
    head = '\n'.join(lines[:idx])
    tail = '\n'.join(lines[idx:])
    t = head.rstrip('\n') + '\n\n' + body + tail
    io.open(GEN, 'w', encoding='utf-8', newline='\n').write(t)
    print('OK injected:', marker, '->', t.count('\n') + 1, 'lines')


if __name__ == '__main__':
    inject(sys.argv[1], sys.argv[2])

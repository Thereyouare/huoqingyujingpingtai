# -*- coding: utf-8 -*-
"""打印枚举常量与前端页面文件清单。"""
import io, os, sys, glob, re

sys.stdout.reconfigure(encoding='utf-8')
ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                '..', '..', '..', '..'))
BE = os.path.join(ROOT, 'ruoyi-modules', 'ruoyi-business', 'src', 'main', 'java', 'plus', 'ruoyi', 'business')
FE = os.path.join(ROOT, 'plus-ui', 'src')

for pkg in sys.argv[1:]:
    print('=' * 78)
    print('ENUMS in', pkg)
    for f in sorted(glob.glob(os.path.join(BE, pkg, 'enums', '*.java'))):
        t = io.open(f, encoding='utf-8').read()
        print('  ---', os.path.basename(f)[:-5])
        for ln in t.split('\n'):
            s = ln.strip()
            if re.match(r'^[A-Z][A-Z0-9_]*\(', s) or re.match(r'^[A-Z][A-Z0-9_]*\(\s*$', s):
                print('      ', s)
            elif re.match(r'^[A-Z][A-Z0-9_]*\(\"', s):
                print('      ', s)

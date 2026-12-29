# -*- coding: utf-8 -*-
"""扫 controller 的映射注解与权限注解，输出接口清单。"""
import io, os, re, sys, glob

sys.stdout.reconfigure(encoding='utf-8')

BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                    'ruoyi-modules', 'ruoyi-business', 'src', 'main', 'java', 'plus', 'ruoyi', 'business')

targets = sys.argv[1:] or ['workorder']

MAP = re.compile(r'@(Get|Post|Put|Delete)Mapping\(\s*(?:value\s*=\s*)?\"([^\"]*)\"')
PERM = re.compile(r'@SaCheckPermission\(\s*(?:value\s*=\s*)?\{?\s*\"([^\"]*)\"')
IGN = re.compile(r'@SaIgnore')

for pkg in targets:
    print('=' * 78)
    print('PACKAGE', pkg)
    for f in sorted(glob.glob(os.path.join(BASE, pkg, 'controller', '*.java'))):
        t = io.open(f, encoding='utf-8').read()
        cls = os.path.basename(f)[:-5]
        rm = re.search(r'@RequestMapping\(\s*(?:value\s*=\s*)?\"([^\"]*)\"', t)
        print('-' * 78)
        print('###', cls, '->', rm.group(1) if rm else '(none)')
        lines = t.split('\n')
        for i, ln in enumerate(lines):
            m = MAP.search(ln)
            if m:
                # 往上找权限 / 忽略注解
                perm = ''
                for j in range(max(0, i - 8), i):
                    pm = PERM.search(lines[j])
                    if pm:
                        perm = pm.group(1)
                    if IGN.search(lines[j]):
                        perm = '@SaIgnore'
                print('   %-6s %-46s %s' % (m.group(1).upper(), m.group(2), perm))

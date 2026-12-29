# -*- coding: utf-8 -*-
"""从 domain 实体里抽取字段名（跳过基类字段与序列化字段）。"""
import io, os, re, sys, glob

sys.stdout.reconfigure(encoding='utf-8')
BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                    'ruoyi-modules', 'ruoyi-business', 'src', 'main', 'java', 'plus', 'ruoyi', 'business')

SKIP = {'serialVersionUID', 'ID', 'DEL_FLAG', 'CREATE_BY', 'CREATE_TIME', 'UPDATE_BY',
        'UPDATE_TIME', 'CREATE_DEPT', 'TENANT_ID', 'REMARK'}

FIELD = re.compile(r'^    private ([A-Za-z<>\[\], ]+?) ([a-zA-Z]+);')
COL = re.compile(r'@TableField\(\s*(?:value\s*=\s*)?\"([^\"]*)\"')
COL2 = re.compile(r'@TableId\(\s*(?:value\s*=\s*)?\"([^\"]*)\"')
TBL = re.compile(r'@TableName\(\s*(?:value\s*=\s*)?\"([^\"]*)\"')

for rel in sys.argv[1:]:
    for f in sorted(glob.glob(os.path.join(BASE, rel))):
        t = io.open(f, encoding='utf-8').read()
        tn = TBL.search(t)
        print('=' * 78)
        print('###', os.path.basename(f)[:-5], '->', tn.group(1) if tn else '(no @TableName)',
              '(%d lines)' % t.count('\n'))
        body = t[t.find('public class'):]
        for ln in body.split('\n'):
            fm = FIELD.match(ln)
            if fm:
                if fm.group(2) in SKIP:
                    continue
                print('   %s : %s' % (fm.group(2), fm.group(1).strip()))

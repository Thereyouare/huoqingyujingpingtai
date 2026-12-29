# -*- coding: utf-8 -*-
"""按关键词在指定目录里检索并打印命中行（带文件名与行号）。"""
import io, os, sys, glob

sys.stdout.reconfigure(encoding='utf-8')
ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                '..', '..', '..', '..'))
BE = os.path.join(ROOT, 'ruoyi-modules', 'ruoyi-business', 'src', 'main', 'java', 'plus', 'ruoyi', 'business')
FE = os.path.join(ROOT, 'plus-ui', 'src')

kw = sys.argv[1]
places = sys.argv[2:] or [BE, FE]

for place in places:
    place = place if os.path.isabs(place) else os.path.join(ROOT, place)
    for f in glob.glob(os.path.join(place, '**', '*.java'), recursive=True) + \
             glob.glob(os.path.join(place, '**', '*.vue'), recursive=True) + \
             glob.glob(os.path.join(place, '**', '*.ts'), recursive=True) + \
             glob.glob(os.path.join(place, '**', '*.sql'), recursive=True):
        try:
            t = io.open(f, encoding='utf-8').read()
        except Exception:
            continue
        for i, ln in enumerate(t.split('\n'), 1):
            if kw in ln:
                print('%s:%d: %s' % (os.path.relpath(f, ROOT), i, ln.strip()))

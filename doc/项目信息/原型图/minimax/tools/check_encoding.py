# -*- coding: utf-8 -*-
"""检查目录内所有文本文件为 UTF-8 无 BOM"""
import os
import io
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
BAD = []
N = 0
for base, dirs, files in os.walk(ROOT):
    dirs[:] = [d for d in dirs if d not in (".git", "node_modules")]
    for fn in files:
        if not fn.lower().endswith((".html", ".md", ".py", ".js", ".json")):
            continue
        p = os.path.join(base, fn)
        rel = os.path.relpath(p, ROOT)
        N += 1
        raw = open(p, "rb").read()
        if raw.startswith(b"\xef\xbb\xbf"):
            BAD.append((rel, "BOM"))
            continue
        try:
            raw.decode("utf-8")
        except UnicodeDecodeError as e:
            BAD.append((rel, "非 UTF-8: %s" % e))
print("检查文件数:", N)
if BAD:
    for b in BAD:
        print("  [问题]", b[0], b[1])
    print("结果: 未通过")
    sys.exit(1)
print("结果: 全部 UTF-8 无 BOM，通过")

# -*- coding: utf-8 -*-
"""临时脚本：打印 payload 中 R-08 等未控件化关系的界面体现原文"""
import json, sys
from pathlib import Path
sys.stdout.reconfigure(encoding="utf-8")

d = json.loads(Path(__file__).resolve().parent.joinpath("_prototype_data.json").read_text(encoding="utf-8"))
for b in d["bindings"]:
    if b["no"] in ("R-08", "R-03", "R-06", "R-12", "R-24", "R-25"):
        print(b["no"], "| ui =", repr(b.get("ui")))

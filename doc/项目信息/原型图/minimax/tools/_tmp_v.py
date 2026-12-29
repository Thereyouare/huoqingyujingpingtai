import io, sys, json
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
d = json.load(open("_prototype_data.json", encoding="utf-8"))
bad = 0
for f in d["features"]:
    det = f["detail"]
    if det["fieldN"] != len(f["fields"]):
        bad += 1; print("字段数不符:", f["l2"], det["fieldN"], len(f["fields"]))
print("字段要求条数与字段明细不一致的功能数:", bad)
f = d["features"][6]
print("样例", f["l2"], "->", json.dumps(f["detail"], ensure_ascii=False)[:320])
tot_rules = sum(len(f["detail"]["ruleLines"]) for f in d["features"])
print("全部功能的校验与规则条数合计:", tot_rules, "| 有状态流转小节的:", sum(1 for f in d["features"] if f["detail"]["flow"]))

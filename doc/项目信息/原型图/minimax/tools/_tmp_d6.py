import json, sys
sys.stdout.reconfigure(encoding="utf-8")
d = json.load(open("_prototype_data.json", encoding="utf-8"))
f = d["features"][6]
print("keys:", list(f.keys()))
for k in ("goal","constraint","resState","resData","resDown","reqEntry","reqActs"):
    print("  %-9s = %r" % (k, f.get(k)))
print("  detail.fieldN =", f["detail"]["fieldN"], " ruleN =", f["detail"]["ruleN"])
print("  detail.ruleLines =", f["detail"]["ruleLines"][:2])
print("  detail.flow =", repr(f["detail"]["flow"])[:120])
n_with = sum(1 for x in d["features"] if x.get("goal"))
print("有 goal 的功能数:", n_with, "/", len(d["features"]))

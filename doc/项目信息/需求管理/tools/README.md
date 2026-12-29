# 需求文档生成工具链

用于批量维护 `.doc/项目信息/需求管理/设计/` 下的两类文档，保证六份及以上文档结构完全一致。

| 文档 | 生成器 | 数据来源 | 校验 |
|------|--------|---------|------|
| `功能说明书.md` + `权限矩阵.md` | `_gen_spec.py` | 脚本内 `MODULES[模块名]` | `_chk.py` |
| `1207需求开发.md` | `_req_engine.py` | `_reqdata_<模块>.py` 的 `MOD` 字典 | `_reqchk.py` / `_reqfinal.py` |

## 目录与文件

```
tools/
├── _gen_spec.py          功能说明书 / 权限矩阵 生成器（含 6 个模块的正文与契约）
├── _mod_wo.py            「工单管理」正文片段（注入 _gen_spec.py）
├── _mod_dev.py           「设备管理」正文片段
├── _mod_frame.py         「通道抽帧策略」正文片段
├── _mod_node.py          「节点管理」正文片段
├── _inj.py               把片段注入 _gen_spec.py（幂等，按模块名标记）
├── _chk.py               说明书 / 权限矩阵校验（编码、章节、表格列数、占位符残留）
├── _req_engine.py        1207需求开发.md 渲染引擎（零~九章模板 + ALI/CC 自检表）
├── _reqdata_alarm.py     「告警管理」需求数据（2 条）
├── _reqdata_wo.py        「工单管理」需求数据（3 条）
├── _reqdata_dev.py       「设备管理」需求数据（2 条）
├── _reqdata_frame.py     「通道抽帧策略」需求数据（3 条）
├── _reqdata_node.py      「节点管理」需求数据（3 条）
├── _reqdata_algo.py      「算法仓」需求数据（1 条）
├── _reqchk.py            需求文档校验（编码、章节、表格列数、转义残留）
├── _reqfinal.py          六份需求文档的结构复核（章节齐、需求数、七小节、台账行）
├── _scan_api.py          扫描 Controller 的接口路径与权限码
├── _scan_entity.py       扫描实体的 `@TableName` 与字段
├── _scan_enum.py         扫描枚举值
└── _g.py                 带行号的关键词检索（.java/.vue/.ts/.sql）
```

## 常用命令（在本目录执行）

```powershell
# 1. 生成 / 刷新六份功能说明书与权限矩阵
python -X utf8 _gen_spec.py

# 2. 只生成某个模块（算法仓 / 告警管理 / 工单管理 / 设备管理 / 通道抽帧策略 / 节点管理）
python -X utf8 _gen_spec.py 设备管理

# 3. 改完 _mod_<模块>.py 后重新注入生成器
python -X utf8 _inj.py _mod_dev.py 设备管理

# 4. 校验说明书的编码、章节序列、表格列数、占位符残留
python -X utf8 _chk.py

# 5. 生成某一模块的需求开发文档
python -X utf8 _reqdata_algo.py

# 6. 校验需求开发文档（单份 / 全部）
python -X utf8 _reqchk.py 节点管理
python -X utf8 _reqchk.py

# 7. 六份需求文档结构复核（章节齐、每条需求七小节、台账行数）
python -X utf8 _reqfinal.py

# 8. 取证辅助
python -X utf8 _scan_api.py workorder
python -X utf8 _scan_entity.py ruoyi-modules/ruoyi-business/src/main/java/plus/ruoyi/business/device/domain/DeviceInfo.java
python -X utf8 _g.py 刷新按钮 plus-ui/src
```

## 输出位置

- 功能说明书：`.doc/项目信息/需求管理/设计/<模块>/功能说明书.md`
- 权限矩阵：`.doc/项目信息/需求管理/设计/<模块>/权限矩阵.md`
- 需求开发文档：`.doc/项目信息/需求管理/设计/<模块>/1207需求开发.md`

`ROOT` 由脚本位置反推仓库根（`tools/../../../../`），因此脚本可整目录搬走，但**必须留在 `.doc/项目信息/需求管理/tools/` 这一层**（层级变了要同步改 `ROOT`）。

## 契约要点（改数据前必读）

### `_gen_spec.py`
`MODULES[模块名] = {name, spec_name, spec='SPEC_HEAD', base=5, sections, head, check, sect8, calibers, perm}`

- `head` 15 键：`TITLE CHANGELOG READ APSD RF DDD FLOW MODTAB BEDIR FEDIR TERMS SQLLIST SUPPORT AUTH MENUTAB`
- `check` 8 键：`LAYER WRAPPER CONVERT RETURN NAMING MAGIC COMMENT BOUNDARY`
- `perm` = `{'intro', 'tables': [{'title','cols','rows'} × 3], 'roles', 'audit'}`
- `sections` 里每节固定九小节（代码位置 / 数据表 / 接口清单 / 展示↔接口对照 / 取数逻辑 / 枚举字典 / 业务规则 / 术语别名与能力边界 / 设计要点）

### `_req_engine.py`
`MOD = {title, dir, req_prefix, rule_prefix, orig, reads, mapping, summary{has,part,none,pending}, ledger, reqs, review, dispose, close, terms, ops}`

- `reqs[i]`：`no name understand current plan design{action,basis,api,bound,risk} twice rf ddd ddd_s code accept state{status,adjust,date,impl,note} ali cc verify regress`
- `ops` 键：`'1'`（列表 6 列）、`'2'`（列表 4 列）、`'backup'`（字符串）、`'3'`（字符串，SQL 段）、`'4'`（字符串，字典段）、`'5'`（字符串，工作流段）、`'6'`（列表 6 列）、`'7'`（字符串，上线顺序）、`'8'`（列表 5 列，验证）、`'9'`（列表 5 列，回滚）

## 三条硬性写法约束（都已实际踩过坑）

1. **表格单元格里不能出现 `|`，也不能出现 `||`**（Java 逻辑或会被当成表格分隔符），必须改述或去掉。
2. **用单引号 `'...'` 拼接的行里不能出现 ASCII 单引号**，否则提前闭合字符串、报 `SyntaxError: invalid syntax. Perhaps you forgot a comma?` 且报错行指向整段第一行；含引号的单元格改用双引号包裹，或多行文本用 `'''...'''`。
3. **所有 Markdown 表格行必须以 ` |` 结尾**，漏了会导致「列数不一致」校验失败（曾因 6 行漏写产生假失败）。

另：PowerShell 里不要用 `python -c "…'…'"`（引号会被吞），一律写临时 `.py` 文件再执行。

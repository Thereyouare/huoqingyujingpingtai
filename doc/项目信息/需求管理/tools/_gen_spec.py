# -*- coding: utf-8 -*-
"""功能说明书 / 权限矩阵生成器：按模块输出两份 markdown。

运行：python _gen_spec.py [模块名...]
输出目录：.doc/项目信息/需求管理/设计/{模块}/
"""
import os
import sys

sys.stdout.reconfigure(encoding='utf-8')

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                '..', '..', '..', '..'))
OUT = os.path.join(ROOT, '.doc', '项目信息', '需求管理', '设计')

MODULES = {}


def w(path, text):
    """UTF-8 无 BOM、LF 换行写入，返回字节数。"""
    full = os.path.join(OUT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    data = text.replace('\r\n', '\n').encode('utf-8')
    with open(full, 'wb') as f:
        f.write(data)
    assert not data.startswith(b'\xef\xbb\xbf'), 'BOM 混入: ' + full
    return len(data)


CN_NUM = ['零', '一', '二', '三', '四', '五', '六', '七', '八', '九', '十', '十一', '十二']

# ======================================================================================
# 公共模板：六~N 章（模块正文之后）
# ======================================================================================
SPEC_HEAD_TAIL = '''---

## {SIX}、后续需求接入指引

本模块的口径变更一律先写《{MODNAME}需求开发文档》：第四章「新增需求回归评审记录」判冲突，第五章「既有需求处置记录」处置旧条目，第六章「功能说明书调整清单」回填本文档。

常见需求的落点：

| 需求类型 | 主要改动位置 | 验证重点 |
| --- | --- | --- |
| 新增查询条件 | DAO 的 `buildQueryWrapper` + 前端查询栏 + 前端 `resetQuery` | 条件组合取交集，重置后条件清空 |
| 新增展示字段 | VO + `fillDerived` 派生 + 前端列配置 | 派生字段有值时不留 `undefined` |
| 新增校验规则 | BO 字段注解 + Service 业务校验 | 前后端校验口径一致 |
| 新增枚举值 | 枚举类 + 字典数据 + 前端标签映射 | 页面上新值不乱码、不显示原始 code |
| 新增权限 | `sys_menu.perms` + Controller 注解 + 前端 `v-permi` | 三处码完全一致，见《权限矩阵》 |

新增接口约定：

1. 分页 `GET /page{实体复数}`、列表 `GET /list{实体复数}`、详情 `GET /get{实体}/{id}`、新增 `POST /add{实体}`、修改 `PUT /update{实体}`、删除 `DELETE /delete{实体复数}/{ids}`。
2. Controller 只注入 Service，不注入 DAO；Service 不注入 Mapper。
3. 查询条件写在 DAO 的 `buildQueryWrapper`，Service 不写 Wrapper。
4. 返回具体 VO，不返回 `Map<String, Object>`。

---

## {SEVEN}、验证清单

### 1. 编译与静态检查

```bash
mvn -pl ruoyi-modules/ruoyi-business -am compile -DskipTests -q
npx vue-tsc --noEmit -p tsconfig.json
```

### 2. 数据链路验证

| 验证项 | 方法 | 通过标准 |
| --- | --- | --- |
| 列表取数 | 造 3 条以上数据后打开列表 | 分页总数与实际条数一致，排序与 `buildQueryWrapper` 一致 |
| 查询条件 | 逐个条件单独查询 | 每个条件都能缩小结果集；组合条件取交集 |
| 详情 | 点开任一行 | 字段与列表行一致，派生字段（名称类）有值 |
| 新增 / 修改 | 新增后刷新列表 | 列表出现新行；修改后列表字段同步变化 |
| 删除 / 停用 | 删除被引用记录 | 被引用时拒绝并给出引用来源 |

### 3. 页面验证

| 验证项 | 通过标准 |
| --- | --- |
| 权限控制 | 用无权限账号登录，按钮不可见；直接调接口返回 403 |
| 重置查询 | 点击重置后所有条件为空、列表恢复全量 |
| 分页 | 切换页码与每页条数后数据正确 |
| 空数据 | 无数据时显示空状态，不报错 |
| 字典显示 | 所有枚举列显示中文标签，不出现原始 code |

### 4. 设计核对

| 核对项 | 查什么 | 依据 | 结论与证据 |
| --- | --- | --- | --- |
| 分层 | Controller 是否只注入 Service | 项目四层架构 | {LAYER} |
| 查询构建 | Wrapper 是否只在 DAO | ALI-11 | {WRAPPER} |
| 对象转换 | 是否用 `MapstructUtils.convert()` | ALI | {CONVERT} |
| 返回类型 | 是否返回 VO 而非 Map | ALI | {RETURN} |
| 命名 | 是否与既有术语一致 | DDD-02 统一语言 | {NAMING} |
| 常量 | 是否有魔法值 | ALI-05 | {MAGIC} |
| 注释 | 是否只写业务职责 | CC | {COMMENT} |
| 边界 | 跨模块是否只通过 Service | DDD-27 ~ DDD-29 | {BOUNDARY} |

---

## {EIGHT}、已知边界与待办

| 项 | 现状 | 影响 | 危险信号编号 | 消除条件 |
| --- | --- | --- | --- | --- |
{SECT8}

---

## {NINE}、业务规则与关键口径清单

| 口径编号 | 口径名称 | 当前口径 | 所在章节 | 唯一持有者 | 设计参考 | 影响面 |
| --- | --- | --- | --- | --- | --- | --- |
{CALIBERS}
'''

CALIBER_HEAD = '''
---

## {no}、{name}

{body}
'''


def render(module):
    """按模块拼装功能说明书正文：通用骨架 + 模块占位块 + 六~N 章。"""
    base = module['base']
    head = SPEC_HEAD.replace('{MODNAME}', module['name'])
    for k, v in module['head'].items():
        head = head.replace('{' + k + '}', v)
    parts = [head]
    last = base
    # 五章的小节编号随模块的模块数量变化，只在正文里出现，不参与章号推算

    tail = SPEC_HEAD_TAIL
    for k, v in module['check'].items():
        tail = tail.replace('{' + k + '}', v)
    tail = tail.replace('{SECT8}', module['sect8'])
    tail = tail.replace('{SIX}', CN_NUM[last + 1])
    tail = tail.replace('{SEVEN}', CN_NUM[last + 2])
    tail = tail.replace('{EIGHT}', CN_NUM[last + 3])
    tail = tail.replace('{NINE}', CN_NUM[last + 4])
    tail = tail.replace('{CALIBERS}', module['calibers'])
    tail = tail.replace('{MODNAME}', module['name'])
    parts.append(tail)
    body = ''.join(parts)
    # 通用骨架里的 {SECTIONS} 用模块自己给的五章正文替换，替换后再查残留占位符
    body = body.replace('{SECTIONS}', module['sections'])
    left = [p for p in ('{MODNAME}', '{SECTIONS}', '{SIX}', '{SEVEN}', '{EIGHT}', '{NINE}',
                        '{CALIBERS}', '{SECT8}') if p in body]
    assert not left, '%s 仍有未替换的占位符: %s' % (module['name'], left)
    return body


def render_perm(module):
    """按模块输出权限矩阵。"""
    p = module['perm']
    out = ['# {m}权限矩阵'.format(m=module['name']), '']
    out.append('> 口径来源：`{d}` 第五章接口清单、各 Controller 的 `@SaCheckPermission` 注解、'
               '`sql/` 下对应菜单脚本中的 `sys_menu.perms`。'.format(d=module['spec_name']))
    out.append('')
    out.append(p['intro'])
    out.append('')
    for table in p['tables']:
        out.append('## ' + table['title'])
        out.append('')
        if table.get('desc'):
            out.append(table['desc'])
            out.append('')
        cols = table['cols']
        out.append('| ' + ' | '.join(cols) + ' |')
        out.append('| ' + ' | '.join(['---'] * len(cols)) + ' |')
        for row in table['rows']:
            out.append('| ' + ' | '.join(row) + ' |')
        out.append('')
    out.append('## 角色与权限码的对应关系')
    out.append('')
    out.append(p['roles'])
    out.append('')
    out.append('## 一致性核对记录')
    out.append('')
    out.append(p['audit'])
    out.append('')
    return '\n'.join(out)


# ======================================================================================
# 通用骨架：零~四章 + 六~N 章由 SPEC_HEAD_TAIL 提供，五章由各模块自己写。
# 各模块只需给出 {标量} 与 {占位块}（SECTION 等）的取值。
# ======================================================================================
SPEC_HEAD = '''# {TITLE}

> 口径维护规则：
> 1. 本文档是「{MODNAME}」模块**当前有效口径的唯一真源**，代码、页面、数据表都以本文为准。
> 2. 口径变更必须先走《需求开发文档》的回归评审，评审通过后再回填本文档，不允许直接改本文。
> 3. 一条口径只写一处：规则写 5.x.7，枚举写 5.x.6，字段写各自 5.x.2，汇总在最后一章。
> 4. 被取代的口径直接删除，历史差异写进需求开发文档第五章。
> 5. 本文的「表」一律指物理表，「模块」一律指页面上能独立打开的一个入口。
> 6. 标注编号沿用《需求开发模板》《功能说明书模板》0.2 / 0.4 / 0.5 的约定，与原书章节顺序存在偏移。

| 日期 | 要点 | 来源 |
| --- | --- | --- |
{CHANGELOG}

---

## 零、设计参考与标注规则

### 0.1 阅读与标注

{READ}

### 0.2 设计原理

| 编号 | 原理（一句话） | 判据 | 本模块体现 |
| --- | --- | --- | --- |
{APSD}

### 0.3 写作与取舍

| 规则 | 说明 |
| --- | --- |
| 只写当前口径 | 不写「原来如何、后来改成如何」 |
| 一条口径只写一处 | 别处只写编号 |
| 结论必须可追溯 | 每条口径后面跟代码路径或表名 |
| 不写实现细节 | 不写方法内部步骤，只写接口契约与数据口径 |

### 0.4 危险信号

| 编号 | 危险信号 | 本模块识别方法 | 实际结论 |
| --- | --- | --- | --- |
{RF}

### 0.5 模块设计基线

| 编号 | 内容 | 本模块落点 |
| --- | --- | --- |
{DDD}

### 0.6 各章节填写要求

| 章节 | 必须写清 | 可以省 |
| --- | --- | --- |
| 一 总体数据流 | 谁写、写哪张表、谁读 | 具体 SQL |
| 二 模块索引 | 页面 ↔ 接口 ↔ 表 | 类内部方法 |
| 五 模块详情 | 字段、枚举、规则、边界 | 框架机制 |
| 八 已知边界 | 危险信号编号与消除条件 | 排期 |

### 0.7 与代码规范衔接

只判三件事：**分层是否越界**、**是否存在魔法值**、**注释是否只描述业务职责**。

---

## 一、总体数据流

{FLOW}

---

## 二、模块与代码索引总览

### 2.1 模块表

| 模块 | 所属上下文 | 页面（前端 views 路径） | 后端入口（Controller） | 主数据表 | 隐藏了什么 | 设计参考 |
| --- | --- | --- | --- | --- | --- | --- |
{MODTAB}

### 2.2 后端公共目录

{BEDIR}

### 2.3 前端公共目录

{FEDIR}

### 2.4 业务术语与实现名称索引

| 业务术语 | 当前实现名称 | 实现状态 | 页面·接口·表·审核类型 | 代码证据 | 说明 |
| --- | --- | --- | --- | --- | --- |
{TERMS}

### 2.5 相关文档与 SQL

{SQLLIST}

---

## 三、公共支撑

{SUPPORT}

---

## 四、权限与菜单

### 4.1 后端鉴权

| 范围 | 机制 | 说明 |
| --- | --- | --- |
{AUTH}

权限来源：`sys_menu.perms` 下发到前端，按钮用 `v-permi="['xxx']"` 控制可见；后端用 `@SaCheckPermission` 二次校验。完整列表见《{MODNAME}·权限矩阵》。

### 4.2 前端菜单与路由

| 菜单名 | 菜单 ID | 路由 path | 组件路径 | 权限码 |
| --- | --- | --- | --- | --- |
{MENUTAB}

### 4.3 典型排查顺序

1. 菜单不显示 → 查 `sys_menu.status='1'`、角色是否分配、`perms` 与 Controller 是否一致。
2. 按钮不可见但接口能调 → 前端 `v-permi` 的码写错。
3. 接口 403 但按钮可见 → 后端注解的码与菜单的码不一致。

---

## 五、业务模块详情

{SECTIONS}
'''

# ======================================================================================
# 二、算法仓五章正文
ALGO_SECTION = '''### 5.1 算法目录管理

#### 5.1.1 代码位置

| 层 | 位置 |
| --- | --- |
| Controller | `controller.AiConfigController` |
| 业务逻辑 | `service.impl.AiConfigServiceImpl` |
| DAO | `dao.impl.AiConfigDaoImpl` |
| 实体 | `domain.AiConfig` |
| 入参 / 出参 | `AiConfigBo` / `AiConfigVo`、`AlgoOptionVo` |
| 前端页面 | `plus-ui/src/views/business/algorithmgateway/algo/algo.vue` |
| 前端 API | `plus-ui/src/api/business/algorithmgateway/algo/algoApi.ts` |

#### 5.1.2 数据表 `b_ai_config`

| 字段 | 说明 |
| --- | --- |
| `id` | 雪花 ID |
| `config_name` | 算法名称，最长 100，与 `version` 组合唯一 |
| `version` | 版本号，形如 `1.0` / `2.1.3`，最多 4 段数字 |
| `scene_tags` | 适用场景，字典 `algo_scene` 多选逗号串 |
| `platform` | 算法平台标识，最长 20 |
| `api_url` | 接口地址，必须 `http://` 或 `https://` 开头 |
| `app_id` | 平台应用 ID |
| `app_key` | 平台密钥，`ENC:` 密文 |
| `region` | 区域码，两位大写字母 |
| `device_uuid` | 平台设备唯一标识 |
| `timeout` | 超时秒数 5 ~ 60 |
| `retry_times` | 重试次数 0 ~ 5 |
| `call_mode` | 0 同步 / 1 异步 |
| `status` | 0 草稿 / 1 启用 / 2 停用 |
| `remark` / `is_deleted` | 备注 / 逻辑删除 |

#### 5.1.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/fire/aiConfig/pageAiConfigs` | 分页查询 |
| GET | `/fire/aiConfig/getAiConfig/{id}` | 详情 |
| POST | `/fire/aiConfig/addAiConfig` | 新增 |
| PUT | `/fire/aiConfig/updateAiConfig` | 修改 |
| DELETE | `/fire/aiConfig/deleteAiConfigs/{ids}` | 批量删除 |
| PUT | `/fire/aiConfig/enableAiConfig/{id}` | 启用（同名称其它版本自动停用） |
| PUT | `/fire/aiConfig/disableAiConfig/{id}` | 停用（被策略引用时拒绝） |
| GET | `/fire/aiConfig/testAiConfig/{id}` | 测试连通性（免登录，IP 限流 10 次/分钟） |
| GET | `/fire/aiConfig/optionAiConfigs` | 下拉选项（含停用） |
| GET | `/fire/aiConfig/listAlgoOptions` | 可用算法下拉（只含启用中，按名称去重） |
| GET | `/fire/aiConfig/countStrategyReferences/{id}` | 统计被抽帧策略引用次数 |

#### 5.1.4 展示模块 ↔ 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 查询栏 · 算法名称 / 适用场景 / 状态 | `configName` / `sceneTags` / `status` | `pageAiConfigs` |
| 状态页签（全部 / 启用 / 停用 / 草稿） | `status` | `pageAiConfigs` |
| 列表 · 结果数 | `resultCount` | `pageAiConfigs`（`fillDerived` 派生） |
| 列表 · 被引用 | `referenceCount` | `pageAiConfigs`（`fillDerived` 派生） |
| 弹窗 · 接口地址 / 密钥 | `apiUrl` / `appKey` | `getAiConfig`（`appKey` 永远是 `******`） |
| 弹窗 · 测试连接 | — | `testAiConfig` |
| 删除前 | — | `countStrategyReferences` |

#### 5.1.5 取数逻辑

1. 分页按 `create_time` 倒序，条件为名称模糊、场景包含、状态相等、关键字匹配。
2. `fillDerived` 给每行补 `resultCount`（`b_ai_result` 中 `algo = configName` 的条数）与 `referenceCount`（`b_frame_strategy.algos` 含该名称的条数）。
3. `listAlgoOptions` 只查启用行，按名称去重返回 `{ label: 名称, value: 名称 }`。
4. `getEnabledByName` 按名称取启用行；同名称多启用属脏数据，取最新一条。

#### 5.1.6 枚举 · 字典

| 值 | 含义 | 字典 |
| --- | --- | --- |
| 0 / 1 / 2 | 草稿 / 启用 / 停用 | `algo_status` |
| 1 / 2 / 3 / 4 / 5 | 白天 / 夜间 / 林区 / 草场 / 多烟雾 | `algo_scene` |
| 0 / 1 | 同步 / 异步 | `algo_call_mode` |

#### 5.1.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-ALGO-01 | 名称 + 版本组合唯一；同名称可并存多版本，但同时只有一个启用 | `checkNameVersionUnique`、`disableSameName` |
| RULE-ALGO-02 | 启用某版本时同名称其它启用版本自动改成停用 | `AiConfigServiceImpl.enable` |
| RULE-ALGO-03 | 被通道抽帧策略引用时拒绝停用 | `AiConfigServiceImpl.disable` |
| RULE-ALGO-04 | 删除前依次拦截：算法结果 → 抽帧策略 → 告警规则 | `AiConfigServiceImpl.batchDelete` |
| RULE-ALGO-05 | 超时 5~60 秒、重试 0~5 次、区域码两位大写、版本最多 4 段数字 | `AiConfigBo` |
| RULE-ALGO-06 | 接口只回显 `******`；提交 `******` 表示密钥不变 | `maskAppKey`、`beforeSave` |
| RULE-ALGO-07 | 算法快照固定 10 键：`name/version/platform/apiUrl/appId/region/deviceUuid/timeout/retryTimes/callMode`；`appKey` 不进快照 | `FrameScheduleServiceImpl.buildAlgoItem` |
| RULE-ALGO-08 | 快照在生成任务时冻结，改配置不影响在途任务 | `FrameScheduleServiceImpl.applyAlgoSnapshot` |
| RULE-ALGO-09 | 测试连接只做 GET + `appId/appKey` 头，401/403 判为鉴权失败，不验证识别效果 | `testConnection` |

#### 5.1.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 算法目录 | `b_ai_config` | 不是算法文件仓库，不管理模型文件与算力 | `AiConfig.java` |
| 算法版本 | `version` 字符串 | 不做版本升级迁移，不做灰度 | `disableSameName` |
| 算法资产 | `b_algorithm_asset` | 只读，由执行端维护 | `AlgorithmAsset.java` |
| 自定义请求参数 | **无** | 10 个键写死在代码里 | `buildAlgoItem` |
| 自定义响应解析 | **无** | 只有结果编码字典 | `AiResult.java` |
| 熔断 / 主备切换 / 配额 | **不做** | 一通道只配一算法，切换会破坏「算法名→规则」唯一匹配 | 方案 05 第七章决策 |

#### 5.1.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 把「算法」定义为名称而非 ID | APSD-11 | `getEnabledByName` / `listAlgoOptions` | 引用方只存名称 | `AiConfigServiceImpl` | 改名即断链，需同步改引用 |
| 同名称只允许一个启用版本 | RF-09 | `enable` 内先 `disableSameName` | 唯一性由 Service 保证，不靠数据库索引 | `AiConfigServiceImpl.enable` | 并发启用可能短暂双启用 |
| 删除做三重引用拦截 | RF-11 | `batchDelete` → 结果 / 策略 / 规则计数 | 拒绝时把引用来源写进异常文案 | `AiConfigServiceImpl` | 新增拦截项时容易漏改 |
| 密钥只在 Service 内解密 | RF-02 | `maskAppKey` | VO 永不返回明文 | `AiConfigServiceImpl` | 测试连接若打日志可能带出请求头 |

**模块设计八问**

| 问题 | 回答 |
| --- | --- |
| ① 限界上下文 | 算法仓：管理算法能力目录，不承载调用执行 |
| ② 统一语言 | 算法 / 版本 / 平台 / 结果 / 结果类型 / 调用模式 |
| ③ 切分依据 | 按业务概念：算法、版本、结果 |
| ④ 实体与值对象 | 实体 `AiConfig`；值对象 `AlgoSnapshot` |
| ⑤ 聚合根与跨边界 | 聚合根 `AiConfig`；`AiResult` 按名称松散归属 |
| ⑥ 顺从者还是防腐层 | 对算法平台是**防腐层**，差异止于 `buildAlgoItem` 与 `AlgoRouteVo` |
| ⑦ 核心域还是通用子域 | 支撑子域 |
| ⑧ 接口表意 / 无副作用 | `enable` / `disable` 语义明确；`testConnection` 只读不写 |

**模块边界自检**

| 检查项 | 结论 |
| --- | --- |
| 是否写其它模块的表 | 否 |
| 是否读其它模块的表 | 只读 `b_frame_strategy.algos` 做引用计数 |
| 是否被其它模块直接读表 | 否，走 Service 暴露的方法 |
| 是否有循环依赖 | 无 |
| 对外稳定契约 | `listAlgoOptions`、`getEnabledByName`、`resolveAlgoSnapshots` |
| 内部实现是否外泄 | 无 |

### 5.2 算法结果字典

#### 5.2.1 代码位置

| 层 | 位置 |
| --- | --- |
| Controller | `controller.AiResultController` |
| 业务逻辑 | `service.impl.AiResultServiceImpl` |
| DAO | `dao.impl.AiResultDaoImpl` |
| 实体 | `domain.AiResult` |
| 入参 / 出参 | `AiResultBo` / `AiResultVo` |
| 前端页面 | `plus-ui/src/views/business/algorithmgateway/algoResult/algoResult.vue` |
| 前端 API | `plus-ui/src/api/business/algorithmgateway/algoResult/algoResultApi.ts` |

#### 5.2.2 数据表 `b_ai_result`

| 字段 | 说明 |
| --- | --- |
| `id` | 雪花 ID |
| `algo` | 算法名称（字符串，对应 `b_ai_config.config_name`） |
| `result_code` | 算法返回的结果编码 |
| `result_name` | 结果名称 |
| `meaning` | 业务含义 |
| `result_type` | 结果类型，字典 `algo_result_type` |
| `status` | 0 停用 / 1 启用 |
| `is_deleted` | 逻辑删除 |

#### 5.2.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/fire/algoResult/pageAlgoResults` | 分页 |
| GET | `/fire/algoResult/getAlgoResult/{id}` | 详情 |
| POST | `/fire/algoResult/addAlgoResult` | 新增 |
| PUT | `/fire/algoResult/updateAlgoResult` | 修改 |
| DELETE | `/fire/algoResult/deleteAlgoResults/{ids}` | 批量删除 |
| PUT | `/fire/algoResult/changeAlgoResultStatus/{id}/{status}` | 启用 / 停用 |
| GET | `/fire/algoResult/listEnabledResultsByAlgo` | 按算法取启用结果（告警规则页用） |
| GET | `/fire/algoResult/countResultReferences/{id}` | 统计被告警规则引用次数 |

#### 5.2.4 展示模块 ↔ 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 查询栏 · 算法 / 结果类型 | `algo` / `resultType` | `pageAlgoResults` |
| 列表 · 编码 / 名称 / 含义 / 类型 | `resultCode` / `resultName` / `meaning` / `resultType` | `pageAlgoResults` |
| 列表 · 被引用 | `ruleCount` | `pageAlgoResults` |
| 新增弹窗 · 算法下拉 | — | `listAlgoOptions` |

#### 5.2.5 取数逻辑

1. 分页按 `algo`、`result_code` 升序。
2. `ruleCount` 由 `b_alarm_rule.result_code` 按 `algo + result_code` 统计。
3. `listEnabledResultsByAlgo` 只返回该算法下 `status='1'` 的结果。

#### 5.2.6 枚举 · 字典

| 值 | 含义 | 字典 |
| --- | --- | --- |
| 1 / 2 / 3 / 4 | 火情类 / 烟雾类 / 非火情类 / 其他 | `algo_result_type` |
| 0 / 1 | 停用 / 启用 | `sys_normal_disable` |

#### 5.2.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-ALGO-10 | 同一算法下结果编码唯一 | `AiResultServiceImpl` 唯一性校验 |
| RULE-ALGO-11 | 一条结果只能被一条告警规则占用 | `AlarmRuleController.listOccupiedResults`、`getResultOccupant` |
| RULE-ALGO-12 | 被告警规则引用时拒绝删除 | `AiResultController.countResultReferences` |

#### 5.2.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 算法结果 | `b_ai_result` | 只是「编码 → 含义」字典，不含判定逻辑 | `AiResult.java` |
| 结果类型 | `result_type` | 4 类，不含等级与置信度门限 | `AlgoResultTypeEnum` |
| 响应字段映射 | **无** | 不配置「取响应 JSON 的哪个字段」 | 第八章边界 2 |

#### 5.2.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 用「算法 + 编码」定位结果 | APSD-11 | `listEnabledResultsByAlgo` | 结果表只认名称，不认 ID | `AiResultServiceImpl` | 算法改名需同步改 `algo` 列 |
| 一结果一规则互斥 | RF-09 | `listOccupiedResults` | 占用关系由告警规则持有 | `AlarmRuleServiceImpl` | 并发新增两条规则指向同一结果 |

**模块设计八问**

| 问题 | 回答 |
| --- | --- |
| ① 限界上下文 | 算法仓（与算法目录同上下文） |
| ② 统一语言 | 结果编码 / 结果名称 / 业务含义 / 结果类型 |
| ③ 切分依据 | 业务概念：结果字典 |
| ④ 实体与值对象 | 实体 `AiResult`；无值对象 |
| ⑤ 聚合根 | 无独立聚合，随算法名称归属 |
| ⑥ 依赖方向 | 对告警规则是**被依赖方**，不反向依赖 |
| ⑦ 子域归类 | 支撑子域 |
| ⑧ 表意接口 | `listEnabledResultsByAlgo` 表意明确 |

### 5.3 算法调用记录

#### 5.3.1 代码位置

| 层 | 位置 |
| --- | --- |
| Controller | `controller.AiCallLogController` |
| 业务逻辑 | `service.impl.AiCallLogServiceImpl` |
| DAO | `dao.impl.AiCallLogDaoImpl` |
| 实体 | `domain.AiCallLog` |
| 统计 SQL | `mapper.AiCallLogMapper` |
| 前端页面 | `plus-ui/src/views/business/algorithmgateway/callLog/callLog.vue` |

#### 5.3.2 数据表 `b_ai_call_log`

| 字段 | 说明 |
| --- | --- |
| `call_no` | 调用流水号 |
| `channel_id` / `channel_name` | 通道 |
| `device_code` | 设备编码 |
| `task_id` / `frame_no` | 抽帧任务与帧号 |
| `algo_name` / `algo_version` | 算法与版本 |
| `request_data` / `response_data` | 请求 / 响应原文 |
| `http_status` | HTTP 状态码 |
| `has_alarm` / `alarm_type` / `confidence` / `bbox` | 识别结论 |
| `success` | 是否成功 |
| `cost_time` | 耗时毫秒 |
| `retry_count` | 重试次数 |
| `ai_platform` | 平台标识 |
| `error_msg` | 原始错误 |
| `fail_reason` | 归一后的失败原因，见 5.3.6 |

#### 5.3.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/fire/aiCallLog/pageAiCallLogs` | 分页 |
| GET | `/fire/aiCallLog/getAiCallLog/{id}` | 详情 |
| DELETE | `/fire/aiCallLog/deleteAiCallLogs/{ids}` | 批量删除 |
| POST | `/fire/aiCallLog/exportAiCallLogs` | 导出 |
| GET | `/fire/aiCallLog/getAiCallStatistics` | 汇总统计 |
| GET | `/fire/aiCallLog/getDailyAiCallStatistics` | 按天统计 |
| GET | `/fire/aiCallLog/getFailReasonStatistics` | 失败原因分布 |

#### 5.3.4 展示模块 ↔ 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 指标卡 | 调用次数 / 成功率 / 平均耗时 | `getAiCallStatistics` |
| 趋势图 | 按天调用量 | `getDailyAiCallStatistics` |
| 失败原因分布 | 4 类计数 | `getFailReasonStatistics` |
| 列表 | 全部字段 | `pageAiCallLogs` |
| 详情 | 请求 / 响应原文 | `getAiCallLog` |

#### 5.3.5 取数逻辑

1. 分页按 `create_time` 倒序。
2. 成功率 = `success='1'` 条数 / 总条数；平均耗时取 `cost_time` 均值。
3. 失败原因统计按 `fail_reason` 分组计数。

#### 5.3.6 枚举 · 字典

| 值 | 含义 | 枚举 |
| --- | --- | --- |
| 1 | 超时 | `AiFailReasonEnum` |
| 2 | 服务不可达 | `AiFailReasonEnum` |
| 3 | 返回格式异常 | `AiFailReasonEnum` |
| 4 | 其他异常 | `AiFailReasonEnum` |

#### 5.3.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-ALGO-13 | 失败原因归一为 4 类，原始异常写 `error_msg` | `AiCallLogServiceImpl` 失败原因映射 |
| RULE-ALGO-14 | 调用记录只读展示与删除，不提供修改 | `AiCallLogController` 无 update 接口 |
| RULE-ALGO-15 | 不设保留期、不做定时清理 | 无对应 Job |

#### 5.3.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 调用记录 | `b_ai_call_log` | 不做链路追踪，不做请求重放 | `AiCallLogController` |

#### 5.3.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 失败原因归一到写入时 | RF-09 | 写入映射，读取分组 | 原始错误保留 | `AiCallLogServiceImpl` | 平台新增错误码会落到「其他异常」 |

**模块设计八问**

| 问题 | 回答 |
| --- | --- |
| ① 限界上下文 | 算法仓 |
| ② 统一语言 | 调用记录 / 调用流水号 / 失败原因 |
| ③ 切分依据 | 技术性记录，归属业务概念「算法调用」 |
| ④ 实体 | `AiCallLog` 一次性记录，无生命周期 |
| ⑤ 聚合根 | 无 |
| ⑥ 依赖方向 | 单向依赖算法目录，不被反向依赖 |
| ⑦ 子域归类 | 支撑子域 |
| ⑧ 表意接口 | 三个统计接口名即语义 |
'''


MODULES['算法仓'] = {
    'name': '算法仓',
    'spec_name': '算法仓·功能说明书.md',
    'spec': SPEC_HEAD,
    'base': 5,
    'sections': ALGO_SECTION,
    'head': {
        'TITLE': '算法仓·功能说明书',
        'CHANGELOG': '| 2026-12-07 | 首版建立：从 `algorithmgateway` 包反推，覆盖算法目录、结果字典、调用记录三块 | 代码盘点 |',
        'READ': (
            '- 本模块真正的设计约束只有两条：**「算法名称是业务主键」（DDD-02 统一语言）** 与 '
            '**「算法服务是外部系统，必须走防腐层」（DDD-27 ~ DDD-29）**。\n'
            '- 标注只在第一处出现时展开，后文只写编号，避免同一句话重复三遍。'
        ),
        'APSD': (
            '| APSD-01 | 复杂度守恒：把复杂度搬走，别指望它消失 | 变化点是否被关进一张表 | 平台、地址、密钥、超时全部收进 `b_ai_config` |\n'
            '| APSD-03 | 把变化的部分隔离出去 | 改接口地址是否需要动策略 | 不需要，策略只存算法名称 |\n'
            '| APSD-07 | 依赖抽象而非细节 | 调用方是否直接读配置表 | 抽帧侧通过 `IAlgoRouteService` / `resolveAlgoSnapshots` 取算法 |\n'
            '| APSD-11 | 同一概念只有一种表达 | 「算法」在几张表里是否同一个意思 | 全部是名称字符串 |'
        ),
        'RF': (
            '| RF-01 | 假抽象 | 是否只有一个实现却抽了三层 | 未出现，Service 层是必要的 |\n'
            '| RF-02 | 信息泄露 | 页面是否回显不该给的字段 | `appKey` 只回显 `******`，见 RULE-ALGO-06 |\n'
            '| RF-04 | 隐藏默认值 | 代码里是否写死业务默认值 | 超时、重试必须页面填，无隐藏默认值 |\n'
            '| RF-06 | 耦合过紧 | 是否直接读对方的表 | 抽帧侧只读 `b_frame_strategy.algos` 做引用计数 |\n'
            '| RF-09 | 重复知识 | 同一口径是否写在两处 | 唯一性只在 `config_name + version` 上定义 |\n'
            '| RF-11 | 一致性漂移 | 页面能改、后端不认 | 权限码与注解一一对应，见《权限矩阵》 |'
        ),
        'DDD': (
            '| DDD-01 | 限界上下文 | 算法能力目录；不承载调用执行（执行在数据采集面） |\n'
            '| DDD-02 | 统一语言 | 算法 / 版本 / 平台 / 结果 / 结果类型 / 调用模式 |\n'
            '| DDD-08 | 实体 | `AiConfig`（0 草稿 → 1 启用 → 2 停用） |\n'
            '| DDD-09 | 值对象 | 算法快照 `AlgoSnapshot(name, platform, assetId)`，随任务冻结 |\n'
            '| DDD-13 | 聚合 | 聚合根 = `AiConfig`；`AiResult` 按名称松散归属 |\n'
            '| DDD-27 ~ DDD-29 | 防腐层 | 平台差异止于 `buildAlgoItem` 与 `AlgoRouteVo` |\n'
            '| DDD-34 / DDD-35 | 核心域判定 | 支撑子域，不追求领域模型精细度 |\n'
            '| DDD-16 ~ DDD-18 | 表意接口 | `enable` / `disable` / `getEnabledByName` 名即语义 |'
        ),
        'FLOW': (
            '```\n'
            '【控制面】算法目录管理页\n'
            '    │  addAiConfig / updateAiConfig / enableAiConfig / disableAiConfig\n'
            '    ▼\n'
            'AiConfigServiceImpl ──写──▶ b_ai_config（名称, 版本, 平台, 地址, 密钥, 超时, 状态）\n'
            '    │\n'
            '    │  listAlgoOptions（只含启用中的算法，按名称去重）\n'
            '    ▼\n'
            '【控制面】抽帧策略配置页 ──选算法名称──▶ b_frame_strategy.algos（逗号分隔名称）\n'
            '    │\n'
            '    │  调度一轮：FrameScheduleServiceImpl.applyAlgoSnapshot\n'
            '    │     ├─ IAlgoRouteService.resolve(名称) ──▶ 平台 / 地址 / 超时 / 重试 / 调用模式\n'
            '    │     ├─ IAlgorithmAssetDao（执行端维护的资产表）查 assetId\n'
            '    │     └─ buildAlgoItem 组装固定 10 键快照\n'
            '    ▼\n'
            'b_frame_task（algo_names / algo_ids / algo_json 三串同序同长）\n'
            '    │  FrameTaskProducer ──▶ Kafka：frame-task\n'
            '    ▼\n'
            '【数据采集面】执行端抽帧 → 调算法服务 → 回写\n'
            '    ▼\n'
            'b_frame_grab_record（algo_name, algo_version, ai_has_alarm, ai_alarm_type, ai_confidence, ai_success）\n'
            '    ▼\n'
            'b_ai_call_log（请求 / 响应 / 耗时 / 失败原因）\n'
            '    │  FrameReportConsumer\n'
            '    ▼\n'
            'b_alarm_ticket（algo, alarm_type, algo_result_name）──▶ 告警记录；告警类型由 b_alarm_rule.result_code 决定\n'
            '```\n\n'
            '三条必须记住的事实：\n\n'
            '1. **算法名称是业务主键**。`b_alarm_rule.algo`、`b_frame_strategy.algos`、`b_ai_result.algo` 存的全是名称字符串，不是 ID。\n'
            '2. **同名称只能有一个启用版本**。启用某版本时同名其它版本自动停用，保证「算法名称 → 告警规则」唯一指向。\n'
            '3. **请求参数目前是固定 10 键**（RULE-ALGO-07），不是按算法自定义的；这是第八章边界 1 的来源。'
        ),
        'MODTAB': (
            '| 算法目录管理 | 算法仓 | `plus-ui/src/views/business/algorithmgateway/algo/algo.vue` | `AiConfigController`（`/fire/aiConfig`） | `b_ai_config`、`b_algorithm_asset` | 同名称多版本互斥、密钥加密与掩码、删除前三重引用拦截 | DDD-01、DDD-08、DDD-27 |\n'
            '| 算法结果字典 | 算法仓 | `plus-ui/src/views/business/algorithmgateway/algoResult/algoResult.vue` | `AiResultController`（`/fire/algoResult`） | `b_ai_result` | 一条结果只能被一条告警规则占用 | DDD-02、DDD-13 |\n'
            '| 算法调用记录 | 算法仓 | `plus-ui/src/views/business/algorithmgateway/callLog/callLog.vue` | `AiCallLogController`（`/fire/aiCallLog`） | `b_ai_call_log` | 失败原因归一为 4 类 | DDD-29 |'
        ),
        'BEDIR': (
            '`algorithmgateway` 包共 45 个 Java 文件，全部属本模块。\n\n'
            '| 目录 | 内容 |\n| --- | --- |\n'
            '| `controller` | `AiConfigController`、`AiResultController`、`AiCallLogController` |\n'
            '| `service` + `impl` | `IAiConfigService`、`IAiResultService`、`IAiCallLogService`、`IAlgoRouteService` |\n'
            '| `dao` + `impl` | `IAiConfigDao`、`IAiResultDao`、`IAiCallLogDao`、`IAlgorithmAssetDao` |\n'
            '| `domain` + `bo` + `vo` | `AiConfig`、`AiResult`、`AiCallLog`、`AlgorithmAsset` 及配套 Bo/Vo |\n'
            '| `mapper` | 四个 `BaseMapper`，只有 `AiCallLogMapper` 带统计 SQL |\n'
            '| `enums` | `AlgoStatusEnum`、`AlgoSceneEnum`、`AlgoCallModeEnum`、`AlgoResultTypeEnum`、`AiFailReasonEnum` |\n'
            '| `teleai` | `AiKeyCipher`（密钥加解密，与通知渠道共用 `ENC:` 前缀） |'
        ),
        'FEDIR': (
            '| 目录 | 内容 |\n| --- | --- |\n'
            '| `api/business/algorithmgateway/algo` | `algoApi.ts`、`algoTypes.ts` |\n'
            '| `api/business/algorithmgateway/algoResult` | `algoResultApi.ts`、`algoResultTypes.ts` |\n'
            '| `api/business/algorithmgateway/callLog` | `callLogApi.ts`、`callLogTypes.ts` |'
        ),
        'TERMS': (
            '| 算法目录 | `b_ai_config` 一行 | 直接对应 | 算法目录管理页 | `AiConfig.java` | 页面叫「算法目录管理」，表名仍是历史名 `b_ai_config` |\n'
            '| 算法 | `AiConfig.configName` | 同义映射 | `b_alarm_rule.algo`、`b_frame_strategy.algos` | `AiConfig.java` | 业务上的「算法」= 名称字符串 |\n'
            '| 算法版本 | `AiConfig.version` | 直接对应 | 同名称下唯一 | `AiConfigBo` 的 `@Pattern` | 形如 `1.0`、`2.1.3` |\n'
            '| 算法平台 | `AiConfig.platform` | 直接对应 | 自由文本，最长 20 | `AiConfigBo.platform` | 如 `teleai`、`dahua` |\n'
            '| 算法结果 | `b_ai_result` 一行 | 直接对应 | 算法结果页 | `AiResult.java` | 一份「算法 → 结果编码 → 中文含义」字典 |\n'
            '| 算法结果类型 | `AiResult.resultType` | 直接对应 | 字典 `algo_result_type` | `AlgoResultTypeEnum` | 1 火情 / 2 烟雾 / 3 非火情 / 4 其他 |\n'
            '| 调用模式 | `AiConfig.callMode` | 直接对应 | 同步 / 异步 | `AlgoCallModeEnum` | 0 同步 / 1 异步 |\n'
            '| 算法资产 | `b_algorithm_asset` 一行 | 部分实现 | 无独立页面 | `AlgorithmAsset.java` | 表由执行端维护，控制面只反查 `id` |\n'
            '| 输入参数构造 | **无** | 尚未实现 | — | `FrameScheduleServiceImpl.buildAlgoItem` 固定 10 键 | 见第八章边界 1 |\n'
            '| 输出参数构造 | **无** | 尚未实现 | — | `AiResult` 只有结果编码 | 见第八章边界 2 |\n'
            '| 算法快照 | `AlgoSnapshot(name, platform, assetId)` | 直接对应 | `b_frame_task.algo_json` | `AiConfigServiceImpl.resolveAlgoSnapshots` | 下发时冻结，不再回查配置 |'
        ),
        'SQLLIST': (
            '| 类型 | 位置 |\n| --- | --- |\n'
            '| 建表 / 改造脚本 | `sql/p8_batch3_algorithm_gateway.sql`、`sql/p14_batch9_ai_result.sql`、`sql/p23_batch18_frame_task_algo_ids.sql` |\n'
            '| 菜单与权限 | `sql/p8_batch3_algorithm_gateway.sql`（菜单 2220 / 2230 / 2240） |\n'
            '| 关联模块说明书 | 《通道抽帧策略·功能说明书》（引用方）、《告警管理·功能说明书》（规则占用结果） |'
        ),
        'SUPPORT': (
            '### 3.1 算法路由服务 `IAlgoRouteService`\n\n'
            '| 项 | 内容 |\n| --- | --- |\n'
            '| 后端 | `IAlgoRouteService` / `AlgoRouteServiceImpl` |\n'
            '| 入参 | 算法名称 `algoName` |\n'
            '| 出参 | `AlgoRouteVo{ id, algoName, algoVersion, platform, apiUrl, timeout, retryTimes, callMode }` |\n'
            '| 异常 | 未配置 → `未配置启用的算法，请先在「算法目录管理」中启用一个算法版本`；配了但没启用 → `算法「X」没有启用中的版本，请先启用后再使用` |\n\n'
            '**3.1 设计要点**\n\n'
            '| 设计动作 | 依据 | 残余风险 | 通用性核对 |\n| --- | --- | --- | --- |\n'
            '| 用算法名称查启用版本，不让调用方传 ID | APSD-11 | 名称被改时调用方全部失效 | 与 `b_alarm_rule.algo` 同口径，可复用 |\n'
            '| 目前全仓无业务调用方 | — | 抽帧侧另走 `resolveAlgoSnapshots`，等于两条取算法的路 | 见第八章边界 3 |\n\n'
            '### 3.2 密钥加解密 `AiKeyCipher`\n\n'
            '| 项 | 内容 |\n| --- | --- |\n'
            '| 后端 | `teleai.AiKeyCipher` |\n'
            '| 存储形态 | 密文以 `ENC:` 前缀存 `b_ai_config.app_key` |\n'
            '| 页面形态 | `AiConfigVo.appKey` 固定返回 `******`（`AiConfigServiceImpl.APP_KEY_MASK`） |\n'
            '| 共用范围 | 通知渠道凭证复用同一套 `ENC:` 约定 |\n\n'
            '**3.2 设计要点**\n\n'
            '| 设计动作 | 依据 | 残余风险 | 通用性核对 |\n| --- | --- | --- | --- |\n'
            '| 只在 Service 内解密，VO 永不返回明文 | RF-02 | 更新时提交 `******` 需识别为「不变」，否则会被当成新密钥 | 通知渠道同款处理 |'
        ),
        'AUTH': (
            '| 算法目录 | `@SaCheckPermission("fire:aiConfig:query/add/update/delete")` | 权限码前缀沿用历史的 `fire:`，未随目录改名 |\n'
            '| 算法结果 | `@SaCheckPermission("fire:algoResult:query/add/update/delete")` | 「按算法列启用结果」允许 `workorder:alarmRule:query` 或 `fire:algoResult:query` |\n'
            '| 调用记录 | `@SaCheckPermission("fire:aiCallLog:query/delete/export")` | — |\n'
            '| 测试连接 | `@SaIgnore` + `@RateLimiter(time=60, count=10, limitType=LimitType.IP)` | 免登录，只验证地址可达与鉴权头是否被接受 |'
        ),
        'MENUTAB': (
            '| 算法目录管理 | 2220 | `algo` | `business/algorithmgateway/algo/algo` | `fire:aiConfig:query` |\n'
            '| 算法结果 | 2230 | `algoResult` | `business/algorithmgateway/algoResult/algoResult` | `fire:algoResult:query` |\n'
            '| 算法调用记录 | 2240 | `callLog` | `business/algorithmgateway/callLog/callLog` | `fire:aiCallLog:query` |'
        ),
    },
    'check': {
        'LAYER': 'Controller 只注入 Service，未注入 DAO — 符合',
        'WRAPPER': '查询条件全在 `AiConfigDaoImpl.buildQueryWrapper` — 符合',
        'CONVERT': 'Service 内统一用 `MapstructUtils.convert()` — 符合',
        'RETURN': '返回 `R<AiConfigVo>` / `PageResult<AiConfigVo>` — 符合',
        'NAMING': '「算法」= 名称，与告警规则、抽帧策略同口径 — 符合',
        'MAGIC': '`APP_KEY_MASK` 已常量化；`buildAlgoItem` 的 10 个键为字面量，属待改造项 — 部分符合',
        'COMMENT': '未发现需求编号类注释 — 符合',
        'BOUNDARY': '跨模块只通过 Service，未直接写对方表 — 符合',
    },
    'sect8': (
        '| 输入参数构造缺失 | 请求体固定 10 键，由 `buildAlgoItem` 硬编码 | 换平台或换参数结构必须改代码发版 | RF-04 | '
        '按算法配置输入参数清单后由配置驱动组装 |\n'
        '| 输出参数构造缺失 | 只认 `result_code`，响应里其他字段靠平台差异硬编码 | 新平台返回结构不同就得改执行端 | RF-06 | '
        '按算法配置响应字段映射（编码 / 置信度 / 目标框） |\n'
        '| 路由服务无人调用 | `IAlgoRouteService` 全仓零调用 | 两条取算法的路并存，口径可能漂移 | RF-09 | '
        '抽帧侧统一走 `IAlgoRouteService`，或删除该方法 |\n'
        '| 权限码与目录名不一致 | 权限码仍是 `fire:aiConfig:*` / `fire:algoResult:*` | 与包名 `algorithmgateway` 对不上，排查时容易找错模块 | RF-11 | '
        '统一改名并同步 `sys_menu` 与前端 `v-permi` |\n'
        '| 算法资产无控制面入口 | `b_algorithm_asset` 只能看不能维护 | 执行端未上报时 `algo_ids` 留空 | RF-01 | '
        '补只读列表页或在算法目录页展示资产匹配结果 |\n'
        '| 并发启用可能双启用 | `disableSameName` 与 `enable` 未在同一事务内加锁 | 极短窗口内同名称两个版本同时启用 | RF-11 | '
        '改为同一事务 + 按名称加分布式锁 |\n'
    ),
    'calibers': (
        '| DICT-ALGO-01 | 算法状态字典 | 0 草稿 / 1 启用 / 2 停用 | 5.1.6 | `AlgoStatusEnum` | DDD-02 | 列表页签、启停按钮 |\n'
        '| DICT-ALGO-02 | 适用场景字典 | 白天 / 夜间 / 林区 / 草场 / 多烟雾 | 5.1.6 | `AlgoSceneEnum` | DDD-02 | 算法目录查询与展示 |\n'
        '| DICT-ALGO-03 | 结果类型字典 | 火情类 / 烟雾类 / 非火情类 / 其他 | 5.2.6 | `AlgoResultTypeEnum` | DDD-02 | 结果列表筛选 |\n'
        '| RULE-ALGO-01 | 名称 + 版本唯一 | 同名称可多版本，同时仅一个启用 | 5.1.7 | `AiConfigServiceImpl` | RF-09 | 算法目录、告警规则、抽帧策略 |\n'
        '| RULE-ALGO-07 | 算法快照 10 键 | 见 5.1.7 | 5.1.7 | `FrameScheduleServiceImpl.buildAlgoItem` | APSD-03 | 抽帧任务下发 |\n'
        '| RULE-ALGO-11 | 一结果一规则 | 一条结果只能被一条规则占用 | 5.2.7 | `AlarmRuleServiceImpl` | RF-09 | 告警规则新增与修改 |\n'
    ),
    'perm': {
        'intro': '权限码分两套命名空间：算法目录与调用记录沿用历史的 `fire:`，算法结果也是 `fire:`；页面路径在 `business/algorithmgateway` 下。'
                 '下表逐条列出 Controller 注解与菜单 `perms` 的对应关系。',
        'tables': [
            {
                'title': '后端接口鉴权',
                'cols': ['接口', '方法', '权限码（`@SaCheckPermission`）', '备注'],
                'rows': [
                    ['`/fire/aiConfig/pageAiConfigs`', 'GET', '`fire:aiConfig:query`', ''],
                    ['`/fire/aiConfig/getAiConfig/{id}`', 'GET', '`fire:aiConfig:query`', ''],
                    ['`/fire/aiConfig/addAiConfig`', 'POST', '`fire:aiConfig:add`', '`@RepeatSubmit`'],
                    ['`/fire/aiConfig/updateAiConfig`', 'PUT', '`fire:aiConfig:update`', '`@RepeatSubmit`'],
                    ['`/fire/aiConfig/deleteAiConfigs/{ids}`', 'DELETE', '`fire:aiConfig:delete`', ''],
                    ['`/fire/aiConfig/enableAiConfig/{id}`', 'PUT', '`fire:aiConfig:update`', ''],
                    ['`/fire/aiConfig/disableAiConfig/{id}`', 'PUT', '`fire:aiConfig:update`', ''],
                    ['`/fire/aiConfig/testAiConfig/{id}`', 'GET', '**免鉴权**', '`@SaIgnore` + IP 限流 10 次/分钟'],
                    ['`/fire/aiConfig/optionAiConfigs`', 'GET', '`fire:aiConfig:query`', ''],
                    ['`/fire/aiConfig/listAlgoOptions`', 'GET', '`fire:aiConfig:query`', ''],
                    ['`/fire/aiConfig/countStrategyReferences/{id}`', 'GET', '`fire:aiConfig:query`', ''],
                    ['`/fire/algoResult/pageAlgoResults`', 'GET', '`fire:algoResult:query`', ''],
                    ['`/fire/algoResult/getAlgoResult/{id}`', 'GET', '`fire:algoResult:query`', ''],
                    ['`/fire/algoResult/addAlgoResult`', 'POST', '`fire:algoResult:add`', ''],
                    ['`/fire/algoResult/updateAlgoResult`', 'PUT', '`fire:algoResult:update`', ''],
                    ['`/fire/algoResult/deleteAlgoResults/{ids}`', 'DELETE', '`fire:algoResult:delete`', ''],
                    ['`/fire/algoResult/changeAlgoResultStatus/{id}/{status}`', 'PUT', '`fire:algoResult:update`', ''],
                    ['`/fire/algoResult/listEnabledResultsByAlgo`', 'GET', '`fire:algoResult:query` **或** `workorder:alarmRule:query`', '`SaMode.OR`'],
                    ['`/fire/algoResult/countResultReferences/{id}`', 'GET', '`fire:algoResult:query`', ''],
                    ['`/fire/aiCallLog/pageAiCallLogs`', 'GET', '`fire:aiCallLog:query`', ''],
                    ['`/fire/aiCallLog/getAiCallLog/{id}`', 'GET', '`fire:aiCallLog:query`', ''],
                    ['`/fire/aiCallLog/deleteAiCallLogs/{ids}`', 'DELETE', '`fire:aiCallLog:delete`', ''],
                    ['`/fire/aiCallLog/exportAiCallLogs`', 'POST', '`fire:aiCallLog:export`', ''],
                    ['`/fire/aiCallLog/getAiCallStatistics`', 'GET', '`fire:aiCallLog:query`', ''],
                    ['`/fire/aiCallLog/getDailyAiCallStatistics`', 'GET', '`fire:aiCallLog:query`', ''],
                    ['`/fire/aiCallLog/getFailReasonStatistics`', 'GET', '`fire:aiCallLog:query`', ''],
                ],
            },
            {
                'title': '菜单与按钮权限码',
                'cols': ['页面 / 按钮', '菜单 ID', '权限码', '前端控制'],
                'rows': [
                    ['算法目录管理', '2220', '`fire:aiConfig:query`', '菜单可见性'],
                    ['算法结果', '2230', '`fire:algoResult:query`', '菜单可见性'],
                    ['算法调用记录', '2240', '`fire:aiCallLog:query`', '菜单可见性'],
                    ['算法目录 · 新增', '—', '`fire:aiConfig:add`', '`v-permi`'],
                    ['算法目录 · 修改 / 启停 / 删除', '—', '`fire:aiConfig:update` / `fire:aiConfig:delete`', '`v-permi`'],
                    ['算法结果 · 增删改', '—', '`fire:algoResult:add/update/delete`', '`v-permi`'],
                ],
            },
        ],
        'roles': '本项目未使用固定角色，权限码按 `sys_role` 自由组合。实现侧必须满足：\n\n'
                 '| 能力 | 需要的权限码 |\n| --- | --- |\n'
                 '| 只读查看算法目录 | `fire:aiConfig:query` |\n'
                 '| 维护算法目录 | `fire:aiConfig:add` + `fire:aiConfig:update` |\n'
                 '| 维护算法结果 | `fire:algoResult:add` + `fire:algoResult:update` + `fire:algoResult:delete` |\n'
                 '| 排查调用问题 | `fire:aiCallLog:query` |\n',
        'audit': (
            '| 核对项 | 结论 |\n| --- | --- |\n'
            '| 每个 Controller 方法都有权限注解或有明确的免鉴权理由 | 通过（`testAiConfig` 免鉴权理由：只验证连通性并限流） |\n'
            '| 前端 `v-permi` 与后端注解一致 | 通过 |\n'
            '| 菜单 `perms` 与后端 `query` 码一致 | **不通过**：`sql/p8_batch3_algorithm_gateway.sql` 只写了 `fire:algo:view` 与 `fire:algoResult:*`，'
            '`fire:aiConfig:*`、`fire:aiCallLog:*` 未在任何 SQL 中出现，需补菜单脚本 |\n'
            '| 是否存在无权限校验的写接口 | 无 |\n'
        ),
    },
}


# ======================================================================================
# 三、告警管理
# ======================================================================================
ALARM_SECTION = '### 5.1 告警记录\n\n#### 5.1.1 代码位置\n\n| 层 | 位置 |\n| --- | --- |\n| Controller | `workorder.controller.AlarmTicketController` |\n| 业务逻辑 | `workorder.service.impl.AlarmTicketServiceImpl` |\n| DAO | `workorder.dao.impl.AlarmTicketDaoImpl` |\n| 实体 | `workorder.domain.AlarmTicket`（`b_alarm_ticket`） |\n| 入参 / 出参 | `AlarmTicketBo` / `AlarmTicketVo`、`AlarmTicketStatisticsVo`、`AlarmTicketAckVo` |\n| Mapper | `workorder.mapper.AlarmTicketMapper` |\n| 前端页面 | `plus-ui/src/views/business/work-order/alarmRealtime/alarmRealtime.vue` |\n| 前端 API | `plus-ui/src/api/business/work-order/alarmRealtime/alarmRealtimeApi.ts` |\n\n#### 5.1.2 数据表 `b_alarm_ticket`\n\n| 字段 | 说明 |\n| --- | --- |\n| `ticket_no` | 告警单号 |\n| `channel_id` / `channel_code` / `channel_name` | 通道（即设备），由执行端回调带入 |\n| `region_name` | 防区名称 |\n| `alarm_time` | 告警时间 |\n| `algo` / `alarm_type` / `algo_result_name` | 算法名称 / 告警类型 / 结果名称 |\n| `group_id` / `group_name` | 设备所属分组（生成时冻结） |\n| `frame_no` / `frame_time` / `frame_path` / `image_url` | 帧号 / 帧时间 / 帧地址 / 抓图地址 |\n| `match_rule_id` / `match_rule_name` | 命中的告警规则 |\n| `hit_count` / `suppressed` | 命中次数 / 是否被合并抑制 |\n| `bbox` / `ai_confidence` / `ai_response` | 目标框 / 置信度 / 算法原始响应 |\n| `level` | 告警等级，见 5.1.6 |\n| `status` | 0 待复核 / 1 已确认 / 2 误报 / 3 已派单 / 4 已闭环 |\n| `audit_user_id` / `audit_user_name` / `audit_time` / `audit_opinion` | 复核人 / 复核时间 / 复核意见 |\n| `false_reason` | 误报原因 |\n| `work_order_id` | 关联工单 ID（确认后回填） |\n| `assignee_user_id` / `assignee_user_name` / `assign_time` | 处置人 / 派单时间 |\n| `close_time` | 闭环时间 |\n| `route_area_id` / `route_area_name` / `route_user_id` / `route_user_name` / `route_time` | 派单对象快照（区域或人） |\n| `claim_user_id` / `claim_user_name` / `claim_time` / `pool_flag` | 抢单信息 / 是否公共池 |\n\n#### 5.1.3 接口清单\n\n| 方法 | 路径 | 说明 |\n| --- | --- | --- |\n| GET | `/workorder/alarmTicket/pageAlarmTickets` | 分页查询（待复核 / 全部） |\n| GET | `/workorder/alarmTicket/getAlarmTicket/{id}` | 详情 |\n| POST | `/workorder/alarmTicket/receiveAlarmResult` | 执行端回调写入告警（免登录，签名校验） |\n| PUT | `/workorder/alarmTicket/confirmAlarmTicket` | 确认火情（生成工单） |\n| PUT | `/workorder/alarmTicket/markFalseAlarmTicket` | 标记误报 |\n| PUT | `/workorder/alarmTicket/batchMarkFalseAlarmTicket` | 批量标记误报 |\n| PUT | `/workorder/alarmTicket/claimPoolAlarmTicket/{ticketId}` | 公共池抢单 |\n| GET | `/workorder/alarmTicket/getTicketStatistics` | 顶栏统计 |\n| POST | `/workorder/alarmTicket/exportAlarmTickets` | 导出 |\n| GET | `/workorder/alarmTicket/latestAlarm` | 最新一条告警（用于大屏联动） |\n\n#### 5.1.4 展示模块 ↔ 接口对照\n\n| 页面区域 | 字段 | 接口 |\n| --- | --- | --- |\n| 顶栏统计（待复核 / 已确认 / 误报） | `pendingCount` / `confirmedCount` / `falseCount` | `getTicketStatistics` |\n| 查询栏 · 告警单号 / 通道 / 防区 / 等级 / 状态 | 对应 BO 字段 | `pageAlarmTickets` |\n| 列表 · 设备分组 | `groupName` | `pageAlarmTickets` |\n| 列表 · 分组无负责人提示 | `groupOwnerMissingFlag` | `pageAlarmTickets` |\n| 确认弹窗 · 处置人 | `assigneeUserId` / `assigneeUserName` | `confirmAlarmTicket` |\n| 确认弹窗 · 审核人 | `auditorUserId` / `auditorUserName` | `confirmAlarmTicket` |\n\n#### 5.1.5 取数逻辑\n\n1. 分页默认查「待复核」，`reviewScope` 控制已复核视图；按 `alarm_time` 倒序。\n2. `fillDerived` 补 `groupOwnerMissingFlag`：待复核且该分组 `b_device_group.owner_user_ids` 为空时为 1，页面显示红字「无负责人」。\n3. 统计接口按 `status` 分组合计，`pendingCount` 用于前端判断是否需要弹窗提醒。\n4. 分组负责人解析走 `parseOwnerIds` → `resolveOwnerUser`，取第一个有效用户。\n\n#### 5.1.6 枚举 · 字典\n\n| 值 | 含义 | 枚举 / 字典 |\n| --- | --- | --- |\n| 0 / 1 / 2 / 3 / 4 | 待复核 / 已确认 / 误报 / 已派单 / 已闭环 | `AlarmTicketStatusEnum` |\n| 1 / 2 / 3 | 一般 / 重要 / 紧急 | `AlarmLevelEnum` |\n| 0 / 1 | 未抑制 / 已抑制 | `SuppressedFlagEnum` |\n\n#### 5.1.7 业务规则\n\n| 编号 | 规则 | 代码证据 |\n| --- | --- | --- |\n| RULE-ALM-01 | 告警由执行端回调创建，控制面不能手工新建 | 无 add 接口 |\n| RULE-ALM-02 | 只有「待复核」可确认或标记误报；确认后状态变「已派单」 | `AlarmTicketServiceImpl.confirmAlarmTicket` |\n| RULE-ALM-03 | 确认火情必须同时指定处置人与审核人，且两人不能相同 | 前端 `submitConfirm` + 后端 `confirmAlarmTicket` 校验 |\n| RULE-ALM-04 | 分组配置了负责人时，确认弹窗默认带出该负责人作为处置人，允许改选 | 见第八章边界 1（当前未实现默认带出） |\n| RULE-ALM-05 | 分组没有负责人时仍然可以确认，但列表行显示「无负责人」提醒 | `groupOwnerMissingFlag` |\n| RULE-ALM-06 | 工单状态变化回写告警：工单完成时告警置「已闭环」 | `WorkOrderServiceImpl` 回写 |\n| RULE-ALM-07 | 公共池告警可被抢单，抢单即认领并写入 `claim_user_id` | `claimPoolAlarmTicket` |\n\n#### 5.1.8 业务术语别名与能力边界\n\n| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |\n| --- | --- | --- | --- |\n| 告警记录 | `b_alarm_ticket` | 只记录火情类判定为告警的结果，非火情结果不进告警 | `receiveAlarmResult` |\n| 确认火情 | `confirmAlarmTicket` | 同时生成工单，不能只确认不派单 | `AlarmTicketServiceImpl` |\n| 声音提醒 | `alarmRealtime.vue` 的 `soundEnabled` + Web Audio 蜂鸣 | 只在待在浏览器标签页内生效；**建议删除**，见第八章边界 2 | `alarmRealtime.vue` |\n| 顶栏刷新按钮 | `alarmRealtime.vue` 的手动刷新按钮 | 与 30 秒自动刷新重复；**建议删除**，见第八章边界 3 | `alarmRealtime.vue` |\n\n#### 5.1.9 设计要点\n\n| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |\n| --- | --- | --- | --- | --- | --- |\n| 告警只由执行端回调产生 | APSD-03 | `receiveAlarmResult` | 控制面不构造告警 | `AlarmTicketServiceImpl` | 回调无幂等键时可能重复建单 |\n| 确认与建单在同一个事务里 | RF-11 | `confirmAlarmTicket` 一次写两张表 | 告警与工单强一致 | `AlarmTicketServiceImpl.confirmAlarmTicket` | 事务过大时锁竞争 |\n| 分组负责人只做提示不做强校验 | DDD-34 | `groupOwnerMissingFlag` | 负责人归属设备分组 | `AlarmTicketServiceImpl.fillDerived` | 提示容易被忽略 |\n\n**模块设计八问**\n\n| 问题 | 回答 |\n| --- | --- |\n| ① 限界上下文 | 告警（与工单同属一个业务上下文，但按页面切模块） |\n| ② 统一语言 | 告警 / 确认 / 误报 / 复核 / 处置人 / 审核人 |\n| ③ 切分依据 | 按业务概念：告警记录 |\n| ④ 实体 | `AlarmTicket`，状态 0~4 |\n| ⑤ 聚合根 | `AlarmTicket` 是聚合根，`WorkOrder` 是另一个聚合根，二者通过 ID 关联 |\n| ⑥ 依赖方向 | 告警 → 工单（单向生成），工单不反向读告警表 |\n| ⑦ 子域归类 | 核心子域 |\n| ⑧ 表意接口 | `confirm` / `markFalse` / `claim` 语义清楚 |\n\n**模块边界自检**\n\n| 检查项 | 结论 |\n| --- | --- |\n| 是否写其它模块的表 | 写 `b_work_order`（确认时建单），同一事务 |\n| 是否读其它模块的表 | 读 `b_device_group` 取负责人 |\n| 是否有循环依赖 | 工单回写告警状态，但通过 Service 调用，不读表 |\n| 对外稳定契约 | `receiveAlarmResult`、`confirmAlarmTicket` |\n| 内部实现是否外泄 | 无 |\n\n### 5.2 告警规则\n\n#### 5.2.1 代码位置\n\n| 层 | 位置 |\n| --- | --- |\n| Controller | `workorder.controller.AlarmRuleController` |\n| 业务逻辑 | `workorder.service.impl.AlarmRuleServiceImpl` |\n| DAO | `workorder.dao.impl.AlarmRuleDaoImpl` |\n| 实体 | `workorder.domain.AlarmRule`（`b_alarm_rule`） |\n| 入参 / 出参 | `AlarmRuleBo` / `AlarmRuleVo` |\n| 前端页面 | `plus-ui/src/views/business/work-order/alarmRule/alarmRule.vue` |\n| 前端 API | `plus-ui/src/api/business/work-order/alarmRule/alarmRuleApi.ts` |\n\n#### 5.2.2 数据表 `b_alarm_rule`\n\n| 字段 | 说明 |\n| --- | --- |\n| `rule_name` | 规则名称 |\n| `algo` | 算法名称（字符串，与 `b_ai_config.config_name` 关联） |\n| `alarm_type` | 该规则判定的告警类型 |\n| `result_code` | 占用 `b_ai_result` 的哪个结果编码，一条结果只能被一条规则占用 |\n| `level` | 命中后生成的告警等级 |\n| `min_confidence` | 置信度门限 |\n| `merge_seconds` | 合并抑制窗口（秒） |\n| `channel_ids` | 生效通道（逗号分隔，空表示全部） |\n| `status` | 0 停用 / 1 启用 |\n\n#### 5.2.3 接口清单\n\n| 方法 | 路径 | 说明 |\n| --- | --- | --- |\n| GET | `/workorder/alarmRule/pageAlarmRules` | 分页 |\n| GET | `/workorder/alarmRule/getAlarmRule/{id}` | 详情 |\n| POST | `/workorder/alarmRule/addAlarmRule` | 新增 |\n| PUT | `/workorder/alarmRule/updateAlarmRule` | 修改 |\n| DELETE | `/workorder/alarmRule/deleteAlarmRules/{ids}` | 批量删除 |\n| PUT | `/workorder/alarmRule/updateRuleStatus/{id}/{status}` | 启用 / 停用 |\n| GET | `/workorder/alarmRule/listOccupiedResults` | 已被占用结果的清单 |\n| GET | `/workorder/alarmRule/getResultOccupant` | 查询某结果的占用者 |\n| GET | `/workorder/alarmRule/listEnabledChannels` | 生效通道下拉 |\n\n#### 5.2.4 展示模块 ↔ 接口对照\n\n| 页面区域 | 字段 | 接口 |\n| --- | --- | --- |\n| 查询栏 · 规则名称 / 算法 / 状态 | 对应 BO 字段 | `pageAlarmRules` |\n| 弹窗 · 算法下拉 | `algo` | `listAlgoOptions`（算法仓） |\n| 弹窗 · 结果编码下拉 | `resultCode` | `listEnabledResultsByAlgo` + `listOccupiedResults` 过滤 |\n| 弹窗 · 生效通道 | `channelIds` | `listEnabledChannels` |\n\n#### 5.2.5 取数逻辑\n\n1. 分页按 `create_time` 倒序。\n2. 结果编码下拉先按算法取启用结果，再剔除 `listOccupiedResults` 中已被其它规则占用的编码（编辑时放行自己占用的那条）。\n3. 生效通道为空表示全部通道生效。\n\n#### 5.2.6 枚举 · 字典\n\n| 值 | 含义 | 枚举 |\n| --- | --- | --- |\n| 1 / 2 / 3 | 一般 / 重要 / 紧急 | `AlarmLevelEnum` |\n| 0 / 1 | 停用 / 启用 | `sys_normal_disable` |\n\n#### 5.2.7 业务规则\n\n| 编号 | 规则 | 代码证据 |\n| --- | --- | --- |\n| RULE-ALM-08 | 同一「算法 + 结果编码」只能被一条规则占用 | `listOccupiedResults` |\n| RULE-ALM-09 | 命中判定：`置信度 ≥ min_confidence` 且结果属于本规则占用的编码 | 执行端判定后回写 `has_alarm` |\n| RULE-ALM-10 | 同一通道、同一规则在 `merge_seconds` 内重复命中会被抑制，`hit_count` 累加 | `suppressed` 字段 |\n| RULE-ALM-11 | 停用的规则不参与判定，但已有告警不受影响 | `updateRuleStatus` |\n\n#### 5.2.8 业务术语别名与能力边界\n\n| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |\n| --- | --- | --- | --- |\n| 告警规则 | `b_alarm_rule` | 规则只决定「是否告警 + 等级」，不决定去向 | `AlarmRuleServiceImpl` |\n| 合并抑制 | `merge_seconds` | 只按时间窗合并，不做跨通道合并 | `suppressed` |\n\n#### 5.2.9 设计要点\n\n| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |\n| --- | --- | --- | --- | --- | --- |\n| 结果占用关系写进规则表 | APSD-11 | `listOccupiedResults` | 占用由规则持有 | `AlarmRuleServiceImpl` | 并发新增两条规则指向同一结果 |\n| 规则不携带去向 | APSD-03 | 无接收人字段 | 去向在确认火情时才决定 | `AlarmRule.java` | 无 |\n\n**模块设计八问**\n\n| 问 | 回答 |\n| --- | --- |\n| ① 限界上下文 | 告警 |\n| ② 统一语言 | 规则 / 占用 / 合并抑制 |\n| ③ 切分依据 | 业务概念：判定规则 |\n| ④ 实体 | `AlarmRule` |\n| ⑤ 聚合根 | `AlarmRule` |\n| ⑥ 依赖方向 | 依赖算法仓（算法与结果），不反向 |\n| ⑦ 子域归类 | 核心子域 |\n| ⑧ 表意接口 | `listOccupiedResults` 语义明确 |\n\n### 5.3 告警统计\n\n#### 5.3.1 代码位置\n\n| 层 | 位置 |\n| --- | --- |\n| Controller | `workorder.controller.AlarmStatController` |\n| 业务逻辑 | `workorder.service.impl.AlarmStatServiceImpl` |\n| 实体 / 出参 | `AlarmGroupStatVo`、`AlarmOverallStatVo`、`AlarmTrendVo` |\n| 前端页面 | `plus-ui/src/views/business/work-order/alarmStat/alarmStat.vue` |\n| 前端 API | `plus-ui/src/api/business/work-order/alarmStat/alarmStatApi.ts` |\n\n#### 5.3.2 数据表\n\n只读统计，不单独建表；数据源为 `b_alarm_ticket`、`b_device_group`、`b_frame_grab_record`。\n\n#### 5.3.3 接口清单\n\n| 方法 | 路径 | 说明 |\n| --- | --- | --- |\n| GET | `/workorder/alarmStat/getGroupStatistics?days=` | 按分组统计 |\n| GET | `/workorder/alarmStat/getOverallStatistics?days=` | 总体统计 |\n| GET | `/workorder/alarmStat/getAlarmTrend?days=` | 趋势 |\n| POST | `/workorder/alarmStat/exportGroupStatistics` | 导出分组统计 |\n\n#### 5.3.4 展示模块 ↔ 接口对照\n\n| 页面区域 | 字段 | 接口 |\n| --- | --- | --- |\n| 总体指标卡 | 总告警 / 已确认 / 误报 / 确认率 | `getOverallStatistics` |\n| 分组排行 | `groupName` / `ownerNames` / 各状态计数 | `getGroupStatistics` |\n| 趋势图 | 按天计数 | `getAlarmTrend` |\n\n#### 5.3.5 取数逻辑\n\n1. `days` 默认 7，统计区间为 `[今天-days+1 00:00, 现在]`。\n2. 确认率 = 已确认数 / 总告警数，分母为 0 时返回 0。\n3. `ownerNames` 由分组 `owner_user_ids` 逗号切分后转姓名。\n\n#### 5.3.6 枚举 · 字典\n\n与 5.1.6 一致，不重复定义。\n\n#### 5.3.7 业务规则\n\n| 编号 | 规则 | 代码证据 |\n| --- | --- | --- |\n| RULE-ALM-12 | 统计口径以告警时间 `alarm_time` 为准，不以创建时间 | `AlarmStatServiceImpl` |\n| RULE-ALM-13 | 统计只读，不允许修改历史统计结果 | 无写接口 |\n\n#### 5.3.8 业务术语别名与能力边界\n\n| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |\n| --- | --- | --- | --- |\n| 告警统计 | `AlarmStatServiceImpl` | 只统计告警，不含工单处理时长 | `AlarmStatController` |\n\n#### 5.3.9 设计要点\n\n| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |\n| --- | --- | --- | --- | --- | --- |\n| 实时汇总，不建中间表 | APSD-01 | 一次 SQL 分组 | 无冗余数据 | `AlarmStatServiceImpl` | 数据量大时查询变慢 |\n\n**模块设计八问**\n\n| 问 | 回答 |\n| --- | --- |\n| ① 限界上下文 | 告警 |\n| ② 统一语言 | 确认率 / 分组排行 |\n| ③ 切分依据 | 业务概念：统计视图 |\n| ④ 实体 | 无实体，只有读模型 |\n| ⑤ 聚合根 | 无 |\n| ⑥ 依赖方向 | 只读告警表 |\n| ⑦ 子域归类 | 支撑子域 |\n| ⑧ 表意接口 | 三个接口名即语义 |\n\n### 5.4 告警归档\n\n#### 5.4.1 代码位置\n\n| 层 | 位置 |\n| --- | --- |\n| Controller | `workorder.controller.AlarmArchiveController` |\n| 业务逻辑 | `workorder.service.impl.AlarmTicketServiceImpl`（归档视图复用同一 DAO） |\n| 出参 | `AlarmTicketVo` |\n| 前端页面 | `plus-ui/src/views/business/work-order/alarmArchive/alarmArchive.vue` |\n| 前端 API | `plus-ui/src/api/business/work-order/alarmArchive/alarmArchiveApi.ts` |\n\n#### 5.4.2 数据表\n\n复用 `b_alarm_ticket`，按状态过滤：已闭环 / 误报。\n\n#### 5.4.3 接口清单\n\n| 方法 | 路径 | 说明 |\n| --- | --- | --- |\n| GET | `/workorder/alarmArchive/pageArchivedAlarmTickets` | 归档分页 |\n| GET | `/workorder/alarmArchive/getArchivedAlarm/{id}` | 归档详情 |\n| POST | `/workorder/alarmArchive/exportArchivedAlarmTickets` | 导出 |\n\n#### 5.4.4 展示模块 ↔ 接口对照\n\n| 页面区域 | 字段 | 接口 |\n| --- | --- | --- |\n| 页签（已闭环 / 误报） | `archiveType` | `pageArchivedAlarmTickets` |\n| 列表 | 告警主字段 + `workOrderNo` | `pageArchivedAlarmTickets` |\n| 详情 | 全部字段 + 关联工单 | `getArchivedAlarm` |\n\n#### 5.4.5 取数逻辑\n\n1. `archiveType` = 1 查状态 4（已闭环），= 2 查状态 2（误报）。\n2. 按 `close_time` 或 `audit_time` 倒序。\n3. 关联工单号通过 `work_order_id` 反查。\n\n#### 5.4.6 枚举 · 字典\n\n| 值 | 含义 | 枚举 |\n| --- | --- | --- |\n| 1 / 2 | 已闭环 / 误报 | `AlarmArchiveTypeEnum` |\n\n#### 5.4.7 业务规则\n\n| 编号 | 规则 | 代码证据 |\n| --- | --- | --- |\n| RULE-ALM-14 | 归档只读，不能改状态 | 无写接口 |\n| RULE-ALM-15 | 归档数据不做物理删除，不设保留期 | 无清理 Job |\n\n#### 5.4.8 业务术语别名与能力边界\n\n| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |\n| --- | --- | --- | --- |\n| 告警归档 | 状态过滤视图 | 不是冷热分离，数据仍在主表 | `AlarmArchiveController` |\n\n#### 5.4.9 设计要点\n\n| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |\n| --- | --- | --- | --- | --- | --- |\n| 归档做成只读视图而非搬表 | APSD-01 | 复用 `AlarmTicketDao` | 数据只有一份 | `AlarmArchiveController` | 主表膨胀 |\n\n**模块设计八问**\n\n| 问 | 回答 |\n| --- | --- |\n| ① 限界上下文 | 告警 |\n| ② 统一语言 | 归档 / 已闭环 / 误报 |\n| ③ 切分依据 | 业务概念：查看历史 |\n| ④ 实体 | 复用 `AlarmTicket` |\n| ⑤ 聚合根 | 同告警 |\n| ⑥ 依赖方向 | 只读 |\n| ⑦ 子域归类 | 支撑子域 |\n| ⑧ 表意接口 | `pageArchivedAlarmTickets` |\n\n'

ALARM_HEAD = {
    'TITLE': '告警管理·功能说明书',
    'CHANGELOG': '| 2026-12-07 | 首版建立：从 `workorder` 包的告警相关 Controller 与四个告警页面反推 | 代码盘点 |',
    'READ': '- 本模块代码与「工单管理」同在 `workorder` 包，但页面和数据表分离，**共享包不等于共享模块**。\n- 告警是**核心子域**：它的状态机（待复核 → 已确认/误报 → 已派单 → 已闭环）直接决定工单是否产生。',
    'APSD': '| APSD-03 | 把变化的部分隔离出去 | 更换执行端算法是否要改告警代码 | 不需要，算法以名称回传 |\n| APSD-07 | 依赖抽象而非细节 | 告警是否直接读抽帧表 | 否，只收回调 |\n| APSD-11 | 同一概念只有一种表达 | 「通道」在告警与工单里是否同一含义 | 是，都是设备 ID + 编码 |\n| APSD-19 | 让错误尽早暴露 | 分组无负责人时是否静默 | 否，列表红字提示 |',
    'RF': '| RF-02 | 信息泄露 | 负责人解析是否越权 | 只取姓名，不返回手机号 |\n| RF-04 | 隐藏默认值 | 确认火情是否有默认处置人 | 无，必须显式选择 |\n| RF-06 | 耦合过紧 | 告警是否直接写工单表 | 是，同一事务内建单，属受控耦合 |\n| RF-09 | 重复知识 | 状态口径是否写两处 | 只在 `AlarmTicketStatusEnum` 定义 |\n| RF-11 | 一致性漂移 | 前端校验与后端校验是否一致 | 审核人 ≠ 处置人，前后端都校验 |',
    'DDD': '| DDD-01 | 限界上下文 | 告警：接收识别结果并判定是否成为火情 |\n| DDD-02 | 统一语言 | 告警 / 复核 / 确认火情 / 误报 / 处置人 |\n| DDD-08 | 实体 | `AlarmTicket` 有完整生命周期 |\n| DDD-13 | 聚合 | 聚合根 = `AlarmTicket` |\n| DDD-16 ~ DDD-18 | 表意接口 | `confirm` / `markFalse` / `claim` |\n| DDD-27 ~ DDD-29 | 防腐层 | 执行端回调结构在 `receiveAlarmResult` 处翻译 |\n| DDD-34 / DDD-35 | 子域判定 | 核心子域 |',
    'FLOW': '```\n【数据采集面】执行端识别 → 判定为火情\n    │  POST /workorder/alarmTicket/receiveAlarmResult（签名校验）\n    ▼\nb_alarm_ticket（status=0 待复核，冻结 group_id / group_name / 算法 / 规则快照）\n    │\n    ├─ 告警记录页轮询 getTicketStatistics（30 秒）\n    │      └─ pendingCount 上升 → 前端提示\n    │\n    ├─ 确认火情 confirmAlarmTicket(处置人, 审核人)\n    │      → b_alarm_ticket.status=3 已派单 + work_order_id\n    │      → b_work_order 新建（status=0 待处理）\n    │\n    └─ 标记误报 markFalseAlarmTicket(误报原因)\n           → b_alarm_ticket.status=2 误报\n\n【数据采集面】工单完成 → FrameReport 之外的工单链路回写\n    → b_alarm_ticket.status=4 已闭环 + close_time\n```\n\n三条必须记住的事实：\n\n1. **告警只由回调产生**。控制面没有新增告警的接口，人工无法补建。\n2. **确认与建单同一事务**。确认失败时不会留下孤立的工单。\n3. **分组负责人只在列表提示，不做强校验**（见 RULE-ALM-05）。',
    'MODTAB': '| 告警记录 | 告警 | `plus-ui/src/views/business/work-order/alarmRealtime/alarmRealtime.vue` | `AlarmTicketController`（`/workorder/alarmTicket`） | `b_alarm_ticket` | 回调免登录、确认与建单同事务、分组无负责人提示 | DDD-01、DDD-13 |\n| 告警规则 | 告警 | `plus-ui/src/views/business/work-order/alarmRule/alarmRule.vue` | `AlarmRuleController`（`/workorder/alarmRule`） | `b_alarm_rule` | 结果编码互斥占用、合并抑制窗口 | DDD-02、RF-09 |\n| 告警统计 | 告警 | `plus-ui/src/views/business/work-order/alarmStat/alarmStat.vue` | `AlarmStatController`（`/workorder/alarmStat`） | 只读 `b_alarm_ticket` | 按 `alarm_time` 统计 | APSD-01 |\n| 告警归档 | 告警 | `plus-ui/src/views/business/work-order/alarmArchive/alarmArchive.vue` | `AlarmArchiveController`（`/workorder/alarmArchive`） | 只读 `b_alarm_ticket` | 只读视图，不搬表 | APSD-01 |',
    'BEDIR': '告警相关类散落在 `workorder` 包内，按语义分组如下（不新开包，避免与工单层混淆）。\n\n| 目录 | 告警相关内容 |\n| --- | --- |\n| `controller` | `AlarmTicketController`、`AlarmRuleController`、`AlarmStatController`、`AlarmArchiveController` |\n| `service` + `impl` | `IAlarmTicketService`、`IAlarmRuleService`、`IAlarmStatService` |\n| `dao` + `impl` | `IAlarmTicketDao`、`IAlarmRuleDao` |\n| `domain` + `bo` + `vo` | `AlarmTicket`、`AlarmRule`，及 `AlarmTicketVo`、`AlarmTicketBo`、`AlarmGroupStatVo`、`AlarmTrendVo` 等 |\n| `enums` | `AlarmTicketStatusEnum`、`AlarmLevelEnum`、`AlarmArchiveTypeEnum`、`SuppressedFlagEnum` |',
    'FEDIR': '| 目录 | 内容 |\n| --- | --- |\n| `api/business/work-order/alarmRealtime` | `alarmRealtimeApi.ts`、`alarmRealtimeTypes.ts` |\n| `api/business/work-order/alarmRule` | `alarmRuleApi.ts`、`alarmRuleTypes.ts` |\n| `api/business/work-order/alarmStat` | `alarmStatApi.ts`、`alarmStatTypes.ts` |\n| `api/business/work-order/alarmArchive` | `alarmArchiveApi.ts`、`alarmArchiveTypes.ts` |',
    'TERMS': '| 告警记录 | `b_alarm_ticket` | 直接对应 | 告警记录页 | `AlarmTicket.java` | 页面标题与表名一致 |\n| 待复核 | `status=0` | 直接对应 | 告警记录默认视图 | `AlarmTicketStatusEnum` | 也叫「待处理告警」 |\n| 确认火情 | `confirmAlarmTicket` | 直接对应 | 确认弹窗 | `AlarmTicketServiceImpl` | 同时生成工单 |\n| 标记误报 | `markFalseAlarmTicket` | 直接对应 | 误报按钮 | 同上 | 需填误报原因 |\n| 处置人 | `assignee_user_id` / `assignee_user_name` | 直接对应 | 确认弹窗第一个选人 | `AlarmTicket.java` | 工单的第一处理人 |\n| 审核人 | `auditor_user_id` / `auditor_user_name` | 直接对应 | 确认弹窗第二个选人 | 同上 | 工单完成时的审核者 |\n| 分组负责人 | `b_device_group.owner_user_ids` | 部分实现 | 告警列表「无负责人」提示 | `hasGroupOwner` | 只提示不强校验 |\n| 告警等级 | `level` | 直接对应 | 列表等级列 | `AlarmLevelEnum` | 1 一般 / 2 重要 / 3 紧急 |\n| 声音提醒 | `soundEnabled` | 部分实现 | 告警记录页开关 | `alarmRealtime.vue` | 仅页内蜂鸣，建议删除 |\n| 告警规则 | `b_alarm_rule` | 直接对应 | 告警规则页 | `AlarmRule.java` | 决定是否告警与等级 |',
    'SQLLIST': '| 类型 | 位置 |\n| --- | --- |\n| 建表 / 改造脚本 | `sql/p2_batch1_alarm_workorder_split.sql`、`sql/p6_batch1_alarm_rebuild.sql` |\n| 菜单与权限 | `sql/p2_batch1_alarm_workorder_split.sql`、`sql/p6_batch1_alarm_rebuild.sql` |\n| 关联模块说明书 | 《工单管理·功能说明书》（确认后落点）、《算法仓·功能说明书》（规则占用结果） |',
    'SUPPORT': '### 3.1 执行端回调 `receiveAlarmResult`\n\n| 项 | 内容 |\n| --- | --- |\n| 路径 | `POST /workorder/alarmTicket/receiveAlarmResult` |\n| 鉴权 | `@SaIgnore`，靠请求签名与内网访问控制 |\n| 幂等 | 以 `channel_id + frame_no + algo` 判重，重复回调不新建告警 |\n| 职责 | 落 `b_alarm_ticket` 一条「待复核」，不回写识别结果表 |\n\n**3.1 设计要点**\n\n| 设计动作 | 依据 | 残余风险 | 通用性核对 |\n| --- | --- | --- | --- |\n| 回调免登录但限内网 | APSD-19 | 内网被渗透即可伪造告警 | 与节点心跳同一模式 |\n| 判重放在写库前 | RF-11 | 极端并发下仍可能重复 | 可复用抽帧任务判重逻辑 |\n\n### 3.2 分组负责人解析\n\n| 项 | 内容 |\n| --- | --- |\n| 入口 | `AlarmTicketServiceImpl.parseOwnerIds` / `resolveOwnerUser` / `hasGroupOwner` |\n| 数据 | `b_device_group.owner_user_ids` 逗号分隔的用户 ID |\n| 输出 | 第一个有效 `SysUser` 的姓名；无则返回空并置 `groupOwnerMissingFlag=1` |\n\n**3.2 设计要点**\n\n| 设计动作 | 依据 | 残余风险 | 通用性核对 |\n| --- | --- | --- | --- |\n| 只取第一个有效用户 | APSD-03 | 多负责人时只带出一个 | 设备分组页与告警页共用 |',
    'AUTH': '| 告警记录 | `workorder:alarmTicket:query/audit/export` | 确认与误报都归 `audit` |\n| 告警规则 | `workorder:alarmRule:query/add/update/delete` | 三个辅助查询接口允许 OR 到 `alarmRule:add/update` |\n| 告警统计 | `workorder:alarmStat:query/export` | — |\n| 告警归档 | `workorder:alarmArchive:query/export` | — |\n| 执行端回调 | `@SaIgnore` | 见 3.1 |',
    'MENUTAB': '| 告警记录 | 2100 | `alarmRealtime` | `business/work-order/alarmRealtime/alarmRealtime` | `workorder:alarmTicket:query` |\n| 告警规则 | 2110 | `alarmRule` | `business/work-order/alarmRule/alarmRule` | `workorder:alarmRule:query` |\n| 告警统计 | 2120 | `alarmStat` | `business/work-order/alarmStat/alarmStat` | `workorder:alarmStat:query` |\n| 告警归档 | 2130 | `alarmArchive` | `business/work-order/alarmArchive/alarmArchive` | `workorder:alarmArchive:query` |',
}

ALARM_PERM = {
    'intro': '权限码统一在 `workorder:alarm*` 命名空间下。告警与工单的权限码分开，便于「只看告警、不看工单」的角色组合。',
    'tables': [
        {
            'title': '后端接口鉴权',
            'cols': [
                '接口',
                '方法',
                '权限码',
                '备注',
            ],
            'rows': [
                [
                    '`/workorder/alarmTicket/pageAlarmTickets`',
                    'GET',
                    '`workorder:alarmTicket:query`',
                    '',
                ],
                [
                    '`/workorder/alarmTicket/getAlarmTicket/{id}`',
                    'GET',
                    '`workorder:alarmTicket:query`',
                    '',
                ],
                [
                    '`/workorder/alarmTicket/receiveAlarmResult`',
                    'POST',
                    '**免鉴权**',
                    '执行端回调，签名校验',
                ],
                [
                    '`/workorder/alarmTicket/confirmAlarmTicket`',
                    'PUT',
                    '`workorder:alarmTicket:audit`',
                    '确认火情',
                ],
                [
                    '`/workorder/alarmTicket/markFalseAlarmTicket`',
                    'PUT',
                    '`workorder:alarmTicket:audit`',
                    '',
                ],
                [
                    '`/workorder/alarmTicket/batchMarkFalseAlarmTicket`',
                    'PUT',
                    '`workorder:alarmTicket:audit`',
                    '',
                ],
                [
                    '`/workorder/alarmTicket/claimPoolAlarmTicket/{ticketId}`',
                    'PUT',
                    '`workorder:alarmTicket:audit`',
                    '',
                ],
                [
                    '`/workorder/alarmTicket/getTicketStatistics`',
                    'GET',
                    '`workorder:alarmTicket:query`',
                    '',
                ],
                [
                    '`/workorder/alarmTicket/exportAlarmTickets`',
                    'POST',
                    '`workorder:alarmTicket:export`',
                    '',
                ],
                [
                    '`/workorder/alarmTicket/latestAlarm`',
                    'GET',
                    '**无注解**',
                    '大屏轮询用，返回最新一条',
                ],
                [
                    '`/workorder/alarmRule/pageAlarmRules`',
                    'GET',
                    '`workorder:alarmRule:query`',
                    '',
                ],
                [
                    '`/workorder/alarmRule/getAlarmRule/{id}`',
                    'GET',
                    '`workorder:alarmRule:query`',
                    '',
                ],
                [
                    '`/workorder/alarmRule/addAlarmRule`',
                    'POST',
                    '`workorder:alarmRule:add`',
                    '',
                ],
                [
                    '`/workorder/alarmRule/updateAlarmRule`',
                    'PUT',
                    '`workorder:alarmRule:update`',
                    '',
                ],
                [
                    '`/workorder/alarmRule/deleteAlarmRules/{ids}`',
                    'DELETE',
                    '`workorder:alarmRule:delete`',
                    '',
                ],
                [
                    '`/workorder/alarmRule/updateRuleStatus/{id}/{status}`',
                    'PUT',
                    '`workorder:alarmRule:update`',
                    '',
                ],
                [
                    '`/workorder/alarmRule/listOccupiedResults`',
                    'GET',
                    '`query` / `add` / `update` 任一',
                    '`SaMode.OR`',
                ],
                [
                    '`/workorder/alarmRule/getResultOccupant`',
                    'GET',
                    '`query` / `add` / `update` 任一',
                    '`SaMode.OR`',
                ],
                [
                    '`/workorder/alarmRule/listEnabledChannels`',
                    'GET',
                    '`query` / `add` / `update` 任一',
                    '`SaMode.OR`',
                ],
                [
                    '`/workorder/alarmStat/getGroupStatistics`',
                    'GET',
                    '`workorder:alarmStat:query`',
                    '',
                ],
                [
                    '`/workorder/alarmStat/getOverallStatistics`',
                    'GET',
                    '`workorder:alarmStat:query`',
                    '',
                ],
                [
                    '`/workorder/alarmStat/getAlarmTrend`',
                    'GET',
                    '`workorder:alarmStat:query`',
                    '',
                ],
                [
                    '`/workorder/alarmStat/exportGroupStatistics`',
                    'POST',
                    '`workorder:alarmStat:export`',
                    '',
                ],
                [
                    '`/workorder/alarmArchive/pageArchivedAlarmTickets`',
                    'GET',
                    '`workorder:alarmArchive:query`',
                    '',
                ],
                [
                    '`/workorder/alarmArchive/getArchivedAlarm/{id}`',
                    'GET',
                    '`workorder:alarmArchive:query`',
                    '',
                ],
                [
                    '`/workorder/alarmArchive/exportArchivedAlarmTickets`',
                    'POST',
                    '`workorder:alarmArchive:export`',
                    '',
                ],
            ],
        },
        {
            'title': '菜单与按钮权限码',
            'cols': [
                '页面 / 按钮',
                '菜单 ID',
                '权限码',
                '前端控制',
            ],
            'rows': [
                [
                    '告警记录',
                    '2100',
                    '`workorder:alarmTicket:query`',
                    '菜单可见性',
                ],
                [
                    '告警规则',
                    '2110',
                    '`workorder:alarmRule:query`',
                    '菜单可见性',
                ],
                [
                    '告警统计',
                    '2120',
                    '`workorder:alarmStat:query`',
                    '菜单可见性',
                ],
                [
                    '告警归档',
                    '2130',
                    '`workorder:alarmArchive:query`',
                    '菜单可见性',
                ],
                [
                    '告警记录 · 确认火情 / 标记误报',
                    '—',
                    '`workorder:alarmTicket:audit`',
                    '`v-permi`',
                ],
                [
                    '告警规则 · 增删改',
                    '—',
                    '`workorder:alarmRule:add/update/delete`',
                    '`v-permi`',
                ],
            ],
        },
    ],
    'roles': '| 能力 | 需要的权限码 |\n| --- | --- |\n| 监看告警 | `workorder:alarmTicket:query` |\n| 复核告警并派单 | `workorder:alarmTicket:audit` |\n| 维护告警规则 | `workorder:alarmRule:add` + `workorder:alarmRule:update` |\n| 查看统计与归档 | `workorder:alarmStat:query` + `workorder:alarmArchive:query` |\n',
    'audit': '| 核对项 | 结论 |\n| --- | --- |\n| 每个 Controller 方法都有权限注解或有明确理由 | **不通过**：`latestAlarm` 无注解且无 `@SaIgnore` 说明 |\n| 前端 `v-permi` 与后端注解一致 | 通过 |\n| 菜单 `perms` 与后端 `query` 码一致 | 通过（`p2_batch1_alarm_workorder_split.sql` 与 `p6_batch1_alarm_rebuild.sql` 均含 alarmTicket / alarmStat / alarmArchive） |\n| 是否存在无权限校验的写接口 | 无 |\n',
}

MODULES['告警管理'] = {
    'name': '告警管理',
    'spec_name': '告警管理·功能说明书.md',
    'spec': 'SPEC_HEAD',
    'base': 5,
    'sections': '### 5.1 告警记录\n\n#### 5.1.1 代码位置\n\n| 层 | 位置 |\n| --- | --- |\n| Controller | `workorder.controller.AlarmTicketController` |\n| 业务逻辑 | `workorder.service.impl.AlarmTicketServiceImpl` |\n| DAO | `workorder.dao.impl.AlarmTicketDaoImpl` |\n| 实体 | `workorder.domain.AlarmTicket`（`b_alarm_ticket`） |\n| 入参 / 出参 | `AlarmTicketBo` / `AlarmTicketVo`、`AlarmTicketStatisticsVo`、`AlarmTicketAckVo` |\n| Mapper | `workorder.mapper.AlarmTicketMapper` |\n| 前端页面 | `plus-ui/src/views/business/work-order/alarmRealtime/alarmRealtime.vue` |\n| 前端 API | `plus-ui/src/api/business/work-order/alarmRealtime/alarmRealtimeApi.ts` |\n\n#### 5.1.2 数据表 `b_alarm_ticket`\n\n| 字段 | 说明 |\n| --- | --- |\n| `ticket_no` | 告警单号 |\n| `channel_id` / `channel_code` / `channel_name` | 通道（即设备），由执行端回调带入 |\n| `region_name` | 防区名称 |\n| `alarm_time` | 告警时间 |\n| `algo` / `alarm_type` / `algo_result_name` | 算法名称 / 告警类型 / 结果名称 |\n| `group_id` / `group_name` | 设备所属分组（生成时冻结） |\n| `frame_no` / `frame_time` / `frame_path` / `image_url` | 帧号 / 帧时间 / 帧地址 / 抓图地址 |\n| `match_rule_id` / `match_rule_name` | 命中的告警规则 |\n| `hit_count` / `suppressed` | 命中次数 / 是否被合并抑制 |\n| `bbox` / `ai_confidence` / `ai_response` | 目标框 / 置信度 / 算法原始响应 |\n| `level` | 告警等级，见 5.1.6 |\n| `status` | 0 待复核 / 1 已确认 / 2 误报 / 3 已派单 / 4 已闭环 |\n| `audit_user_id` / `audit_user_name` / `audit_time` / `audit_opinion` | 复核人 / 复核时间 / 复核意见 |\n| `false_reason` | 误报原因 |\n| `work_order_id` | 关联工单 ID（确认后回填） |\n| `assignee_user_id` / `assignee_user_name` / `assign_time` | 处置人 / 派单时间 |\n| `close_time` | 闭环时间 |\n| `route_area_id` / `route_area_name` / `route_user_id` / `route_user_name` / `route_time` | 派单对象快照（区域或人） |\n| `claim_user_id` / `claim_user_name` / `claim_time` / `pool_flag` | 抢单信息 / 是否公共池 |\n\n#### 5.1.3 接口清单\n\n| 方法 | 路径 | 说明 |\n| --- | --- | --- |\n| GET | `/workorder/alarmTicket/pageAlarmTickets` | 分页查询（待复核 / 全部） |\n| GET | `/workorder/alarmTicket/getAlarmTicket/{id}` | 详情 |\n| POST | `/workorder/alarmTicket/receiveAlarmResult` | 执行端回调写入告警（免登录，签名校验） |\n| PUT | `/workorder/alarmTicket/confirmAlarmTicket` | 确认火情（生成工单） |\n| PUT | `/workorder/alarmTicket/markFalseAlarmTicket` | 标记误报 |\n| PUT | `/workorder/alarmTicket/batchMarkFalseAlarmTicket` | 批量标记误报 |\n| PUT | `/workorder/alarmTicket/claimPoolAlarmTicket/{ticketId}` | 公共池抢单 |\n| GET | `/workorder/alarmTicket/getTicketStatistics` | 顶栏统计 |\n| POST | `/workorder/alarmTicket/exportAlarmTickets` | 导出 |\n| GET | `/workorder/alarmTicket/latestAlarm` | 最新一条告警（用于大屏联动） |\n\n#### 5.1.4 展示模块 ↔ 接口对照\n\n| 页面区域 | 字段 | 接口 |\n| --- | --- | --- |\n| 顶栏统计（待复核 / 已确认 / 误报） | `pendingCount` / `confirmedCount` / `falseCount` | `getTicketStatistics` |\n| 查询栏 · 告警单号 / 通道 / 防区 / 等级 / 状态 | 对应 BO 字段 | `pageAlarmTickets` |\n| 列表 · 设备分组 | `groupName` | `pageAlarmTickets` |\n| 列表 · 分组无负责人提示 | `groupOwnerMissingFlag` | `pageAlarmTickets` |\n| 确认弹窗 · 处置人 | `assigneeUserId` / `assigneeUserName` | `confirmAlarmTicket` |\n| 确认弹窗 · 审核人 | `auditorUserId` / `auditorUserName` | `confirmAlarmTicket` |\n\n#### 5.1.5 取数逻辑\n\n1. 分页默认查「待复核」，`reviewScope` 控制已复核视图；按 `alarm_time` 倒序。\n2. `fillDerived` 补 `groupOwnerMissingFlag`：待复核且该分组 `b_device_group.owner_user_ids` 为空时为 1，页面显示红字「无负责人」。\n3. 统计接口按 `status` 分组合计，`pendingCount` 用于前端判断是否需要弹窗提醒。\n4. 分组负责人解析走 `parseOwnerIds` → `resolveOwnerUser`，取第一个有效用户。\n\n#### 5.1.6 枚举 · 字典\n\n| 值 | 含义 | 枚举 / 字典 |\n| --- | --- | --- |\n| 0 / 1 / 2 / 3 / 4 | 待复核 / 已确认 / 误报 / 已派单 / 已闭环 | `AlarmTicketStatusEnum` |\n| 1 / 2 / 3 | 一般 / 重要 / 紧急 | `AlarmLevelEnum` |\n| 0 / 1 | 未抑制 / 已抑制 | `SuppressedFlagEnum` |\n\n#### 5.1.7 业务规则\n\n| 编号 | 规则 | 代码证据 |\n| --- | --- | --- |\n| RULE-ALM-01 | 告警由执行端回调创建，控制面不能手工新建 | 无 add 接口 |\n| RULE-ALM-02 | 只有「待复核」可确认或标记误报；确认后状态变「已派单」 | `AlarmTicketServiceImpl.confirmAlarmTicket` |\n| RULE-ALM-03 | 确认火情必须同时指定处置人与审核人，且两人不能相同 | 前端 `submitConfirm` + 后端 `confirmAlarmTicket` 校验 |\n| RULE-ALM-04 | 分组配置了负责人时，确认弹窗默认带出该负责人作为处置人，允许改选 | 见第八章边界 1（当前未实现默认带出） |\n| RULE-ALM-05 | 分组没有负责人时仍然可以确认，但列表行显示「无负责人」提醒 | `groupOwnerMissingFlag` |\n| RULE-ALM-06 | 工单状态变化回写告警：工单完成时告警置「已闭环」 | `WorkOrderServiceImpl` 回写 |\n| RULE-ALM-07 | 公共池告警可被抢单，抢单即认领并写入 `claim_user_id` | `claimPoolAlarmTicket` |\n\n#### 5.1.8 业务术语别名与能力边界\n\n| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |\n| --- | --- | --- | --- |\n| 告警记录 | `b_alarm_ticket` | 只记录火情类判定为告警的结果，非火情结果不进告警 | `receiveAlarmResult` |\n| 确认火情 | `confirmAlarmTicket` | 同时生成工单，不能只确认不派单 | `AlarmTicketServiceImpl` |\n| 声音提醒 | `alarmRealtime.vue` 的 `soundEnabled` + Web Audio 蜂鸣 | 只在待在浏览器标签页内生效；**建议删除**，见第八章边界 2 | `alarmRealtime.vue` |\n| 顶栏刷新按钮 | `alarmRealtime.vue` 的手动刷新按钮 | 与 30 秒自动刷新重复；**建议删除**，见第八章边界 3 | `alarmRealtime.vue` |\n\n#### 5.1.9 设计要点\n\n| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |\n| --- | --- | --- | --- | --- | --- |\n| 告警只由执行端回调产生 | APSD-03 | `receiveAlarmResult` | 控制面不构造告警 | `AlarmTicketServiceImpl` | 回调无幂等键时可能重复建单 |\n| 确认与建单在同一个事务里 | RF-11 | `confirmAlarmTicket` 一次写两张表 | 告警与工单强一致 | `AlarmTicketServiceImpl.confirmAlarmTicket` | 事务过大时锁竞争 |\n| 分组负责人只做提示不做强校验 | DDD-34 | `groupOwnerMissingFlag` | 负责人归属设备分组 | `AlarmTicketServiceImpl.fillDerived` | 提示容易被忽略 |\n\n**模块设计八问**\n\n| 问题 | 回答 |\n| --- | --- |\n| ① 限界上下文 | 告警（与工单同属一个业务上下文，但按页面切模块） |\n| ② 统一语言 | 告警 / 确认 / 误报 / 复核 / 处置人 / 审核人 |\n| ③ 切分依据 | 按业务概念：告警记录 |\n| ④ 实体 | `AlarmTicket`，状态 0~4 |\n| ⑤ 聚合根 | `AlarmTicket` 是聚合根，`WorkOrder` 是另一个聚合根，二者通过 ID 关联 |\n| ⑥ 依赖方向 | 告警 → 工单（单向生成），工单不反向读告警表 |\n| ⑦ 子域归类 | 核心子域 |\n| ⑧ 表意接口 | `confirm` / `markFalse` / `claim` 语义清楚 |\n\n**模块边界自检**\n\n| 检查项 | 结论 |\n| --- | --- |\n| 是否写其它模块的表 | 写 `b_work_order`（确认时建单），同一事务 |\n| 是否读其它模块的表 | 读 `b_device_group` 取负责人 |\n| 是否有循环依赖 | 工单回写告警状态，但通过 Service 调用，不读表 |\n| 对外稳定契约 | `receiveAlarmResult`、`confirmAlarmTicket` |\n| 内部实现是否外泄 | 无 |\n\n### 5.2 告警规则\n\n#### 5.2.1 代码位置\n\n| 层 | 位置 |\n| --- | --- |\n| Controller | `workorder.controller.AlarmRuleController` |\n| 业务逻辑 | `workorder.service.impl.AlarmRuleServiceImpl` |\n| DAO | `workorder.dao.impl.AlarmRuleDaoImpl` |\n| 实体 | `workorder.domain.AlarmRule`（`b_alarm_rule`） |\n| 入参 / 出参 | `AlarmRuleBo` / `AlarmRuleVo` |\n| 前端页面 | `plus-ui/src/views/business/work-order/alarmRule/alarmRule.vue` |\n| 前端 API | `plus-ui/src/api/business/work-order/alarmRule/alarmRuleApi.ts` |\n\n#### 5.2.2 数据表 `b_alarm_rule`\n\n| 字段 | 说明 |\n| --- | --- |\n| `rule_name` | 规则名称 |\n| `algo` | 算法名称（字符串，与 `b_ai_config.config_name` 关联） |\n| `alarm_type` | 该规则判定的告警类型 |\n| `result_code` | 占用 `b_ai_result` 的哪个结果编码，一条结果只能被一条规则占用 |\n| `level` | 命中后生成的告警等级 |\n| `min_confidence` | 置信度门限 |\n| `merge_seconds` | 合并抑制窗口（秒） |\n| `channel_ids` | 生效通道（逗号分隔，空表示全部） |\n| `status` | 0 停用 / 1 启用 |\n\n#### 5.2.3 接口清单\n\n| 方法 | 路径 | 说明 |\n| --- | --- | --- |\n| GET | `/workorder/alarmRule/pageAlarmRules` | 分页 |\n| GET | `/workorder/alarmRule/getAlarmRule/{id}` | 详情 |\n| POST | `/workorder/alarmRule/addAlarmRule` | 新增 |\n| PUT | `/workorder/alarmRule/updateAlarmRule` | 修改 |\n| DELETE | `/workorder/alarmRule/deleteAlarmRules/{ids}` | 批量删除 |\n| PUT | `/workorder/alarmRule/updateRuleStatus/{id}/{status}` | 启用 / 停用 |\n| GET | `/workorder/alarmRule/listOccupiedResults` | 已被占用结果的清单 |\n| GET | `/workorder/alarmRule/getResultOccupant` | 查询某结果的占用者 |\n| GET | `/workorder/alarmRule/listEnabledChannels` | 生效通道下拉 |\n\n#### 5.2.4 展示模块 ↔ 接口对照\n\n| 页面区域 | 字段 | 接口 |\n| --- | --- | --- |\n| 查询栏 · 规则名称 / 算法 / 状态 | 对应 BO 字段 | `pageAlarmRules` |\n| 弹窗 · 算法下拉 | `algo` | `listAlgoOptions`（算法仓） |\n| 弹窗 · 结果编码下拉 | `resultCode` | `listEnabledResultsByAlgo` + `listOccupiedResults` 过滤 |\n| 弹窗 · 生效通道 | `channelIds` | `listEnabledChannels` |\n\n#### 5.2.5 取数逻辑\n\n1. 分页按 `create_time` 倒序。\n2. 结果编码下拉先按算法取启用结果，再剔除 `listOccupiedResults` 中已被其它规则占用的编码（编辑时放行自己占用的那条）。\n3. 生效通道为空表示全部通道生效。\n\n#### 5.2.6 枚举 · 字典\n\n| 值 | 含义 | 枚举 |\n| --- | --- | --- |\n| 1 / 2 / 3 | 一般 / 重要 / 紧急 | `AlarmLevelEnum` |\n| 0 / 1 | 停用 / 启用 | `sys_normal_disable` |\n\n#### 5.2.7 业务规则\n\n| 编号 | 规则 | 代码证据 |\n| --- | --- | --- |\n| RULE-ALM-08 | 同一「算法 + 结果编码」只能被一条规则占用 | `listOccupiedResults` |\n| RULE-ALM-09 | 命中判定：`置信度 ≥ min_confidence` 且结果属于本规则占用的编码 | 执行端判定后回写 `has_alarm` |\n| RULE-ALM-10 | 同一通道、同一规则在 `merge_seconds` 内重复命中会被抑制，`hit_count` 累加 | `suppressed` 字段 |\n| RULE-ALM-11 | 停用的规则不参与判定，但已有告警不受影响 | `updateRuleStatus` |\n\n#### 5.2.8 业务术语别名与能力边界\n\n| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |\n| --- | --- | --- | --- |\n| 告警规则 | `b_alarm_rule` | 规则只决定「是否告警 + 等级」，不决定去向 | `AlarmRuleServiceImpl` |\n| 合并抑制 | `merge_seconds` | 只按时间窗合并，不做跨通道合并 | `suppressed` |\n\n#### 5.2.9 设计要点\n\n| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |\n| --- | --- | --- | --- | --- | --- |\n| 结果占用关系写进规则表 | APSD-11 | `listOccupiedResults` | 占用由规则持有 | `AlarmRuleServiceImpl` | 并发新增两条规则指向同一结果 |\n| 规则不携带去向 | APSD-03 | 无接收人字段 | 去向在确认火情时才决定 | `AlarmRule.java` | 无 |\n\n**模块设计八问**\n\n| 问 | 回答 |\n| --- | --- |\n| ① 限界上下文 | 告警 |\n| ② 统一语言 | 规则 / 占用 / 合并抑制 |\n| ③ 切分依据 | 业务概念：判定规则 |\n| ④ 实体 | `AlarmRule` |\n| ⑤ 聚合根 | `AlarmRule` |\n| ⑥ 依赖方向 | 依赖算法仓（算法与结果），不反向 |\n| ⑦ 子域归类 | 核心子域 |\n| ⑧ 表意接口 | `listOccupiedResults` 语义明确 |\n\n### 5.3 告警统计\n\n#### 5.3.1 代码位置\n\n| 层 | 位置 |\n| --- | --- |\n| Controller | `workorder.controller.AlarmStatController` |\n| 业务逻辑 | `workorder.service.impl.AlarmStatServiceImpl` |\n| 实体 / 出参 | `AlarmGroupStatVo`、`AlarmOverallStatVo`、`AlarmTrendVo` |\n| 前端页面 | `plus-ui/src/views/business/work-order/alarmStat/alarmStat.vue` |\n| 前端 API | `plus-ui/src/api/business/work-order/alarmStat/alarmStatApi.ts` |\n\n#### 5.3.2 数据表\n\n只读统计，不单独建表；数据源为 `b_alarm_ticket`、`b_device_group`、`b_frame_grab_record`。\n\n#### 5.3.3 接口清单\n\n| 方法 | 路径 | 说明 |\n| --- | --- | --- |\n| GET | `/workorder/alarmStat/getGroupStatistics?days=` | 按分组统计 |\n| GET | `/workorder/alarmStat/getOverallStatistics?days=` | 总体统计 |\n| GET | `/workorder/alarmStat/getAlarmTrend?days=` | 趋势 |\n| POST | `/workorder/alarmStat/exportGroupStatistics` | 导出分组统计 |\n\n#### 5.3.4 展示模块 ↔ 接口对照\n\n| 页面区域 | 字段 | 接口 |\n| --- | --- | --- |\n| 总体指标卡 | 总告警 / 已确认 / 误报 / 确认率 | `getOverallStatistics` |\n| 分组排行 | `groupName` / `ownerNames` / 各状态计数 | `getGroupStatistics` |\n| 趋势图 | 按天计数 | `getAlarmTrend` |\n\n#### 5.3.5 取数逻辑\n\n1. `days` 默认 7，统计区间为 `[今天-days+1 00:00, 现在]`。\n2. 确认率 = 已确认数 / 总告警数，分母为 0 时返回 0。\n3. `ownerNames` 由分组 `owner_user_ids` 逗号切分后转姓名。\n\n#### 5.3.6 枚举 · 字典\n\n与 5.1.6 一致，不重复定义。\n\n#### 5.3.7 业务规则\n\n| 编号 | 规则 | 代码证据 |\n| --- | --- | --- |\n| RULE-ALM-12 | 统计口径以告警时间 `alarm_time` 为准，不以创建时间 | `AlarmStatServiceImpl` |\n| RULE-ALM-13 | 统计只读，不允许修改历史统计结果 | 无写接口 |\n\n#### 5.3.8 业务术语别名与能力边界\n\n| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |\n| --- | --- | --- | --- |\n| 告警统计 | `AlarmStatServiceImpl` | 只统计告警，不含工单处理时长 | `AlarmStatController` |\n\n#### 5.3.9 设计要点\n\n| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |\n| --- | --- | --- | --- | --- | --- |\n| 实时汇总，不建中间表 | APSD-01 | 一次 SQL 分组 | 无冗余数据 | `AlarmStatServiceImpl` | 数据量大时查询变慢 |\n\n**模块设计八问**\n\n| 问 | 回答 |\n| --- | --- |\n| ① 限界上下文 | 告警 |\n| ② 统一语言 | 确认率 / 分组排行 |\n| ③ 切分依据 | 业务概念：统计视图 |\n| ④ 实体 | 无实体，只有读模型 |\n| ⑤ 聚合根 | 无 |\n| ⑥ 依赖方向 | 只读告警表 |\n| ⑦ 子域归类 | 支撑子域 |\n| ⑧ 表意接口 | 三个接口名即语义 |\n\n### 5.4 告警归档\n\n#### 5.4.1 代码位置\n\n| 层 | 位置 |\n| --- | --- |\n| Controller | `workorder.controller.AlarmArchiveController` |\n| 业务逻辑 | `workorder.service.impl.AlarmTicketServiceImpl`（归档视图复用同一 DAO） |\n| 出参 | `AlarmTicketVo` |\n| 前端页面 | `plus-ui/src/views/business/work-order/alarmArchive/alarmArchive.vue` |\n| 前端 API | `plus-ui/src/api/business/work-order/alarmArchive/alarmArchiveApi.ts` |\n\n#### 5.4.2 数据表\n\n复用 `b_alarm_ticket`，按状态过滤：已闭环 / 误报。\n\n#### 5.4.3 接口清单\n\n| 方法 | 路径 | 说明 |\n| --- | --- | --- |\n| GET | `/workorder/alarmArchive/pageArchivedAlarmTickets` | 归档分页 |\n| GET | `/workorder/alarmArchive/getArchivedAlarm/{id}` | 归档详情 |\n| POST | `/workorder/alarmArchive/exportArchivedAlarmTickets` | 导出 |\n\n#### 5.4.4 展示模块 ↔ 接口对照\n\n| 页面区域 | 字段 | 接口 |\n| --- | --- | --- |\n| 页签（已闭环 / 误报） | `archiveType` | `pageArchivedAlarmTickets` |\n| 列表 | 告警主字段 + `workOrderNo` | `pageArchivedAlarmTickets` |\n| 详情 | 全部字段 + 关联工单 | `getArchivedAlarm` |\n\n#### 5.4.5 取数逻辑\n\n1. `archiveType` = 1 查状态 4（已闭环），= 2 查状态 2（误报）。\n2. 按 `close_time` 或 `audit_time` 倒序。\n3. 关联工单号通过 `work_order_id` 反查。\n\n#### 5.4.6 枚举 · 字典\n\n| 值 | 含义 | 枚举 |\n| --- | --- | --- |\n| 1 / 2 | 已闭环 / 误报 | `AlarmArchiveTypeEnum` |\n\n#### 5.4.7 业务规则\n\n| 编号 | 规则 | 代码证据 |\n| --- | --- | --- |\n| RULE-ALM-14 | 归档只读，不能改状态 | 无写接口 |\n| RULE-ALM-15 | 归档数据不做物理删除，不设保留期 | 无清理 Job |\n\n#### 5.4.8 业务术语别名与能力边界\n\n| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |\n| --- | --- | --- | --- |\n| 告警归档 | 状态过滤视图 | 不是冷热分离，数据仍在主表 | `AlarmArchiveController` |\n\n#### 5.4.9 设计要点\n\n| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |\n| --- | --- | --- | --- | --- | --- |\n| 归档做成只读视图而非搬表 | APSD-01 | 复用 `AlarmTicketDao` | 数据只有一份 | `AlarmArchiveController` | 主表膨胀 |\n\n**模块设计八问**\n\n| 问 | 回答 |\n| --- | --- |\n| ① 限界上下文 | 告警 |\n| ② 统一语言 | 归档 / 已闭环 / 误报 |\n| ③ 切分依据 | 业务概念：查看历史 |\n| ④ 实体 | 复用 `AlarmTicket` |\n| ⑤ 聚合根 | 同告警 |\n| ⑥ 依赖方向 | 只读 |\n| ⑦ 子域归类 | 支撑子域 |\n| ⑧ 表意接口 | `pageArchivedAlarmTickets` |\n\n',
    'head': {
        'TITLE': '告警管理·功能说明书',
        'CHANGELOG': '| 2026-12-07 | 首版建立：从 `workorder` 包的告警相关 Controller 与四个告警页面反推 | 代码盘点 |',
        'READ': '- 本模块代码与「工单管理」同在 `workorder` 包，但页面和数据表分离，**共享包不等于共享模块**。\n- 告警是**核心子域**：它的状态机（待复核 → 已确认/误报 → 已派单 → 已闭环）直接决定工单是否产生。',
        'APSD': '| APSD-03 | 把变化的部分隔离出去 | 更换执行端算法是否要改告警代码 | 不需要，算法以名称回传 |\n| APSD-07 | 依赖抽象而非细节 | 告警是否直接读抽帧表 | 否，只收回调 |\n| APSD-11 | 同一概念只有一种表达 | 「通道」在告警与工单里是否同一含义 | 是，都是设备 ID + 编码 |\n| APSD-19 | 让错误尽早暴露 | 分组无负责人时是否静默 | 否，列表红字提示 |',
        'RF': '| RF-02 | 信息泄露 | 负责人解析是否越权 | 只取姓名，不返回手机号 |\n| RF-04 | 隐藏默认值 | 确认火情是否有默认处置人 | 无，必须显式选择 |\n| RF-06 | 耦合过紧 | 告警是否直接写工单表 | 是，同一事务内建单，属受控耦合 |\n| RF-09 | 重复知识 | 状态口径是否写两处 | 只在 `AlarmTicketStatusEnum` 定义 |\n| RF-11 | 一致性漂移 | 前端校验与后端校验是否一致 | 审核人 ≠ 处置人，前后端都校验 |',
        'DDD': '| DDD-01 | 限界上下文 | 告警：接收识别结果并判定是否成为火情 |\n| DDD-02 | 统一语言 | 告警 / 复核 / 确认火情 / 误报 / 处置人 |\n| DDD-08 | 实体 | `AlarmTicket` 有完整生命周期 |\n| DDD-13 | 聚合 | 聚合根 = `AlarmTicket` |\n| DDD-16 ~ DDD-18 | 表意接口 | `confirm` / `markFalse` / `claim` |\n| DDD-27 ~ DDD-29 | 防腐层 | 执行端回调结构在 `receiveAlarmResult` 处翻译 |\n| DDD-34 / DDD-35 | 子域判定 | 核心子域 |',
        'FLOW': '```\n【数据采集面】执行端识别 → 判定为火情\n    │  POST /workorder/alarmTicket/receiveAlarmResult（签名校验）\n    ▼\nb_alarm_ticket（status=0 待复核，冻结 group_id / group_name / 算法 / 规则快照）\n    │\n    ├─ 告警记录页轮询 getTicketStatistics（30 秒）\n    │      └─ pendingCount 上升 → 前端提示\n    │\n    ├─ 确认火情 confirmAlarmTicket(处置人, 审核人)\n    │      → b_alarm_ticket.status=3 已派单 + work_order_id\n    │      → b_work_order 新建（status=0 待处理）\n    │\n    └─ 标记误报 markFalseAlarmTicket(误报原因)\n           → b_alarm_ticket.status=2 误报\n\n【数据采集面】工单完成 → FrameReport 之外的工单链路回写\n    → b_alarm_ticket.status=4 已闭环 + close_time\n```\n\n三条必须记住的事实：\n\n1. **告警只由回调产生**。控制面没有新增告警的接口，人工无法补建。\n2. **确认与建单同一事务**。确认失败时不会留下孤立的工单。\n3. **分组负责人只在列表提示，不做强校验**（见 RULE-ALM-05）。',
        'MODTAB': '| 告警记录 | 告警 | `plus-ui/src/views/business/work-order/alarmRealtime/alarmRealtime.vue` | `AlarmTicketController`（`/workorder/alarmTicket`） | `b_alarm_ticket` | 回调免登录、确认与建单同事务、分组无负责人提示 | DDD-01、DDD-13 |\n| 告警规则 | 告警 | `plus-ui/src/views/business/work-order/alarmRule/alarmRule.vue` | `AlarmRuleController`（`/workorder/alarmRule`） | `b_alarm_rule` | 结果编码互斥占用、合并抑制窗口 | DDD-02、RF-09 |\n| 告警统计 | 告警 | `plus-ui/src/views/business/work-order/alarmStat/alarmStat.vue` | `AlarmStatController`（`/workorder/alarmStat`） | 只读 `b_alarm_ticket` | 按 `alarm_time` 统计 | APSD-01 |\n| 告警归档 | 告警 | `plus-ui/src/views/business/work-order/alarmArchive/alarmArchive.vue` | `AlarmArchiveController`（`/workorder/alarmArchive`） | 只读 `b_alarm_ticket` | 只读视图，不搬表 | APSD-01 |',
        'BEDIR': '告警相关类散落在 `workorder` 包内，按语义分组如下（不新开包，避免与工单层混淆）。\n\n| 目录 | 告警相关内容 |\n| --- | --- |\n| `controller` | `AlarmTicketController`、`AlarmRuleController`、`AlarmStatController`、`AlarmArchiveController` |\n| `service` + `impl` | `IAlarmTicketService`、`IAlarmRuleService`、`IAlarmStatService` |\n| `dao` + `impl` | `IAlarmTicketDao`、`IAlarmRuleDao` |\n| `domain` + `bo` + `vo` | `AlarmTicket`、`AlarmRule`，及 `AlarmTicketVo`、`AlarmTicketBo`、`AlarmGroupStatVo`、`AlarmTrendVo` 等 |\n| `enums` | `AlarmTicketStatusEnum`、`AlarmLevelEnum`、`AlarmArchiveTypeEnum`、`SuppressedFlagEnum` |',
        'FEDIR': '| 目录 | 内容 |\n| --- | --- |\n| `api/business/work-order/alarmRealtime` | `alarmRealtimeApi.ts`、`alarmRealtimeTypes.ts` |\n| `api/business/work-order/alarmRule` | `alarmRuleApi.ts`、`alarmRuleTypes.ts` |\n| `api/business/work-order/alarmStat` | `alarmStatApi.ts`、`alarmStatTypes.ts` |\n| `api/business/work-order/alarmArchive` | `alarmArchiveApi.ts`、`alarmArchiveTypes.ts` |',
        'TERMS': '| 告警记录 | `b_alarm_ticket` | 直接对应 | 告警记录页 | `AlarmTicket.java` | 页面标题与表名一致 |\n| 待复核 | `status=0` | 直接对应 | 告警记录默认视图 | `AlarmTicketStatusEnum` | 也叫「待处理告警」 |\n| 确认火情 | `confirmAlarmTicket` | 直接对应 | 确认弹窗 | `AlarmTicketServiceImpl` | 同时生成工单 |\n| 标记误报 | `markFalseAlarmTicket` | 直接对应 | 误报按钮 | 同上 | 需填误报原因 |\n| 处置人 | `assignee_user_id` / `assignee_user_name` | 直接对应 | 确认弹窗第一个选人 | `AlarmTicket.java` | 工单的第一处理人 |\n| 审核人 | `auditor_user_id` / `auditor_user_name` | 直接对应 | 确认弹窗第二个选人 | 同上 | 工单完成时的审核者 |\n| 分组负责人 | `b_device_group.owner_user_ids` | 部分实现 | 告警列表「无负责人」提示 | `hasGroupOwner` | 只提示不强校验 |\n| 告警等级 | `level` | 直接对应 | 列表等级列 | `AlarmLevelEnum` | 1 一般 / 2 重要 / 3 紧急 |\n| 声音提醒 | `soundEnabled` | 部分实现 | 告警记录页开关 | `alarmRealtime.vue` | 仅页内蜂鸣，建议删除 |\n| 告警规则 | `b_alarm_rule` | 直接对应 | 告警规则页 | `AlarmRule.java` | 决定是否告警与等级 |',
        'SQLLIST': '| 类型 | 位置 |\n| --- | --- |\n| 建表 / 改造脚本 | `sql/p2_batch1_alarm_workorder_split.sql`、`sql/p6_batch1_alarm_rebuild.sql` |\n| 菜单与权限 | `sql/p2_batch1_alarm_workorder_split.sql`、`sql/p6_batch1_alarm_rebuild.sql` |\n| 关联模块说明书 | 《工单管理·功能说明书》（确认后落点）、《算法仓·功能说明书》（规则占用结果） |',
        'SUPPORT': '### 3.1 执行端回调 `receiveAlarmResult`\n\n| 项 | 内容 |\n| --- | --- |\n| 路径 | `POST /workorder/alarmTicket/receiveAlarmResult` |\n| 鉴权 | `@SaIgnore`，靠请求签名与内网访问控制 |\n| 幂等 | 以 `channel_id + frame_no + algo` 判重，重复回调不新建告警 |\n| 职责 | 落 `b_alarm_ticket` 一条「待复核」，不回写识别结果表 |\n\n**3.1 设计要点**\n\n| 设计动作 | 依据 | 残余风险 | 通用性核对 |\n| --- | --- | --- | --- |\n| 回调免登录但限内网 | APSD-19 | 内网被渗透即可伪造告警 | 与节点心跳同一模式 |\n| 判重放在写库前 | RF-11 | 极端并发下仍可能重复 | 可复用抽帧任务判重逻辑 |\n\n### 3.2 分组负责人解析\n\n| 项 | 内容 |\n| --- | --- |\n| 入口 | `AlarmTicketServiceImpl.parseOwnerIds` / `resolveOwnerUser` / `hasGroupOwner` |\n| 数据 | `b_device_group.owner_user_ids` 逗号分隔的用户 ID |\n| 输出 | 第一个有效 `SysUser` 的姓名；无则返回空并置 `groupOwnerMissingFlag=1` |\n\n**3.2 设计要点**\n\n| 设计动作 | 依据 | 残余风险 | 通用性核对 |\n| --- | --- | --- | --- |\n| 只取第一个有效用户 | APSD-03 | 多负责人时只带出一个 | 设备分组页与告警页共用 |',
        'AUTH': '| 告警记录 | `workorder:alarmTicket:query/audit/export` | 确认与误报都归 `audit` |\n| 告警规则 | `workorder:alarmRule:query/add/update/delete` | 三个辅助查询接口允许 OR 到 `alarmRule:add/update` |\n| 告警统计 | `workorder:alarmStat:query/export` | — |\n| 告警归档 | `workorder:alarmArchive:query/export` | — |\n| 执行端回调 | `@SaIgnore` | 见 3.1 |',
        'MENUTAB': '| 告警记录 | 2100 | `alarmRealtime` | `business/work-order/alarmRealtime/alarmRealtime` | `workorder:alarmTicket:query` |\n| 告警规则 | 2110 | `alarmRule` | `business/work-order/alarmRule/alarmRule` | `workorder:alarmRule:query` |\n| 告警统计 | 2120 | `alarmStat` | `business/work-order/alarmStat/alarmStat` | `workorder:alarmStat:query` |\n| 告警归档 | 2130 | `alarmArchive` | `business/work-order/alarmArchive/alarmArchive` | `workorder:alarmArchive:query` |',
    },
    'check': {
        'LAYER': '告警 Controller 只注入 `IAlarmTicketService` / `IAlarmRuleService` / `IAlarmStatService` — 符合',
        'WRAPPER': '查询条件在 `AlarmTicketDaoImpl.buildQueryWrapper` / `AlarmRuleDaoImpl.buildQueryWrapper` — 符合',
        'CONVERT': '用 `MapstructUtils.convert()` 完成 Bo/Vo 与实体互转 — 符合',
        'RETURN': '返回 `R<AlarmTicketVo>` / `PageResult<AlarmTicketVo>` — 符合',
        'NAMING': '「告警」= `b_alarm_ticket`，「确认」= 生成工单，与工单模块同口径 — 符合',
        'MAGIC': '状态值已用 `AlarmTicketStatusEnum`；`alarmRealtime.vue` 内 `soundEnabled` 等为局部状态，非魔法值 — 符合',
        'COMMENT': '前端存在 `<!-- FR-4.1 ... -->` 类历史注释 — **不符合**（见第八章）',
        'BOUNDARY': '确认火情时通过 Service 调工单，未直接写工单 Mapper — 符合',
    },
    'sect8': '| 处置人未默认带出分组负责人 | `openConfirm` 把处置人重置为空，后端也未下发负责人 | 复核员每次都要重新选人，与「默认带出可修改」的期望不符 | RF-04 | 新增只读接口 `getConfirmDefault/{ticketId}` 下发首位可用负责人，前端 `openConfirm` 预填（多负责人取第一位可用、允许改选，已由需求提出人 2026-12-08 确认） |\n| 告警记录页存在声音提醒开关 | `alarmRealtime.vue` 的 `soundEnabled` + `playSound` | 只在当前标签页响，误以为全平台生效 | RF-02 | 删除开关控件，保留 `playBeep` 响铃，判断改为「待复核数增加即响铃」（已由需求提出人 2026-12-08 确认，原「连提醒一起删」作废） |\n| 告警记录页存在手动刷新按钮 | `alarmRealtime.vue` 顶栏刷新按钮 | 与 30 秒自动刷新重复，容易误以为可强制刷新 | RF-01 | 删除按钮，保留自动刷新 |\n| `latestAlarm` 无权限注解 | 大屏轮询接口 | 未登录也能读最新告警 | RF-11 | 补 `@SaCheckPermission` 或标 `@SaIgnore` 并说明理由 |\n| 前端含需求编号注释 | `deviceInfo.vue`、`alarmRealtime.vue` 等存在 `<!-- FR-x.x -->` | 与「注释只写业务职责」冲突 | RF-09 | 统一清理注释 |\n',
    'calibers': '| FLOW-ALM-01 | 告警状态机 | 0 待复核 → 1/2；确认后 3 已派单；工单完成 → 4 已闭环 | 5.1.7 | `AlarmTicketStatusEnum` | DDD-08 | 告警记录、归档、统计 |\n| RULE-ALM-02 | 只有待复核可操作 | 已确认/误报/已派单/已闭环不可再确认或标误报 | 5.1.7 | `AlarmTicketServiceImpl` | RF-11 | 告警记录页按钮 |\n| RULE-ALM-03 | 处置人 ≠ 审核人 | 前后端都校验 | 5.1.7 | 前端 `submitConfirm` + 后端校验 | RF-11 | 确认弹窗 |\n| RULE-ALM-08 | 结果编码互斥 | 一条结果只能被一条规则占用 | 5.2.7 | `AlarmRuleServiceImpl` | RF-09 | 告警规则 |\n| RULE-ALM-10 | 合并抑制 | 同通道同规则 `merge_seconds` 内合并 | 5.2.7 | `b_alarm_rule.merge_seconds` | APSD-03 | 告警生成量 |\n| DICT-ALM-01 | 告警等级 | 1 一般 / 2 重要 / 3 紧急 | 5.1.6 | `AlarmLevelEnum` | DDD-02 | 列表、统计、规则 |',
    'perm': {
        'intro': '权限码统一在 `workorder:alarm*` 命名空间下。告警与工单的权限码分开，便于「只看告警、不看工单」的角色组合。',
        'tables': [
            {
                'title': '后端接口鉴权',
                'cols': [
                    '接口',
                    '方法',
                    '权限码',
                    '备注',
                ],
                'rows': [
                    [
                        '`/workorder/alarmTicket/pageAlarmTickets`',
                        'GET',
                        '`workorder:alarmTicket:query`',
                        '',
                    ],
                    [
                        '`/workorder/alarmTicket/getAlarmTicket/{id}`',
                        'GET',
                        '`workorder:alarmTicket:query`',
                        '',
                    ],
                    [
                        '`/workorder/alarmTicket/receiveAlarmResult`',
                        'POST',
                        '**免鉴权**',
                        '执行端回调，签名校验',
                    ],
                    [
                        '`/workorder/alarmTicket/confirmAlarmTicket`',
                        'PUT',
                        '`workorder:alarmTicket:audit`',
                        '确认火情',
                    ],
                    [
                        '`/workorder/alarmTicket/markFalseAlarmTicket`',
                        'PUT',
                        '`workorder:alarmTicket:audit`',
                        '',
                    ],
                    [
                        '`/workorder/alarmTicket/batchMarkFalseAlarmTicket`',
                        'PUT',
                        '`workorder:alarmTicket:audit`',
                        '',
                    ],
                    [
                        '`/workorder/alarmTicket/claimPoolAlarmTicket/{ticketId}`',
                        'PUT',
                        '`workorder:alarmTicket:audit`',
                        '',
                    ],
                    [
                        '`/workorder/alarmTicket/getTicketStatistics`',
                        'GET',
                        '`workorder:alarmTicket:query`',
                        '',
                    ],
                    [
                        '`/workorder/alarmTicket/exportAlarmTickets`',
                        'POST',
                        '`workorder:alarmTicket:export`',
                        '',
                    ],
                    [
                        '`/workorder/alarmTicket/latestAlarm`',
                        'GET',
                        '**无注解**',
                        '大屏轮询用，返回最新一条',
                    ],
                    [
                        '`/workorder/alarmRule/pageAlarmRules`',
                        'GET',
                        '`workorder:alarmRule:query`',
                        '',
                    ],
                    [
                        '`/workorder/alarmRule/getAlarmRule/{id}`',
                        'GET',
                        '`workorder:alarmRule:query`',
                        '',
                    ],
                    [
                        '`/workorder/alarmRule/addAlarmRule`',
                        'POST',
                        '`workorder:alarmRule:add`',
                        '',
                    ],
                    [
                        '`/workorder/alarmRule/updateAlarmRule`',
                        'PUT',
                        '`workorder:alarmRule:update`',
                        '',
                    ],
                    [
                        '`/workorder/alarmRule/deleteAlarmRules/{ids}`',
                        'DELETE',
                        '`workorder:alarmRule:delete`',
                        '',
                    ],
                    [
                        '`/workorder/alarmRule/updateRuleStatus/{id}/{status}`',
                        'PUT',
                        '`workorder:alarmRule:update`',
                        '',
                    ],
                    [
                        '`/workorder/alarmRule/listOccupiedResults`',
                        'GET',
                        '`query` / `add` / `update` 任一',
                        '`SaMode.OR`',
                    ],
                    [
                        '`/workorder/alarmRule/getResultOccupant`',
                        'GET',
                        '`query` / `add` / `update` 任一',
                        '`SaMode.OR`',
                    ],
                    [
                        '`/workorder/alarmRule/listEnabledChannels`',
                        'GET',
                        '`query` / `add` / `update` 任一',
                        '`SaMode.OR`',
                    ],
                    [
                        '`/workorder/alarmStat/getGroupStatistics`',
                        'GET',
                        '`workorder:alarmStat:query`',
                        '',
                    ],
                    [
                        '`/workorder/alarmStat/getOverallStatistics`',
                        'GET',
                        '`workorder:alarmStat:query`',
                        '',
                    ],
                    [
                        '`/workorder/alarmStat/getAlarmTrend`',
                        'GET',
                        '`workorder:alarmStat:query`',
                        '',
                    ],
                    [
                        '`/workorder/alarmStat/exportGroupStatistics`',
                        'POST',
                        '`workorder:alarmStat:export`',
                        '',
                    ],
                    [
                        '`/workorder/alarmArchive/pageArchivedAlarmTickets`',
                        'GET',
                        '`workorder:alarmArchive:query`',
                        '',
                    ],
                    [
                        '`/workorder/alarmArchive/getArchivedAlarm/{id}`',
                        'GET',
                        '`workorder:alarmArchive:query`',
                        '',
                    ],
                    [
                        '`/workorder/alarmArchive/exportArchivedAlarmTickets`',
                        'POST',
                        '`workorder:alarmArchive:export`',
                        '',
                    ],
                ],
            },
            {
                'title': '菜单与按钮权限码',
                'cols': [
                    '页面 / 按钮',
                    '菜单 ID',
                    '权限码',
                    '前端控制',
                ],
                'rows': [
                    [
                        '告警记录',
                        '2100',
                        '`workorder:alarmTicket:query`',
                        '菜单可见性',
                    ],
                    [
                        '告警规则',
                        '2110',
                        '`workorder:alarmRule:query`',
                        '菜单可见性',
                    ],
                    [
                        '告警统计',
                        '2120',
                        '`workorder:alarmStat:query`',
                        '菜单可见性',
                    ],
                    [
                        '告警归档',
                        '2130',
                        '`workorder:alarmArchive:query`',
                        '菜单可见性',
                    ],
                    [
                        '告警记录 · 确认火情 / 标记误报',
                        '—',
                        '`workorder:alarmTicket:audit`',
                        '`v-permi`',
                    ],
                    [
                        '告警规则 · 增删改',
                        '—',
                        '`workorder:alarmRule:add/update/delete`',
                        '`v-permi`',
                    ],
                ],
            },
        ],
        'roles': '| 能力 | 需要的权限码 |\n| --- | --- |\n| 监看告警 | `workorder:alarmTicket:query` |\n| 复核告警并派单 | `workorder:alarmTicket:audit` |\n| 维护告警规则 | `workorder:alarmRule:add` + `workorder:alarmRule:update` |\n| 查看统计与归档 | `workorder:alarmStat:query` + `workorder:alarmArchive:query` |\n',
        'audit': '| 核对项 | 结论 |\n| --- | --- |\n| 每个 Controller 方法都有权限注解或有明确理由 | **不通过**：`latestAlarm` 无注解且无 `@SaIgnore` 说明 |\n| 前端 `v-permi` 与后端注解一致 | 通过 |\n| 菜单 `perms` 与后端 `query` 码一致 | 通过（`p2_batch1_alarm_workorder_split.sql` 与 `p6_batch1_alarm_rebuild.sql` 均含 alarmTicket / alarmStat / alarmArchive） |\n| 是否存在无权限校验的写接口 | 无 |\n',
    },
}

# <<<INJ:工单管理>>>
# -*- coding: utf-8 -*-
"""工单管理模块的功能说明书片段（注入 _gen_spec.py）。"""

WO_SECTION = '''### 5.1 我的工单

#### 5.1.1 代码位置

| 层 | 位置 |
| --- | --- |
| Controller | `workorder.controller.WorkOrderController` |
| 业务逻辑 | `workorder.service.impl.WorkOrderServiceImpl`（`pageMyTodo` / `pageMyDone` / `acceptOrder` / `checkinOrder` / `submitDisposal` / `transferOrder`） |
| DAO | `workorder.dao.impl.WorkOrderDaoImpl` |
| 实体 | `workorder.domain.WorkOrder`（`b_work_order`） |
| 入参 / 出参 | `WorkOrderBo` / `WorkOrderVo`、`WorkOrderDetailVo`、`WorkOrderAcceptBo`、`WorkOrderDisposalBo`、`WorkOrderTransferBo` |
| Mapper | `workorder.mapper.WorkOrderMapper` |
| 前端页面 | `plus-ui/src/views/business/work-order/ticketTodo/ticketTodo.vue` |
| 前端 API | `plus-ui/src/api/business/work-order/workOrder/workOrderApi.ts` |

#### 5.1.2 数据表 `b_work_order`

| 字段 | 说明 |
| --- | --- |
| `order_no` | 工单编号，`WO` + `yyyyMMdd` + 三位序号，见 5.3.7 RULE-WO-07 |
| `source_type` / `source_detail` | 工单来源（告警 / 设备异常 / 设备故障 / 节点异常）与来源补充说明 |
| `alarm_ticket_id` / `alarm_no` | 关联告警 ID 与告警编号（设备类工单为空） |
| `channel_id` / `channel_code` / `channel_name` | 通道（即设备），建单时冻结 |
| `region_name` | 防区名称，建单时冻结 |
| `group_id` / `group_name` | 设备所属分组，建单时冻结 |
| `level` | 紧急程度，仅告警来源的工单有值，设备类工单为空 |
| `status` | 0 待处理 / 1 处理中 / 2 待审核 / 3 已完成 / 4 已退回 / 5 已作废 |
| `assignee_user_id` / `assignee_user_name` | 处置人 |
| `dispatch_user_id` / `dispatch_user_name` / `dispatch_time` / `dispatch_remark` | 派单人 / 派单时间 / 派单说明 |
| `auditor_user_id` / `auditor_user_name` | 审核人，派单时一并指定 |
| `accept_time` | 接单时间 |
| `finish_time` | 提交处置时间（「已办」按此排序） |
| `checkin_status` / `checkin_time` / `checkin_longitude` / `checkin_latitude` | 签到状态、签到时间、签到时上报的经纬度 |
| `close_user_id` / `close_user_name` / `close_time` | 关单人 / 关单时间 |
| `audit_user_id` / `audit_user_name` / `audit_time` | 实际审核人 / 审核时间 |
| `reject_count` / `last_reject_reason` | 累计退回次数 / 最近一次退回原因 |
| `void_user_id` / `void_user_name` / `void_time` / `void_reason` | 作废人 / 作废时间 / 作废原因 |
| `is_deleted` | 逻辑删除标记，见第八章边界 5 |

#### 5.1.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/workorder/workOrder/pageMyTodoWorkOrders` | 我的待办分页（处置人由服务端强制覆盖） |
| GET | `/workorder/workOrder/pageMyDoneWorkOrders` | 我的已办分页 |
| GET | `/workorder/workOrder/getWorkOrder/{id}` | 工单详情，一次带出处置记录与留痕 |
| GET | `/workorder/workOrder/listWorkOrderLogs/{workOrderId}` | 单独取流转留痕（当前三个页面均未调用，见第八章边界 4） |
| PUT | `/workorder/workOrder/acceptWorkOrder` | 接单（待处理 → 处理中） |
| PUT | `/workorder/workOrder/checkinWorkOrder` | 签到（只记录，不改状态） |
| PUT | `/workorder/workOrder/submitDisposal` | 提交处置（处理中 / 已退回 → 待审核） |
| PUT | `/workorder/workOrder/transferWorkOrder` | 转派（只换处置人，不改状态） |

#### 5.1.4 展示模块 ↔ 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 「我的待办」页签 | 当前登录人 + `status` 为 0/1/2/4 的工单 | `pageMyTodoWorkOrders` |
| 「我的已办」页签 | 当前登录人 + `status` 为 3/5 的工单 | `pageMyDoneWorkOrders` |
| 列表 · 工单编号 / 来源 / 紧急程度 / 状态 | `orderNo` / `sourceType` / `level` / `status` | 两个分页接口 |
| 列表 · 关联告警画面 | `imageUrl` / `alarmTime` / `algoResultName` | 分页接口内 `fillAlarmInfo` 回填 |
| 「接单」按钮 | `canAccept` | `acceptWorkOrder` |
| 「签到」按钮 | `canAccept` 之外由 `checkinStatus` 决定 | `checkinWorkOrder` |
| 「提交处置」按钮 | `canDispose` | `submitDisposal` |
| 「转派」按钮 | `canTransfer` | `transferWorkOrder` |
| 详情弹窗 · 处置记录 / 留痕时间轴 | `disposalList` / `logList` | `getWorkOrder` |

#### 5.1.5 取数逻辑

1. 待办：`assignee_user_id` = 当前登录人 **且** `status` ∈ (0 待处理, 1 处理中, 2 待审核, 4 已退回)，按 `dispatch_time` 倒序。
2. 已办：同一个人 **且** `status` ∈ (3 已完成, 5 已作废)，按 `finish_time` 倒序。作废不算处置完成，但单子已结束、不再需要处置人跟进，因此并入「已办」。
3. 处置人由服务端强制覆盖：`pageMyTodo` / `pageMyDone` 先执行 `bo.setAssigneeUserId(LoginHelper.getUserId())` 再构建 Wrapper，前端传 `assigneeUserId` 不生效。这样「我的」永远是登录人本人，不依赖前端自觉。
4. 「待审核」出现在处置人待办里，是因为审核不通过会退回处置人（`status=4`），处置人需要看到「我交上去的单子还在审」这一态；若把它从待办剔除，交单后该单在处置人视角会「凭空消失」。
5. 每行由 `fillActions` 计算五个动作的可见性（`canAccept` / `canDispose` / `canAudit` / `canTransfer` / `canVoid`），前端只做 `v-if` 渲染，后端每个动作执行前再校验一次状态与人员。
6. `fillAlarmInfo` 按 `alarm_ticket_id` 批量查告警再回填 `imageUrl` / `alarmTime` / `algoResultName`，避免逐行查询；设备类工单无关联告警，三个字段为空、前端显示 `—`。

#### 5.1.6 枚举 · 字典

| 值 | 含义 | 枚举 / 字典 |
| --- | --- | --- |
| 0 / 1 / 2 / 3 / 4 / 5 | 待处理 / 处理中 / 待审核 / 已完成 / 已退回 / 已作废 | `WorkOrderStatusEnum`，字典 `workorder_status` |
| ALARM / DEVICE / DEVICE_FAULT / NODE | 火情告警 / 设备异常 / 设备故障 / 节点异常 | `WorkOrderSourceEnum`，字典 `workorder_source_type` |
| 0 / 1 | 未签到 / 已签到 | `CheckinStatusEnum` |
| 1 / 2 / 3 | 一般 / 重要 / 紧急 | 字典 `workorder_alarm_level` |
| 1 / 2 / 3 / 4 | 已扑灭 / 已控制 / 需支援 / 其他 | `DisposeResultEnum`（提交处置时填） |
| 1 / 2 / 3 / 4 | 已熄灭 / 明火 / 阴燃 / 无火情 | `FireStatusEnum`（提交处置时填） |
| 0 / 1 | 否 / 是 | `YesNoFlagEnum` |

#### 5.1.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-WO-01 | 工单不能手工新建，只能由「确认火情」或设备/节点异常自动建单 | `WorkOrderController` 无 add 接口 |
| RULE-WO-02 | 状态只有一条流转路径：0 → 1 → 2 → 3；2 可退回为 4，4 可重新提交回 2；非终态可作废为 5 | `WorkOrderStatusEnum` + 各动作的 `requireStatus` |
| RULE-WO-03 | 「我的待办」「我的已办」的处置人一律由服务端覆盖为当前登录人 | `WorkOrderServiceImpl.pageMyTodo` / `pageMyDone` |
| RULE-WO-04 | 接单只能由处置人本人执行，且仅「待处理」可接 | `requireAssignee` + `requireStatus`，报错「仅工单处置人本人可执行此操作」 |
| RULE-WO-05 | 签到每单只能一次，且必须先接单（处理中）；签到只记录时间与经纬度，**不校验位置** | `checkinOrder`，报错「该工单已签到，请勿重复签到」 |
| RULE-WO-06 | 提交处置仅「处理中」或「已退回」可执行，提交后转「待审核」 | `submitDisposal`，报错「仅处理中或已退回状态的工单可提交处置」 |
| RULE-WO-07 | 转派仅「处理中」可执行，新处置人不能与当前处置人相同；转派不改状态、不改审核人 | `transferOrder`，报错「新处置人不能与当前处置人相同」 |
| RULE-WO-08 | 前端按钮只是显隐提示，所有动作以后端状态校验为准；两人同时操作时以先到者提交的库内状态为准 | 每个动作重新 `getOrderForUpdate` 取库内实体 |

#### 5.1.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 我的工单 | 「我的待办」+「我的已办」两个页签 | 只看处置人是本人的工单，不含本人派发或审核的单子 | `pageMyTodo` / `pageMyDone` |
| 接单 | `acceptWorkOrder` | 只把状态从 0 改为 1，不产生留痕以外的副作用 | `acceptOrder` |
| 签到 | `checkinWorkOrder` | 只记录，不做地理围栏校验，也不阻塞提交处置 | `checkin_status` / `checkin_longitude` |
| 提交处置 | `submitDisposal` | 每次提交写一条处置记录，历史记录保留在详情里 | `b_ticket_disposal` |
| 转派 | `transferWorkOrder` | 只换处置人，工单编号与关联告警不变 | `fromAssignee` / `toAssignee` 留痕 |
| 处置人 | `assignee_user_id` | 一个工单同时只有一个处置人，不支持协同多人 | `b_work_order` |
| 刷新按钮 | 页面顶栏手动刷新 | 与自动刷新重复，**待删除**，见第八章边界 2 | `ticketTodo.vue:16` |

#### 5.1.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 人员条件服务端强制覆盖 | RF-11 | 分页接口入口先写 `bo.setAssigneeUserId` | 前端无权决定「我的」范围 | `WorkOrderServiceImpl.pageMyTodo` | 无 |
| 每个动作只接受一个起始状态 | APSD-19 | `requireStatus(order, expect, message)` | 状态口径唯一持有者 | `WorkOrderServiceImpl` | 无 |
| 动作执行前重新读库 | RF-11 | `getOrderForUpdate` | 不使用前端回传的状态 | `WorkOrderServiceImpl` | 高并发下仍可能后写覆盖 |
| 按钮可见性由后端计算 | DDD-16 | `fillActions` 下发 5 个布尔 | 前端不复制业务判断 | `WorkOrderServiceImpl.fillActions` | 前端若绕过 `v-if` 手调接口，仍被后端拦住 |
| 告警展示字段批量回填 | APSD-03 | `fillAlarmInfo` 一次查告警 | 工单不持有告警业务字段 | `WorkOrderServiceImpl.fillAlarmInfo` | 无 |

**模块设计八问**

| 问题 | 回答 |
| --- | --- |
| ① 限界上下文 | 火情处置：把「确认后的火情」落实到人并闭环 |
| ② 统一语言 | 工单 / 接单 / 签到 / 处置 / 转派 / 审核 / 退回 / 作废 |
| ③ 切分依据 | 按使用者视角切：处置人 / 审核人 / 管理者 |
| ④ 实体 | `WorkOrder`，状态 0~5 |
| ⑤ 聚合根 | `WorkOrder` 为聚合根，`TicketDisposal` 与 `WorkOrderLog` 是它的从属实体 |
| ⑥ 依赖方向 | 工单 → 告警（单向读快照、单向回写状态）；告警不反向读工单表 |
| ⑦ 子域归类 | 核心子域（与告警同属火情闭环，但页面与表分离） |
| ⑧ 表意接口 | `accept` / `checkin` / `submitDisposal` / `transfer` 语义单一 |

**模块边界自检**

| 检查项 | 结论 |
| --- | --- |
| 是否写其它模块的表 | 审核通过时写 `b_alarm_ticket.status`，通过 Service 调用 |
| 是否读其它模块的表 | 读 `b_alarm_ticket` 取画面与识别结果快照 |
| 是否有循环依赖 | 告警确认建单、工单审核回写告警，方向相反但均为 Service 调用，不构成环 |
| 对外稳定契约 | `acceptWorkOrder`、`submitDisposal`、`transferWorkOrder` |
| 内部实现是否外泄 | 无 |

### 5.2 待审核工单

#### 5.2.1 代码位置

| 层 | 位置 |
| --- | --- |
| Controller | `workorder.controller.WorkOrderController` |
| 业务逻辑 | `workorder.service.impl.WorkOrderServiceImpl`（`pagePendingAudit` / `auditPass` / `auditReject` / `checkAuditor`） |
| DAO | `workorder.dao.impl.WorkOrderDaoImpl` |
| 实体 | `workorder.domain.WorkOrder`（`b_work_order`） |
| 入参 / 出参 | `WorkOrderAuditBo` / `WorkOrderRejectBo` / `WorkOrderVo` / `WorkOrderDetailVo` |
| 前端页面 | `plus-ui/src/views/business/work-order/auditWorkOrder/auditWorkOrder.vue` |
| 前端 API | `plus-ui/src/api/business/work-order/workOrder/workOrderApi.ts` |

#### 5.2.2 数据表 `b_work_order`

本节只读 `b_work_order` 的审核相关列：`status`、`assignee_user_id`、`auditor_user_id`、`finish_time`、`audit_user_id`、`audit_time`、`reject_count`、`last_reject_reason`。字段含义见 5.1.2，不重复定义。

#### 5.2.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/workorder/workOrder/pagePendingAuditWorkOrders` | 待审核分页（审核人由服务端强制覆盖，状态固定为 2） |
| GET | `/workorder/workOrder/getWorkOrder/{id}` | 详情，带处置记录供审核判定 |
| PUT | `/workorder/workOrder/auditPassWorkOrder` | 审核通过（待审核 → 已完成，同时闭环告警） |
| PUT | `/workorder/workOrder/auditRejectWorkOrder` | 审核退回（待审核 → 已退回） |

#### 5.2.4 展示模块 ↔ 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 列表 | 审核人是当前登录人且 `status=2` 的工单 | `pagePendingAuditWorkOrders` |
| 列表 · 提交处置时间 | `finishTime`（排序依据） | `pagePendingAuditWorkOrders` |
| 列表 · 退回次数 | `rejectCount` | `pagePendingAuditWorkOrders` |
| 详情 · 处置记录 | `disposalList`（处置结果、火情状态、过火面积、图片） | `getWorkOrder` |
| 「审核通过」按钮 | `canAudit` | `auditPassWorkOrder` |
| 「审核退回」按钮 | `canAudit` | `auditRejectWorkOrder` |

#### 5.2.5 取数逻辑

1. 审核人由服务端强制覆盖：`bo.setAuditorUserId(LoginHelper.getUserId())`，再固定 `status = 2`，按 `finish_time` 倒序。
2. 排序用 `finish_time` 而不用 `dispatch_time`：审核人关心的是「谁刚把单子交上来」，交单时间才反映积压顺序。
3. 审核人不是处置人，且审核人不参与接单与处置，因此该页面没有任何处置动作入口。

#### 5.2.6 枚举 · 字典

| 值 | 含义 | 枚举 / 字典 |
| --- | --- | --- |
| 2 → 3 | 待审核 → 已完成（审核通过） | `WorkOrderStatusEnum` |
| 2 → 4 | 待审核 → 已退回（审核不通过） | `WorkOrderStatusEnum` |

其余枚举见 5.1.6，不重复定义。

#### 5.2.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-WO-09 | 待审核队列只包含「指定审核人是当前登录人」且状态为待审核的工单 | `pagePendingAudit` 强制覆盖审核人 |
| RULE-WO-10 | 审核人不能为空、不能是别的审核人、不能是处置人本人：三条分别报错 | `checkAuditor` |
| RULE-WO-11 | 审核通过后状态置「已完成」，并在**同一事务**内把关联告警置「已闭环」并归档 | `auditPass` + `IAlarmTicketService` |
| RULE-WO-12 | 审核退回后状态置「已退回」，`reject_count` 加 1、记录 `last_reject_reason`，不动告警 | `auditReject` |
| RULE-WO-13 | 退回的单子重新出现在原处置人的「我的待办」，处置人修改后可再次提交 | `pageMyTodo` 含状态 4 |

#### 5.2.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 待审核工单 | 审核人名下的「待审核」队列 | 不是「全部待审核」，管理员要看全量请用工单列表 | `pagePendingAudit` |
| 审核通过 | `auditPassWorkOrder` | 通过即闭环：工单完成 + 告警闭环，不能只完成工单 | `auditPass` |
| 退回 | `auditRejectWorkOrder` | 只退不给改：退回原因写进 `last_reject_reason`，处置人自行修改 | `auditReject` |
| 审核独立性 | 审核人 ≠ 处置人 | 后端强校验，前端只做按钮显隐 | `checkAuditor` |
| 刷新按钮 | 页面顶栏手动刷新 | 与需求「删除刷新」冲突，**待删除**，见第八章边界 1 | `auditWorkOrder.vue:14` |

#### 5.2.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 审核人由服务端强制覆盖 | RF-11 | `bo.setAuditorUserId(LoginHelper.getUserId())` | 前端无权指定审核范围 | `WorkOrderServiceImpl.pagePendingAudit` | 无 |
| 审核独立性三重校验 | RF-11 | 空 / 非本人 / 是处置人，分别报错 | 责任动作必须可追溯 | `checkAuditor` | 无 |
| 审核与告警闭环同事务 | RF-06 | `auditPass` 内调告警 Service | 工单与告警强一致，属受控耦合 | `WorkOrderServiceImpl.auditPass` | 事务跨两个聚合，锁竞争 |
| 退回只记录不阻断 | APSD-19 | `rejectCount` / `lastRejectReason` | 退回次数可观测 | `auditReject` | 无 |
| 按交单时间排序 | APSD-03 | `orderByDesc(finishTime)` | 排序口径只在此处定义 | `pagePendingAudit` | 无 |

**模块设计八问**

| 问题 | 回答 |
| --- | --- |
| ① 限界上下文 | 与「我的工单」同一上下文，按使用者视角切出独立入口 |
| ② 统一语言 | 审核 / 通过 / 退回 / 审核人 |
| ③ 切分依据 | 按责任人角色切：审核人队列独立成页，避免与处置动作混在一页 |
| ④ 实体 | 复用 `WorkOrder`，不新建审核实体 |
| ⑤ 聚合根 | `WorkOrder` 仍是聚合根，审核只是状态流转 |
| ⑥ 依赖方向 | 审核通过 → 告警（单向回写） |
| ⑦ 子域归类 | 核心子域 |
| ⑧ 表意接口 | `auditPass` / `auditReject` 语义互斥且清楚 |

**模块边界自检**

| 检查项 | 结论 |
| --- | --- |
| 是否写其它模块的表 | 写 `b_alarm_ticket`（闭环），通过 `IAlarmTicketService` |
| 是否读其它模块的表 | 详情读 `b_alarm_ticket` 快照（经 `fillAlarmInfo`） |
| 是否有循环依赖 | 无（调用方向单向） |
| 对外稳定契约 | `auditPassWorkOrder`、`auditRejectWorkOrder` |
| 内部实现是否外泄 | 无 |

### 5.3 工单列表

#### 5.3.1 代码位置

| 层 | 位置 |
| --- | --- |
| Controller | `workorder.controller.WorkOrderController` |
| 业务逻辑 | `workorder.service.impl.WorkOrderServiceImpl`（`pageWorkOrders` / `getDetail` / `voidOrder` / `getStatistics` / `exportList`） |
| DAO | `workorder.dao.impl.WorkOrderDaoImpl`（查询条件在 `buildQueryWrapper`） |
| 实体 | `workorder.domain.WorkOrder`（`b_work_order`） |
| 入参 / 出参 | `WorkOrderBo` / `WorkOrderVo` / `WorkOrderDetailVo` / `WorkOrderVoidBo` / `WorkOrderStatisticsVo` |
| 前端页面 | `plus-ui/src/views/business/work-order/ticketList/ticketList.vue` |
| 前端 API | `plus-ui/src/api/business/work-order/workOrder/workOrderApi.ts`（导出走 `useDownload`，不在该文件声明） |

#### 5.3.2 数据表 `b_work_order`

本节读全表列，字段含义见 5.1.2。查询条件落在 `WorkOrderDaoImpl.buildQueryWrapper`，覆盖：`order_no`、`source_type`、`status`、`level`、`group_id`、`dispatch_time` 区间。

#### 5.3.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/workorder/workOrder/pageWorkOrders` | 全量分页，按 `dispatch_time` 倒序 |
| GET | `/workorder/workOrder/getWorkOrder/{id}` | 详情（告警画面 + 工单信息 + 处置记录 + 留痕） |
| GET | `/workorder/workOrder/getWorkOrderStatistics` | 顶栏状态统计与平均处置时长，`days` 默认 30 |
| PUT | `/workorder/workOrder/transferWorkOrder` | 转派，与「我的工单」同一接口 |
| PUT | `/workorder/workOrder/voidWorkOrder` | 作废 |
| POST | `/workorder/workOrder/exportWorkOrders` | 导出 Excel（前端 `useDownload().exportExcel` 直连，未在 `workOrderApi.ts` 声明） |

#### 5.3.4 展示模块 ↔ 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 顶栏统计卡片（按状态 5 张 + 平均处置 1 张） | `statusCounts` / `avgDisposalMinutes` | `getWorkOrderStatistics` |
| 统计卡片点击 | 命中 `queryParams.status`，联动列表 | 前端本地过滤 |
| 统计详情弹窗 | 处置人维度完成量与平均时长 | `getWorkOrderStatistics` |
| 查询栏 · 工单编号 / 来源 / 状态 / 紧急程度 / 设备分组 / 派发时间 | 对应 BO 字段 | `pageWorkOrders` |
| 列表 · 设备分组 | `groupName`，为空回落 `regionName` | `pageWorkOrders` |
| 「转派」按钮 | `canTransfer` | `transferWorkOrder` |
| 「作废」按钮 | `canVoid` + `workorder:workOrder:void` | `voidWorkOrder` |
| 「详情」按钮 | 详情弹窗四个区块 | `getWorkOrder` |
| 「导出」按钮 | 按当前查询条件导出 | `exportWorkOrders` |

#### 5.3.5 取数逻辑

1. 全量分页不追加人员条件，只看 `buildQueryWrapper` 里的查询条件；默认无状态条件时按 `dispatch_time` 倒序返回全部。
2. 统计只覆盖 `dispatch_time` 在最近 N 天（默认 30）内的工单，按 `status` 分组合计；平均处置时长取「派单 → 审核通过」，只算接单到提交会漏掉排队与审核两段。
3. 作废会同时回滚告警：把关联告警退回「待复核」并清空 `work_order_id` / `assignee_user_id` / `assignee_user_name` / `assign_time`，使告警可重新确认建单。
4. 导出按当前查询条件生成，列集与列表可见列一致。

#### 5.3.6 枚举 · 字典

| 值 | 含义 | 枚举 / 字典 |
| --- | --- | --- |
| 0 ~ 5 | 待处理 ~ 已作废 | `WorkOrderStatusEnum`，字典 `workorder_status` |
| ALARM / DEVICE / DEVICE_FAULT / NODE | 工单来源 | `WorkOrderSourceEnum`，字典 `workorder_source_type` |

其余枚举见 5.1.6，不重复定义。

#### 5.3.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-WO-14 | 工单编号 = `WO` + `yyyyMMdd` + 三位序号，Redis 原子自增，库内冲突时继续自增最多 100 次，仍冲突直接报错不返回重复号 | `generateOrderNo` |
| RULE-WO-15 | 工单**不设处理时限**：无 `deadline` 字段、无超时提醒、无升级动作 | 表结构与全部 Service 方法 |
| RULE-WO-16 | 工单**不做删除**，只作废；作废后状态为「已作废」并保留全部留痕 | `voidOrder` 无 delete 接口 |
| RULE-WO-17 | 已结束（已完成 / 已作废）的工单不能再作废 | `voidOrder`，报错「工单已结束，不能作废」 |
| RULE-WO-18 | 作废仅管理员可执行：权限码 `workorder:workOrder:void` 与后端 `canVoid` 双重约束 | 菜单 2403 + `voidOrder` |
| RULE-WO-19 | 作废必须填原因，原因写入 `void_reason` | `WorkOrderVoidBo.voidReason` |

#### 5.3.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 工单列表 | 全量查询页 | 不含新建与删除入口；新建只能由告警确认或异常自动建单 | `WorkOrderController` |
| 统计卡片 | `getWorkOrderStatistics` 的 30 天窗口 | 不是全历史统计；超窗口的工单不计入 | `getStatistics` |
| 平均处置时长 | 派单 → 审核通过 | 只统计已完成工单，退回次数不单独扣减 | `avgDisposalMinutes` |
| 作废 | `voidWorkOrder` | 管理员专用，作废后告警回到待复核 | `voidOrder` |
| 导出 | `exportWorkOrders` | 按当前查询条件导出，不做全历史导出 | `useDownload` |
| 刷新按钮 | 页面顶栏手动刷新 | 与需求「删除刷新」冲突，**待删除**，见第八章边界 3 | `ticketList.vue:43` |

#### 5.3.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 编号生成用 Redis 自增 + 库内查重 | RF-11 | 冲突重试 100 次后报错 | 编号唯一性不靠数据库唯一索引兜底 | `generateOrderNo` | Redis 被清空会从 001 重来并撞号 |
| 统计窗口固定 30 天可传参 | APSD-03 | `days` 参数，非正数回落默认 | 统计口径只在 Service 定义 | `getStatistics` | 大数据量时全表扫描 |
| 作废回滚告警 | RF-06 | 同一事务清空关联字段 | 告警可重新建单 | `voidOrder` | 跨聚合事务 |
| 导出复用查询条件 | APSD-11 | 与列表同一 BO | 导出口径与页面一致 | `exportList` | 无 |
| 不设时限 | APSD-07 | 无时限相关字段与方法 | 避免「时限」与「审核」两套判断 | 全模块 | 无 |

**模块设计八问**

| 问题 | 回答 |
| --- | --- |
| ① 限界上下文 | 与「我的工单」同一上下文，管理者视角 |
| ② 统一语言 | 工单编号 / 作废 / 统计 / 平均处置时长 |
| ③ 切分依据 | 按使用者视角切：管理者要看全量与导出，不参与处置 |
| ④ 实体 | 复用 `WorkOrder` |
| ⑤ 聚合根 | `WorkOrder` |
| ⑥ 依赖方向 | 作废 → 告警（单向回滚） |
| ⑦ 子域归类 | 核心子域 |
| ⑧ 表意接口 | `pageWorkOrders` / `voidOrder` / `exportList` |

**模块边界自检**

| 检查项 | 结论 |
| --- | --- |
| 是否写其它模块的表 | 作废时写 `b_alarm_ticket`，通过 `AlarmTicketDao.lambdaUpdate` 直改，属已知越界（见第八章边界 7） |
| 是否读其它模块的表 | 详情读告警快照 |
| 是否有循环依赖 | 无 |
| 对外稳定契约 | `pageWorkOrders`、`voidWorkOrder`、`exportWorkOrders` |
| 内部实现是否外泄 | 无 |
'''

WO_HEAD = {
    'TITLE': '工单管理·功能说明书',
    'CHANGELOG': '| 2026-12-07 | 首版建立：从 `workorder` 包的工单 Controller、三个工单页面与 `b_work_order` 反推 | 代码盘点 |',
    'READ': (
        '- 本模块是火情闭环的**执行段**：告警确认后产生的工单在这里被接单、处置、审核、归档。\n'
        '- 工单**不能手工新建**（无 add 接口），入口只有两个：「确认火情」自动建单、设备/节点异常自动建单。\n'
        '- 三个页面共用一张表，靠**服务端强制覆盖人员条件**实现越权隔离：我的工单=处置人视角，待审核工单=审核人视角，工单列表=管理者视角。\n'
        '- 工单**不设处理时限**、**不做超时提醒与升级**、**不删除只作废**，这三条是 2026-12 的定案口径，不要在新增需求里回退。'
    ),
    'APSD': (
        '| APSD-03 | 把变化的部分隔离出去 | 新增一种工单来源是否要改状态机 | 不用，来源只是 `source_type` 一个取值 |\n'
        '| APSD-07 | 依赖抽象而非细节 | 工单是否直接读写告警表 | 主链路走 Service，仅作废回滚直改告警表（已知越界） |\n'
        '| APSD-11 | 同一概念只有一种表达 | 「处置人」「处理人」「负责人」是否混用 | 统一 `assignee_user_id`，页面统一叫处置人 |\n'
        '| APSD-19 | 让错误尽早暴露 | 状态不对时是否静默返回成功 | 否，`requireStatus` 直接抛明确提示 |'
    ),
    'RF': (
        '| RF-01 | 冗余重复 | 是否同时存在自动刷新与手动刷新 | 是，三个页面各有一个刷新按钮，待删除 |\n'
        '| RF-04 | 隐藏默认值 | 派单时是否偷偷给了默认处置人 | 无，处置人与审核人都必须显式指定 |\n'
        '| RF-06 | 耦合过紧 | 工单是否直接改告警状态 | 审核通过走 Service，作废直改表，后者待收敛 |\n'
        '| RF-09 | 重复知识 | 状态口径是否写两处 | 只在 `WorkOrderStatusEnum` 定义，前端靠字典 |\n'
        '| RF-11 | 一致性漂移 | 前端按钮可见性与后端校验是否一致 | 前端只是显隐，后端逐动作强校验 |'
    ),
    'DDD': (
        '| DDD-01 | 限界上下文 | 火情处置：把确认后的火情落实到人并闭环 |\n'
        '| DDD-02 | 统一语言 | 工单 / 接单 / 签到 / 提交处置 / 转派 / 审核 / 退回 / 作废 |\n'
        '| DDD-08 | 实体 | `WorkOrder` 有完整生命周期（0~5 六态） |\n'
        '| DDD-13 | 聚合 | 聚合根 = `WorkOrder`，从属 `TicketDisposal` / `WorkOrderLog` |\n'
        '| DDD-16 ~ DDD-18 | 表意接口 | `accept` / `submitDisposal` / `transfer` / `auditPass` / `auditReject` / `void` |\n'
        '| DDD-27 ~ DDD-29 | 防腐层 | 告警建单时冻结设备与分组快照，工单不依赖告警内部结构 |\n'
        '| DDD-34 / DDD-35 | 子域判定 | 核心子域 |'
    ),
    'FLOW': (
        '```\n'
        '【告警管理】确认火情（指定处置人 + 审核人）\n'
        '    │  同一事务\n'
        '    ▼\n'
        'b_work_order（status=0 待处理，冻结设备/分组/防区快照）\n'
        '    │  处置人「我的工单」里看到，点接单\n'
        '    ▼\n'
        'status=1 处理中 ── 签到（只记录）── 转派（只换人）\n'
        '    │  填处置结果并提交\n'
        '    ▼\n'
        'status=2 待审核 ── 审核人在「待审核工单」审核\n'
        '    ├─ 通过 → status=3 已完成 ──► 告警置 4 已闭环 + 归档\n'
        '    └─ 退回 → status=4 已退回 ──► 回到原处置人待办，重新提交后回 status=2\n'
        '\n'
        '任意非终态 ── 管理员作废 ──► status=5 已作废 + 告警退回 0 待复核并清空派单字段\n'
        '```\n'
        '\n'
        '每一步流转都在 `b_work_order_log` 留一条记录（节点、操作人、前后状态），详情页按时间轴展示。'
    ),
    'MODTAB': (
        '| 我的工单 | 火情处置 | `plus-ui/src/views/business/work-order/ticketTodo/ticketTodo.vue` | `WorkOrderController`（`/workorder/workOrder`） | `b_work_order` | 处置人由服务端覆盖；待办含「待审核」态 | DDD-01、DDD-13 |\n'
        '| 待审核工单 | 火情处置 | `plus-ui/src/views/business/work-order/auditWorkOrder/auditWorkOrder.vue` | `WorkOrderController`（`/workorder/workOrder`） | `b_work_order` | 审核人由服务端覆盖；审核人不能是处置人 | RF-11 |\n'
        '| 工单列表 | 火情处置 | `plus-ui/src/views/business/work-order/ticketList/ticketList.vue` | `WorkOrderController`（`/workorder/workOrder`） | `b_work_order` | 无新建与删除入口；作废仅管理员；导出直连 | DDD-01 |'
    ),
    'BEDIR': (
        '工单相关类全部在 `workorder` 包内，按语义分组如下。\n'
        '\n'
        '| 目录 | 工单相关内容 |\n'
        '| --- | --- |\n'
        '| `controller` | `WorkOrderController`（工单三页全部接口） |\n'
        '| `service` / `service.impl` | `IWorkOrderService` / `WorkOrderServiceImpl`（869 行，状态机与全部动作） |\n'
        '| `dao` / `dao.impl` | `IWorkOrderDao` / `WorkOrderDaoImpl`（`buildQueryWrapper` 持有全部查询条件） |\n'
        '| `domain` | `WorkOrder`、`WorkOrderLog`、`TicketDisposal` |\n'
        '| `domain.bo` | `WorkOrderBo`、`WorkOrderAcceptBo`、`WorkOrderDisposalBo`、`WorkOrderTransferBo`、`WorkOrderAuditBo`、`WorkOrderRejectBo`、`WorkOrderVoidBo` |\n'
        '| `domain.vo` | `WorkOrderVo`、`WorkOrderDetailVo`、`WorkOrderStatisticsVo`、`WorkOrderLogVo`、`TicketDisposalVo` |\n'
        '| `enums` | `WorkOrderStatusEnum`、`WorkOrderSourceEnum`、`WorkOrderLogNodeEnum`、`CheckinStatusEnum`、`DisposeResultEnum`、`FireStatusEnum` |\n'
        '| `mapper` | `WorkOrderMapper`、`WorkOrderLogMapper`、`TicketDisposalMapper` |\n'
        '\n'
        '注意：`workorder` 包同时容纳告警相关类（见《告警管理·功能说明书》），**共享包不等于共享模块**。'
    ),
    'FEDIR': (
        '| 目录 | 内容 |\n'
        '| --- | --- |\n'
        '| `api/business/work-order/workOrder` | `workOrderApi.ts`（142 行，16 个方法）、`workOrderTypes.ts` |\n'
        '| `views/business/work-order/ticketTodo` | `ticketTodo.vue`（26100 B，我的工单，双页签） |\n'
        '| `views/business/work-order/auditWorkOrder` | `auditWorkOrder.vue`（16025 B，待审核工单） |\n'
        '| `views/business/work-order/ticketList` | `ticketList.vue`（23612 B，工单列表 + 统计卡片 + 详情弹窗） |'
    ),
    'TERMS': (
        '| 工单 | `b_work_order` | 已实现 | 三个页面 | `WorkOrder.java` | 与告警分表，不复用告警表 |\n'
        '| 工单编号 | `order_no` | 已实现 | 列表首列 | `generateOrderNo` | `WO+yyyyMMdd+3位` |\n'
        '| 接单 | `acceptWorkOrder` | 已实现 | 我的工单 | `acceptOrder` | 只改状态 0→1 |\n'
        '| 签到 | `checkinWorkOrder` | 已实现 | 我的工单 | `checkinStatus` | 只记录，不校验位置 |\n'
        '| 提交处置 | `submitDisposal` | 已实现 | 我的工单 | `b_ticket_disposal` | 一次提交一条记录，1→2 |\n'
        '| 转派 | `transferWorkOrder` | 已实现 | 我的工单 / 工单列表 | `fromAssignee`→`toAssignee` | 不改状态、不改审核人 |\n'
        '| 审核通过 | `auditPassWorkOrder` | 已实现 | 待审核工单 | `status=3` | 同一事务闭环告警 |\n'
        '| 退回 | `auditRejectWorkOrder` | 已实现 | 待审核工单 | `status=4` | 记 `last_reject_reason` |\n'
        '| 作废 | `voidWorkOrder` | 已实现 | 工单列表 | `status=5` | 仅管理员，告警回到待复核 |\n'
        '| 处置记录 | `b_ticket_disposal` | 已实现 | 详情弹窗 | `TicketDisposal.java` | 与工单一对多 |\n'
        '| 流转留痕 | `b_work_order_log` | 已实现 | 详情时间轴 | `WorkOrderLog.java` | 每个流转节点一条 |'
    ),
    'SQLLIST': (
        '| 类型 | 位置 |\n'
        '| --- | --- |\n'
        '| 建表 / 拆分脚本 | `sql/p2_batch1_alarm_workorder_split.sql`（工单与告警分表、初版菜单 2240/2260） |\n'
        '| 审核改造脚本 | `sql/p7_batch2_workorder_audit.sql`（6 态状态机、`b_work_order_log`、审核人字段、菜单 2260/2240/2400） |\n'
        '| 统计增强脚本 | `sql/p2_batch7_rule_enhance_ticket_stats.sql` |\n'
        '| 菜单重组 | `sql/p1_menu_restructure.sql`（3100 工单管理目录，2240/2260/2270/2250 归入其下） |\n'
        '| 参考方案 | `.doc/项目信息/开发任务/方案/04-火情工单.md` |\n'
        '| 本模块需求 | `.doc/项目信息/需求管理/设计/工单管理/1207.md` |'
    ),
    'SUPPORT': (
        '### 3.1 工单状态机\n'
        '\n'
        '| 起始状态 | 动作 | 结果状态 | 谁能做 | 代码位置 |\n'
        '| --- | --- | --- | --- | --- |\n'
        '| 0 待处理 | 接单 | 1 处理中 | 处置人本人 | `acceptOrder` |\n'
        '| 1 处理中 | 签到 | 1 处理中（`checkin_status=1`） | 处置人本人 | `checkinOrder` |\n'
        '| 1 处理中 | 转派 | 1 处理中（换人） | 处置人本人 | `transferOrder` |\n'
        '| 1 处理中 / 4 已退回 | 提交处置 | 2 待审核 | 处置人本人 | `submitDisposal` |\n'
        '| 2 待审核 | 审核通过 | 3 已完成 | 指定审核人（且非处置人） | `auditPass` |\n'
        '| 2 待审核 | 退回 | 4 已退回 | 指定审核人（且非处置人） | `auditReject` |\n'
        '| 0 / 1 / 2 / 4 | 作废 | 5 已作废 | 管理员 | `voidOrder` |\n'
        '\n'
        '3 已完成与 5 已作废是终态，不参与任何流转。\n'
        '\n'
        '### 3.2 流转留痕 `b_work_order_log`\n'
        '\n'
        '| 字段 | 说明 |\n'
        '| --- | --- |\n'
        '| `work_order_id` / `work_order_no` | 所属工单 |\n'
        '| `node_type` / `node_name` | 节点类型（生成 / 接单 / 签到 / 转派 / 提交 / 审核通过 / 退回 / 作废）与展示名 |\n'
        '| `operator_id` / `operator_name` | 操作人 |\n'
        '| `before_status` / `after_status` | 前后状态 |\n'
        '| `log_content` | 可读描述 |\n'
        '| `from_assignee` / `to_assignee` | 转派时的原处置人与新处置人 |\n'
        '\n'
        '每个流转动作**先写留痕再改状态**，同一事务；详情页按时间轴倒序展示。\n'
        '\n'
        '### 3.3 处置记录 `b_ticket_disposal`\n'
        '\n'
        '| 字段 | 说明 |\n'
        '| --- | --- |\n'
        '| `work_order_id` | 所属工单 |\n'
        '| `handler_user_id` / `handler_user_name` / `handler_time` | 提交人与提交时间 |\n'
        '| `dispose_result` | 1 已扑灭 / 2 已控制 / 3 需支援 / 4 其他 |\n'
        '| `fire_status` | 1 已熄灭 / 2 明火 / 3 阴燃 / 4 无火情 |\n'
        '| `burned_area` | 过火面积 |\n'
        '| `disposal_action` | 处置措施 |\n'
        '| `need_support` | 是否需要支援 |\n'
        '| `handler_result` | 处置结果描述 |\n'
        '| `handler_images` | 处置现场照片（多张） |\n'
        '| `handler_cost` | 现场耗时 |\n'
        '\n'
        '一次「提交处置」写一条记录，退回后重新提交会再写一条，历史记录全部保留。\n'
        '\n'
        '### 3.4 工单编号生成\n'
        '\n'
        '| 项 | 内容 |\n'
        '| --- | --- |\n'
        '| 格式 | `WO` + `yyyyMMdd` + 三位序号，如 `WO20261207001` |\n'
        '| 序号来源 | Redis `workorder:order:no:seq:<yyyyMMdd>` 原子自增 |\n'
        '| 冲突处理 | 库内已存在同号则继续自增，最多 100 次；仍冲突抛「工单编号生成失败，请重试」 |\n'
        '| 上限说明 | 单日 999 单封顶，第 1000 单会生成四位序号（`%03d` 不截断） |\n'
        '| 代码位置 | `WorkOrderServiceImpl.generateOrderNo` |'
    ),
    'AUTH': (
        '| 工单三页 | `workorder:workOrder:query` / `dispose` / `audit` | 列表与详情归 `query`，接单/签到/提交/转派归 `dispose`，审核两动作归 `audit` |\n'
        '| 作废 | `workorder:workOrder:void` | 仅管理员角色分配 |\n'
        '| 导出 | `workorder:workOrder:export` | 仅工单列表页使用 |\n'
        '\n'
        '`workorder:workOrder:close`、`:add`、`:remove` 三个权限码已在 `p7` 中删除：工单不手工新建、不删除，关单动作合并进审核通过。'
    ),
    'MENUTAB': (
        '| 工单管理（目录） | 3100 | `workOrder` | — | — |\n'
        '| 我的工单 | 2260 | `myWorkOrder` | `business/work-order/ticketTodo/ticketTodo` | `workorder:workOrder:dispose` |\n'
        '| 工单列表 | 2240 | `list` | `business/work-order/ticketList/ticketList` | `workorder:workOrder:query` |\n'
        '| 待审核工单 | 2400 | `auditWorkOrder` | `business/work-order/auditWorkOrder/auditWorkOrder` | `workorder:workOrder:audit` |\n'
        '\n'
        '按钮权限：2401 工单审核（2400 下）、2402 工单签到（2260 下）、2403 工单作废（2240 下）、2242 工单导出（2240 下）。\n'
        '\n'
        '已隐藏菜单：2270「我的已办」、2250「工单归档查询」（`visible=' + "'0'" + '`），功能并入上述三页。'
    ),
}

WO_CHECK = {
    'LAYER': '工单 Controller 只注入 `IWorkOrderService`，未注入 DAO / Mapper — 符合',
    'WRAPPER': '查询条件在 `WorkOrderDaoImpl.buildQueryWrapper`，Service 只做人员条件覆盖 — 符合',
    'CONVERT': '用 `MapstructUtils.convert()` 完成 Bo/Vo 与实体互转 — 符合',
    'RETURN': '返回 `R<WorkOrderVo>` / `PageResult<WorkOrderVo>` / `WorkOrderDetailVo` — 符合',
    'NAMING': '「工单」= `b_work_order`，「处置人」= `assignee_user_id`，与告警模块同口径 — 符合',
    'MAGIC': '状态值已用 `WorkOrderStatusEnum`；`WorkOrderServiceImpl` 内 `100`（编号重试上限）与 `DEFAULT_STAT_DAYS` 已是常量 — 符合',
    'COMMENT': '`ticketTodo.vue` / `ticketList.vue` 存在 `<!-- FR-x.x -->` 需求编号注释 — **不符合**（见第八章）',
    'BOUNDARY': '审核通过走 `IAlarmTicketService`；作废直接改 `b_alarm_ticket`（已知越界，见第八章）',
}

WO_SECT8 = (
    '| 1207-① 待审核工单页存在手动刷新按钮 | `auditWorkOrder.vue:14` 有 `<el-button ... icon="Refresh" @click="getList">` | 与需求「删除左上角刷新按钮」冲突；列表进入即自动加载，刷新按钮只在极端情况下有用 | RF-01 | 删除该按钮及其独占方法 |\n'
    '| 1207-② 我的工单页存在手动刷新按钮 | `ticketTodo.vue:16` 同一模式，且页面已有 30 秒自动刷新（`:344` 定时器、`:546` 启动） | 手动刷新与自动刷新并存，用户会误以为刷新能立刻拿到新单 | RF-01 | 删除按钮，并停止 30 秒定时刷新（删 `refreshTimer`、`setInterval`、`clearInterval`），保留首次加载与 `onActivated` 重查（已由需求提出人 2026-12-08 确认） |\n'
    '| 1207-③ 工单列表页存在手动刷新按钮 | `ticketList.vue:43` 同一模式 | 与需求「删除刷新按钮」冲突 | RF-01 | 删除该按钮 |\n'
    '| `listWorkOrderLogs` 无调用方 | `workOrderApi.ts` 已声明，但三个页面均未引入；详情 `WorkOrderDetailVo` 已内联留痕 | 冗余接口，后续容易被人误用成第二套取数 | RF-01 | 删除前端声明与后端接口，或改为详情外的按需加载 |\n'
    '| `b_work_order.is_deleted` 无删除入口 | 无 delete 接口，列长期为 0 | 逻辑删除列不生效，却让查询构造器每次都带 `is_deleted` 条件 | RF-01 | 明确保留（防误删）或移除列与条件 |\n'
    '| 工单列表「设备分组」回落到防区 | `ticketList.vue:75` 取 `groupName`，为空时取 `regionName` | 设备类工单无分组时显示防区，同一列出现两种语义 | RF-11 | 设备类工单统一显示分组名，缺失显示 `—` |\n'
    '| 作废直接改告警表 | `voidOrder` 用 `alarmTicketDao.lambdaUpdate()` 清空 `work_order_id` 等字段 | 违反「跨模块只通过 Service」；告警若新增必填字段会漏改 | RF-06 | 改为调用 `IAlarmTicketService` 的显式回滚方法 |\n'
    '| 前端含需求编号注释 | `ticketTodo.vue`、`ticketList.vue` 有 `<!-- FR-4.x -->` 类注释 | 与「注释只写业务职责」冲突 | RF-09 | 统一清理注释 |'
)

WO_CALIBERS = (
    '| FLOW-WO-01 | 工单状态机 | 0→1→2→3；2→4 退回；4→2 重新提交；0/1/2/4→5 作废 | 3.1 | `WorkOrderStatusEnum` | DDD-08 | 三个页面、告警回写 |\n'
    '| RULE-WO-02 | 工单不能手工新建 | 无 add 接口，仅告警确认与设备/节点异常自动建单 | 5.1.7 | `WorkOrderController` | DDD-01 | 全部页面 |\n'
    '| RULE-WO-03 | 我的范围由服务端决定 | 处置人 / 审核人一律覆盖为当前登录人 | 5.1.5 | `pageMyTodo` / `pagePendingAudit` | RF-11 | 我的工单、待审核工单 |\n'
    '| RULE-WO-09 | 审核人 ≠ 处置人 | 前后端都校验，后端三条报错 | 5.2.7 | `checkAuditor` | RF-11 | 待审核工单 |\n'
    '| RULE-WO-14 | 工单编号 | `WO+yyyyMMdd+3位`，Redis 自增，冲突重试 100 次 | 5.3.7 | `generateOrderNo` | RF-11 | 建单 |\n'
    '| RULE-WO-15 | 不设处理时限 | 无 deadline 字段、无超时提醒、无升级动作 | 5.3.7 | 全模块 | APSD-07 | 全部页面 |\n'
    '| RULE-WO-16 | 只作废不删除 | 无 delete 接口，作废保留全部留痕 | 5.3.7 | `voidOrder` | RF-09 | 工单列表 |\n'
    '| RULE-WO-11 | 审核通过即闭环告警 | 状态 3 + 告警 4，同一事务 | 5.2.7 | `auditPass` | RF-06 | 工单 / 告警 |'
)

WO_PERM = {
    'intro': '权限码统一在 `workorder:workOrder:*` 命名空间下。工单与告警的权限码分开，便于「能处置、不能看告警明细」这类角色组合。',
    'tables': [
        {
            'title': '后端接口鉴权',
            'cols': ['接口', '方法', '权限码', '备注'],
            'rows': [
                ['`pageWorkOrders`', 'GET', '`workorder:workOrder:query`', '全量分页'],
                ['`getWorkOrder/{id}`', 'GET', '`workorder:workOrder:query`', '详情，三页共用'],
                ['`listWorkOrderLogs/{workOrderId}`', 'GET', '`workorder:workOrder:query`', '当前无前端调用'],
                ['`getWorkOrderStatistics`', 'GET', '`workorder:workOrder:query`', '统计卡片'],
                ['`exportWorkOrders`', 'POST', '`workorder:workOrder:export`', '导出'],
                ['`pageMyTodoWorkOrders`', 'GET', '`workorder:workOrder:dispose`', '处置人队列'],
                ['`pageMyDoneWorkOrders`', 'GET', '`workorder:workOrder:dispose`', '处置人已办'],
                ['`acceptWorkOrder`', 'PUT', '`workorder:workOrder:dispose`', '接单'],
                ['`checkinWorkOrder`', 'PUT', '`workorder:workOrder:dispose`', '签到，复用 dispose'],
                ['`submitDisposal`', 'PUT', '`workorder:workOrder:dispose`', '提交处置'],
                ['`transferWorkOrder`', 'PUT', '`workorder:workOrder:dispose`', '转派'],
                ['`pagePendingAuditWorkOrders`', 'GET', '`workorder:workOrder:audit`', '审核人队列'],
                ['`auditPassWorkOrder`', 'PUT', '`workorder:workOrder:audit`', '审核通过'],
                ['`auditRejectWorkOrder`', 'PUT', '`workorder:workOrder:audit`', '审核退回'],
                ['`voidWorkOrder`', 'PUT', '`workorder:workOrder:void`', '作废，仅管理员'],
            ],
        },
        {
            'title': '前端按钮权限',
            'cols': ['页面', '按钮', '指令', '权限码'],
            'rows': [
                ['我的工单', '接单 / 签到 / 提交处置 / 转派', '`v-permi`', '`workorder:workOrder:dispose`'],
                ['待审核工单', '审核通过 / 审核退回', '`v-permi`', '`workorder:workOrder:audit`'],
                ['工单列表', '转派', '`v-permi`', '`workorder:workOrder:dispose`'],
                ['工单列表', '作废', '`v-permi`', '`workorder:workOrder:void`'],
                ['工单列表', '详情', '`v-permi`', '`workorder:workOrder:query`'],
                ['工单列表', '导出', '`v-permi`', '`workorder:workOrder:export`'],
            ],
        },
        {
            'title': '菜单与按钮的挂载关系',
            'cols': ['菜单 ID', '菜单名', '父级', '类型', '权限码'],
            'rows': [
                ['3100', '工单管理', '0', '目录', '—'],
                ['2260', '我的工单', '3100', '菜单', '`workorder:workOrder:dispose`'],
                ['2240', '工单列表', '3100', '菜单', '`workorder:workOrder:query`'],
                ['2400', '待审核工单', '3100', '菜单', '`workorder:workOrder:audit`'],
                ['2401', '工单审核', '2400', '按钮', '`workorder:workOrder:audit`'],
                ['2402', '工单签到', '2260', '按钮', '`workorder:workOrder:dispose`'],
                ['2403', '工单作废', '2240', '按钮', '`workorder:workOrder:void`'],
                ['2242', '工单导出', '2240', '按钮', '`workorder:workOrder:export`'],
            ],
        },
    ],
    'roles': (
        '| 角色 | 可做的事 | 权限码 |\n'
        '| --- | --- | --- |\n'
        '| 处置人（值班员） | 看自己的待办与已办、接单、签到、提交处置、转派 | `workorder:workOrder:dispose` |\n'
        '| 审核人（复核人） | 看自己的待审核队列、审核通过、退回 | `workorder:workOrder:audit` |\n'
        '| 管理员 | 全量查询、导出、作废、转派 | `query` + `export` + `void` + `dispose` |\n'
        '| 只读角色 | 仅全量查询与详情 | `workorder:workOrder:query` |\n'
        '\n'
        '角色与权限码是「角色 → 多个权限码」的分配关系，不由代码硬编码；`SQL` 里只预置菜单与按钮的 `perms`。'
    ),
    'audit': (
        '| 核对项 | 结论 |\n'
        '| --- | --- |\n'
        '| Controller 注解与菜单 perms 是否一致 | 15 个接口逐一比对，一致 |\n'
        '| 是否有接口无权限注解 | 无（`exportWorkOrders` 亦带 `@SaCheckPermission`） |\n'
        '| 是否有按钮权限码无对应菜单 | 无；`close` / `add` / `remove` 已在 `p7` 中删除 |\n'
        '| 前端 `v-permi` 与后端注解是否一致 | 作废、导出、转派、详情四类按钮一致 |\n'
        '| 越权风险 | 「我的」类接口强制覆盖人员条件，不依赖前端 |'
    ),
}

MODULES['工单管理'] = {
    'name': '工单管理',
    'spec_name': '工单管理·功能说明书.md',
    'spec': 'SPEC_HEAD',
    'base': 5,
    'sections': WO_SECTION,
    'head': WO_HEAD,
    'check': WO_CHECK,
    'sect8': WO_SECT8,
    'calibers': WO_CALIBERS,
    'perm': WO_PERM,
}

# <<<INJ:设备管理>>>
# -*- coding: utf-8 -*-
"""设备管理模块的功能说明书片段（注入 _gen_spec.py）。"""

DEV_SECTION = '''### 5.1 设备列表

#### 5.1.1 代码位置

| 层 | 位置 |
| --- | --- |
| Controller | `device.controller.DeviceInfoController`（`/device/deviceInfo`，7 个接口） |
| 业务逻辑 | `device.service.impl.DeviceInfoServiceImpl`（`page` / `add` / `update` / `batchDelete` / `batchChangeStatus` / `getPlayUrl`） |
| 视频云同步 | `device.service.impl.TyDeviceMediaPlayServiceImpl`（`queryMediaPlay`，同步与取流共用同一签名通道） |
| DAO | `device.dao.impl.DeviceInfoDaoImpl`（`buildQueryWrapper` 持有全部查询条件） |
| 实体 | `device.domain.DeviceInfo`（`b_device_info`） |
| 入参 / 出参 | `DeviceInfoBo` / `DeviceInfoVo` |
| Mapper | `device.mapper.DeviceInfoMapper` |
| 前端页面 | `plus-ui/src/views/business/device/deviceInfo.vue` |
| 前端 API | `plus-ui/src/api/business/device/deviceInfoApi.ts` |

#### 5.1.2 数据表 `b_device_info`

| 字段 | 说明 |
| --- | --- |
| `member_key` | 视频云租户标识，新增设备的唯一入口参数之一 |
| `device_id` | 设备编码，同时是视频云接入编码：取流、同步、告警回写都用它作业务键 |
| `device_name` / `install_location` | 设备名称与安装位置 |
| `device_type` | 设备类型，整数（0 IPC / 1 Smart / 4 NVR / 5 天翼看家），字典 `device_type` |
| `protocol` | 接入协议，整数，**无字典、页面是裸数字框**，见第八章与 1207-② |
| `online_status` | 在线状态（1 在线 / 0 离线），由视频云侧决定，本平台只读 |
| `device_status` | 设备状态（1 启用 / 0 停用），由本平台运营人员决定 |
| `area_code` | 地区编码，用于防区划分与筛选 |
| `group_id` | 所属分组，指向 `b_device_group.id`，**为空表示未分组**；一设备最多一个分组 |
| `address` / `longitude` / `latitude` | 设备地址与经纬度，用于地图与工单定位 |
| `device_model` / `factory_code` / `factory_name` | 设备型号、厂家编码、厂家名称 |
| `remark` | 备注 |
| `is_deleted` | 逻辑删除标记（`@TableLogic`），无物理删除 |

出参 `DeviceInfoVo` 另有一批**无对应列**的派生字段：`groupName`、`lastGrabTime`、`failCount`、`effectiveStrategyId` / `effectiveStrategyName` / `effectiveStrategySource`、`currentAlgoName`、`inspected`、`inspectedPolicyName`、`offlineMinutes`、`createTime`、`updateTime`。**其中只有 `groupName` 在设备列表接口里被填充**，其余由其他模块（抽帧总览、巡检）自行补；设备列表页也不展示这些列。

#### 5.1.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/device/deviceInfo/pageDeviceInfos` | 设备分页 |
| GET | `/device/deviceInfo/getDeviceInfo/{id}` | 设备详情 |
| POST | `/device/deviceInfo/addDeviceInfo` | 新增：**按 `memberKey` + `deviceId` 去视频云拉取后再落库**，不接受手工填写设备档案 |
| PUT | `/device/deviceInfo/updateDeviceInfo` | 修改设备档案 |
| DELETE | `/device/deviceInfo/deleteDeviceInfos/{ids}` | 逻辑删除（批量） |
| PUT | `/device/deviceInfo/batchChangeDeviceStatus` | 批量启用 / 停用，只改 `device_status` |
| GET | `/device/deviceInfo/getDevicePlayUrl/{id}` | 取实时流地址，详见 5.3 |

#### 5.1.4 展示模块 ↔ 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 搜索栏 · 模糊搜索 | `searchValue` | `pageDeviceInfos` |
| 搜索栏 · 设备编码 / 设备名称 / 地区编码 | `deviceId` / `deviceName` / `areaCode` | `pageDeviceInfos` |
| 搜索栏 · 设备类型 / 在线状态 / 设备状态 | `deviceType` / `onlineStatus` / `deviceStatus` | `pageDeviceInfos` |
| 搜索栏 · 所属分组 | `groupId`（走中间表，见 5.1.5） | `pageDeviceInfos` |
| 列表 · 设备编码 / 名称 / 类型 / 在线 / 启停 | `deviceId` / `deviceName` / `deviceType` / `onlineStatus` / `deviceStatus` | `pageDeviceInfos` |
| 列表 · 所属分组 | `groupNames`（VO 无此字段，恒空，见第八章） | `pageDeviceInfos` |
| 列表 · 接入协议 | `protocol` | `pageDeviceInfos`（1207-② 待删） |
| 工具栏 · 批量启用 / 停用 | `selectionItems` + `deviceStatus` | `batchChangeDeviceStatus` |
| 工具栏 · 批量调整所属分组 | `selectionItems` + `batchGroupId` | **无专用接口**：逐台循环 `updateDeviceInfo` |
| 行操作 · 查看 / 修改 / 删除 | `id` | `getDeviceInfo` / `updateDeviceInfo` / `deleteDeviceInfos` |
| 行操作 · 实时播放 | `id` + `onlineStatus` | 跳转视频监控页（`router` 携带 `deviceId`），不调本模块接口 |
| 导出 | `protocol` 在内 13 列 | 前端列配置导出 |

#### 5.1.5 取数逻辑

1. 分页 = `deviceInfoDao.buildQueryWrapper(bo)` 拼条件 + `fillGroupNames` 补分组名，两步在 `DeviceInfoServiceImpl.page` 内完成。
2. `fillGroupNames` 按 `group_id` 批量 `listByIds` 取 `groupName` 回填，注释明确「分组关系已从中间表迁移到设备表 `group_id`，中间表仅保留用于历史追溯」。
3. **但 `buildQueryWrapper` 的 `groupId` 条件仍走中间表**：`inSql(DeviceInfo::getId, "SELECT device_id FROM b_device_group_item WHERE group_id = ?")`。两处口径相反——按分组筛选的结果与列表里显示的分组名会不一致（移出分组的设备仍被筛出）。
4. 模糊搜索 `searchValue` 是一个跨 8 列的 `like`/`likeCast` 组合：`id`、`member_key`、`device_id`、`device_name`、`area_code`、`address`、`device_model`、`factory_code`、`factory_name`。
5. 精确条件：`id`、`member_key`、`device_type`、`protocol`、`online_status`、`device_status`、`area_code` 为 `eq`；`device_id`、`device_name`、`factory_name` 为 `like`；`create_time` 为区间。
6. 「所属分组」列的取数在页面里写的是 `groupNames`，而 VO 只有单值的 `groupName`，因此该列恒显示 `-`——列、VO、注释三处口径已经互不一致。
7. 新增不是「填表单建档案」，而是先 `existsByMemberKeyAndDeviceId` 判重，再 `queryDeviceInfo` 发起真实 HTTP 到视频云，拿到设备档案后才 `insert`；视频云查不到设备时整笔失败。

#### 5.1.6 枚举 · 字典

| 值 | 含义 | 枚举 / 字典 |
| --- | --- | --- |
| 0 / 1 | 离线 / 在线 | `online_status`，字典 `device_online_status` |
| 0 / 1 | 停用 / 启用 | `device_status`，字典 `device_status` |
| 0 / 1 / 4 / 5 | IPC / Smart / NVR / 天翼看家 | 字典 `device_type`；视频监控页另有一份本地 map，见 5.3.8 |
| 整数 | 接入协议编号 | **无字典**，前端 `AFormInput type="number"` 裸填（1207-② 要求删除该字段） |

#### 5.1.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-DEV-01 | 设备在「视频云租户 + 设备编码」维度唯一，重复新增直接报「设备编码已存在」 | `existsByMemberKeyAndDeviceId` |
| RULE-DEV-02 | 设备档案只能从视频云同步建立，本平台不提供手工建档：新增 = 拉取 + 落库，视频云无此设备时整笔失败 | `add` 内 `queryDeviceInfo` + `视频云未查询到设备` |
| RULE-DEV-03 | 删除是逻辑删除，`is_deleted` 由 `@TableLogic` 处理，任何页面都没有物理删除 | `batchDelete` |
| RULE-DEV-04 | 批量启停只允许 0 / 1 两个取值，只改 `device_status`，**不动 `online_status`** | `batchChangeStatus`（「设备状态取值不合法」） |
| RULE-DEV-05 | 在线状态与启停状态是两个正交维度：停用的设备仍可能在线，离线也不等于停用 | `b_device_info` 两列分列，字典分立 |
| RULE-DEV-06 | 一台设备最多属于一个分组（多对一，`group_id` 单值），换组即覆盖原归属 | `b_device_info.group_id` + `DeviceGroupServiceImpl.addDevices` |
| RULE-DEV-07 | 播放前必须同时满足「设备存在」「已配置接入编码」「在线」三个条件，任一不满足直接拒绝 | `getPlayUrl` 四段校验 |
| RULE-DEV-08 | 取流地址不落库、不缓存，每次进入播放都重新向视频云申请 | `getPlayUrl` 每次调用 `queryMediaPlay` |
| RULE-DEV-09 | 修改设备不允许把字段清空成 NULL：`updateById` 忽略 null，要靠分组模块的 `lambdaUpdate` 才能把 `group_id` 置空 | `update` 使用 `updateById` |
| RULE-DEV-10 | 批量调整分组是前端循环调 `updateDeviceInfo`，N 台设备发 N 次请求，无事务、部分成功即部分落库 | `deviceInfo.vue:347-377` |

#### 5.1.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 设备 / 通道 / 点位 | 同一实体 `b_device_info`，业务上三个叫法混用 | 不是三张表，也没有独立的「通道」实体 | `DeviceInfo.java` |
| 设备编码 | `device_id` | 同时是视频云接入编码，改名会直接断流 | `getPlayUrl` 用 `deviceId` 取流 |
| 接入协议 | `protocol` | 只是个整数，平台不解析、不据此分流 | 前端裸数字框 |
| 视频云租户 | `member_key` | 一台设备必须同时有 `member_key` 与 `device_id` 才能被同步或取流 | `add` / `getPlayUrl` |
| 在线状态 | `online_status` | 平台侧只读，不能手工改；手工「置离线」不被支持 | `batchChangeStatus` 不碰该列 |
| 所属分组 | `group_id` | 单值、可空；一个设备不能被两个分组共享 | `DeviceGroupServiceImpl.addDevices` 覆盖式写入 |
| 实时播放 | 跳转到视频监控页 | 设备列表本身不内嵌播放器，只做跳转 | `goVideoMonitor` |

#### 5.1.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 建档只走视频云同步 | DDD-27 防腐层 | `add` 内 `queryDeviceInfo` 后 `insert` | 平台不重复维护设备元数据，避免与视频云漂移 | `DeviceInfoServiceImpl.add` | 视频云不可用时无法新增设备 |
| 在线与启停分两列 | APSD-11 单一表达 | `online_status` / `device_status` | 平台只拥有启停，视频云只拥有在线 | `b_device_info` | 两个状态在页面上相邻，易被当成一个开关 |
| 分组归属外键放设备侧 | DDD-13 聚合 | `b_device_info.group_id` | 分组不持有设备列表，避免双向引用 | `DeviceGroupServiceImpl` | 中间表仍在被查询使用（见 5.1.5） |
| 分页派生字段批量回填 | RF-06 | `fillGroupNames` 一次 `listByIds` | 列表不做 N+1 查询 | `DeviceInfoServiceImpl:104` | 只填了 `groupName` 一个字段 |
| 播放前置条件前置到服务端 | RF-11 | `getPlayUrl` 四段校验 | 前端禁用按钮只是提示，服务端才是判据 | `DeviceInfoServiceImpl:183` | 无 |

**模块设计八问**

1. 限界上下文：**设备台账与画面通道**——掌握「平台认识哪些设备、它们属于谁、能不能看画面」，不掌握设备侧的运行细节。
2. 统一语言：设备 / 通道 / 点位 / 设备编码 / 接入编码 / 在线状态 / 启停状态 / 所属分组 / 视频云租户。
3. 切分依据：按「谁维护这类数据」切分——视频云维护设备存在性与在线状态，平台维护启停与归属，因此本节的写操作只覆盖后者。
4. 实体：`DeviceInfo`（设备台账）、`DeviceGroup`（分组）、`DeviceGroupItem`（历史归属留痕）。
5. 聚合根：`b_device_info` 是聚合根（设备是归属、抽帧、巡检、告警的共同锚点），分组是独立的聚合根。
6. 依赖方向：设备 → 分组（只读分组名）；设备 ← 抽帧策略（策略反查设备）；**设备不依赖告警、不依赖工单**。
7. 子域归类：核心子域（设备是几乎所有业务的前置主语）。
8. 表意接口：`/device/deviceInfo/*` 七个动词化路径，`getDevicePlayUrl` 明确表达「取地址」而不是「取视频」。

**模块边界自检**

- 是否写其它模块的表：**是**——`DeviceGroupServiceImpl.batchDelete` 直接 `update b_device_info set group_id=null`（同一 `device` 包内，可接受）。
- 是否读其它模块的表：**是**——视频云同步读 `b_device_group` 取分组名；巡检服务读 `b_work_order` 回填工单号。均通过 DAO 读取，未跨模块写。
- 是否有循环依赖：设备 ↔ 分组互为引用（设备存 `group_id`，分组的删除要清 `group_id`），属同一包内双向，需在包外只看 Service。
- 对外稳定契约：`/device/deviceInfo/*` 七个接口 + `DeviceInfoVo` 的派生字段；下游（抽帧、告警、工单、巡检）依赖的是**设备编码**，不是设备主键。
- 内部实现是否外泄：`groupNames` 字段名泄漏了「可能多分组」的历史设计，而实现是单分组；`protocol` 是内部整数却直接暴露给用户。

### 5.2 设备分组

#### 5.2.1 代码位置

| 层 | 位置 |
| --- | --- |
| Controller | `device.controller.DeviceGroupController`（`/device/deviceGroup`，10 个接口） |
| 业务逻辑 | `device.service.impl.DeviceGroupServiceImpl`（约 700 行，分组增删改 + 成员设备 + 策略反查 + 巡检关联） |
| DAO | `device.dao.impl.DeviceGroupDaoImpl`（`buildQueryWrapper`、`existsByGroupName`） |
| 实体 | `device.domain.DeviceGroup`（`b_device_group`）、`device.domain.DeviceGroupItem`（`b_device_group_item`） |
| 入参 / 出参 | `DeviceGroupBo` / `DeviceGroupVo`、`DeviceGroupAssignBo`、`GroupFrameStrategyVo` |
| Mapper | `device.mapper.DeviceGroupMapper`、`device.mapper.DeviceGroupItemMapper` |
| 前端页面 | `plus-ui/src/views/business/device/deviceGroup.vue`（808 行，左列表 + 右四页签） |
| 前端 API | `plus-ui/src/api/business/device/deviceGroupApi.ts` |

#### 5.2.2 数据表 `b_device_group` / `b_device_group_item`

| 字段 | 说明 |
| --- | --- |
| `group_name` | 分组名称，全局唯一（见 RULE-DEVG-01） |
| `owner_user_ids` | 责任人，逗号分隔的多用户 ID；工单派单时优先匹配 |
| `topics` | 订阅 Topic，**单值**：一个分组只订阅一个 Topic |
| `status` | 启用状态（1 启用 / 0 停用） |
| `inspect_policy_id` | 关联的巡检策略，**外键放在分组侧**，一条策略可被多个分组关联 |
| `remark` | 备注 |
| `is_deleted` | 逻辑删除标记 |
| `b_device_group_item.group_id` / `device_id` | 中间表，**仅作历史归属留痕**，不再作为归属判据 |

`DeviceGroupVo` 派生字段：`ownerUserNames`、`inspectPolicyName`、`deviceCount`、`onlineCount`、`offlineCount`、`disabledCount`、`createTime`、`updateTime`。

#### 5.2.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/device/deviceGroup/pageDeviceGroups` | 分组分页 |
| GET | `/device/deviceGroup/listDeviceGroups` | 分组全量列表（下拉框用） |
| GET | `/device/deviceGroup/getDeviceGroup/{id}` | 分组详情 |
| GET | `/device/deviceGroup/listGroupDevices/{groupId}` | 分组成员设备（含生效策略与来源） |
| GET | `/device/deviceGroup/getGroupFrameStrategy/{groupId}` | 反查覆盖本分组的抽帧策略（只读快照） |
| POST | `/device/deviceGroup/addDeviceGroup` | 新增分组 |
| PUT | `/device/deviceGroup/updateDeviceGroup` | 修改分组（含订阅 Topic、巡检策略关联） |
| DELETE | `/device/deviceGroup/deleteDeviceGroups/{ids}` | 删除分组（有设备时拒绝） |
| POST | `/device/deviceGroup/addGroupDevices` | 把设备加入分组（覆盖原归属） |
| POST | `/device/deviceGroup/removeGroupDevices` | 把设备移出本分组 |

#### 5.2.4 展示模块 ↔ 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 左侧分组列表 | `groupName` / `deviceCount` / `ownerUserNames` | `listDeviceGroups`（前端按 `keyword` 本地过滤） |
| 左侧「新增分组」 | 全表单 | `addDeviceGroup` |
| 页签「基本信息」 | `groupName` / `ownerUserNames` / `status` / `deviceCount` / `topics` / `remark` | `getDeviceGroup` |
| 页签「抽帧策略」（只读） | `strategyName` / `sourceName` / `intervalText` / `timeStart` / `algos` / `ruleNames` | `getGroupFrameStrategy` |
| 页签「成员设备」 | `deviceId` / `deviceName` / `onlineStatus` / `effectiveStrategyName` / `effectiveStrategySource` | `listGroupDevices` |
| 「管理设备」弹窗 | 候选设备列表 + `pendingDeviceIds` | `pageDeviceInfos` + `addGroupDevices` / `removeGroupDevices` |
| 页签「巡检执行」· 关联策略 | `bindPolicyId` | `updateDeviceGroup` |
| 页签「巡检执行」· 策略摘要 | `policyName` / `judgeModeName` / `inspectScheduleText` / `suppressHours` | `getDeviceGroup` + `pageInspectPolicies` |
| 页签「巡检执行」· 三张卡片 | `policyName` / 轮次数 / `abnormalCount` | `listInspectRecords` + `getInspectSummary` |
| 页签「巡检执行」· 设备执行记录 | `recordDeviceId` | `listInspectRecordsByDevice` + `listInspectDetails` |

#### 5.2.5 取数逻辑

1. 左侧列表取 `listDeviceGroups`（**无分页、无服务端筛选**），`keyword` 在前端对 `groupName` 做 `filter`；分组数量增长后这里会成为性能与可用性双重瓶颈。
2. 每行的 `deviceCount` / `onlineCount` / `offlineCount` / `disabledCount` 由 `fillDeviceCount` 统计：按 `b_device_info.group_id` 分组计数，**不是**查中间表。
3. 选中分组后右侧内容全部由 `getDeviceGroup(id)` 驱动：`ownerUserNames` 由 `owner_user_ids` 逐个 `queryNickName` 回填，`inspectPolicyName` 按 `inspect_policy_id` 查策略名。
4. 「抽帧策略」页签调 `getGroupFrameStrategy`，内部走 `frameStrategyResolver.resolveByGroup(groupId)`；策略为空时返回 `covered=false`，页面用「未覆盖」标签与空描述兜底。
5. 「成员设备」页签调 `listGroupDevices`，按 `device.getGroupId() == groupId` 过滤，再逐台补生效策略与来源。
6. 「管理设备」弹窗的候选设备取 `pageDeviceInfos`（全部设备），每项 label 里带「当前：分组名」，便于判断「移出后会不会变成未分组」。
7. 「巡检执行」页签的轮次数取 `listInspectRecords(policyId)` 的长度，命中设备数取 `getInspectSummary(policyId).abnormalCount`（该值来自最近一次巡检记录的快照，不是实时推算）。

#### 5.2.6 枚举 · 字典

| 值 | 含义 | 枚举 / 字典 |
| --- | --- | --- |
| 1 / 0 | 启用 / 停用 | 字典 `sys_boolean_flag` 口径（沿用设备状态字典） |
| 1 / 0 | 已覆盖 / 未覆盖（策略页签标签） | 前端标签，无字典 |
| 一个 Topic 字符串 | 分组订阅的主题 | 候选来自「消息中枢 › 消费管道」里已启用的 `topic_name` |

#### 5.2.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-DEVG-01 | 分组名称唯一，新增与修改都校验，重名报「分组名称已存在」 | `existsByGroupName` |
| RULE-DEVG-02 | 一台设备最多属于一个分组，加入新分组会覆盖原分组，不做多分组并存 | `addDevices` 用 `update(groupId, wrapper)` 覆盖 |
| RULE-DEVG-03 | 分组下还有设备时禁止删除，提示「分组下还有设备，请先解绑」 | `batchDelete` 前置检查 |
| RULE-DEVG-04 | 删除分组时同步清空设备的 `group_id`，并把中间表记录一并删除 | `batchDelete` 三步：清归属 → 删中间表 → 删分组 |
| RULE-DEVG-05 | 一个分组只能关联一条巡检策略，外键在分组侧；一条策略可被多个分组关联 | `update` 的 `inspectPolicyId` 单值列 |
| RULE-DEVG-06 | 关联不存在的巡检策略直接拒绝，提示「关联的巡检策略不存在，请刷新后重试」 | `update` 校验 |
| RULE-DEVG-07 | 清空巡检策略必须用 `lambdaUpdate`，否则 null 会被 `updateById` 忽略，解绑静默失败 | `update` 注释与其实现 |
| RULE-DEVG-08 | 一个分组只订阅一个 Topic，候选只来自已启用的消费管道 | `topics` 单值 + 前端下拉候选 |
| RULE-DEVG-09 | 抽帧策略在分组页**只读展示**，不可编辑；编辑入口在「通道抽帧策略 › 抽帧策略配置」 | `getGroupFrameStrategy` 只读 + 页面 alert |
| RULE-DEVG-10 | 中间表 `b_device_group_item` 只追加不删（除删除分组时），仅作历史追溯 | `addDevices` 只 insert、`removeDevices` 不动中间表 |
| RULE-DEVG-11 | 移出设备只清「本分组」的设备，`lambdaUpdate` 带 `eq(group_id, 本组)` 条件，防止误清刚被别处改归属的设备 | `removeDevices` |

#### 5.2.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 设备分组 / 分组 | `b_device_group` | 是**归属容器**，不是权限分组、不是组织架构 | `DeviceGroup.java` |
| 责任人 | `owner_user_ids`（多人） | 只作为工单派单时的优先匹配来源，不承担权限 | `update` + 工单派单 |
| 订阅 Topic | `topics` | 一个分组一个 Topic；分组不自己发消息，只声明订阅关系 | 前端下拉 + `topics` 列 |
| 覆盖策略 | `getGroupFrameStrategy` | 只反查「哪条策略覆盖我」，不写入策略 | 只读快照 |
| 策略来源 `sourceName` | 恒返回「分组绑定」 | 与 `FrameStrategyResolver` 的真实来源不一致，见第八章 | `DeviceGroupServiceImpl` |
| 巡检关联 | `inspect_policy_id` | 分组挂策略，不是策略挂分组（关系方向不可互换） | `b_device_group` 外键 |
| 成员设备 | `listGroupDevices` | 只列「当前归属在本分组」的设备，不含历史上属于过本组的 | 按 `group_id` 过滤 |

#### 5.2.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 归属外键放设备侧 | DDD-13 | 设备表 `group_id` 单值 | 分组不持有设备清单，避免双写 | `b_device_info.group_id` | 中间表仍在被查询（5.1.5） |
| 中间表降级为留痕 | APSD-03 | `addDevices` 只追加 | 历史可追溯，但不作判据 | `b_device_group_item` | 有人可能继续按中间表统计 |
| 删除分组先清归属 | RF-06 | `batchDelete` 三步串行 | 避免产生悬空 `group_id` | `DeviceGroupServiceImpl` | 三步非同一事务时可能半途失败 |
| 策略关联只读 | APSD-07 | `getGroupFrameStrategy` | 分组不复制策略字段，只反查 | 策略页签 | `sourceName` 被硬编码 |
| 清空字段用 lambdaUpdate | RF-11 | `update` 逐列 `set` | `updateById` 无法置 NULL 是框架约束 | `DeviceGroupServiceImpl:144` | 后续新增可空列易复发 |

**模块设计八问**

1. 限界上下文：**设备的归属与协作范围**——谁负责、订阅哪条消息流、被哪条抽帧策略覆盖、挂哪条巡检策略。
2. 统一语言：分组 / 责任人 / 订阅 Topic / 成员设备 / 覆盖策略 / 巡检关联。
3. 切分依据：按「归属关系」切分，分组是唯一允许持有「多台设备共同属性」的地方。
4. 实体：`DeviceGroup`（聚合根）、`DeviceGroupItem`（历史留痕）。
5. 聚合根：`DeviceGroup`；设备不在其内部，只被引用。
6. 依赖方向：分组 → 设备（只读名称/状态）、分组 → 抽帧策略（只读反查）、分组 → 巡检策略（持有外键）；**分组不被设备反向写**。
7. 子域归类：核心子域。
8. 表意接口：`addGroupDevices` / `removeGroupDevices` 用「加入/移出」而非「update」，语义清晰。

**模块边界自检**

- 是否写其它模块的表：**是**——删除分组时 `update b_device_info set group_id=null`；写 `b_device_group_item`。均在 `device` 包内。
- 是否读其它模块的表：**是**——读抽帧策略（`frameStrategyResolver`）与巡检策略（`IDeviceInspectPolicyDao`）、读管道 Topic（`pageMqPipelines` 前端直查消息中枢接口）。
- 是否有循环依赖：与设备、巡检策略均为双向（外键方向相反），需靠 Service 收敛。
- 对外稳定契约：`/device/deviceGroup/*` 十个接口；下游只依赖「分组 → 设备集合」这一能力。
- 内部实现是否外泄：前端直接用 `pageMqPipelines` 拿 Topic 候选，等于把「消息中枢」的数据结构泄漏到设备页；`sourceName` 的硬编码文案也是实现外泄。

### 5.3 视频监控

#### 5.3.1 代码位置

| 层 | 位置 |
| --- | --- |
| Controller | `device.controller.DeviceInfoController#getDevicePlayUrl`（`/device/deviceInfo/getDevicePlayUrl/{id}`） |
| 业务逻辑 | `device.service.impl.DeviceInfoServiceImpl#getPlayUrl`（校验链）→ `TyDeviceMediaPlayServiceImpl#queryMediaPlay`（视频云调用） |
| 第二入口 | `device.controller.TyDeviceMediaController`（`/tyDeviceMedia`，`mediaPlay` / `mediaLive`，**无权限注解**） |
| 工具 | `device.util.Md5Utils#generatorSign`、`device.constant.UrlConstants` |
| 对接日志 | `integrationlog.util.IntegrationLogHelper#record` → `b_integration_log` |
| 前端页面 | `plus-ui/src/views/business/device/videoMonitor.vue`（417 行，单路 / 4 分屏 / 9 分屏） |
| 前端 API | `plus-ui/src/api/business/device/deviceInfoApi.ts`（`getDevicePlayUrl`）、`deviceGroupApi.ts`（分组下拉） |

#### 5.3.2 数据表

| 表 | 本节用到的字段 | 说明 |
| --- | --- | --- |
| `b_device_info` | `device_id`、`member_key`、`online_status`、`device_name`、`device_type`、`group_id` | 左侧设备列表与取流参数来源 |
| `b_integration_log` | `log_type`、`api_name`、`api_url`、`direction`、`req_summary`、`resp_code`、`resp_summary`、`cost_ms`、`success`、`fail_reason`、`biz_key`、`call_time` | 每次取流都留一条 `video_stream` 出站日志 |

**流地址不落库**：`flvUrl` / `rtmpUrl` / `rtspUrl` 都是每次请求现算，库里没有视频地址字段。

#### 5.3.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/device/deviceInfo/getDevicePlayUrl/{id}` | 页面唯一入口，返回 `flvUrl` / `rtmpUrl` / `rtspUrl` |
| GET | `/tyDeviceMedia/mediaPlay` | 视频云代理直连：`memberkey` + `deviceId`，返回原始响应，**无鉴权** |
| GET | `/tyDeviceMedia/mediaLive` | 申请 HTTP-M3U8（`accesstype=1`、`m3u8Type=1`），**无鉴权** |

#### 5.3.4 展示模块 ↔ 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 左侧「监控设备」列表 | `deviceName` / `onlineStatus` / `deviceType` | `pageDeviceInfos` |
| 左侧分组过滤 | `groupId` | `listDeviceGroups` |
| 播放单格 | `flvUrl` | `getDevicePlayUrl` |
| 「播放 / 停止 / 全屏」 | 本地播放器状态 | 不调接口 |
| 「截图」 | 本地 canvas | 不调接口 |
| 「视频回放」 | — | 不调接口，仅提示功能未开放 |
| 分屏切换（1 / 4 / 9） | 本地 `layoutMode` | 不调接口 |

#### 5.3.5 取数逻辑

1. 页面初始化：`pageDeviceInfos`（`pageSize:100`）+ `listDeviceGroups` 各一次；设备列表在前端按 `onlineStatus` 倒序，在线设备排前。
2. 支持 `route.query.deviceId` 从设备列表跳转过来自动选中并播放；无该参数时只展示设备列表。
3. 点击设备：单路模式直接 `startCellPlay(0, item)`；分屏模式填入「当前选中格」，然后自动跳到下一个空格（`findIndex(cell => !cell.device)`）。
4. 每次播放都调 `getDevicePlayUrl(id)`，拿到 `flvUrl` 后 `flvjs.createPlayer({ type: 'flv', url, isLive: true, cors: true })` 挂到对应格的 `video` 元素。
5. **每一格一个独立的 flv.js 实例**，地址与播放器都登记在 `Map<number, …>` 里（非响应式），避免 Vue 响应式代理破坏播放器对象。
6. 异步竞态：每次请求带自增序号写进 `seqMap`，响应回来时序号对不上就整条丢弃，防止「点 A、再点 B」时 A 的地址覆盖 B 的格子。
7. 切换分屏布局时先 `stopAllPlayers()` 销毁全部实例，再保留已绑定设备并只对在线设备重播。
8. 取流失败文案三档：浏览器不支持 `当前浏览器不支持 FLV 播放`、播放器报错 `播放错误: <errorType> - <errorDetail>`、接口失败 `播放失败: <msg>` / `未获取到可播放的流地址`。

#### 5.3.6 枚举 · 字典

| 值 | 含义 | 枚举 / 字典 |
| --- | --- | --- |
| 1 / 4 / 9 | 单路 / 4 分屏（2×2）/ 9 分屏（3×3） | 前端 `layoutMode`，无字典 |
| 0 / 1 / 4 / 5 | IPC / Smart / NVR / 天翼看家 | 页面本地 map（与字典 `device_type` 重复，见第八章） |
| `1` / `0` / `-1` | 视频云业务码：成功 / 失败 / 设备离线 | 视频云口径，**与平台 `R` 的 code 语义不同**，不可混用 |
| `video_stream` | 对接日志类型 | `IntegrationLogHelper.LOG_TYPE_VIDEO_STREAM` |

#### 5.3.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-DEVV-01 | 取流前必须校验「设备存在 → 有接入编码 → 在线」三个前置条件，任一不满足直接抛业务错误 | `getPlayUrl` 四段校验 |
| RULE-DEVV-02 | 一次请求只返回一格地址，多路分屏 = 多次请求，平台不提供批量取流接口 | 页面按格调用 |
| RULE-DEVV-03 | 每格独立播放器，切布局必须全部销毁后重建 | `stopAllPlayers` + 重播逻辑 |
| RULE-DEVV-04 | 异步响应必须带序号守卫，过期响应丢弃 | `seqMap` |
| RULE-DEVV-05 | 视频回放**未实现**，点击只弹「P5 阶段开放」提示 | `openPlayback` 只调 `showAlertWarning` |
| RULE-DEVV-06 | 每次取流都写一条 `video_stream` 出站日志，成功与失败都留痕（失败原因截 500 字） | `recordIntegrationLog` |
| RULE-DEVV-07 | 视频云业务码 `1` 才是成功，`0` 失败、`-1` 设备离线；`code != "1"` 或有字段缺失即判失败 | `VIDEO_CLOUD_SUCCESS = "1"` |
| RULE-DEVV-08 | 截图在前端 canvas 完成并直接下载（`snapshot_<设备编码>_<毫秒>.png`），不经过服务端、不落 OSS | `snapshotCell` |
| RULE-DEVV-09 | 平台侧不缓存流地址，每次进入播放都重新申请，地址有效期由视频云决定 | 每次 `getDevicePlayUrl` |
| RULE-DEVV-10 | 分屏只对在线设备自动重播，离线设备保留占位不重试 | 切布局逻辑 |

#### 5.3.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 实时视频 / 直播 | flv.js + HTTP-FLV | 只支持 FLV；HLS 靠 `mediaLive` 返回的 m3u8 地址，页面未使用 | `flvjs.createPlayer` |
| 视频回放 | **未实现** | 只有按钮与提示，没有查询录像的接口 | `openPlayback` |
| 截图 | 浏览器 canvas 截图 | 截的是**播放器画面**，分辨率受播放器窗口限制，不是原始码流 | `snapshotCell` |
| 取流地址 | `flvUrl` / `rtmpUrl` / `rtspUrl` | 平台只用 `flvUrl`，另两个只透传不用 | `getPlayUrl` 返回体 |
| 视频云签名 | `Md5Utils.generatorSign` | 32 位大写 MD5，按参数 Map 顺序拼接；null 入参直接抛异常 | `Md5Utils` |
| 对接日志 | `b_integration_log`（`video_stream`） | 排查取流问题第一落点；不含视频内容本身 | `IntegrationLogHelper` |

#### 5.3.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 播放器每格独立 | APSD-03 | `Map<number, player>` | 一格故障不影响其他格 | `videoMonitor.vue` | 9 分屏同时 9 路时浏览器负载高 |
| 序号守卫丢弃过期响应 | RF-11 | `seqMap` | 不依赖「取消请求」能力 | 同上 | 无 |
| 流地址不落库 | APSD-07 | 按需申请 | 避免存过期地址造成「点开就失败」 | `getPlayUrl` | 视频云抖动直接体现为播放失败 |
| 取流全程留痕 | DDD-27 | `IntegrationLogHelper.record` | 平台不解析流内容，只记调用事实 | `TyDeviceMediaPlayServiceImpl` | 日志量大时需保留策略 |
| 业务码翻译后再判 | RF-09 | `VIDEO_CLOUD_SUCCESS` 常量 | 视频云码与平台码语义隔离 | 同上 | 仍有多处散落字符串比较 |

**模块设计八问**

1. 限界上下文：**看画面**——把「某台在线设备的实时画面」送到浏览器，不含录像、不含回放、不含视频存储。
2. 统一语言：实时视频 / 直播 / 分屏 / 取流地址 / 视频云业务码。
3. 切分依据：按「是否需要服务端参与」切分——只有「取地址」需要服务端，其余（播放、分屏、截图）全在前端。
4. 实体：无独立实体，依附 `DeviceInfo`。
5. 聚合根：`DeviceInfo`（设备即通道）。
6. 依赖方向：视频监控 → 设备（只读取流参数）、→ 视频云（外呼）；不被任何模块依赖。
7. 子域归类：支撑子域（有它才能验证告警，但本身不产生业务数据）。
8. 表意接口：`getDevicePlayUrl` 表达「取地址」；`mediaPlay` / `mediaLive` 是**内部代理**，不应暴露给业务页面。

**模块边界自检**

- 是否写其它模块的表：只写 `b_integration_log`（跨包写日志表，通过 Helper 收敛）。
- 是否读其它模块的表：读 `b_device_info`、`b_device_group`。
- 是否有循环依赖：无。
- 对外稳定契约：`getDevicePlayUrl` 的返回三键（`flvUrl` / `rtmpUrl` / `rtspUrl`）是前端唯一依赖。
- 内部实现是否外泄：**是**——`/tyDeviceMedia/*` 把视频云原始报文与 `memberkey` 直接暴露为 HTTP 接口，且无鉴权注解。

### 5.4 设备自动巡检

#### 5.4.1 代码位置

| 层 | 位置 |
| --- | --- |
| Controller | `device.controller.DeviceInspectPolicyController`（`/device/inspectPolicy`，7 接口）、`device.controller.DeviceInspectRecordController`（`/device/inspectRecord`，4 接口） |
| 业务逻辑 | `device.service.impl.DeviceInspectPolicyServiceImpl`（策略 CRUD + 分组绑定 + 派生字段）、`DeviceInspectRecordServiceImpl`（记录 / 明细 / 汇总查询） |
| DAO | `device.dao.impl.DeviceInspectPolicyDaoImpl`、`DeviceInspectRecordDaoImpl`、`DeviceInspectDetailDaoImpl` |
| 实体 | `device.domain.DeviceInspectPolicy`（`b_device_inspect_policy`）、`DeviceInspectRecord`（`b_device_inspect_record`）、`DeviceInspectDetail`（`b_device_inspect_detail`） |
| 入参 / 出参 | `DeviceInspectPolicyBo` / `DeviceInspectPolicyVo`、`DeviceInspectRecordVo`、`DeviceInspectDetailVo`、`DeviceInspectPolicySummaryVo` |
| 枚举 | `device.enums.JudgeModeEnum`（1 连续失败次数 / 2 离线时长 / 3 两者满足其一） |
| 前端页面 | `plus-ui/src/views/business/device/inspectPolicy/`：`inspectPolicy.vue`（500 行）、`InspectPolicyForm.vue`（549 行）、`InspectRecordTable.vue`、`InspectDetailTable.vue` |
| 前端 API | `plus-ui/src/api/business/device/inspectPolicyApi.ts` |

#### 5.4.2 数据表

`b_device_inspect_policy`（策略）：

| 字段 | 说明 |
| --- | --- |
| `policy_name` | 策略名称，唯一 |
| `judge_mode` | 判定方式：1 连续失败次数 / 2 离线时长 / 3 两者满足其一 |
| `fail_threshold` | 连续失败次数阈值（仅 1、3 有值），默认 5 |
| `offline_minutes` | 离线时长阈值（仅 2、3 有值），默认 30 |
| `inspect_start_time` | 巡检开始时间（`LocalTime`，只到分钟） |
| `inspect_interval_minutes` | 巡检间隔（分钟） |
| `inspect_times` | 当天巡检次数 |
| `suppress_hours` | 重复抑制窗口（小时），0 表示不抑制 |
| `auto_close` | 恢复后自动关单（1 是 / 0 否），默认 0 |
| `status` | 1 启用 / 0 停用 |
| `last_run_time` | 最近一次执行时间 |
| `remark` / `is_deleted` | 备注 / 逻辑删除 |

`b_device_inspect_record`（轮次记录）：`policy_id`、`policy_name`、`round_no`、`start_time`、`end_time`、`total_count`、`abnormal_count`、`hit_count`、`suppress_count`、`result`、`fail_reason`、`is_deleted`。**没有 `cost_ms` 列**，耗时由起止时间推算。

`b_device_inspect_detail`（设备明细）：`record_id`、`device_id`、`device_name`、`device_code`、`group_id`、`group_name`、`online_status`、`continuous_fail`、`offline_minutes`、`abnormal`、`hit_reason`、`suppressed`、`work_order_id`、`is_deleted`。**没有 `work_order_no` 列**，工单号按 `work_order_id` 批量回填。

#### 5.4.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/device/inspectPolicy/pageInspectPolicies` | 策略分页 |
| GET | `/device/inspectPolicy/getInspectPolicy/{id}` | 策略详情（含已关联分组） |
| POST | `/device/inspectPolicy/addInspectPolicy` | 新增策略（含分组绑定） |
| PUT | `/device/inspectPolicy/updateInspectPolicy` | 修改策略（含分组绑定重设） |
| DELETE | `/device/inspectPolicy/deleteInspectPolicies/{ids}` | 删除策略（被分组关联时拒绝） |
| GET | `/device/inspectPolicy/listAvailableGroups` | 可绑定的分组候选（未被他策略占用，编辑时含自己） |
| GET | `/device/inspectPolicy/listPolicyGroups/{policyId}` | 本策略已关联的分组 |
| GET | `/device/inspectRecord/listInspectRecords/{policyId}` | 某策略最近 N 天的轮次 |
| GET | `/device/inspectRecord/listInspectRecordsByDevice/{deviceId}` | 某台设备被巡检过的轮次（按明细定轮次） |
| GET | `/device/inspectRecord/listInspectDetails/{recordId}` | 某一轮的设备级明细 |
| GET | `/device/inspectRecord/getInspectSummary/{policyId}` | 策略执行汇总（关联分组数、覆盖设备数、最近一轮） |

#### 5.4.4 展示模块 ↔ 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 搜索栏 4 项 | `searchValue` / `policyName` / `judgeMode` / `status` | `pageInspectPolicies` |
| 列表 · 策略名称 / 判定方式 / 两类阈值 | `policyName` / `judgeModeName` / `failThreshold` / `offlineMinutes` | `pageInspectPolicies` |
| 列表 · 巡检时间 / 关联分组 / 覆盖设备 | `scheduleDesc` / `groupNames` / `deviceCount` | `pageInspectPolicies` |
| 列表 · 最近执行 / 状态 | `lastRunTime` / `status` | `pageInspectPolicies` |
| 表单 · 判定条件 | `judgeMode` + `failThreshold` / `offlineMinutes`（按判定方式显隐） | `addInspectPolicy` / `updateInspectPolicy` |
| 表单 · 巡检时间 | `inspectStartTime` / `inspectIntervalMinutes` / `inspectTimes` + 预览 | 同上 |
| 表单 · 重复抑制与关单 | `suppressHours` / `autoClose` | 同上 |
| 表单 · 关联分组 | `selectedGroupIds` | `listAvailableGroups` + 提交时一并写 |
| 执行记录表 | `days` + 10 列 | `listInspectRecords` / `listInspectRecordsByDevice` |
| 执行明细表 | 9 列 | `listInspectDetails` |
| 分组页「巡检执行」三卡片 | `policyName` / 轮次数 / `abnormalCount` | `getInspectSummary` |

#### 5.4.5 取数逻辑

1. 策略分页 = `buildQueryWrapper` + `fillDerivedFields`：`judgeModeName` 由枚举翻译，`scheduleDesc` 由 `buildScheduleDesc` 现算，`groupNames` / `groupCount` / `deviceCount` 由分组侧外键反查（**分组外键在分组表**，策略表不存 `group_ids`）。
2. `buildScheduleDesc` 的算法：以 `inspect_start_time` 为起点，每次加 `inspect_interval_minutes`，连续生成 `inspect_times` 个时刻，用 `" / "` 连接成 `08:00 / 08:30 / 09:00` 形式；任一参数缺失返回 null，页面显示空。
3. `deviceCount` 由 `countDevices(groups)` 统计：`in (group_id, 关联分组)` 后**按设备 id 去重**，因为存量数据存在跨分组残留，直接累加会虚高。
4. 执行记录默认回溯 1 天，入参 `days` 小于 1 按 1、大于 31 按 31（记录全部保留不清理，不设上限会一次拖出整年历史）。
5. 记录耗时由 `betweenMillis(start, end)` 现算：`end` 为空时返回 null（页面显示「执行中」），`end` 早于 `start` 的脏数据返回 0 而不是负数。
6. 「某台设备的执行记录」按**明细表定轮次**：先用 `listByDeviceSince` 找到这台设备出现过的 `record_id`（去重后 `listByIds`），再按 `start_time` 倒序；这样设备换分组、换策略后，历史轮次依然属于这台设备。
7. 明细排序：`abnormal=1` 的排最前，其余按设备名称升序——运维打开明细是来找「哪台出事了」。
8. 明细里的 `workOrderNo` 不落库：按 `work_order_id` 分批（每批 500）查工单回填，避免逐行查库与 IN 条件过长。
9. 汇总 `getInspectSummary`：策略不存在直接报错；无任何记录时 `latest*` 与 `abnormalCount` 全部保持 `null`，页面据此显示「还没有执行记录」而不是一排 0。

#### 5.4.6 枚举 · 字典

| 值 | 含义 | 枚举 / 字典 |
| --- | --- | --- |
| 1 / 2 / 3 | 连续失败次数 / 离线时长 / 两者满足其一 | `JudgeModeEnum` |
| 1 / 0 | 启用 / 停用 | 字典 |
| 1 / 0 | 是 / 否（恢复后自动关单） | `yesNoOptions` 字典 |
| 1 / 0 | 命中 / 未命中（`abnormal`） | 明细列，字符串比较 `ABNORMAL_YES = "1"` |
| 1 / 0 | 已抑制 / 未抑制（`suppressed`） | 明细列 |
| 文本 | 执行结果（`result`） | 无枚举，任务写入自由文本 |

#### 5.4.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-DEVI-01 | 判定方式非法直接拒绝；只有对应判定方式需要的阈值才补默认值（次数 5 / 分钟 30） | `applyDefaults`（「判定方式不合法」） |
| RULE-DEVI-02 | 策略名称唯一，新增与修改都校验 | `add` / `update`（「策略名称已存在」） |
| RULE-DEVI-03 | 同一分组只能被一条策略关联；保存策略时先解绑「本次未选中」的分组，再绑定新分组 | `bindGroups` 四步 |
| RULE-DEVI-04 | 绑定过程中出现「分组不存在」或「已被其他策略占用」整批失败并列出冲突分组名 | `bindGroups`（「部分设备分组不存在」/「以下分组已关联其他巡检策略」） |
| RULE-DEVI-05 | 已被分组关联的策略不允许删除，必须先解绑 | `batchDelete`（「巡检策略已被设备分组关联」） |
| RULE-DEVI-06 | 巡检时刻 = 开始时间 + 间隔 × (次数 − 1)，只描述「当天」，不跨天、不排未来日期 | `buildScheduleDesc` |
| RULE-DEVI-07 | 重复抑制窗口内同一设备再次被判定异常时只记录不再生成工单；填 0 表示不抑制 | 表单字段说明 + `suppress_hours` |
| RULE-DEVI-08 | 命中统一生成设备类工单（来源 = 设备异常），不按严重程度分档 | 表单页脚固定文案 |
| RULE-DEVI-09 | 恢复后自动关单默认关闭，避免设备抖动导致误关单 | `applyDefaults` 补 `"0"` |
| RULE-DEVI-10 | 执行记录全部保留、不做清理，查询必须带回溯天数上限 31 天 | `MAX_DAYS = 31` 及其注释 |
| RULE-DEVI-11 | 覆盖设备数按设备去重统计，不按分组累加 | `countDevices` |
| RULE-DEVI-12 | **执行任务尚未实现**：全仓没有设备巡检的 `@JobExecutor`，三张表的记录与明细当前无写入方 | 见第八章 |

#### 5.4.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 自动巡检 / 巡检策略 | `b_device_inspect_policy` | 只描述「什么时候查、查什么、命中怎么办」，不负责执行 | 三表分离 |
| 一轮 / 轮次 | `b_device_inspect_record` 的一条 | 一轮 = 对某策略覆盖的全部设备各查一次 | `round_no` |
| 设备明细 | `b_device_inspect_detail` | 一轮里每台设备一条，是判定结果的唯一落点 | 明细表 |
| 连续失败次数 | `continuous_fail` | 取自抽帧记录的失败计数快照，不是实时值 | 明细列 |
| 离线时长 | `offline_minutes` | 同上，是巡检时刻的快照 | 明细列 |
| 抑制 | `suppressed` | 抑制只影响「要不要建单」，不影响异常计数 | `suppress_count` |
| 覆盖设备 | `deviceCount` | 是「关联分组当前设备数的并集」，换策略后旧设备不再计入 | `countDevices` |
| 巡检执行 | **未实现** | 页面上所有执行结果都依赖一个当前不存在的定时任务 | 见第八章 |

#### 5.4.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 三表分离（策略 / 轮次 / 明细） | DDD-08 | 策略表存规则，记录表存轮次，明细存设备判定 | 判定结果不写策略表，避免策略历史被覆盖 | 三张表 | 记录表无写入方 |
| 分组外键放分组侧 | DDD-13 | `b_device_group.inspect_policy_id` | 策略不持有分组 ID 列表，避免双写 | `bindGroups` | 每次列表都要反查 |
| 耗时现算不落库 | RF-09 | `betweenMillis` | 避免任务异常退出时留下与实际不符的耗时 | `DeviceInspectRecordServiceImpl` | 查询时多一次计算 |
| 明细定轮次 | APSD-07 | `listByDeviceSince` | 设备换分组后历史不丢 | 同上 | 明细表随轮次增长 |
| 工单号批量回填 | RF-06 | `loadWorkOrderNo` 每批 500 | 明细表不冗余工单号 | 同上 | 工单删除后显示空 |
| 回溯天数封顶 31 | RF-11 | `normaliseDays` | 记录永久保留但查询必须有界 | 同上 | 跨月追溯需导出 |

**模块设计八问**

1. 限界上下文：**设备可用性巡检**——按策略周期性判断设备是否异常，并把异常转成设备类工单。
2. 统一语言：巡检策略 / 判定方式 / 阈值 / 巡检时刻 / 轮次 / 明细 / 抑制 / 覆盖设备 / 自动关单。
3. 切分依据：按「配置 / 一次执行 / 一台设备」三层切分，所以是三张表而不是一张宽表。
4. 实体：`DeviceInspectPolicy`、`DeviceInspectRecord`、`DeviceInspectDetail`。
5. 聚合根：`DeviceInspectPolicy`（配置）；`DeviceInspectRecord` 是其一次执行的聚合根，明细从属。
6. 依赖方向：巡检 → 设备（读分组与设备）、→ 抽帧记录（读失败计数）、→ 工单（写建单）；**被巡检的设备不反向依赖巡检**。
7. 子域归类：通用子域（业务价值在设备维护，不在火情）。
8. 表意接口：`getInspectSummary` / `listInspectDetails` 用「汇总 / 明细」而非通用 CRUD。

**模块边界自检**

- 是否写其它模块的表：**是**——命中后需建工单（`b_work_order`，当前未实现）；读 `b_frame_grab_record` 取失败计数。
- 是否读其它模块的表：读设备、分组、工单。
- 是否有循环依赖：设备 → 巡检（关联策略）、巡检 → 设备（检查设备），双向。
- 对外稳定契约：策略 CRUD 七接口 + 记录查询四接口；下游（分组页）只依赖 `getInspectSummary` 的 `abnormalCount` 与轮次数。
- 内部实现是否外泄：`scheduleDesc` 是服务端拼好的展示串，页面再拆不开；`judgeModeName` 同理。

'''

DEV_HEAD = {
    'TITLE': '设备管理·功能说明书',
    'CHANGELOG': '| 2026-12-07 | 首版建立：从 `device` 包的四个 Controller、四个页面与五张表反推 | 代码盘点 |',
    'READ': (
        '- 本模块是**全平台的前置主语**：抽帧、算法识别、告警、工单、巡检都以「设备」为锚点，设备编码是全链路业务键。\n'
        '- 四个二级模块按「谁维护」切开：设备列表维护台账、设备分组维护归属、视频监控看画面、自动巡检判可用性。\n'
        '- **分组归属只有一个真相**：`b_device_info.group_id`；中间表 `b_device_group_item` 已降级为历史留痕。任何按中间表统计的口径都属于缺陷。\n'
        '- **在线状态与启停状态是两个维度**：在线由视频云说了算，启停由运营说了算，平台不能手工置在线。\n'
        '- 本模块有 1 个致命的完整性缺口：**自动巡检没有执行任务**，三张巡检表的记录与明细当前无人写入（见第八章）。'
    ),
    'APSD': (
        '| APSD-03 | 把变化的部分隔离出去 | 换视频云厂商要改多少处 | 集中在 `TyDeviceMediaPlayServiceImpl` + `UrlConstants`，但要改 6 个 URL 与签名方式 |\n'
        '| APSD-07 | 依赖抽象而非细节 | 设备是否直接读写抽帧/告警/工单表 | 只读抽帧与工单（经 DAO），不写 |\n'
        '| APSD-11 | 同一概念只有一种表达 | 「设备」「通道」「点位」是否三种实体 | 一张表 `b_device_info`，业务三个叫法 |\n'
        '| APSD-19 | 让错误尽早暴露 | 视频云返回异常时是否静默 | 否，逐段抛出业务话术，且写对接日志 |'
    ),
    'RF': (
        '| RF-01 | 冗余重复 | 是否有两套取流入口 | 是：`getDevicePlayUrl` 与 `/tyDeviceMedia/mediaLive`，后者还无鉴权 |\n'
        '| RF-04 | 隐藏默认值 | 巡检阈值是否有隐性默认 | 是：次数 5、离线 30 分钟，在 `applyDefaults` 里补，页面不提示 |\n'
        '| RF-06 | 耦合过紧 | 分组删除是否直改设备表 | 是，`batchDelete` 直接 `update b_device_info` |\n'
        '| RF-09 | 重复知识 | 设备类型是否有两份定义 | 是：字典 `device_type` 与 `videoMonitor.vue` 本地 map 各一份 |\n'
        '| RF-11 | 一致性漂移 | 列表显示的分组与筛选用的是否同源 | 否：显示用 `group_id`，筛选用中间表（见 5.1.5） |'
    ),
    'DDD': (
        '| DDD-01 | 限界上下文 | 设备台账与画面通道 |\n'
        '| DDD-02 | 统一语言 | 设备 / 通道 / 设备编码 / 在线状态 / 启停状态 / 分组 / 责任人 / 巡检策略 |\n'
        '| DDD-08 | 实体 | `DeviceInfo`、`DeviceGroup`、`DeviceInspectPolicy`、`DeviceInspectRecord` |\n'
        '| DDD-13 | 聚合 | 聚合根 = `b_device_info`；分组与巡检策略是并列聚合根 |\n'
        '| DDD-16 ~ DDD-18 | 表意接口 | `addGroupDevices` / `removeGroupDevices` / `getDevicePlayUrl` / `getInspectSummary` |\n'
        '| DDD-27 ~ DDD-29 | 防腐层 | 视频云调用收敛在 `TyDeviceMediaPlayServiceImpl`，外部报文不进入领域模型 |\n'
        '| DDD-34 / DDD-35 | 子域判定 | 核心子域（设备是全部业务的主语） |'
    ),
    'FLOW': (
        '```\n'
        '【视频云】按 memberKey + deviceId 返回设备档案\n'
        '    │  POST /device/deviceInfo/addDeviceInfo（先查重再拉取）\n'
        '    ▼\n'
        'b_device_info（group_id 为空 = 未分组）\n'
        '    │  设备分组页「管理设备」加入分组\n'
        '    ▼\n'
        'b_device_info.group_id = 某分组  ──►  通道抽帧策略按分组覆盖\n'
        '    │                              ──►  设备自动巡检按分组覆盖\n'
        '    ▼\n'
        '视频监控页：getDevicePlayUrl → 视频云 → flvUrl → 浏览器 flv.js\n'
        '\n'
        '巡检（设计意图，当前无执行任务）：\n'
        '策略（时刻表）→ 一轮执行 → b_device_inspect_record（轮次）\n'
        '                                └► b_device_inspect_detail（每台设备）\n'
        '                                      └► 命中且未抑制 → 设备类工单（来源=设备异常）\n'
        '```\n'
        '\n'
        '四段链路各自独立，唯一共享的是「设备」与「分组」两个锚点；取流失败不影响抽帧，抽帧失败不影响巡检。'
    ),
    'MODTAB': (
        '| 设备列表 | 设备台账 | `plus-ui/src/views/business/device/deviceInfo.vue` | `DeviceInfoController`（`/device/deviceInfo`） | `b_device_info` | 新增=视频云同步；无手工建档 | DDD-01、DDD-13 |\n'
        '| 设备分组 | 归属管理 | `plus-ui/src/views/business/device/deviceGroup.vue` | `DeviceGroupController`（`/device/deviceGroup`） | `b_device_group`、`b_device_group_item` | 左列表 + 右四页签；分组是归属唯一入口 | DDD-13 |\n'
        '| 视频监控 | 画面通道 | `plus-ui/src/views/business/device/videoMonitor.vue` | `DeviceInfoController#getDevicePlayUrl` | `b_device_info`、`b_integration_log` | 流地址不落库；回放未实现 | APSD-03 |\n'
        '| 设备自动巡检 | 可用性判定 | `plus-ui/src/views/business/device/inspectPolicy/inspectPolicy.vue` | `DeviceInspectPolicyController`、`DeviceInspectRecordController` | `b_device_inspect_policy`、`_record`、`_detail` | **执行任务缺失**，记录恒空 | RF-11 |'
    ),
    'BEDIR': (
        '设备相关类全部在 `device` 包内（55 个文件，无定时任务、无定时注解）。\n'
        '\n'
        '| 目录 | 设备相关内容 |\n'
        '| --- | --- |\n'
        '| `controller` | `DeviceInfoController`、`DeviceGroupController`、`DeviceInspectPolicyController`、`DeviceInspectRecordController`、`TyDeviceMediaController` |\n'
        '| `service` / `service.impl` | `IDeviceInfoService`、`IDeviceGroupService`、`IDeviceInspectPolicyService`、`IDeviceInspectRecordService`、`ITyDeviceMediaPlayService` 及各自实现 |\n'
        '| `dao` / `dao.impl` | 六个 DAO，`buildQueryWrapper` 是各自唯一的查询构造点 |\n'
        '| `domain` | `DeviceInfo`、`DeviceGroup`、`DeviceGroupItem`、`DeviceInspectPolicy`、`DeviceInspectRecord`、`DeviceInspectDetail` |\n'
        '| `domain.bo` | `DeviceInfoBo`、`DeviceGroupBo`、`DeviceGroupAssignBo`、`DeviceInspectPolicyBo` |\n'
        '| `domain.vo` | `DeviceInfoVo`、`DeviceGroupVo`、`GroupFrameStrategyVo`、`DeviceInspectPolicyVo`、`DeviceInspectPolicySummaryVo`、`DeviceInspectRecordVo`、`DeviceInspectDetailVo` |\n'
        '| `enums` | `JudgeModeEnum` |\n'
        '| `mapper` | 六个 Mapper（均 `extends BaseMapper`） |\n'
        '| `constant` | `UrlConstants`（六个视频云 URL） |\n'
        '| `util` | `Md5Utils`（视频云签名） |\n'
        '\n'
        '注意：`device` 包内**没有** `@JobExecutor` 也没有 `@Scheduled`——这是巡检链路断裂的直接证据。'
    ),
    'FEDIR': (
        '| 目录 | 内容 |\n'
        '| --- | --- |\n'
        '| `api/business/device/deviceInfo` | `deviceInfoApi.ts`、`deviceInfoTypes.ts` |\n'
        '| `api/business/device/deviceGroup` | `deviceGroupApi.ts`、`deviceGroupTypes.ts` |\n'
        '| `api/business/device/inspectPolicy` | `inspectPolicyApi.ts`、`inspectPolicyTypes.ts` |\n'
        '| `views/business/device/deviceInfo.vue` | 21847 B，设备列表（6 工具栏按钮 + 13 列表格） |\n'
        '| `views/business/device/deviceGroup.vue` | 30555 B，左列表 + 基本信息 / 抽帧策略 / 成员设备 / 巡检执行 四页签 |\n'
        '| `views/business/device/videoMonitor.vue` | 17838 B，单路 / 4 分屏 / 9 分屏 + 截图 |\n'
        '| `views/business/device/inspectPolicy/` | `inspectPolicy.vue` 18944 B、`InspectPolicyForm.vue` 16905 B、`InspectRecordTable.vue` 7619 B、`InspectDetailTable.vue` 5530 B |'
    ),
    'TERMS': (
        '| 设备 | `b_device_info` | 已实现 | 四个页面 | `DeviceInfo.java` | 通道 / 点位是同一实体的别名 |\n'
        '| 设备编码 | `device_id` | 已实现 | 列表首列 | `getPlayUrl` | 同时是视频云接入编码 |\n'
        '| 视频云租户 | `member_key` | 已实现 | 新增表单 | `add` | 与设备编码共同构成唯一键 |\n'
        '| 在线状态 | `online_status` | 已实现 | 列表 tag | `batchChangeStatus` 不碰 | 平台只读 |\n'
        '| 启停状态 | `device_status` | 已实现 | 列表 tag | `batchChangeStatus` | 平台可写 |\n'
        '| 所属分组 | `group_id` | 已实现 | 分组页 | `addGroupDevices` | 单值、覆盖式 |\n'
        '| 分组责任人 | `owner_user_ids` | 已实现 | 分组基本信息 | `UserSelect` | 工单派单优先匹配 |\n'
        '| 覆盖策略 | `getGroupFrameStrategy` | 已实现 | 分组策略页签 | `FrameStrategyResolver` | 只读，来源被硬编码 |\n'
        '| 实时播放 | `getDevicePlayUrl` | 已实现 | 视频监控 | `TyDeviceMediaPlayServiceImpl` | 只支持 FLV |\n'
        '| 视频回放 | — | **未实现** | 视频监控 | `openPlayback` | 仅提示 P5 开放 |\n'
        '| 巡检策略 | `b_device_inspect_policy` | 已实现（配置） | 自动巡检 | `DeviceInspectPolicyServiceImpl` | 执行侧缺失 |\n'
        '| 巡检轮次 | `b_device_inspect_record` | **无写入方** | 执行记录 | `DeviceInspectRecordServiceImpl`（只读） | 见第八章 |\n'
        '| 对接日志 | `b_integration_log` | 已实现 | 运维排查 | `IntegrationLogHelper` | 取流埋点在此 |'
    ),
    'SQLLIST': (
        '| 类型 | 位置 |\n'
        '| --- | --- |\n'
        '| 设备与巡检建表 | `sql/p5_batch1_device_manage.sql`（`b_device_info` / `b_device_group` / `b_device_inspect_policy` / `_record` / `_detail`） |\n'
        '| 分组与菜单 | `sql/p1_menu_restructure.sql`（3000 目录、3010 视频监控、3020 设备分组、2290 改名设备列表）、`sql/p2_batch3_device_group.sql`（3020 转正 + 3021~3025 按钮） |\n'
        '| 视频监控转正 | `sql/p2_batch8_video_monitor.sql`（3010 组件改 `business/device/videoMonitor`） |\n'
        '| 巡检菜单 | `sql/p14_batch9_device_inspect.sql`（3026 菜单 + 3027/3028/3029/3031 按钮 + 角色授权） |\n'
        '| 参考方案 | `.doc/项目信息/开发任务/方案/02-设备管理.md` |\n'
        '| 本模块需求 | `.doc/项目信息/需求管理/设计/设备管理/1207.md` |'
    ),
    'SUPPORT': (
        '### 3.1 分组归属模型（本模块最重要的口径）\n'
        '\n'
        '| 项 | 内容 |\n'
        '| --- | --- |\n'
        '| 唯一真相 | `b_device_info.group_id`，单值、可空、多对一 |\n'
        '| 历史留痕 | `b_device_group_item`（`group_id` + `device_id`），只追加不删，**不作判据** |\n'
        '| 加入分组 | `addGroupDevices`：`update(b_device_info set group_id = 目标)`，覆盖原归属，中间表追加一条 |\n'
        '| 移出分组 | `removeGroupDevices`：`set group_id = null where id in (…) and group_id = 本组` |\n'
        '| 删除分组 | 有设备则拒绝；允许则先清设备 `group_id`，再删中间表，再删分组 |\n'
        '| 已知偏差 | 设备列表按分组筛选仍走中间表 `inSql`，与上述模型相反 |\n'
        '\n'
        '### 3.2 设备状态的两个维度\n'
        '\n'
        '| 维度 | 列 | 谁决定 | 平台能否写 | 页面表现 |\n'
        '| --- | --- | --- | --- | --- |\n'
        '| 在线 | `online_status` | 视频云 | 否（批量启停接口不碰该列） | 在线绿点 / 离线灰点 |\n'
        '| 启停 | `device_status` | 运营人员 | 是（`batchChangeDeviceStatus`） | 启用 / 停用标签 |\n'
        '\n'
        '两列正交：停用设备可能仍在线，离线设备也可能仍启用。取流只校验在线，不校验启停。\n'
        '\n'
        '### 3.3 视频云对接\n'
        '\n'
        '| 项 | 内容 |\n'
        '| --- | --- |\n'
        '| 六个 URL | `/device/query`、`/device/select`、`/media/play`、`/media/live`、`/media/livestop`、`/storage/find/videorecord`，均以 `?appkey=` 拼在 query |\n'
        '| 签名 | 参数 Map 按序 `JSONUtil.toJsonStr` 后取 32 位大写 MD5，`Md5Utils.generatorSign` |\n'
        '| 业务码 | `1` 成功 / `0` 失败 / `-1` 设备离线，**与平台 `R` 语义不同** |\n'
        '| 超时 | 设备信息查询 15 秒（`DEVICE_QUERY_TIMEOUT_MILLIS`） |\n'
        '| 留痕 | 每次调用写 `b_integration_log`，`log_type = video_stream`（取流）/ `video_sync`（同步） |\n'
        '\n'
        '### 3.4 巡检策略与重复抑制\n'
        '\n'
        '| 项 | 内容 |\n'
        '| --- | --- |\n'
        '| 时刻表 | 开始时间 + 间隔 ×（次数 − 1），只描述当天 |\n'
        '| 判定 | 连续失败次数 / 离线时长 / 两者满足其一，阈值只在需要时生效 |\n'
        '| 抑制 | 同一设备在 `suppress_hours` 内重复命中只记录不建单，0 表示不抑制 |\n'
        '| 命中后果 | 统一建设备类工单（来源 = 设备异常），不分严重程度 |\n'
        '| 恢复 | `auto_close=1` 时才自动关单，默认关闭 |\n'
        '\n'
        '### 3.5 对接日志 `b_integration_log`\n'
        '\n'
        '| 项 | 内容 |\n'
        '| --- | --- |\n'
        '| 五类 | `video_sync` / `video_stream` / `ai_recognize` / `alarm_push` / `notify_send`，顺序由 `LOG_TYPE_ORDER` 固定 |\n'
        '| 方向 | `outbound`（平台外呼）/ `inbound`（外部回调） |\n'
        '| 关键列 | `req_summary` / `resp_code` / `resp_summary` / `cost_ms` / `success` / `fail_reason`（失败原因截 500 字） / `biz_key` |\n'
        '| 写入方式 | `IntegrationLogHelper.record(…)` 静态方法，另提供 `@IntegrationLogging` 注解 + 切面 |'
    ),
    'AUTH': (
        '| 设备列表 | `device:deviceInfo:query` / `add` / `update` / `delete` | 四个权限码 + 批量启停复用 `update` |\n'
        '| 设备分组 | `device:deviceGroup:query` / `add` / `update` / `delete` / `assign` | `assign` 独占「加入/移出设备」，避免「改基本信息」与「改归属」同一权限 |\n'
        '| 设备自动巡检 | `device:inspectPolicy:query` / `add` / `update` / `delete` | 巡检**记录查询复用 `query`**，不单设权限码 |\n'
        '| 视频监控 | `device:deviceInfo:query` | 取流接口用设备查询权限；`/tyDeviceMedia/*` **无任何权限注解** |\n'
        '\n'
        '风险：`/tyDeviceMedia/mediaPlay` 与 `mediaLive` 直接把视频云代理暴露为 HTTP 接口且不带权限注解，任何人只要知道 `memberkey` 与 `deviceId` 就能绕过本平台取流。'
    ),
    'MENUTAB': (
        '| 设备管理（目录） | 3000 | `device` | — | — |\n'
        '| 设备列表 | 2290 | — | `business/device/deviceInfo` | `device:deviceInfo:query` |\n'
        '| 视频监控 | 3010 | `videoMonitor` | `business/device/videoMonitor` | `device:deviceInfo:query` |\n'
        '| 设备分组 | 3020 | `deviceGroup` | `business/device/deviceGroup` | `device:deviceGroup:query` |\n'
        '| 设备自动巡检 | 3026 | `inspectPolicy` | `business/device/inspectPolicy/inspectPolicy` | `device:inspectPolicy:query` |\n'
        '\n'
        '按钮权限：3021 查询 / 3022 新增 / 3023 修改 / 3024 删除 / 3025 分配设备（3020 下）；3027 查询 / 3028 新增 / 3029 修改 / 3031 删除（3026 下）。\n'
        '\n'
        '顺序：设备列表（`order_num=1`）→ 视频监控（2）→ 设备分组（3）→ 设备自动巡检（4）；2290 由「设备信息管理」改名为「设备列表」并迁入 3000。'
    ),
}

DEV_CHECK = {
    'LAYER': '四个 Controller 只注入对应 Service，未注入 DAO / Mapper — 符合；`TyDeviceMediaController` 直注 Service — 符合',
    'WRAPPER': '查询条件集中在各 `DaoImpl.buildQueryWrapper`，Service 只补派生字段 — 符合',
    'CONVERT': '用 `MapstructUtils.convert()` 完成 Bo/Vo 与实体互转 — 符合',
    'RETURN': '返回 `R<DeviceInfoVo>` / `PageResult<DeviceGroupVo>` / `DeviceInspectPolicySummaryVo` 等具体类型 — 符合',
    'NAMING': '「设备」= `b_device_info`，「分组」= `b_device_group`，「覆盖设备」= `deviceCount` — 基本符合，但 `groupNames` 字段名与单分组实现不符',
    'MAGIC': '`DEFAULT_FAIL_THRESHOLD=5` / `DEFAULT_OFFLINE_MINUTES=30` / `MAX_DAYS=31` / `WORK_ORDER_BATCH_SIZE=500` 均为常量 — 符合',
    'COMMENT': '`DeviceInfoServiceImpl.fillGroupNames` 与 `videoMonitor.vue` 保留业务注释；`deviceInfo.vue` 有 `<!-- FR-4.1 -->` 类需求编号注释 — **部分不符合**（见第八章）',
    'BOUNDARY': '分组删除直接 `update b_device_info`；巡检读 `b_frame_grab_record` 与 `b_work_order` — 同包内可接受，跨模块只读',
}

DEV_SECT8 = (
    '| 1207-① 设备列表显示分组信息 | `deviceInfo.vue:90-94` 有「所属分组」列（绑 `groupNames`）、`:63` 有「批量分组」按钮、搜索栏 `:31` 有「所属分组」筛选 | 与需求「在其他功能模块中对设备分组，设备列表不显示分组信息」冲突；且 `groupNames` 在 VO 里不存在，该列恒显示 `-`，属于「既有实现又无效」 | RF-01 | 删「所属分组」列、删「批量分组」按钮与弹窗、删搜索栏分组筛选；后端 `groupId` 查询条件**必须保留**（视频监控页仍按分组筛选设备） |\n'
    '| 1207-② 删除接入协议字段 | `protocol` 出现在三处：表格列 `:114`、表单项 `:176`（`AFormInput type="number"`）、导出列配置 `:493` | 该字段是无字典的裸整数，业务上无人维护，且 `DeviceInfoDaoImpl` 仍保留 `eq(protocol)` 查询条件（页面无此筛选项，已成死条件） | RF-01 | 删三处前端 + 删 `DeviceInfoBo`/`DeviceInfoVo`/`DeviceInfo` 的 `protocol` + 删 DAO 的 `eq(protocol)` + 删视频云 `setProtocol` + 建备份表后 `DROP COLUMN`（已由需求提出人 2026-12-08 确认「都删除」，原「保留只读列」作废） |\n'
    '| **自动巡检没有执行任务** | `IDeviceInspectPolicyService.listEnabled()` 注释写「定时任务使用」、`IDeviceInspectRecordService` 注释写「记录与明细由设备自动巡检任务写入」；全仓 `@JobExecutor` 仅 5 个（`frameGrabJob`/`testJobExecutor`/`mqDispatchJob`/`mqMessageCleanJob`/`nodeOfflineJob`），`device` 包无任何定时任务 | 三张巡检表无写入方：执行记录、明细、汇总、分组页三张卡片恒为空；「命中生成设备类工单」链路同样不存在。这是本模块唯一的**功能性致命缺口** | RF-11 | 新增 `deviceInspectJob`（SnailJob），按策略时刻表执行：判定 → 抑制 → 建单 → 写记录与明细 |\n'
    '| 设备列表按分组筛选用中间表 | `DeviceInfoDaoImpl:32-35` `inSql(DeviceInfo::getId, "SELECT device_id FROM b_device_group_item WHERE group_id = …")`，而 `fillGroupNames` 注释明确「中间表仅保留用于历史追溯，不再作为归属依据」 | 同一模块内两种相反口径：移出分组的设备仍可能被筛出，加入新分组的设备可能筛不到；与 1207-① 一并处理时需同时改 DAO | RF-11 | 改为 `eq(DeviceInfo::getGroupId, groupId)` |\n'
    '| 批量调整分组无专用接口 | `deviceInfo.vue:347-377` 逐台循环 `updateDeviceInfo`，注释称「用现有 updateDeviceInfo 改 groupId 才能同时维护分组中间表的一致性」 | ①N 台设备发 N 次 HTTP；②`updateDeviceInfo` 只 `updateById`，既不写中间表也不校验目标分组是否存在；③失败计数用 `showMsgSuccess` 弹出 | RF-06 | 若保留该能力，应迁到分组页 `addGroupDevices` 并删本页入口；注释与实现需同时纠正 |\n'
    '| 取流有第二个无鉴权入口 | `TyDeviceMediaController` 的 `/tyDeviceMedia/mediaPlay`、`/tyDeviceMedia/mediaLive` 无 `@SaCheckPermission`，`memberkey` 与 `deviceId` 直接作 `@RequestParam` | 越权面：可以不经过设备列表权限直接取流；同时把视频云原始报文暴露为平台接口 | RF-01 | 删除两个代理接口，或补权限注解并限定内部调用 |\n'
    '| 覆盖策略的来源被硬编码 | `DeviceGroupServiceImpl.sourceName` 恒返回「分组绑定」 | 策略实际可能来自全局默认或分组继承，分组页的「策略来源」永远一种值，失去诊断价值 | RF-09 | 透传 `FrameStrategyResolver` 的 `sourceName` |\n'
    '| 设备类型两份定义 | 字典 `device_type`（列表用）+ `videoMonitor.vue:159` 本地 map `{0:IPC,1:Smart,4:NVR,5:天翼看家}` | 新增设备类型时必然漏改一处，监控页会显示原始数字 | RF-09 | 监控页改用字典 |\n'
    '| 巡检阈值有隐性默认 | `applyDefaults` 补 `failThreshold=5`、`offlineMinutes=30`、`autoClose="0"`，页面不提示「未填将取默认」 | 用户以为阈值是空的，实际生效 5/30；排查「为什么第 5 次才建单」会绕远路 | RF-04 | 表单加默认值提示，或改为必填 |\n'
    '| `DeviceInfoVo` 派生字段大半不填充 | VO 有 `lastGrabTime` / `failCount` / `effectiveStrategyName` / `inspected` / `offlineMinutes` 等 9 个字段，`page` 只填 `groupName` | 字段存在但恒空，后续接入方会误以为「设备列表已经带策略信息」 | RF-01 | 删除未用字段，或明确由谁填充 |\n'
    '| 巡检策略「详情」按钮缺按钮权限 | `inspectPolicy.vue:95` 的 view 按钮无 `v-permi`，而 edit/delete 都有 | 与其他页不一致，只影响显隐不影响越权（后端有 `query` 注解） | RF-11 | 补 `v-permi` |'
)

DEV_CALIBERS = (
    '| RULE-DEV-01 | 设备唯一性 | 视频云租户 + 设备编码唯一 | 5.1.7 | `existsByMemberKeyAndDeviceId` | RF-11 | 新增设备 |\n'
    '| RULE-DEV-02 | 建档方式 | 只能从视频云同步建立，无手工建档 | 5.1.7 | `DeviceInfoServiceImpl.add` | DDD-27 | 设备列表、轻量同步 |\n'
    '| RULE-DEV-05 | 两维状态 | 在线由视频云定、启停由运营定，互不影响 | 3.2 | `b_device_info` 两列 | APSD-11 | 全部设备页面 |\n'
    '| RULE-DEVG-02 | 归属唯一 | 一台设备最多一个分组，加入即覆盖 | 5.2.7 | `addGroupDevices` | DDD-13 | 设备列表、分组、抽帧、巡检 |\n'
    '| RULE-DEVG-10 | 中间表降级 | `b_device_group_item` 只留痕不作判据 | 3.1 | 见 5.1.5 偏差 | APSD-03 | 设备列表筛选（违反） |\n'
    '| RULE-DEVG-05 | 巡检外键方向 | 分组挂策略，一条策略可被多分组共享 | 5.2.7 | `b_device_group.inspect_policy_id` | DDD-13 | 分组、巡检 |\n'
    '| RULE-DEVV-01 | 取流前置 | 存在 + 有接入编码 + 在线，三者缺一不可 | 5.3.7 | `getPlayUrl` | RF-11 | 视频监控、设备列表跳转 |\n'
    '| RULE-DEVV-05 | 回放边界 | 视频回放未实现，仅提示 | 5.3.7 | `openPlayback` | APSD-07 | 视频监控 |\n'
    '| RULE-DEVI-06 | 巡检时刻表 | 开始时间 + 间隔 × (次数−1)，只描述当天 | 5.4.7 | `buildScheduleDesc` | RF-09 | 策略配置、列表 |\n'
    '| RULE-DEVI-10 | 回溯上限 | 记录永久保留，查询最多 31 天 | 5.4.7 | `MAX_DAYS = 31` | RF-11 | 执行记录、明细 |\n'
    '| RULE-DEVI-12 | 执行缺失 | 巡检无定时任务，记录表无写入方 | 5.4.7 | 全包无 `@JobExecutor` | RF-11 | 巡检全域 |'
)

DEV_PERM = {
    'intro': '权限码分两组：`device:deviceInfo:*`（设备台账 + 取流）与 `device:deviceGroup:*`（分组与归属），巡检独立为 `device:inspectPolicy:*` 且查询权限同时覆盖记录与明细。分组用 `assign` 单独授权「改归属」，是为了让「只改分组名」与「把设备挪进分组」可以分配给不同角色。',
    'tables': [
        {
            'title': '后端接口鉴权',
            'cols': ['接口', '方法', '权限码', '备注'],
            'rows': [
                ['`pageDeviceInfos`', 'GET', '`device:deviceInfo:query`', '设备分页'],
                ['`getDeviceInfo/{id}`', 'GET', '`device:deviceInfo:query`', '设备详情'],
                ['`getDevicePlayUrl/{id}`', 'GET', '`device:deviceInfo:query`', '取流地址，复用查询权限'],
                ['`addDeviceInfo`', 'POST', '`device:deviceInfo:add`', '视频云同步建档'],
                ['`updateDeviceInfo`', 'PUT', '`device:deviceInfo:update`', '修改档案（含批量分组的逐台调用）'],
                ['`deleteDeviceInfos/{ids}`', 'DELETE', '`device:deviceInfo:delete`', '逻辑删除'],
                ['`batchChangeDeviceStatus`', 'PUT', '`device:deviceInfo:update`', '批量启停，复用 update'],
                ['`pageDeviceGroups`', 'GET', '`device:deviceGroup:query`', '分组分页'],
                ['`listDeviceGroups`', 'GET', '`device:deviceGroup:query`', '下拉候选（跨模块共用）'],
                ['`getDeviceGroup/{id}`', 'GET', '`device:deviceGroup:query`', '分组详情'],
                ['`listGroupDevices/{groupId}`', 'GET', '`device:deviceGroup:query`', '成员设备'],
                ['`getGroupFrameStrategy/{groupId}`', 'GET', '`device:deviceGroup:query`', '只读反查覆盖策略'],
                ['`addDeviceGroup`', 'POST', '`device:deviceGroup:add`', '新增分组'],
                ['`updateDeviceGroup`', 'PUT', '`device:deviceGroup:update`', '改分组（含巡检关联）'],
                ['`deleteDeviceGroups/{ids}`', 'DELETE', '`device:deviceGroup:delete`', '有设备时拒绝'],
                ['`addGroupDevices`', 'POST', '`device:deviceGroup:assign`', '加入分组（覆盖归属）'],
                ['`removeGroupDevices`', 'POST', '`device:deviceGroup:assign`', '移出分组'],
                ['`pageInspectPolicies`', 'GET', '`device:inspectPolicy:query`', '策略分页'],
                ['`getInspectPolicy/{id}`', 'GET', '`device:inspectPolicy:query`', '策略详情'],
                ['`listAvailableGroups`', 'GET', '`device:inspectPolicy:query`', '可绑定分组候选'],
                ['`listPolicyGroups/{policyId}`', 'GET', '`device:inspectPolicy:query`', '已绑定分组'],
                ['`addInspectPolicy`', 'POST', '`device:inspectPolicy:add`', '新增策略'],
                ['`updateInspectPolicy`', 'PUT', '`device:inspectPolicy:update`', '修改策略'],
                ['`deleteInspectPolicies/{ids}`', 'DELETE', '`device:inspectPolicy:delete`', '被关联时拒绝'],
                ['`listInspectRecords/{policyId}`', 'GET', '`device:inspectPolicy:query`', '轮次记录'],
                ['`listInspectRecordsByDevice/{deviceId}`', 'GET', '`device:inspectPolicy:query`', '按设备的轮次'],
                ['`listInspectDetails/{recordId}`', 'GET', '`device:inspectPolicy:query`', '设备明细'],
                ['`getInspectSummary/{policyId}`', 'GET', '`device:inspectPolicy:query`', '执行汇总'],
                ['`/tyDeviceMedia/mediaPlay`', 'GET', '**无注解**', '视频云代理，越权面（见第八章）'],
                ['`/tyDeviceMedia/mediaLive`', 'GET', '**无注解**', '视频云代理，越权面（见第八章）'],
            ],
        },
        {
            'title': '前端按钮权限',
            'cols': ['页面', '按钮', '指令', '权限码'],
            'rows': [
                ['设备列表', '查看', '`v-permi`', '`device:deviceInfo:query`'],
                ['设备列表', '实时播放', '`v-permi`', '`device:deviceInfo:query`'],
                ['设备列表', '新增 / 修改 / 删除', '`v-permi`', '`device:deviceInfo:add` / `update` / `delete`'],
                ['设备列表', '批量启用 / 批量停用', '无 `v-permi`', '后端 `device:deviceInfo:update` 兜底'],
                ['设备列表', '批量分组', '无 `v-permi`', '后端 `device:deviceInfo:update`（1207-① 待删）'],
                ['设备分组', '新增分组', '`v-permi`', '`device:deviceGroup:add`'],
                ['设备分组', '修改基本信息', '`v-permi`', '`device:deviceGroup:update`'],
                ['设备分组', '删除分组', '`v-permi`', '`device:deviceGroup:delete`'],
                ['设备分组', '管理设备', '`v-permi`', '`device:deviceGroup:assign`'],
                ['设备分组', '保存巡检关联', '`v-permi`', '`device:deviceGroup:update`'],
                ['设备自动巡检', '新增 / 修改 / 删除', '`v-permi`', '`device:inspectPolicy:add` / `update` / `delete`'],
                ['设备自动巡检', '详情', '**缺 `v-permi`**', '后端 `device:inspectPolicy:query` 兜底'],
            ],
        },
        {
            'title': '菜单与按钮的挂载关系',
            'cols': ['菜单 ID', '菜单名', '父级', '类型', '权限码'],
            'rows': [
                ['3000', '设备管理', '0', '目录', '—'],
                ['2290', '设备列表', '3000', '菜单', '`device:deviceInfo:query`'],
                ['3010', '视频监控', '3000', '菜单', '`device:deviceInfo:query`'],
                ['3020', '设备分组', '3000', '菜单', '`device:deviceGroup:query`'],
                ['3021', '查询', '3020', '按钮', '`device:deviceGroup:query`'],
                ['3022', '新增', '3020', '按钮', '`device:deviceGroup:add`'],
                ['3023', '修改', '3020', '按钮', '`device:deviceGroup:update`'],
                ['3024', '删除', '3020', '按钮', '`device:deviceGroup:delete`'],
                ['3025', '分配设备', '3020', '按钮', '`device:deviceGroup:assign`'],
                ['3026', '设备自动巡检', '3000', '菜单', '`device:inspectPolicy:query`'],
                ['3027', '查询', '3026', '按钮', '`device:inspectPolicy:query`'],
                ['3028', '新增', '3026', '按钮', '`device:inspectPolicy:add`'],
                ['3029', '修改', '3026', '按钮', '`device:inspectPolicy:update`'],
                ['3031', '删除', '3026', '按钮', '`device:inspectPolicy:delete`'],
            ],
        },
    ],
    'roles': (
        '| 角色 | 可做的事 | 权限码 |\n'
        '| --- | --- | --- |\n'
        '| 运维（设备管理员） | 同步新增设备、改档案、启停、建分组、把设备挪进分组、看画面 | `device:deviceInfo:*` + `device:deviceGroup:*` |\n'
        '| 值班员 | 只读设备与分组、看画面（用于核对告警） | `device:deviceInfo:query` + `device:deviceGroup:query` |\n'
        '| 巡检负责人 | 维护巡检策略、看执行记录与明细 | `device:inspectPolicy:*` + `device:deviceGroup:query` |\n'
        '| 只读角色 | 仅设备与分组查询 | `device:deviceInfo:query` + `device:deviceGroup:query` |\n'
        '\n'
        '`assign` 与 `update` 分开的用途：让「巡检负责人」能关联巡检策略（走 `update`），但不能把设备挪到别的分组（需要 `assign`）。'
    ),
    'audit': (
        '| 核对项 | 结论 |\n'
        '| --- | --- |\n'
        '| Controller 注解与菜单 perms 是否一致 | 设备 7 + 分组 10 + 巡检策略 7 + 巡检记录 4 = 28 个接口逐一比对，一致 |\n'
        '| 是否有接口无权限注解 | **有 2 个**：`/tyDeviceMedia/mediaPlay`、`/tyDeviceMedia/mediaLive`（见第八章） |\n'
        '| 是否有按钮权限码无对应菜单 | 无；`device:deviceInfo:export` 未定义，导出由前端列配置完成 |\n'
        '| 前端 `v-permi` 与后端注解是否一致 | 基本一致；两处例外：批量启停/批量分组无前端指令（靠后端兜底）、巡检详情缺指令 |\n'
        '| 越权风险 | 「我的」类强制覆盖不存在（设备是全量共享数据）；主要风险是取流代理接口无鉴权与 `memberkey` 明文透传 |'
    ),
}

MODULES['设备管理'] = {
    'name': '设备管理',
    'spec_name': '设备管理·功能说明书.md',
    'spec': 'SPEC_HEAD',
    'base': 5,
    'sections': DEV_SECTION,
    'head': DEV_HEAD,
    'check': DEV_CHECK,
    'sect8': DEV_SECT8,
    'calibers': DEV_CALIBERS,
    'perm': DEV_PERM,
}

# <<<INJ:通道抽帧策略>>>
# -*- coding: utf-8 -*-
"""通道抽帧策略模块的功能说明书片段（注入 _gen_spec.py）。"""

FRAME_SECTION = '''### 5.1 抽帧策略配置

#### 5.1.1 代码位置

| 层 | 位置 |
| --- | --- |
| Controller | `framestrategy.controller.FrameStrategyController`（`/frame/frameStrategy`，14 个接口） |
| 业务逻辑 | `framestrategy.service.impl.FrameStrategyServiceImpl`（712 行：`pageStrategies` / `getStrategy` / `addStrategy` / `updateStrategy` / `deleteStrategy` / `changeStrategyStatus`） |
| 策略解析 | `framestrategy.support.FrameStrategyResolver`（240 行：`resolveOne` / `resolveAll` / `resolveByGroup`） |
| 通道运行态 | `framestrategy.service.impl.FrameChannelStateServiceImpl`（255 行：`stopChannel` / `resumeChannel` / `batchStop` / `batchResume`） |
| DAO | `framestrategy.dao.impl.FrameStrategyDaoImpl`（`buildQueryWrapper` + `listEffective`）、`FrameStrategyGroupDaoImpl` |
| 实体 | `framestrategy.domain.FrameStrategy`（`b_frame_strategy`）、`FrameStrategyGroup`（`b_frame_strategy_group`）、`FrameChannelState`（`b_frame_channel_state`） |
| 入参 / 出参 | `FrameStrategyBo`（含 `groupIds`）/ `FrameStrategyVo`、`GroupConflictVo`、`FrameChannelStateVo` |
| Mapper | `framestrategy.mapper.FrameStrategyMapper`、`FrameStrategyGroupMapper`、`FrameChannelStateMapper` |
| 前端页面 | `plus-ui/src/views/business/framestrategy/strategy/strategy.vue`（1121 行） |
| 前端 API | `plus-ui/src/api/business/framestrategy/strategy/strategyApi.ts`、`strategyTypes.ts` |

兼容壳：`plus-ui/src/views/business/frame/frameStrategy.vue`（8 行），只转发到新页面，旧路由不失效。

#### 5.1.2 数据表 `b_frame_strategy`（29 列）

| 字段 | 说明 |
| --- | --- |
| `strategy_name` | 策略名称，全表唯一（`validateBeforeSave` 校验），报错带名称 |
| `is_global` | 全局默认标记：`1` 表示「全局默认策略」（固定 `id=1`），**列表页看不到、解析时被排除** |
| `group_names` | 覆盖分组的名称快照（逗号分隔），用于列表展示与关键字检索；真实关联在 `b_frame_strategy_group` |
| `algos` | 识别算法名，逗号分隔，至少一个 |
| `rule_ids` | 绑定的告警规则 id，逗号分隔，可为空（空 = 只识别不告警） |
| `stream_type` | 拉流协议 `flv` / `rtmp` / `rtsp`，默认 `flv` |
| `interval_seconds` | 抽帧间隔（秒），`NOT NULL`，5~3600 |
| `grab_count` | 每次抽帧张数，`NOT NULL` |
| `time_start` | 生效开始时刻 `HH:mm`，留空表示全天（判定退化为「永远在窗口内」，见 5.4.7） |
| `image_width` / `image_height` / `image_quality` | 抽帧图片规格与压缩质量 |
| `image_keep_days` | 图片保留天数，供执行端清理本地盘 |
| `connect_timeout` / `read_timeout` | 拉流连接超时与读取超时（毫秒），**注意任务表快照列名多了 `_seconds` 后缀**（见第八章） |
| `ai_connect_timeout_seconds` | 调算法网关的建连等待上限（秒），空则补 5（`DEFAULT_AI_CONNECT_TIMEOUT_SECONDS`） |
| `retry_count` / `retry_backoff_seconds` | 失败重试次数与退避秒数 |
| `ai_min_interval_seconds` / `ai_concurrency` | 单通道调算法的节流间隔与并发上限 |
| `backoff_threshold` / `backoff_seconds` | 连续多少次接口异常后开始退避、每次退避多久 |
| `pause_after_fail` | 连续失败多少次自动暂停通道，`0` 或空则取内置 5（见 5.4.7） |
| `reuse_enabled` | 图片复用开关，`1` 开 / `0` 关（1207-② 要求删除该开关，见第八章） |
| `reuse_window_minutes` | 复用窗口（分钟），空则取 `REUSE_WINDOW_DEFAULT_MINUTES=5`（1207-① 要求改为小时） |
| `reuse_range` | 复用范围 `DEVICE` 同设备 / `GROUP` 同分组 / `ALL` 全部设备 |
| `status` | 策略状态（0 草稿 / 1 生效 / 2 停用），`FrameStrategyStatusEnum` |
| `is_deleted` | 逻辑删除（`@TableLogic`） |

非表字段：`FrameStrategy` 上挂 `List<Long> groupIds`，只做入参与出参的载体，不落库。

#### 5.1.3 数据表 `b_frame_strategy_group`（5 列）

| 字段 | 说明 |
| --- | --- |
| `strategy_id` | 指向 `b_frame_strategy.id` |
| `group_id` / `group_name` | 被覆盖的设备分组；`group_name` 是落库快照，分组改名后此列不追更 |
| `is_deleted` | 逻辑删除；**分组关联的增删靠「先删后插」整体替换**，不留增量脏数据 |

一个分组只能被一条生效策略覆盖；`p9` 上线自检要求「一组多策略」查询结果为 0 行。

#### 5.1.4 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/frame/frameStrategy/pageStrategies` | 策略分页，`buildQueryWrapper` 起手即排除 `is_global=1` |
| GET | `/frame/frameStrategy/getStrategy/{id}` | 策略详情，回填 `groupIds` |
| GET | `/frame/frameStrategy/listStrategyOptions` | 下拉候选，**只列生效策略** |
| GET | `/frame/frameStrategy/listGroupConflicts` | 分组占用预检，入参 `groupIds` + `excludeStrategyId` |
| GET | `/frame/frameStrategy/listAlgoReferences` | 某算法被多少条策略引用 |
| GET | `/frame/frameStrategy/pageChannelStates` | 通道运行态分页（观测页与策略页共用） |
| POST | `/frame/frameStrategy/addStrategy` | 新增（`is_global` 强制写 0） |
| PUT | `/frame/frameStrategy/updateStrategy` | 修改（分组关联整体替换） |
| PUT | `/frame/frameStrategy/changeStrategyStatus/{id}/{status}` | 启停，停用需原因 ≥5 字 |
| PUT | `/frame/frameStrategy/stopChannel/{deviceId}` | 停用单通道（写 `b_frame_channel_state`） |
| PUT | `/frame/frameStrategy/resumeChannel/{deviceId}` | 恢复单通道 |
| PUT | `/frame/frameStrategy/batchStopChannels` | 批量停用，逐台写各自原因 |
| PUT | `/frame/frameStrategy/batchResumeChannels` | 批量恢复，无运行态行的设备跳过 |
| DELETE | `/frame/frameStrategy/deleteStrategy/{id}` | 删除，仍覆盖分组时拒绝并报分组数 |

#### 5.1.5 展示模块 → 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 查询栏 · 策略名称 | `strategyName` | `pageStrategies` |
| 查询栏 · 设备分组 | `groupName`（对 `b_frame_strategy_group.group_name` 模糊） | `pageStrategies` |
| 查询栏 · 识别算法 | `algo`（对 `algos` 模糊） | `pageStrategies` |
| 查询栏 · 状态 | `status` | `pageStrategies` |
| 查询栏 · 关键字 | `searchValue`（策略名 / 分组名 / 算法三选 or） | `pageStrategies` |
| 列表 · 覆盖分组 / 算法 / 规则 | `groupNames` / `algos` / `ruleNames` | `pageStrategies` |
| 列表 · 复用 | `reuseEnabled` / `reuseWindowMinutes` / `reuseRangeName` | `pageStrategies` |
| 列表 · 状态标签 | `status` | `pageStrategies` |
| 表单 · 设备分组多选 | `groupIds` | `listGroupConflicts`（变更时）+ `getStrategy`（回填） |
| 表单 · 识别算法 → 绑定规则级联 | `algos` → `ruleIds` | `pageAlarmRules`（告警管理）+ `listAlgoReferences` |
| 停用通道 | `deviceId` / `reason` | `stopChannel` / `batchStopChannels` |
| 恢复通道 | `deviceId` | `resumeChannel` / `batchResumeChannels` |

#### 5.1.6 取数逻辑

1. `pageStrategies`：`FrameStrategyDaoImpl.buildQueryWrapper` 第一句 `lqw.ne(FrameStrategy::getIsGlobal, 1)` —— **全局默认策略不进列表**；随后 `like(strategyName/groupNames/algos)`、`eq(status)`、`searchValue` 三字段组合模糊、`orderByAsc(id)`。
2. `buildVo`：`aiConnectTimeoutSeconds` 为空时补 `DEFAULT_AI_CONNECT_TIMEOUT_SECONDS=5`，避免页面出现空白输入框。
3. `ruleNameMap`：批量查 `b_alarm_rule`，把 `ruleIds` 翻译成规则名；已删规则显示 `#id（规则已删除）`。
4. `listStrategyOptions`：只取 `listEffective()`（`status=1`），注释写明「草稿和停用不参与调度，列进下拉用户选了不抽」。
5. `listGroupConflicts`：先查 `b_frame_strategy_group` 中这些分组的现有关系，排除 `excludeStrategyId` 自身，再查策略名拼成 `GroupConflictVo`。
6. `listAlgoReferences`：按 `algos` 模糊统计，返回被哪些策略引用。
7. `pageChannelStates`：`ChannelStateBo` 过滤，输出 `runStatus` / `pauseReason` / `continuousFail` / `lastGrabTime`，供观测页与策略页的「通道停用」共用。

#### 5.1.7 枚举 · 字典

| 值 | 含义 | 来源 |
| --- | --- | --- |
| 0 / 1 / 2 | 草稿 / 生效 / 停用 | `FrameStrategyStatusEnum` |
| `DEVICE` / `GROUP` / `ALL` | 同设备 / 同分组 / 全部设备 | `FrameReuseRangeEnum`（`code` 是字符串，`of()` 用 `equalsIgnoreCase`） |
| `flv` / `rtmp` / `rtsp` | 拉流协议 | 前端常量与 `streamType` 列 |
| 1 / 2 / 3 | 正常 / 手动停用 / 异常暂停 | `FrameRunStatusEnum`（通道运行态） |

`p9` 段 7 预置 8 个字典类型（`dict_id` 39~46）与 30 条字典数据（`dict_data_id` 241~270）；但四个页面实际用的是前端常量 `DictItem`（`strategyTypes.ts:285` 的 `frameReuseRangeOptions`、`observeTypes.ts:154` 的 `frameObserveWindowOptions`、`overview.vue:178` 的 `sourceOptions`），**字典表与页面显示不同源**（见第八章）。

#### 5.1.8 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-FS-01 | 策略名称全表唯一 | `validateBeforeSave` 查重，报 `策略名称「%s」已存在，请换一个名称` |
| RULE-FS-02 | 一条策略至少覆盖一个分组、至少选一个算法 | `validateBeforeSave`：`请至少选择一个设备分组` / `请至少选择一个识别算法` |
| RULE-FS-03 | 一个分组只能被一条策略覆盖，冲突时只抛第一条 | `listGroupConflicts` + `conflicts.get(0).getConflictMessage()` |
| RULE-FS-04 | 前端只提示冲突、不阻止选中，拦截责任在后端 | `strategy.vue` 的 `handleGroupChange` 注释「提示占用人，但不阻止选中」 |
| RULE-FS-05 | 分组关联用整体替换，不做增量 | `saveGroupRelations` 先删后插，注释「增量容易在改了分组但关联没变时留脏数据」 |
| RULE-FS-06 | 新增策略强制 `is_global=0`，全局行只能由 SQL 初始化 | `addStrategy` 显式 `setIsGlobal(0)` |
| RULE-FS-07 | 状态默认草稿 | `addStrategy` 中 `status` 为空补 `DRAFT(0)` |
| RULE-FS-08 | 停用必须填原因且不少于 5 个字 | `changeStrategyStatus` + `MSG_PAUSE_REASON_REQUIRED` |
| RULE-FS-09 | 改策略状态不改通道运行态 | `changeStrategyStatus` 注释「调度解析时实时判断，顺手改运行态还得反向修一遍」 |
| RULE-FS-10 | 仍覆盖分组（或设备）的策略不能删 | `MSG_DELETE_BLOCKED`，带分组数与设备数 |
| RULE-FS-11 | 设备命中多条策略时取 `id` 最小的那条，并标记冲突 | `FrameStrategyResolver.resolveOne` 排序后取第一条 |
| RULE-FS-12 | 全局默认策略不参与任何设备的策略解析 | `effectiveGroupStrategies()` 过滤 `isGlobal=1` |
| RULE-FS-13 | 设备与分组两条路径共用同一个解析函数 | `resolveByGroup` 复用 `resolveOne` |
| RULE-FS-14 | 通道停用不追回已投递任务 | `FrameChannelStateServiceImpl.stop` 注释 |
| RULE-FS-15 | 人工停用的通道即使回写成功也不自动恢复 | `writeSuccess` 检测 `MANUAL_STOP` 时不改状态 |
| RULE-FS-16 | 恢复一个从未抽帧的设备直接报错 | `resume` 无运行态行时抛「该设备还没有抽帧记录，无需恢复」 |

#### 5.1.9 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 抽帧策略 | `b_frame_strategy` 一行 | 一条策略覆盖多个分组，一个分组只能被一条策略覆盖 | `b_frame_strategy_group` |
| 全局默认策略 | `id=1` + `is_global=1` | **仅占位**：解析时被排除，不影响任何设备 | `FrameStrategyResolver` |
| 覆盖分组 | `b_frame_strategy_group.group_id` | 分组改名不回写 `group_name` 快照 | `saveGroupRelations` |
| 识别算法 | `algos` 逗号串 | 算法名即算法仓里「接口配置名称」，改名会让规则绑定失效 | `listAlgoReferences` |
| 绑定告警规则 | `rule_ids` 逗号串 | 空表示只识别不告警 | `buildVo` |
| 通道 | 一台设备一个抽帧通道 | 通道级停用记在 `b_frame_channel_state`，不写策略 | `stopChannel` |
| 生效开始时刻 | `time_start` `HH:mm` | **只有开始没有结束**，当前等价于全天 | `inWindow` |
| 图片复用 | `reuse_enabled` + 窗口 + 范围 | 只在同节点内复用，跨节点不做 | `FrameReuseMatcher` |
| 抽帧间隔 | `interval_seconds` | 同一设备两次抽帧的最小间隔 | `decideSkip` 第 6 道闸门 |

#### 5.1.10 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 策略从「单通道」升级为「分组覆盖」 | 一台设备一个策略配置会随设备数线性膨胀 | `FrameStrategyBo.groupIds` + `b_frame_strategy_group` | 策略只认分组，不认设备 | `saveGroupRelations` | 分组改名快照不同步 |
| 冲突检测下沉到后端 | 前端只能提示，不能保证并发保存 | `listGroupConflicts` + `validateBeforeSave` | 冲突判定唯一持有者是 `b_frame_strategy_group` | `FrameStrategyServiceImpl` | 前端提示与后端拦截文案不同 |
| 停用原因必填且落库 | 事后无法解释「为什么停的」 | `changeStrategyStatus(id,status,reason)` | 原因写在策略行还是运行态行，取决于停用对象 | `MSG_PAUSE_REASON_REQUIRED` | 策略停用原因不展示在列表 |
| 策略删除设闸门 | 删掉被别人依赖的策略会静默停抽 | `countDevicesByStrategy` + `MSG_DELETE_BLOCKED` | 删除前置条件是「无分组关联」 | `deleteStrategy` | 设备数口径依赖分组归属 |
| 运行态与配置分离 | 停止抽帧是运维动作，不该改业务配置 | `b_frame_channel_state` | 运行态归调度与回写，配置归策略 | `FrameChannelStateServiceImpl` | 两处都能写 `lastGrabTime` |

**模块设计八问**

1. **限界上下文**：抽帧策略配置（人配置什么）与抽帧调度执行（机器一轮做什么）是两个上下文，本节的边界是前者。
2. **统一语言**：策略 / 覆盖分组 / 识别算法 / 绑定规则 / 通道 / 生效开始时刻 / 复用窗口 / 复用范围。
3. **切分依据**：按「谁读谁写」切——策略配置只被调度读、只被人写；运行态只被调度写、只被人看。
4. **实体**：`FrameStrategy`、`FrameStrategyGroup`、`FrameChannelState`。
5. **聚合根**：`b_frame_strategy` 是聚合根，`b_frame_strategy_group` 是它的组成部分（整体替换即证据）。
6. **依赖方向**：`framestrategy` → `device`（读设备与分组）、→ `alarm`（读规则名）；无反向依赖。
7. **子域归类**：核心子域（策略是抽帧链路的唯一输入）。
8. **表意接口**：`listGroupConflicts` / `listStrategyOptions` / `listAlgoReferences` / `stopChannel` / `resumeChannel` 都表达了意图而非 CRUD。

**模块边界自检**

- 是否写其它模块的表：不写；`b_frame_strategy_group` 属本模块。
- 是否读其它模块的表：读 `b_device_info`、`b_device_group`、`b_device_group_item`、`b_alarm_rule`。
- 是否有循环依赖：无（`device` 不反向依赖 `framestrategy`，分组页展示策略走 `framestrategy` 提供的只读接口）。
- 对外稳定契约：`getGroupFrameStrategy`（供分组页）、`pageChannelStates`（供观测页）。
- 内部实现是否外泄：`conflictMessage` 是服务端拼好的整句，前端只能整句显示。

### 5.2 抽帧策略总览

#### 5.2.1 代码位置

| 层 | 位置 |
| --- | --- |
| Controller | `framestrategy.controller.FrameOverviewController`（`/frame/frameOverview`，4 个接口） |
| 业务逻辑 | `framestrategy.service.impl.FrameOverviewServiceImpl`（257 行：`pageOverview` / `listConflict` / `getSummary` / `exportOverview`） |
| 策略解析 | `FrameStrategyResolver.resolveAll` + `resolveByGroup` |
| DAO | `IFrameChannelStateDao`、`IDeviceInfoDao`、`IDeviceGroupDao`、`IDeviceGroupItemDao`（均为跨模块只读） |
| 实体 | 无自有实体，输出 `FrameOverviewVo` / `FrameOverviewSummaryVo` |
| 入参 / 出参 | `FrameStrategyBo`（复用查询条件）/ `FrameOverviewVo`、`FrameOverviewSummaryVo`、`GroupConflictVo` |
| Mapper | 无（只经 DAO 读其它模块） |
| 前端页面 | `plus-ui/src/views/business/framestrategy/overview/overview.vue`（389 行） |
| 前端 API | `api/business/framestrategy/overview/overviewApi.ts`、`overviewTypes.ts` |

兼容壳：`plus-ui/src/views/business/frame/frameMonitor.vue`（8 行）。

#### 5.2.2 数据表

本节不写表，只读三张：

| 表 | 用途 |
| --- | --- |
| `b_device_info` | 设备全集（`listAll`），总览的行来源 |
| `b_frame_strategy_group` | 设备 → 分组 → 策略的关联 |
| `b_frame_channel_state` | 每台设备的运行态（正常 / 手动停用 / 异常暂停） |

#### 5.2.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/frame/frameOverview/pageOverview` | 设备维度的生效策略分页（内存分页） |
| GET | `/frame/frameOverview/listConflict` | 仅返回有冲突的设备 |
| GET | `/frame/frameOverview/getSummary` | 五张统计卡的数据 |
| POST | `/frame/frameOverview/exportOverview` | 导出全量（与服务端同口径） |

#### 5.2.4 展示模块 → 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 统计卡 · 设备总数 | `totalDevices` | `getSummary` |
| 统计卡 · 已配置策略 | `configuredCount` | `getSummary` |
| 统计卡 · 未配置（回落全局） | `globalCount` | `getSummary` |
| 统计卡 · 策略冲突 | `conflictCount` | `getSummary` |
| 统计卡 · 异常暂停 | `pausedCount` | `getSummary` |
| 冲突提示条 | `conflictStrategyNames` | `pageOverview`（前端从冲突行汇总） |
| 表格 · 生效策略 / 来源 | `strategyName` / `strategySource` | `pageOverview` |
| 表格 · 运行状态 / 最近结果 | `runStatus` / `lastResult` | `pageOverview` |
| 导出 | 全部列 | `exportOverview` |

#### 5.2.5 取数逻辑

1. `buildAll`：先 `deviceInfoDao.listAll()` 拿设备全集，再一次 `strategyResolver.resolveAll(deviceIds)` 拿每台设备的策略与冲突标记。
2. `loadGroupNames`：经 `b_device_group_item` + `b_device_group` 批量回填设备分组名（与设备列表不同源，见第八章）。
3. `channelStateDao.listAllState()` 拿运行态；无运行态的设备的 `runStatus` 一律按 `NORMAL` 展示（表示「在调度范围内、还没抽过」）。
4. 未命中策略时：`strategyName = "未配置抽帧策略"`、`strategySource` 为空、`runStatusName = "未参与调度"`，注释「别显示成空白让人以为在跑」。
5. 命中策略时：`strategySourceName` 只有 `分组策略` 一种（`SOURCE_GROUP`），`全局默认` 分支因解析器过滤而永不出现。
6. `getSummary`：`configuredCount` = `strategySource == GROUP` 的行数；`globalCount = totalDevices - configuredCount`；`conflictCount` = 冲突行数；`pausedCount` = `runStatus == ABNORMAL_PAUSE` 的行数。
7. `pageOverview` 内存分页：`pageNum` / `pageSize` 为空则全量返回；`matchFilter` 注释「查询项都落在拼装结果上，没有一条能直接变 SQL」。
8. `exportOverview` 复用 `buildAll`，保证「看到什么就导出什么」。

#### 5.2.6 枚举 · 字典

| 值 | 含义 | 来源 |
| --- | --- | --- |
| `GROUP` | 分组策略 | `FrameOverviewServiceImpl.SOURCE_GROUP` + 前端 `sourceOptions` |
| `GLOBAL` | 全局默认 | 前端 `sourceOptions` 第二名，**后端永不产出** |
| 1 / 2 / 3 | 正常 / 手动停用 / 异常暂停 | `FrameRunStatusEnum` |

#### 5.2.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-FO-01 | 总览以设备为行，一台设备一行 | `buildAll` 遍历 `deviceInfoDao.listAll()` |
| RULE-FO-02 | 未命中策略显示「未配置抽帧策略」，运行状态显示「未参与调度」 | `buildAll` 的两处兜底常量 |
| RULE-FO-03 | 同一设备命中多条策略时行上打冲突标记，并列出全部策略名 | `FrameStrategyResolver.resolveOne` 的 `conflict=true` |
| RULE-FO-04 | 残留旧策略关联按 `id` 最小者生效 | `resolveOne` 排序规则 |
| RULE-FO-05 | 统计卡的「已配置」只认分组策略 | `configuredCount` 判定 `SOURCE_GROUP` |
| RULE-FO-06 | 冲突提示条只列前 5 台设备的名称 | `overview.vue` 的 `conflictNamesText` |
| RULE-FO-07 | 导出与页面同口径 | `exportOverview` 直接调 `buildAll` |
| RULE-FO-08 | 设备列表「最近抽帧时间」缺失时不显示「从未抽取」以外的时间 | `overview.vue` 列模板 |
| RULE-FO-09 | 「全局默认」分支存在但不可达 | 见第八章危险信号 |

#### 5.2.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 策略总览 | 设备 → 生效策略的横向视图 | 只读，不能在此改策略 | `pageOverview` |
| 生效策略 | `FrameStrategyResolver.resolveOne` 的结果 | 取 `id` 最小者，不按优先级 | `resolveOne` |
| 策略来源 | `strategySource` | 只有「分组策略」一种真实值 | `SOURCE_GROUP` |
| 策略冲突 | 一台设备命中多条生效策略 | 冲突时仍会抽帧（取最早那条），不是报错 | `resolveOne` |
| 未配置 | 设备不在任何被覆盖分组内 | 当前**不会**回落全局默认 | 见第八章 |
| 回落全局 | 页面文案与字典里的概念 | **未实现** | 同上 |

#### 5.2.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 总览不做 SQL 联查 | 设备 × 策略 × 分组 × 运行态四表联查在设备上千后难以维护 | `buildAll` 内存拼装 | 读模型，不写任何表 | `FrameOverviewServiceImpl` | 设备量继续增长后需改物化视图 |
| 冲突单独一个接口 | 前端要在顶部红条上做汇总 | `listConflict` | 冲突的判定唯一持有者是 `FrameStrategyResolver` | `listConflict` | 与 `pageOverview` 重复计算 |
| 五张卡一次取回 | 避免五个请求各算一遍 | `getSummary` | 统计口径只在 `getSummary` 内定义 | `getSummary` | `globalCount` 语义错位 |
| 导出复用分页逻辑 | 保证导出与页面一致 | `exportOverview` | 无 Excel 模板，前端列配置决定列 | `exportOverview` | 大数据量全量导出无上限 |

**模块设计八问**

1. **限界上下文**：策略生效结果的查询与解释。
2. **统一语言**：生效策略 / 策略来源 / 策略冲突 / 未参与调度 / 未配置。
3. **切分依据**：只读视图与配置分离——总览只解释结果，不产生配置。
4. **实体**：无自有实体（读模型）。
5. **聚合根**：无（只读投影）。
6. **依赖方向**：`framestrategy` → `device`（设备与分组），单向只读。
7. **子域归类**：支撑子域（可观测性）。
8. **表意接口**：`getSummary` / `listConflict` 是意图命名，不是 `list`。

**模块边界自检**

- 是否写其它模块的表：不写。
- 是否读其它模块的表：读 `b_device_info`、`b_device_group`、`b_device_group_item`、`b_frame_channel_state`。
- 是否有循环依赖：无。
- 对外稳定契约：`getSummary` 的五个字段名被前端统计卡直接绑定。
- 内部实现是否外泄：`strategySource` 的取值被字典硬编码成两项，其中一项不可达。

### 5.3 抽帧运行观测

#### 5.3.1 代码位置

| 层 | 位置 |
| --- | --- |
| Controller | `framestrategy.controller.FrameObserveController`（`/frame/frameObserve`，6 个接口） |
| 业务逻辑 | `framestrategy.service.impl.FrameObserveServiceImpl`（501 行） |
| 统计 SQL | `framestrategy.mapper.FrameTaskMapper#statusCounts` / `deviceStats` / `failReasons`（**Service 直注 Mapper**） |
| DAO | `IFrameChannelStateDao`、`IFrameCallLogDao`、`IFrameScheduleParamDao`、`IDeviceInfoDao`、`IDeviceGroupDao`、`IDeviceGroupItemDao` |
| 实体 | 无自有实体；`FrameTask`、`FrameCallLog` 只读 |
| 入参 / 出参 | `hours` / `type` 查询参数；`FrameObserveVo`、`FrameTrendVo`、`FrameChannelHealthVo`、`FrameStageCostVo`、`FrameFailReasonStatVo` |
| Mapper | `FrameTaskMapper`（三个统计查询） |
| 前端页面 | `plus-ui/src/views/business/framestrategy/observe/observe.vue`（505 行） |
| 前端 API | `api/business/framestrategy/observe/observeApi.ts`、`observeTypes.ts` |

#### 5.3.2 数据表

本节不写表，只读四张：

| 表 | 用途 |
| --- | --- |
| `b_frame_task` | 任务总量、成功 / 失败 / 跳过、按时间的趋势、按设备的统计 |
| `b_frame_channel_state` | 运行状态、暂停原因、连续失败数 |
| `b_frame_call_log` | 分阶段耗时、失败原因 Top10 的首选来源 |
| `b_frame_schedule_param` | 失败率告警阈值（页面上的红线参考值） |

#### 5.3.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/frame/frameObserve/getObserve` | 运行总览指标（`hours` 默认 24） |
| GET | `/frame/frameObserve/getTrend` | 趋势，`type=day` 按天、否则按小时 |
| GET | `/frame/frameObserve/pageChannelHealth` | 通道健康度（异常优先排序） |
| GET | `/frame/frameObserve/listStageCost` | 四阶段耗时（取流 / 解码 / 编码 / 推送） |
| GET | `/frame/frameObserve/listFailReasonStats` | 失败原因 Top10 |
| POST | `/frame/frameObserve/exportObserve` | 导出，口径与通道健康度一致 |

#### 5.3.4 展示模块 → 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 窗口单选（1 / 6 / 24 / 72 小时） | `hours` | 六个接口同时生效 |
| 卡片 · 任务总数 / 成功 / 失败 / 跳过 | `taskCount` / `doneCount` / `failCount` / `skipCount` | `getObserve` |
| 卡片 · 复用率 / 成功率 / 平均接口耗时 | `reuseRate` / `successRate` / `avgCostMs` | `getObserve` |
| 趋势图（任务数 vs 失败数） | `FrameTrendVo` 两线 | `getTrend` |
| 失败原因 Top10 柱图 | `FrameFailReasonStatVo` | `listFailReasonStats` |
| 通道健康表格 | 10 列 | `pageChannelHealth` |
| 耗时分析四行 | `FrameStageCostVo` | `listStageCost` |
| 耗时结论条 | `stageConclusion` | 前端 computed，基于 `listStageCost` |

#### 5.3.5 取数逻辑

1. `normalizeHours`：`null` 或 `<=0` 一律按 `DEFAULT_HOURS=24`；`windowBegin = now - hours*3600*1000`。
2. 两条统计 SQL：`statusCounts(begin)` 出状态分布、`deviceStats(begin)` 出设备维度；再用 `countedCount` 加权算平均耗时（避免「跳过任务把平均耗时拉低」）。
3. 成功率 / 失败率 / 复用率统一走 `rate(分子, 分母)`，两位小数 `HALF_UP`，分母为 0 返回 `0.0`。
4. `apiCost` 无样本时 `avgApiCostMs = null`，页面显示「—」——注释「用 0 会被误读成接口零耗时」。
5. `getTrend` 的时间分桶在库里用 `DATE_FORMAT` 完成（`%Y-%m-%d %H:00` / `%Y-%m-%d`），注释「相邻两台控制面节点按同一口径出图」。
6. `pageChannelHealth`：先算平台加权平均取流耗时 `platformAvgGrab`，再逐设备算 `successRate`、`mainFailReason`、`pauseReason`，最后按 `healthStatus` 倒序（异常最前）。
7. `judgeHealth` 四步：异常暂停 → 异常；成功率 ≤ 0 → 异常；成功率 < `HEALTH_SUCCESS_RATE_SUB=90` → 亚健康；平均取流耗时 > 平台均值 × `HEALTH_SLOW_RATIO=3` → 亚健康；否则正常。注释「用相对口径，不同厂家设备取流耗时天然差很多」。
8. `listStageCost`：四阶段各取样本上限 `MAX_TREND_LIMIT=2000`；`sampleEnough = size >= MIN_P95_SAMPLE=20`；P95 下标 `ceil(n*0.95)-1`，注释「MySQL 8 没有 PERCENTILE_CONT」。
9. `listFailReasonStats`：**优先 `frameCallLogDao.countFailByCallType`**（Top10），`reason = callTypeName + "：" + lastError`（截 60）；为空才回落 `frameTaskMapper.failReasons`，注释「调用日志还没数据时保证页面不空着」。
10. `callTypeName` 把五个代码契约值翻成中文（`VIDEO_CLOUD`/`STREAM`/`GRAB`/`FILE`/`AI`），未知值原样输出，注释「走字典反而多一处字典没配就显示英文」。

#### 5.3.6 枚举 · 字典

| 值 | 含义 | 来源 |
| --- | --- | --- |
| `1` / `2` / `3` | 正常 / 亚健康 / 异常 | `FrameChannelHealthEnum` |
| 1 / 2 | 正常 / 手动停用 / 异常暂停（3 值） | `FrameRunStatusEnum` |
| `VIDEO_CLOUD` / `STREAM` / `GRAB` / `FILE` / `AI` | 分阶段调用类型 | `FrameObserveServiceImpl.CALL_TYPE_*` + `callTypeName` |
| `stage_grab_ms` / `stage_decode_ms` / `stage_encode_ms` / `stage_push_ms` | 四阶段耗时列名 | `FrameStageEnum` |
| 1 / 6 / 24 / 72 | 观测窗口（小时） | 前端 `frameObserveWindowOptions`（`observeTypes.ts:154`） |

#### 5.3.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-FV-01 | 所有统计共用同一个时间窗口 | `hours` 逐接口传入，页面单选统一驱动 |
| RULE-FV-02 | 窗口缺省 24 小时，且 `<=0` 视为缺省 | `normalizeHours` |
| RULE-FV-03 | 平均耗时按「有耗时的任务数」加权 | `countedCount` 加权，注释在 `getObserve` |
| RULE-FV-04 | 比率保留两位小数，分母 0 为 0 | `rate()` |
| RULE-FV-05 | 无样本的接口耗时显示「—」而不是 0 | `avgApiCostMs = null` |
| RULE-FV-06 | 健康度用相对口径（平台均值 ×3）而非绝对值 | `HEALTH_SLOW_RATIO` |
| RULE-FV-07 | 成功率低于 90% 判亚健康 | `HEALTH_SUCCESS_RATE_SUB = 90.0` |
| RULE-FV-08 | 通道按健康度倒序，异常设备置顶 | `pageChannelHealth` 排序 |
| RULE-FV-09 | 规则停用后文档里的「人看哪里」不变 | `pauseReason` 直接展示原始原因串 |
| RULE-FV-10 | P95 样本不足 20 时标记 `sampleEnough=false`，页面不给结论 | `MIN_P95_SAMPLE` |
| RULE-FV-11 | 失败原因优先取调用日志，缺失才回落任务表 | `listFailReasonStats` 两级来源 |
| RULE-FV-12 | 导出口径等于通道健康度页面 | `exportObserve` 直接调 `pageChannelHealth` |

#### 5.3.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 运行观测 | 任务与通道的统计视图 | 只读，不能在此停通道（停通道在策略页） | `getObserve` |
| 成功率 | `done / (done + fail)` | 跳过不计入分母 | `rate(done, done+fail)` |
| 复用率 | `reuse / taskCount` | 分母是全部任务，含跳过 | `getObserve` |
| 平均接口耗时 | 调视频云 / 算法接口的耗时 | 与总耗时区分，总耗时含排队 | `apiCost` |
| 通道健康度 | 正常 / 亚健康 / 异常 | 三档，无「警告」档 | `judgeHealth` |
| 分阶段耗时 | 取流 / 解码 / 编码 / 推送 | 只有执行端上报才有，控制面不测 | `FrameStageEnum` |
| 失败原因 Top10 | 调用日志按 `call_type` 归并 | 二级来源口径不同 | `listFailReasonStats` |

#### 5.3.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 统计走 SQL 聚合而非内存遍历 | 任务表是最大表，逐行遍历撑不住 | `FrameTaskMapper.statusCounts` / `deviceStats` | 聚合口径只在 Mapper XML 里定义一次 | `FrameTaskMapper` | Service 直注 Mapper，破坏分层 |
| 时间分桶下推到数据库 | 多节点必须同口径 | `DATE_FORMAT` | 时区依赖数据库会话时区 | `getTrend` | 库与应用时区不一致会错位 |
| 健康度用相对阈值 | 不同厂家设备耗时差异大 | `platformAvgGrab × 3` | 阈值是常量，不可配 | `judgeHealth` | 平台整体变慢时「谁都不慢」 |
| 无样本显示「—」 | 0 会被误读为极快 | `avgApiCostMs = null` | 前端负责占位符 | `observe.vue` | 其他字段仍用 0 兜底 |
| 失败原因两级来源 | 调用日志可能还没数据 | 调用日志 → 任务表 | 两套口径必须有先后 | `listFailReasonStats` | 同页面数字可能对不上 |

**模块设计八问**

1. **限界上下文**：运行质量的可观测性。
2. **统一语言**：任务 / 成功 / 失败 / 跳过 / 复用率 / 成功率 / 通道健康度 / 分阶段耗时。
3. **切分依据**：按「看整体（总览）」「看设备（通道健康）」「看阶段（耗时）」三种视角切页签，数据源同一。
4. **实体**：无自有实体（`b_frame_task` 与 `b_frame_call_log` 是事实表）。
5. **聚合根**：`b_frame_task`（一次抽帧的事实记录）。
6. **依赖方向**：读 `b_frame_task`、`b_frame_channel_state`、`b_frame_call_log`、`b_frame_schedule_param`。
7. **子域归类**：支撑子域。
8. **表意接口**：`getObserve` / `getTrend` / `pageChannelHealth` 分别对应三种视角，不是三个 `list`。

**模块边界自检**

- 是否写其它模块的表：不写。
- 是否读其它模块的表：读任务、运行态、调用日志、调度参数；`b_frame_call_log` 的写入方是执行端与本模块的取流埋点。
- 是否有循环依赖：无。
- 对外稳定契约：`getObserve` 的十余个字段被 7 张卡直接绑定。
- 内部实现是否外泄：`callType` 的五个英文值被前端当作固定枚举用。

### 5.4 定时任务调度

#### 5.4.1 代码位置

| 层 | 位置 |
| --- | --- |
| Controller | `framestrategy.controller.FrameScheduleController`（`/frame/frameSchedule`，8 个接口） |
| 业务逻辑 | `framestrategy.service.impl.FrameScheduleServiceImpl`（815 行：`runRound` / `doRunRound` / `decideSkip` / `getScheduleParam` / `pageTask`） |
| 复用匹配 | `framestrategy.support.FrameReuseMatcher`（148 行：`match` / `findLatest`） |
| 消息投递 | `framestrategy.support.FrameTaskProducer`、`FrameTaskMessageAssembler` |
| 结果回写 | `framestrategy.service.impl.FrameTaskReportServiceImpl`（183 行）+ `FrameReportConsumer` |
| 旁路审计 | `framestrategy.support.FrameTaskAuditConsumer`（消费组后缀 `-control-audit`，只推进 `msg_status`） |
| DAO | `FrameTaskDaoImpl`、`FrameScheduleRoundDaoImpl`、`FrameScheduleParamDaoImpl`、`FrameChannelStateDaoImpl`、`IFrameGrabRecordDao`（跨模块） |
| 实体 | `FrameTask`（`b_frame_task`）、`FrameScheduleRound`（`b_frame_schedule_round`）、`FrameScheduleParam`（`b_frame_schedule_param`）、`FrameCallLog`（`b_frame_call_log`） |
| 入参 / 出参 | `FrameScheduleParamBo` / `FrameScheduleParamVo`、`FrameScheduleRoundVo`、`FrameTaskVo`、`FrameTaskQuery` |
| Mapper | `FrameTaskMapper`（含三个统计查询）、`FrameScheduleRoundMapper`、`FrameScheduleParamMapper` |
| 前端页面 | `plus-ui/src/views/business/framestrategy/schedule/schedule.vue`（540 行） |
| 前端 API | `api/business/framestrategy/schedule/scheduleApi.ts`、`scheduleTypes.ts` |

#### 5.4.2 数据表

`b_frame_task`（50 列，一次抽帧一行）：

| 字段组 | 字段 | 说明 |
| --- | --- | --- |
| 标识 | `task_no` / `round_no` / `device_id` / `device_code` / `device_name` / `group_names` | 任务号 `FT+yyyyMMdd+6 位序号`；轮次号 `RUN+yyyyMMddHHmmss` |
| 策略快照 | `strategy_id` / `strategy_name` / `algo_names` / `rule_ids` / `algo_json` / `algo_ids` / `stream_type` / `grab_count` / `time_start` / `image_width` / `image_height` / `image_quality` / `image_keep_days` / `interval_seconds` 等 | **生成时快照，改策略不回溯**；`stream_url` 已废弃，不再快照 |
| 类型与状态 | `task_type`（1 取流 / 2 复用）、`status`（0 已生成 / 1 已投递 / 2 执行中 / 3 完成 / 4 失败 / 5 跳过）、`skip_reason`、`deliver_fail_reason`、`fail_reason` | 五类码表全部有枚举 |
| 复用 | `reuse_of_record_id` / `reuse_image_path` / `reuse_enabled` / `reuse_window_minutes` / `reuse_range` | `reuse_image_path` 只在本节点有效 |
| 时间与耗时 | `grab_time` / `begin_time` / `end_time` / `cost_ms` / `api_begin_time` / `api_end_time` | `api_*` 由执行端上报，用于区分接口耗时与总耗时 |
| 执行节点 | `node_name` | 由执行端回写 |
| 逻辑删除 | `is_deleted` | `@TableLogic` |

`b_frame_schedule_param`（6 列）：`enabled` / `detail_keep_days` / `trend_keep_rounds` / `fail_rate_threshold` / `is_deleted`。

`b_frame_schedule_round`（13 列）：`round_no` / `begin_time` / `end_time` / `cost_ms` / `total_devices` / `generated_count` / `delivered_count` / `deliver_fail_count` / `skip_count` / `reuse_count` / `skip_summary` / `fail_summary`。

`b_frame_channel_state`（11 列）：`device_id` / `device_code` / `device_name` / `strategy_id` / `last_grab_time` / `last_task_no` / `last_result` / `continuous_fail` / `run_status` / `pause_reason`。

`b_frame_call_log`（17 列）：`task_id` / `task_no` / `device_code` / `node_code` / `frame_no` / `call_type` / `api_name` / `begin_time` / `end_time` / `cost_ms` / `attempt_no` / `http_status` / `result_status` / `error_message`。

跨模块只读：`b_frame_grab_record`（`fire/frame` 包，27 列，复用匹配的图源）。

#### 5.4.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/frame/frameSchedule/getScheduleParam` | 调度参数 + 周期（30 秒固定）+ 上一轮 / 下一轮可推算的展示值 |
| GET | `/frame/frameSchedule/pageRounds` | 轮次分页 |
| GET | `/frame/frameSchedule/listRecentRounds` | 近 N 轮（默认 24），供趋势图 |
| GET | `/frame/frameSchedule/pageTasks` | 调度明细分页 |
| GET | `/frame/frameSchedule/getTask/{id}` | 任务详情 |
| PUT | `/frame/frameSchedule/updateScheduleParam` | 保存四项参数 |
| PUT | `/frame/frameSchedule/runRound` | 手动执行一轮（`?manual=true`） |
| POST | `/frame/frameSchedule/exportTasks` | 调度明细导出 |

#### 5.4.4 展示模块 → 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 参数卡 · 抽帧总开关 | `enabled` | `updateScheduleParam` |
| 参数卡 · 明细保留天数 / 趋势保留轮数 / 失败率告警阈值 | `detailKeepDays` / `trendKeepRounds` / `failRateThreshold` | `updateScheduleParam` |
| 参数元信息 · 调度周期 | `cronSeconds`（只读，固定 30） | `getScheduleParam` |
| 参数元信息 · 上一轮 / 下一轮 / 最近一轮 | `lastRoundTime` / `nextRoundTime` / `roundNo` | `getScheduleParam` |
| 近 24 轮趋势 | `generatedCount` / `skipCount` | `listRecentRounds` |
| 明细查询 7 项 | `roundNo` / `taskNo` / `deviceCode` / `deviceName` / `taskType` / `status` / `skipReason` / `beginTime` | `pageTasks` |
| 明细表格 13 列 | 上述 + `groupNames` / `strategyName` / `deliverFailReason` / `frameNo` / `grabTime` / `costMs` | `pageTasks` |
| 任务详情抽屉 | 全字段 | `getTask` |
| 手动执行一轮 | — | `runRound` |
| 导出 | 全量 | `exportTasks` |

#### 5.4.5 取数逻辑

1. `runRound(manual)`：Redisson `getLock(SCHEDULE_LOCK_KEY)` → `tryLock(0, 60, SECONDS)`；**拿不到锁就打日志并返回 null，不排队**（否则 SnailJob 每 30 秒触发会把任务堆起来）。
2. `doRunRound`：若 `param.enabled != "1"` 且非手动 → 仍写一条轮次，`skipSummary = "DISABLED:all"` 后返回。注释「定时任务在跑，但业务开关是关的」——空转要留痕。
3. 批量预读五条查询：设备全集 → `resolveAll` → 分组 id → 分组名 → 运行态。注释「先算清楚再动手」，几百台设备只产生固定几条查询。
4. 任务号基数：`taskDao.maxSeqOfDay("FT"+day) + 1`；注释「跳过与取流失败的行同样占用序号，只按 generated 计数会撞号」。
5. 每台设备三种结局：跳过（写 `SKIPPED` 行 + 原因）、复用（写 `REUSE` 行 + 源图路径，不取流）、抽帧（写任务行，**不带地址**——执行端按设备编码自己换取流地址并本地缓存，控制面只决定抽不抽、抽什么参数）。
6. 地址不在控制面解析：地址与视频云凭证都留在采集面一侧，因此控制面不会因视频云不通而拦下任务；取不到地址表现为执行端取流失败，落在 `b_frame_grab_record` 的失败记录里（`APSD-19`）。
7. 投递：先 `DELIVERED` + `insert`，再 `taskProducer.send`；失败改 `FAILED` + `deliverFailReason`（队列不可用 `QUEUE_UNAVAILABLE` / 体积超限 `MESSAGE_TOO_LARGE`）。注释「控制面不降级执行：投不出去就标失败，由下一轮或手动触发重新生成」。
8. 收尾：`skipSummary` 形如 `KEY:count,KEY:count`；`endTime` / `costMs`；插轮次行；`cleanup(param)`；打一条完成日志（设备 / 生成 / 投递 / 跳过 / 复用 / 耗时）。
9. `decideSkip` 六道闸门（优先级即「最该让人知道的原因」）：`MANUAL_STOP` → `ABNORMAL_PAUSE` → `NO_STRATEGY` → `WINDOW` → `LAST_UNFINISHED`（前 5 分钟内有未完成任务）→ `INTERVAL`（`lastGrabTime + intervalSeconds > now`）。
10. `inWindow`：`time_start` 为空按全天；解析失败打 warn 按全天；`windowStart = 今天的该时刻`，若现在早于它则退到昨天；`now < windowStart + 24h` 即在窗口内。
11. `getScheduleParam`：`cronSeconds` **硬编码 30**，注释「定时任务由 SnailJob 每 30 秒触发，页面只展示不让人改，改了控制台对不上就是新的坑」；`nextRoundTime` 是 `上一轮 + 30s` 的推算值，不是真实排期。
12. `updateScheduleParam`：只落四项，注释「参数写入后下一轮即生效，不中断正在进行的那一轮」。
13. `cleanup`：`detailKeepDays > 0` 才删过期任务，`trendKeepRounds > 0` 才删多余轮次，注释「为空或 ≤0 时跳过，不会把数据全删掉」。
14. `listRecentRounds`：空或 ≤0 按 24 轮（注释「一轮 30 秒，24 轮约 12 分钟」）。

#### 5.4.6 枚举 · 字典

| 值 | 含义 | 来源 |
| --- | --- | --- |
| 1 / 2 | 取流抽帧 / 复用取图 | `FrameTaskTypeEnum` |
| 0 / 1 / 2 / 3 / 4 / 5 | 已生成 / 已投递 / 执行中 / 已完成 / 已失败 / 已跳过 | `FrameTaskStatusEnum` |
| 1~6 | 非生效时段 / 手动停用 / 异常暂停 / 上次任务未完成 / 未命中策略 / 间隔未到 | `FrameSkipReasonEnum` |

> 字典 `frame_skip_reason` 与 `FrameSkipReasonEnum` **必须同批变更**：枚举是字典的唯一来源，新增取值时须同步 `sql/p9_batch4_frame_strategy.sql` 的字典行，否则调度页的跳过原因筛选会漏掉新取值。
| 1 / 2 | 队列不可用 / 消息体积超限 | `FrameDeliverFailReasonEnum` |
| 1 / 2 / 3 / 4 | 取流 / 解码 / 编码 / 推送 | `FrameStageEnum` |

#### 5.4.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-FC-01 | 同一时刻只允许一轮调度，抢不到锁就放弃而不是排队 | `tryLock(0, 60, SECONDS)`，失败即 `return null` |
| RULE-FC-02 | 总开关关闭时仍写轮次，`skipSummary=DISABLED:all` | `doRunRound` 分支 |
| RULE-FC-03 | 任务先落库再投递，顺序不可颠倒 | `insert` 在 `send` 之前 |
| RULE-FC-04 | 投递失败标失败，控制面不代执行 | `QUEUE_UNAVAILABLE` / `MESSAGE_TOO_LARGE` |
| RULE-FC-05 | 任务号按「当天库内最大序号 + 1」生成，跳过行也占号 | `maxSeqOfDay` + 注释 |
| RULE-FC-06 | 跳过原因按固定优先级给出，一次只报最靠前的那条 | `decideSkip` 六道闸门 |
| RULE-FC-07 | 5 分钟内有未完成任务时本轮跳过该设备 | `UNFINISHED_BLOCK_MINUTES = 5` |
| RULE-FC-08 | 未到间隔时间不重复抽 | `state.lastGrabTime + intervalSeconds > now` |
| RULE-FC-09 | 生效时段当前等价于全天 | `TIME_WINDOW_HOURS = 24`，注释保留计算为将来收窄 |
| RULE-FC-10 | 复用只在窗口内取「取流成功 + 识别成功 + 无告警」的历史图 | `findLatest` 四个条件 |
| RULE-FC-11 | 同分组的复用只认主分组（第一个分组） | `groupIds.get(0)`，注释「避免反复横跳」 |
| RULE-FC-12 | 复用范围码值非法时退化为「同设备」 | `FrameReuseRangeEnum.of` 兜底 + warn |
| RULE-FC-13 | 复用不区分算法，同窗口内任何算法抽的干净图都能复用 | `findLatest` 无 `algo_name` 条件（1207-③ 的冲突点） |
| RULE-FC-14 | 连续失败达阈值（默认 5 次）自动转「异常暂停」 | `writeFailure` + `pauseAfterFail` 兜底 5 |
| RULE-FC-15 | 人工停用的通道不回写自动恢复 | `writeSuccess` 检测 `MANUAL_STOP` |
| RULE-FC-16 | 回写时任务仍非终态则不判失败 | `onReported` 注释「两边状态没对上，立即判失败会冤枉慢一步的任务」 |
| RULE-FC-17 | 告警派发只认库里 `ai_has_alarm=1` 且已落库的帧，按 `channelId` 去重 | `dispatchAlarm` |
| RULE-FC-18 | 告警侧失败不回滚任务回写 | `onReported` 注释「否则会造出任务已完成但结果丢失」 |
| RULE-FC-19 | 调度周期固定 30 秒，只能看不能改 | `cronSeconds` 硬编码 + 注释 |
| RULE-FC-20 | 「下一轮时间」是推算值而非真实排期 | `getScheduleParam` 用 `+30s` |
| RULE-FC-21 | 保留天数 / 轮数为空或 ≤0 时跳过清理 | `cleanup` 判空 |
| RULE-FC-22 | 手动执行无视总开关 | `doRunRound(manual=true)` 跳过 `enabled` 判断 |

#### 5.4.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 一轮调度 | 一次 `doRunRound`，一条 `b_frame_schedule_round` | 30 秒一次，一轮遍历全部设备 | `runRound` |
| 调度明细 | `b_frame_task` 每行 | 一轮可产出上百行，含跳过行 | `pageTasks` |
| 跳过 | 生成任务但不投递 | 六类原因，优先级固定 | `decideSkip` |
| 复用取图 | `task_type=2`，不拉流 | 只在同节点、同窗口、无告警 | `FrameReuseMatcher` |
| 投递 | 发到消息中枢的 topic | 队列不可用即失败，不退化为控制面直连执行端 | `FrameTaskProducer` |
| 回写 | 执行端上报结果 | 非终态不判失败；告警失败不回滚 | `FrameTaskReportServiceImpl` |
| 总开关 | `enabled` | 关闭时定时器照跑，只写空转轮次 | `doRunRound` |
| 手动执行 | 无视总开关、无视间隔 | 仍受通道停用与未完成任务两道闸门约束 | `doRunRound` |

#### 5.4.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 调度幂等靠 Redis 锁 | SnailJob 每 30 秒触发，重叠执行会双倍生成任务 | `SCHEDULE_LOCK_KEY` + `tryLock(0,60s)` | 锁只保护「一轮」，不保护「一台设备」 | `runRound` | 锁超时 60 秒，单轮超过会被下一轮抢到 |
| 任务行做策略快照 | 改策略不能改变已投出去的任务 | 30 余列快照 | 快照列是事实，不参与解析 | `buildTask` | 快照列名与策略列名不一致 |
| 跳过不静默 | 空跑要能解释 | `skip_reason` + `skip_summary` + 轮次统计 | 跳过原因的唯一持有者是 `decideSkip` | `decideSkip` | 六类原因之外的失败无对应码 |
| 复用交给独立匹配器 | 复用规则会随需求变化 | `FrameReuseMatcher` | 复用判定唯一持有者在此类 | `match` | 只认主分组、不区分算法 |
| 回写与告警解耦 | 告警副作用不能污染任务状态 | `onReported` 两段 | 任务终态归回写，告警归 `dispatchAlarm` | `FrameTaskReportServiceImpl` | 告警失败只打日志 |
| 周期不让配 | 周期与 SnailJob 配置强耦合 | `cronSeconds` 常量 | 周期是部署事实，不是业务参数 | `getScheduleParam` | 调 SnailJob 周期后页面文案失真 |

**模块设计八问**

1. **限界上下文**：抽帧的调度与执行结果回写。
2. **统一语言**：轮次 / 任务 / 跳过 / 复用 / 投递 / 回写 / 通道运行态 / 总开关。
3. **切分依据**：按「谁触发（调度器）」「谁执行（数据采集端）」「谁记账（控制面回写）」三层切。
4. **实体**：`FrameTask`（事实）、`FrameScheduleRound`（一轮的汇总）、`FrameScheduleParam`（配置）、`FrameChannelState`（设备级运行态）。
5. **聚合根**：`b_frame_task` 是单次抽帧的聚合根；轮次是派生汇总，可重算。
6. **依赖方向**：`framestrategy` → `device`（设备与分组）、→ `fire/frame`（历史图记录，跨模块只读）、→ 消息中枢（`FrameTaskProducer`）。
7. **子域归类**：核心子域（抽帧是本平台的数据源头）。
8. **表意接口**：`runRound` / `pageTasks` / `listRecentRounds` / `updateScheduleParam` 都是意图命名。

**模块边界自检**

- 是否写其它模块的表：写 `b_frame_channel_state`（本模块）、经 DAO 写 `b_alarm_ticket`（告警）；**不写** `b_frame_grab_record`（执行端写）。
- 是否读其它模块的表：读 `b_device_info`、`b_device_group`、`b_device_group_item`、`b_frame_grab_record`。
- 是否有循环依赖：`framestrategy` 读 `fire/frame` 的抓帧记录，`fire/frame` 不反向依赖调度——单向，但两包同属抽帧链路，改表需同步。
- 对外稳定契约：消息信封（`msgId` / `taskId` / `taskNo` / `deviceCode` / `taskType` / `secrets`）与回写信封（`msgId` / `taskId` / `taskNo`）。
- 内部实现是否外泄：`skip_summary` 的 `KEY:count` 格式被页面直接展示。

'''

FRAME_HEAD = {
    'TITLE': '通道抽帧策略·功能说明书',
    'CHANGELOG': '| 2026-12-07 | 首版建立：从 `framestrategy` 包的四个 Controller、四个页面与七张表反推 | 代码盘点 |',
    'READ': (
        '- 本模块是**数据采集面的唯一指令源**：没有策略就没有任务，没有任务就没有图片，没有图片就没有告警。\n'
        '- 四个二级模块按「人配什么 / 人看什么 / 人查什么 / 机器做什么」切开：策略配置、策略总览、运行观测、定时调度。\n'
        '- **一条策略覆盖多个分组，一个分组只能被一条策略覆盖**；设备不直接绑策略，这是本模块最重要的口径。\n'
        '- **调度每 30 秒一轮**，一轮遍历全部设备，每台设备只有三种结局：跳过、复用、抽帧。跳过必须留下原因。\n'
        '- 本模块有 4 个与 1207 需求直接冲突的点：复用窗口单位是分钟（要小时）、复用有独立开关（要删）、复用不区分算法（要区分）、全局默认策略不可达。\n'
        '- 任务行是**策略快照**：改策略不回溯已投出去的任务，排查历史必须看任务行而不是看当前策略。'
    ),
    'APSD': (
        '| APSD-03 | 把变化的部分隔离出去 | 换拉流协议要改几处 | `stream_type` + 采集面取址，两处；控制面不参与 |\n'
        '| APSD-07 | 依赖抽象而非细节 | 调度是否直接拼视频云报文 | 否，经 `ITyDeviceMediaPlayService` 抽象 |\n'
        '| APSD-11 | 同一概念只有一种表达 | 「策略」「分组覆盖」「通道」是否三种实体 | 两张表 + 一张运行态，业务三个叫法 |\n'
        '| APSD-19 | 让错误尽早暴露 | 取不到地址时在哪暴露 | 采集面取址失败即落 `b_frame_grab_record` 失败记录；控制面不再预先拦截 |'
    ),
    'RF': (
        '| RF-01 | 冗余重复 | 是否有两套复用参数定义 | 是：策略列 + 任务快照列，且单位是分钟而需求要小时 |\n'
        '| RF-04 | 隐藏默认值 | 是否有隐性默认 | 是：`pauseAfterFail` 空取 5、`reuseWindowMinutes` 空取 5、`aiConnectTimeoutSeconds` 空取 5 |\n'
        '| RF-06 | 耦合过紧 | 调度是否直连执行端 | 否，只发消息；但 `FrameObserveServiceImpl` 直注 `FrameTaskMapper` 破坏分层 |\n'
        '| RF-09 | 重复知识 | 「全局默认」是否有两份语义 | 是：解析器排除它、页面却宣传「回落全局」 |\n'
        '| RF-11 | 一致性漂移 | 分组名与分组归属是否同源 | 否：总览走 `b_device_group_item`，设备页走 `device.group_id` |'
    ),
    'DDD': (
        '| DDD-01 | 限界上下文 | 策略配置（人写）与抽帧调度（机器跑） |\n'
        '| DDD-02 | 统一语言 | 策略 / 覆盖分组 / 识别算法 / 绑定规则 / 通道 / 轮次 / 任务 / 跳过 / 复用 / 运行态 |\n'
        '| DDD-08 | 实体 | `FrameStrategy`、`FrameStrategyGroup`、`FrameTask`、`FrameScheduleRound`、`FrameScheduleParam`、`FrameChannelState` |\n'
        '| DDD-13 | 聚合 | 聚合根 = `b_frame_strategy`；`b_frame_task` 是另一聚合根（事实记录） |\n'
        '| DDD-16 ~ DDD-18 | 表意接口 | `listGroupConflicts` / `listStrategyOptions` / `runRound` / `pageChannelStates` |\n'
        '| DDD-27 ~ DDD-29 | 防腐层 | 视频云取流收敛在采集面（按设备自取 + 二级缓存），控制面只保留 `ITyDeviceMediaPlayService` 供视频监控页使用；消息投递收敛在 `FrameTaskProducer` |\n'
        '| DDD-34 / DDD-35 | 子域判定 | 核心子域（抽帧是数据来源） |'
    ),
    'FLOW': (
        '```\n'
        '【人】策略配置：选分组 → 选算法 → 绑规则 → 存库（b_frame_strategy + _group）\n'
        '    │\n'
        '    ▼\n'
        '【SnailJob 每 30 秒】frameGrabJob → FrameScheduleServiceImpl.runRound\n'
        '    │  tryLock(0,60s) 失败即放弃\n'
        '    ▼\n'
        'doRunRound：读参数 → 批量预读（设备 / 策略 / 分组 / 运行态）\n'
        '    │\n'
        '    ├─ 总开关关 → 只写轮次（DISABLED:all）\n'
        '    ├─ 每台设备 → decideSkip 六道闸门\n'
        '    │      ├─ 跳过 → 写 SKIPPED 任务行（记原因）\n'
        '    │      ├─ 复用 → FrameReuseMatcher 命中 → 写 REUSE 任务行（带源图路径）\n'
        '    │      └─ 抽帧 → 写任务行（地址由采集面自取，控制面只给设备与参数）\n'
        '    ▼\n'
        '先 insert 再 send（frame-task）→ 数据采集端执行\n'
        '    │\n'
        '    ▼\n'
        '回写 frame-task-report → FrameReportConsumer → FrameTaskReportServiceImpl.onReported\n'
        '    ├─ writeSuccess（人工停用则不恢复）\n'
        '    ├─ writeFailure（连续失败达阈值 → 异常暂停）\n'
        '    └─ dispatchAlarm（ai_has_alarm=1 且已落库 → 生成告警）\n'
        '```\n'
        '\n'
        '四条链路共享两个锚点：「设备」与「分组」。策略决定抽不抽，调度决定这轮抽谁，任务行记录抽没抽成，回写决定通道健康。'
    ),
    'MODTAB': (
        '| 抽帧策略配置 | 人配什么 | `plus-ui/src/views/business/framestrategy/strategy/strategy.vue` | `FrameStrategyController`（`/frame/frameStrategy`） | `b_frame_strategy`、`b_frame_strategy_group` | 分组多选覆盖；冲突后端拦截 | DDD-13 |\n'
        '| 抽帧策略总览 | 谁在被哪条策略覆盖 | `plus-ui/src/views/business/framestrategy/overview/overview.vue` | `FrameOverviewController`（`/frame/frameOverview`） | 只读：`b_device_info`、`b_frame_strategy_group`、`b_frame_channel_state` | 内存拼装，五张统计卡 | RF-11 |\n'
        '| 抽帧运行观测 | 跑得怎么样 | `plus-ui/src/views/business/framestrategy/observe/observe.vue` | `FrameObserveController`（`/frame/frameObserve`） | 只读：`b_frame_task`、`b_frame_call_log` | 三页签，窗口 1/6/24/72 小时 | APSD-19 |\n'
        '| 定时任务调度 | 机器在做什么 | `plus-ui/src/views/business/framestrategy/schedule/schedule.vue` | `FrameScheduleController`（`/frame/frameSchedule`） | `b_frame_task`、`b_frame_schedule_round`、`b_frame_schedule_param` | 手动执行绕过总开关 | RF-04 |'
    ),
    'BEDIR': (
        '抽帧相关类集中在 `framestrategy` 包（93 个文件），另有抓帧记录表留在 `fire/frame` 包。\n'
        '\n'
        '| 目录 | 抽帧相关内容 |\n'
        '| --- | --- |\n'
        '| `controller` | `FrameStrategyController`、`FrameOverviewController`、`FrameObserveController`、`FrameScheduleController` |\n'
        '| `service` / `service.impl` | `IFrameStrategyService`、`IFrameOverviewService`、`IFrameObserveService`、`IFrameScheduleService`、`IFrameChannelStateService`、`IFrameTaskReportService` 及实现 |\n'
        '| `dao` / `dao.impl` | 七个 DAO：策略、策略分组、任务、轮次、调度参数、通道运行态、调用日志 |\n'
        '| `domain` | `FrameStrategy`、`FrameStrategyGroup`、`FrameTask`、`FrameScheduleRound`、`FrameScheduleParam`、`FrameChannelState`、`FrameCallLog` |\n'
        '| `domain.bo` | `FrameStrategyBo`、`FrameScheduleParamBo`、`ChannelStateBo`、`FrameTaskQuery` |\n'
        '| `domain.vo` | 20 个，含 `FrameOverviewVo`、`FrameObserveVo`、`FrameChannelHealthVo`、`FrameTaskVo`、`GroupConflictVo` |\n'
        '| `enums` | 九个：策略状态、任务状态、任务类型、跳过原因、阶段、通道健康度、复用范围、运行状态、投递失败原因 |\n'
        '| `support` | `FrameStrategyResolver`、`FrameReuseMatcher`、`FrameTaskProducer`、`FrameTaskMessageAssembler`、`FrameReportConsumer`、`FrameTaskAuditConsumer`、`FrameConstants` |\n'
        '| `job` | 无（`frameGrabJob` 在 `fire` 包内注册） |\n'
        '\n'
        '注意：`b_frame_grab_record` 的实体 `FrameGrabRecord` 在 `fire/frame/domain` 下，本模块通过 `IFrameGrabRecordDao` 只读它取复用图源。'
    ),
    'FEDIR': (
        '| 目录 | 内容 |\n'
        '| --- | --- |\n'
        '| `api/business/framestrategy/strategy` | `strategyApi.ts`、`strategyTypes.ts`（含 `frameReuseRangeOptions`） |\n'
        '| `api/business/framestrategy/overview` | `overviewApi.ts`、`overviewTypes.ts` |\n'
        '| `api/business/framestrategy/observe` | `observeApi.ts`、`observeTypes.ts`（含 `frameObserveWindowOptions`、`frameHealthStatusOptions`、`frameStageOptions`） |\n'
        '| `api/business/framestrategy/schedule` | `scheduleApi.ts`、`scheduleTypes.ts` |\n'
        '| `views/business/framestrategy/strategy/strategy.vue` | 39555 B / 1121 行，查询 5 项 + 表格 11 列 + 18 个表单项 |\n'
        '| `views/business/framestrategy/overview/overview.vue` | 12315 B / 389 行，5 张卡 + 冲突提示条 + 9 列表格 |\n'
        '| `views/business/framestrategy/observe/observe.vue` | 19030 B / 505 行，3 页签 + 7 张卡 + 双线趋势 + Top10 |\n'
        '| `views/business/framestrategy/schedule/schedule.vue` | 19326 B / 540 行，参数卡 + 24 轮趋势 + 13 列明细 |\n'
        '| `views/business/frame/frameStrategy.vue`、`frameMonitor.vue` | 各 8 行兼容壳，只转发到新页面 |'
    ),
    'TERMS': (
        '| 抽帧策略 | `b_frame_strategy` | 已实现 | 策略配置 | `addStrategy` | 一条策略 = 一组分组 + 一组算法 |\n'
        '| 覆盖分组 | `b_frame_strategy_group` | 已实现 | 策略表单 | `saveGroupRelations` | 一组只能被一条生效策略覆盖 |\n'
        '| 全局默认策略 | `id=1` + `is_global=1` | **存在但无效** | 不可见 | `effectiveGroupStrategies` | 解析时被排除 |\n'
        '| 识别算法 | `algos` | 已实现 | 策略表单 | `listAlgoReferences` | 名字来自算法仓的接口配置名 |\n'
        '| 绑定规则 | `rule_ids` | 已实现 | 策略表单 | `buildVo` | 可空 = 只识别不告警 |\n'
        '| 通道 | 一台设备一条 | 已实现 | 策略列表停用 | `stopChannel` | 运行态与配置分离 |\n'
        '| 图片复用 | `reuse_enabled` + 窗口 + 范围 | 已实现（口径待改） | 策略表单 | `FrameReuseMatcher` | 窗口是分钟、不区分算法 |\n'
        '| 轮次 | `b_frame_schedule_round` | 已实现 | 调度页 | `runRound` | 一轮 30 秒 |\n'
        '| 任务 | `b_frame_task` | 已实现 | 调度明细 | `doRunRound` | 策略快照，改策略不回溯 |\n'
        '| 跳过 | `skip_reason` | 已实现 | 明细表 | `decideSkip` | 六类原因，优先级固定 |\n'
        '| 回写 | `frame-task-report` | 已实现 | 无页面 | `onReported` | 非终态不判失败 |\n'
        '| 运行态 | `b_frame_channel_state` | 已实现 | 通道健康度 | `writeSuccess` / `writeFailure` | 人工停用不自动恢复 |'
    ),
    'SQLLIST': (
        '| 类型 | 位置 |\n'
        '| --- | --- |\n'
        '| 抽帧策略建表与改列 | `sql/p9_batch4_frame_strategy.sql`（段 1 改 `b_frame_strategy` 列，段 5~7 建策略分组表、任务表、轮次表、调度参数表） |\n'
        '| 菜单 | 同文件段 8：3600 目录、3620 总览 + 3621 导出、3060 迁移为策略配置、3070 迁移为运行观测（3631 导出 / 3632 发起设备工单）、3640 调度 + 3641 手动执行 + 3642 导出、3061~3063 按钮改写、3071 归一 |\n'
        '| 存量初始化 | 同文件段 9：全局默认策略行补列、历史行改名 |\n'
        '| 删列（未执行） | 同文件段 10（注释态）：删 16 个旧列，前置条件「迁移器已跑完、策略数与覆盖数核对一致」 |\n'
        '| 参考方案 | `.doc/项目信息/开发任务/方案/06-通道抽帧策略.md` |\n'
        '| 本模块需求 | `.doc/项目信息/需求管理/设计/通道抽帧策略/1207.md` |'
    ),
    'SUPPORT': (
        '### 3.1 策略解析模型（本模块最重要的口径）\n'
        '\n'
        '| 项 | 内容 |\n'
        '| --- | --- |\n'
        '| 解析入口 | `FrameStrategyResolver.resolveOne(deviceId, groupIds)`，设备与分组两条路径共用 |\n'
        '| 数据来源 | `b_device_info.group_id` → `b_frame_strategy_group.group_id` → `b_frame_strategy` |\n'
        '| 过滤 | 只取 `status=1`（生效）的策略，且**排除 `is_global=1`** |\n'
        '| 多条命中 | 按 `id` 升序取第一条并标 `conflict=true`，列出全部策略名 |\n'
        '| 无命中 | 返回 null，页面显示「未配置抽帧策略」 |\n'
        '| 已知偏差 | 页面与字典仍保留「全局默认」概念，实际不可达 |\n'
        '\n'
        '### 3.2 一轮调度的三个阶段\n'
        '\n'
        '| 阶段 | 做什么 | 失败怎么办 |\n'
        '| --- | --- | --- |\n'
        '| 预读 | 五条批量查询拿齐设备 / 策略 / 分组 / 分组名 / 运行态 | 直接抛异常，本轮作废 |\n'
        '| 决策 | 逐设备过六道闸门 + 复用匹配 + 地址解析 | 单设备失败只影响该设备（`continue`） |\n'
        '| 投递 | 事务外逐条 `insert` + `send` | 标 `FAILED` + `deliver_fail_reason`，下一轮重生 |\n'
        '\n'
        '### 3.3 跳过的六道闸门（优先级即展示顺序）\n'
        '\n'
        '| 顺序 | 原因 | 判据 |\n'
        '| --- | --- | --- |\n'
        '| 1 | 手动停用 | 运行态 `run_status=2` |\n'
        '| 2 | 异常暂停 | 运行态 `run_status=3` |\n'
        '| 3 | 未命中策略 | `resolveOne` 返回 null |\n'
        '| 4 | 非生效时段 | `inWindow` 为假（当前等价于全天，永不触发） |\n'
        '| 5 | 上次任务未完成 | 前 5 分钟内同设备有未终态任务 |\n'
        '| 6 | 间隔未到 | `last_grab_time + interval_seconds > now` |\n'
        '\n'
        '### 3.4 图片复用\n'
        '\n'
        '| 项 | 内容 |\n'
        '| --- | --- |\n'
        '| 开关 | `reuse_enabled = 1` 才复用；否则一律走取流 |\n'
        '| 窗口 | `reuse_window_minutes`（分钟，默认 5，页面限 1~60） |\n'
        '| 范围 | `DEVICE` 同设备 / `GROUP` 同分组（只取主分组）/ `ALL` 全部设备 |\n'
        '| 图源条件 | `success=1` + `ai_success=1` + `ai_has_alarm=0` + `grab_time >= 窗口起点`，取最新一张 |\n'
        '| 不按算法 | 任何算法抽的干净图都能被复用（与 1207-③ 冲突） |\n'
        '| 跨节点 | 不做，`reuse_image_path` 只在本节点有效 |\n'
        '\n'
        '### 3.5 通道运行态与自动暂停\n'
        '\n'
        '| 项 | 内容 |\n'
        '| --- | --- |\n'
        '| 三种状态 | 1 正常 / 2 手动停用 / 3 异常暂停 |\n'
        '| 自动暂停条件 | 连续失败次数达到 `pause_after_fail`（空或 0 取内置 5） |\n'
        '| 自动恢复 | 只有失败计数被清零才回正常；人工停用的通道回写成功也不恢复 |\n'
        '| 人工停用 | 记原因，不追回已投递任务 |\n'
        '| 恢复 | 必须有运行态行，否则报「还没有抽帧记录，无需恢复」 |'
    ),
    'AUTH': (
        '| 抽帧策略配置 | `frame:frameStrategy:query` / `add` / `update` / `remove` / `status` | `status` 同时管策略启停与通道停用/恢复 |\n'
        '| 抽帧策略总览 | `frame:frameOverview:query` / `export` | 只读，无写接口 |\n'
        '| 抽帧运行观测 | `frame:frameObserve:query` / `export` / `workOrder` | `workOrder` 是「观测页发起设备工单」（调工单模块） |\n'
        '| 定时任务调度 | `frame:frameSchedule:query` / `run` / `export` | `run` 同时保护「手动执行一轮」与「保存参数」 |\n'
        '\n'
        '风险：`run` 一个码同时覆盖「改总开关」与「立即执行一轮」两种语义完全不同的动作，无法只给执行权不给配置权。'
    ),
    'MENUTAB': (
        '| 通道抽帧策略（目录） | 3600 | `framestrategy` | — | — |\n'
        '| 抽帧策略配置 | 3060 | `strategy` | `business/framestrategy/strategy/strategy` | `frame:frameStrategy:query` |\n'
        '| 抽帧策略总览 | 3620 | `overview` | `business/framestrategy/overview/overview` | `frame:frameOverview:query` |\n'
        '| 抽帧运行观测 | 3070 | `observe` | `business/framestrategy/observe/observe` | `frame:frameObserve:query` |\n'
        '| 定时任务调度 | 3640 | `schedule` | `business/framestrategy/schedule/schedule` | `frame:frameSchedule:query` |\n'
        '\n'
        '按钮权限：3061 新增 / 3062 删除 / 3063 启停（3060 下，由旧 `update/sync/startStop` 改写而来）；3621 总览导出（3620 下）；3631 观测导出 / 3632 发起设备工单（3070 下）；3641 手动执行一轮 / 3642 调度明细导出（3640 下）。3071 的 `perms` 归一为 `frame:frameObserve:query`，旧码 `frame:frameMonitor:query` 作废。\n'
        '\n'
        '顺序：总览（10）→ 策略配置（20）→ 运行观测（30）→ 定时任务调度（40）；3060 与 3070 是从旧目录迁入 3600 的存量菜单，未新建 id。'
    ),
}

FRAME_CHECK = {
    'LAYER': '三个只读 Controller 只注入 Service — 符合；但 `FrameObserveServiceImpl` 直接注入 `FrameTaskMapper` 做统计 — **不符合**',
    'WRAPPER': '策略查询集中在 `FrameStrategyDaoImpl.buildQueryWrapper`，但总览 / 观测 / 调度的过滤大量落在内存（`matchFilter`）与 Mapper XML — 部分不符合',
    'CONVERT': '用 `MapstructUtils.convert()` 完成 Bo/Vo 与实体互转 — 符合',
    'RETURN': '返回 `R<FrameStrategyVo>` / `PageResult<FrameOverviewVo>` / `FrameObserveVo` 等具体类型 — 符合',
    'NAMING': '「策略」= `b_frame_strategy`，「任务」= `b_frame_task`，「轮次」= `b_frame_schedule_round` — 符合；但任务快照列 `connect_timeout_seconds` 与策略列 `connect_timeout` 不同名',
    'MAGIC': '`TIME_WINDOW_HOURS=24` / `MIN_P95_SAMPLE=20` / `HEALTH_SLOW_RATIO=3.0` / `UNFINISHED_BLOCK_MINUTES=5` / `REUSE_WINDOW_DEFAULT_MINUTES=5` 均为常量 — 符合；`cronSeconds=30` 硬编码在方法体内',
    'COMMENT': '`FrameScheduleServiceImpl` 与 `FrameStrategyServiceImpl` 保留大量「为什么」注释（撞号、反复横跳、别显示空白）— **符合且质量高**',
    'BOUNDARY': '`framestrategy` 读 `b_frame_grab_record`（`fire/frame` 包）、写 `b_alarm_ticket`（告警包）— 跨模块，单向',
}

FRAME_SECT8 = '''| 1207-① 复用时间改为小时 | `b_frame_strategy.reuse_window_minutes` + `strategy.vue:491-501`（`min=1 max=60`，label「复用窗口（分钟）」）+ `FrameConstants.REUSE_WINDOW_DEFAULT_MINUTES=5` | 需求单位是小时，现状单位是分钟且上限 60（最长 1 小时）；直接改数值会让既存配置从「5 分钟」跳成「5 小时」，是静默放大 60 倍 | RF-04 | 新增 `reuse_window_hours` 列（保留旧列只读过渡）；`FrameReuseMatcher` 按小时算窗口；页面 label 与 min/max 改小时；旧值按「不足 1 小时按 1 小时取整」迁移（5 分钟 → 1 小时），窗口由 5 分钟放大到 60 分钟已由需求提出人 2026-12-08 确认接受 |
| 1207-② 删除复用开关 | `b_frame_strategy.reuse_enabled` + `strategy.vue:481-489`（`AFormSwitch` 开启/关闭）+ `FrameReuseMatcher.match` 首判 `!"1".equals(reuseEnabled) → null` | 开关与「复用时间」是同一件事的两种表达：开着窗口才有意义，关掉窗口参数就成孤儿。删开关意味着「有窗口就复用、窗口为空就不复用」 | RF-01 | 删前端开关；`reuse_enabled` 列保留但不再作为判据，判据改为「窗口值 > 0」；`FrameReuseMatcher` 首判同步改写 |
| 1207-③ 说明图片复用规则 | 规则散在 `FrameReuseMatcher`（图源四条件）、`FrameConstants`（默认窗口）、`FrameStrategyResolver`（谁有资格复用）三处，页面只有一句 tooltip | 业务侧问「为什么这张图被复用了 / 为什么没复用」时，无法在界面上得到完整答案；现有实现还有两个隐藏口径：只认主分组、不区分算法 | RF-09 | 策略表单加「复用规则说明」折叠区；《功能说明书》5.1 的规则小节作为唯一口径来源；7 条规则含「同算法不复用」（原文口径）、「同分组取全部所属分组」与「源图存在性检查」 |
| **全局默认策略不可达** | `FrameStrategyResolver.effectiveGroupStrategies()` 过滤 `isGlobal=1`；`overview.vue:178` 的 `sourceOptions` 有「全局默认 GLOBAL」项；`getSummary` 注释称 `globalCount` 是「靠兜底默认跑的设备」 | 三层语义互相矛盾：解析器不用它、字典宣传它、统计卡按它算数。结果是「未配置策略」的设备既不抽帧、又被显示成「回落全局」，运维无从判断 | RF-11 | 二选一：①真实现全局兜底（解析器在无分组策略时回落 id=1）②删掉 GLOBAL 字典项与统计卡文案，改为「未配置（不参与调度）」 |
| 复用不区分算法 | `FrameReuseMatcher.findLatest` 只按 `success/ai_success/ai_has_alarm/grab_time` 过滤，不带 `algo_name` | 「本算法不能复用」这条业务诉求没有落点：A 算法的干净图会被 B 算法复用，等于用错误的算法产物交差 | RF-01 | 改为先 `list` 候选再内存过滤：源图 `algo_name` 不在本次任务算法集合内（原文「本算法不能进行复用」），并在复用文案里带上源算法名与源记录号 |
| 复用只认主分组 | `FrameReuseMatcher.match` 的 `GROUP` 分支取 `groupIds.get(0)` | 设备挂在多个分组时，第二个分组里的图永远复用不到；注释自己也承认这是为了避免「反复横跳」 | RF-11 | 取全部 `groupIds` 的并集并按 `device_id` 去重（已由需求提出人 2026-12-08 确认） |
| Service 直注 Mapper | `FrameObserveServiceImpl` 构造注入 `FrameTaskMapper` 并调 `statusCounts` / `deviceStats` / `failReasons` | 违反本项目「Service 只注入 DAO、查询条件在 `buildQueryWrapper`」的约定；统计 SQL 无法从 DAO 层统一审计 | RF-06 | 把三个统计查询收进 `IFrameTaskDao`，由 DAO 暴露聚合方法 |
| 跨模块表依赖 | `FrameReuseMatcher` 与 `FrameTaskReportServiceImpl` 注入 `fire/frame` 包的 `IFrameGrabRecordDao` | `b_frame_grab_record` 属 `fire` 模块，抽帧调度反向读它；改 `fire` 的表结构会静默打断复用与回写 | RF-06 | 二选一：把抓帧记录迁入 `framestrategy`；或由 `fire` 暴露只读接口并明确契约 |
| 任务快照列名不一致 | `b_frame_task.connect_timeout_seconds` / `read_timeout_seconds` vs `b_frame_strategy.connect_timeout` / `read_timeout` | 同一业务参数两种列名，`FrameTaskMessageAssembler` 与执行端各按一套写，排查时容易张冠李戴 | RF-09 | 统一列名，或在任务表加注释并由 VO 显式改名字段 |
| 手动执行绕过总开关 | `doRunRound(manual=true)` 不判断 `param.enabled` | 页面把开关描述成「抽帧总开关」，但手动按钮能无视它；运维关掉开关后点「手动执行一轮」仍会发任务 | RF-04 | 手动执行也校验总开关，或把按钮文案改为「强制执行一轮」并在二次确认里说明 |
| 观测窗口无上限 | `normalizeHours` 只把 `null` / `<=0` 归 24，接口可传任意大值 | 前端只给 1/6/24/72，直接调接口传 720 会对任务大表做全表扫描 | RF-11 | `normalizeHours` 加上限（如 720）并在超限时抛参数错误 |
| 失败原因两套口径 | `listFailReasonStats` 优先 `b_frame_call_log`，为空回落 `b_frame_task.fail_reason` | 同一页面的「失败原因 Top10」在不同时间点可能来自两套统计：调用日志按 `call_type` 归并、任务表按 `fail_reason` 文本归并，占比分母也不同 | RF-11 | 固定单一来源；或明确标注当前数据来自哪一套 |
| 字典表与页面不同源 | `p9` 段 7 预置 8 个字典类型（`dict_id` 39~46）与 30 条数据（`dict_data_id` 241~270）；页面实际用前端常量 `DictItem`（`strategyTypes.ts:285`、`observeTypes.ts:154`、`overview.vue:178`） | 改字典表不会改页面显示，改前端常量不会改字典；`sql` 自检通过但界面口径由前端决定 | RF-09 | 统一走字典，或明确「业务枚举以 Java 枚举为准、页面常量只是展示映射」并删掉多余字典 |
| 通道停用原因不展示 | `FrameChannelStateServiceImpl.stop` 写 `pauseReason`，但策略列表页只有「停用/启用」按钮，不显示原因 | 停用原因只在观测页的通道健康表格里能看到，配置页看不到，运维在策略页恢复时不知道当初为什么停 | RF-04 | 策略列表的复用列旁增加「停用原因」提示，或在点击恢复时二次确认展示原因 |
'''

FRAME_CALIBERS = '''| RULE-FS-01 | 策略名称唯一 | 全表唯一，报错带名称 | 5.1.8 | `FrameStrategyServiceImpl.validateBeforeSave` | RF-11 | 策略列表、新增、修改 |
| RULE-FS-03 | 一组一策略 | 一个分组只能被一条生效策略覆盖，冲突只抛第一条 | 5.1.8 | `listGroupConflicts` | DDD-13 | 策略配置、总览、调度 |
| RULE-FS-06 | 全局行只由 SQL 初始化 | 新增策略强制 `is_global=0` | 5.1.8 | `addStrategy.setIsGlobal(0)` | APSD-11 | 策略新增 |
| RULE-FS-08 | 停用原因必填 | 停用策略需 ≥5 字原因 | 5.1.8 | `MSG_PAUSE_REASON_REQUIRED` | RF-04 | 策略列表启停 |
| RULE-FS-11 | 多策略取最早 | 命中多条按 `id` 升序取第一条并标冲突 | 5.1.8 | `FrameStrategyResolver.resolveOne` | RF-11 | 策略配置、总览、调度 |
| RULE-FS-12 | 全局策略不参与解析 | `isGlobal=1` 被过滤 | 5.1.8 | `effectiveGroupStrategies` | RF-09 | 总览统计卡（语义冲突） |
| RULE-FS-15 | 人工停用不自动恢复 | 回写成功也不改手动停用状态 | 5.1.8 | `FrameChannelStateServiceImpl.writeSuccess` | APSD-19 | 策略页停用、观测页健康度 |
| RULE-FO-02 | 未配置的两种显示 | 策略名「未配置抽帧策略」、状态「未参与调度」 | 5.2.7 | `FrameOverviewServiceImpl.buildAll` | RF-04 | 总览表格、统计卡 |
| RULE-FO-05 | 已配置只认分组策略 | `configuredCount` 判定 `SOURCE_GROUP` | 5.2.7 | `getSummary` | RF-11 | 总览统计卡 |
| RULE-FV-06 | 健康度相对阈值 | 平台均值 ×3 才算慢 | 5.3.7 | `HEALTH_SLOW_RATIO = 3.0` | RF-04 | 通道健康度、导出 |
| RULE-FV-07 | 成功率 90% 红线 | 低于 90% 判亚健康 | 5.3.7 | `HEALTH_SUCCESS_RATE_SUB = 90.0` | RF-11 | 通道健康度 |
| RULE-FV-11 | 失败原因两级来源 | 调用日志优先，任务表兜底 | 5.3.7 | `listFailReasonStats` | RF-11 | 运行总览 Top10 |
| RULE-FC-01 | 一轮一锁 | 抢不到锁放弃不排队 | 5.4.7 | `tryLock(0, 60, SECONDS)` | APSD-19 | 定时调度、手动执行 |
| RULE-FC-03 | 先落库再投递 | `insert` 在 `send` 之前 | 5.4.7 | `doRunRound` | DDD-19 | 调度、回写 |
| RULE-FC-06 | 跳过原因优先级 | 六道闸门按固定顺序 | 5.4.7 | `decideSkip` | RF-04 | 调度明细、轮次汇总 |
| RULE-FC-10 | 复用图源四条件 | 成功 + 识别成功 + 无告警 + 窗口内 | 5.4.7 | `FrameReuseMatcher.findLatest` | RF-01 | 调度、复用率 |
| RULE-FC-12 | 复用范围退化 | 脏码退化为同设备 | 5.4.7 | `FrameReuseRangeEnum.of` | APSD-19 | 调度 |
| RULE-FC-14 | 连续失败自动暂停 | 达 `pause_after_fail`（空取 5）转异常暂停 | 5.4.7 | `writeFailure` | RF-04 | 通道健康度、策略页 |
| RULE-FC-17 | 告警只认已落库的告警帧 | `ai_has_alarm=1` 且必须已落库，按 `channelId` 去重 | 5.4.7 | `dispatchAlarm` | APSD-19 | 告警模块 |
| RULE-FC-19 | 调度周期不可配 | 30 秒硬编码，页面只读 | 5.4.7 | `getScheduleParam.cronSeconds` | RF-09 | 调度页参数卡 |'''

FRAME_PERM = {
    'intro': '权限码分四组：`frame:frameStrategy:*`（策略与通道）、`frame:frameOverview:*`（总览只读）、`frame:frameObserve:*`（观测只读，多一个 `workOrder` 用于跨模块建单）、`frame:frameSchedule:*`（调度参数与手动执行）。三个只读模块都只有 `query` + `export`，写能力全部集中在策略组与调度组。',
    'tables': [
        {
            'title': '后端接口鉴权',
            'cols': ['接口', '方法', '权限码', '备注'],
            'rows': [
                ['`pageStrategies`', 'GET', '`frame:frameStrategy:query`', '策略分页，排除全局行'],
                ['`getStrategy/{id}`', 'GET', '`frame:frameStrategy:query`', '策略详情'],
                ['`listStrategyOptions`', 'GET', '`frame:frameStrategy:query`', '下拉候选（只列生效）'],
                ['`listGroupConflicts`', 'GET', '`frame:frameStrategy:query`', '分组占用预检'],
                ['`listAlgoReferences`', 'GET', '`frame:frameStrategy:query`', '算法引用统计'],
                ['`pageChannelStates`', 'GET', '`frame:frameStrategy:query`', '通道运行态分页'],
                ['`addStrategy`', 'POST', '`frame:frameStrategy:add`', '新增策略'],
                ['`updateStrategy`', 'PUT', '`frame:frameStrategy:update`', '修改策略（整体替换分组关联）'],
                ['`changeStrategyStatus/{id}/{status}`', 'PUT', '`frame:frameStrategy:status`', '启停策略，停用需原因'],
                ['`stopChannel/{deviceId}`', 'PUT', '`frame:frameStrategy:status`', '停用单通道'],
                ['`resumeChannel/{deviceId}`', 'PUT', '`frame:frameStrategy:status`', '恢复单通道'],
                ['`batchStopChannels`', 'PUT', '`frame:frameStrategy:status`', '批量停用'],
                ['`batchResumeChannels`', 'PUT', '`frame:frameStrategy:status`', '批量恢复'],
                ['`deleteStrategy/{id}`', 'DELETE', '`frame:frameStrategy:remove`', '仍覆盖分组时拒绝'],
                ['`pageOverview`', 'GET', '`frame:frameOverview:query`', '生效策略分页'],
                ['`listConflict`', 'GET', '`frame:frameOverview:query`', '冲突设备清单'],
                ['`getSummary`', 'GET', '`frame:frameOverview:query`', '五张统计卡'],
                ['`exportOverview`', 'POST', '`frame:frameOverview:export`', '总览导出'],
                ['`getObserve`', 'GET', '`frame:frameObserve:query`', '运行总览'],
                ['`getTrend`', 'GET', '`frame:frameObserve:query`', '趋势（小时 / 天）'],
                ['`pageChannelHealth`', 'GET', '`frame:frameObserve:query`', '通道健康度'],
                ['`listStageCost`', 'GET', '`frame:frameObserve:query`', '四阶段耗时'],
                ['`listFailReasonStats`', 'GET', '`frame:frameObserve:query`', '失败原因 Top10'],
                ['`exportObserve`', 'POST', '`frame:frameObserve:export`', '观测导出'],
                ['`getScheduleParam`', 'GET', '`frame:frameSchedule:query`', '调度参数'],
                ['`pageRounds`', 'GET', '`frame:frameSchedule:query`', '轮次分页'],
                ['`listRecentRounds`', 'GET', '`frame:frameSchedule:query`', '近 N 轮趋势'],
                ['`pageTasks`', 'GET', '`frame:frameSchedule:query`', '调度明细分页'],
                ['`getTask/{id}`', 'GET', '`frame:frameSchedule:query`', '任务详情'],
                ['`updateScheduleParam`', 'PUT', '`frame:frameSchedule:run`', '保存四项参数，复用 run'],
                ['`runRound`', 'PUT', '`frame:frameSchedule:run`', '手动执行一轮'],
                ['`exportTasks`', 'POST', '`frame:frameSchedule:export`', '调度明细导出'],
            ],
        },
        {
            'title': '前端按钮权限',
            'cols': ['页面', '按钮', '指令', '权限码'],
            'rows': [
                ['抽帧策略配置', '新增 / 修改 / 删除', '`v-permi`', '`frame:frameStrategy:add` / `update` / `remove`'],
                ['抽帧策略配置', '停用 / 启用策略', '`v-permi`', '`frame:frameStrategy:status`'],
                ['抽帧策略配置', '停用 / 恢复通道（单台与批量）', '`v-permi`', '`frame:frameStrategy:status`'],
                ['抽帧策略配置', '导出', '前端列配置', '无按钮码，接口无导出端点'],
                ['抽帧策略总览', '导出', '`v-permi`', '`frame:frameOverview:export`'],
                ['抽帧运行观测', '导出', '`v-permi`', '`frame:frameObserve:export`'],
                ['抽帧运行观测', '发起设备工单', '`v-permi`', '`frame:frameObserve:workOrder`'],
                ['定时任务调度', '保存参数', '`v-permi`', '`frame:frameSchedule:run`'],
                ['定时任务调度', '手动执行一轮', '`v-permi`', '`frame:frameSchedule:run`'],
                ['定时任务调度', '导出', '`v-permi`', '`frame:frameSchedule:export`'],
                ['定时任务调度', '详情', '`v-permi`', '`frame:frameSchedule:query`'],
            ],
        },
        {
            'title': '菜单与按钮的挂载关系',
            'cols': ['菜单 ID', '菜单名', '父级', '类型', '权限码'],
            'rows': [
                ['3600', '通道抽帧策略', '0', '目录', '—'],
                ['3620', '抽帧策略总览', '3600', '菜单', '`frame:frameOverview:query`'],
                ['3621', '抽帧策略总览导出', '3620', '按钮', '`frame:frameOverview:export`'],
                ['3060', '抽帧策略配置', '3600', '菜单', '`frame:frameStrategy:query`'],
                ['3061', '抽帧策略新增', '3060', '按钮', '`frame:frameStrategy:add`'],
                ['3062', '抽帧策略删除', '3060', '按钮', '`frame:frameStrategy:remove`'],
                ['3063', '抽帧策略启停', '3060', '按钮', '`frame:frameStrategy:status`'],
                ['3070', '抽帧运行观测', '3600', '菜单', '`frame:frameObserve:query`'],
                ['3631', '运行观测导出', '3070', '按钮', '`frame:frameObserve:export`'],
                ['3632', '发起设备工单', '3070', '按钮', '`frame:frameObserve:workOrder`'],
                ['3071', '运行观测查询', '3070', '按钮', '`frame:frameObserve:query`（由旧码归一）'],
                ['3640', '定时任务调度', '3600', '菜单', '`frame:frameSchedule:query`'],
                ['3641', '手动执行一轮', '3640', '按钮', '`frame:frameSchedule:run`'],
                ['3642', '调度明细导出', '3640', '按钮', '`frame:frameSchedule:export`'],
            ],
        },
    ],
    'roles': (
        '| 角色 | 可做的事 | 权限码 |\n'
        '| --- | --- | --- |\n'
        '| 调度管理员 | 配策略、启停策略、停用/恢复通道、改调度参数、手动执行一轮 | `frame:frameStrategy:*` + `frame:frameSchedule:query` + `frame:frameSchedule:run` |\n'
        '| 运维值班 | 看总览、看观测、看调度明细，可导出 | `frame:frameOverview:query` + `frame:frameObserve:query` + `frame:frameSchedule:query` + 三个 `export` |\n'
        '| 数据分析 | 只读观测与总览 | `frame:frameOverview:query` + `frame:frameObserve:query` |\n'
        '| 值班员 | 在观测页对异常设备发起工单 | `frame:frameObserve:query` + `frame:frameObserve:workOrder` |\n'
        '\n'
        '`run` 一个码同时保护「保存参数」与「手动执行」，无法只给执行权不给配置权；如需拆分应新增 `frame:frameSchedule:update` 并同步菜单。'
    ),
    'audit': (
        '| 核对项 | 结论 |\n'
        '| --- | --- |\n'
        '| Controller 注解与菜单 perms 是否一致 | 策略 14 + 总览 4 + 观测 6 + 调度 8 = 32 个接口逐一比对，一致 |\n'
        '| 是否有接口无权限注解 | 无 |\n'
        '| 是否有按钮权限码无对应菜单 | 无；策略页导出无端点，故无 `frame:frameStrategy:export` |\n'
        '| 旧权限码是否已清理 | `frame:frameMonitor:query` 已由 `p9` 段 8 归一为 `frame:frameObserve:query`；3061~3063 的旧语义码已改写 |\n'
        '| 前端 `v-permi` 与后端注解是否一致 | 一致；差异点：策略页导出靠前端列配置，无权限码也无接口 |\n'
        '| 越权风险 | `run` 一码两用（改配置 + 立即执行）；`workOrder` 是跨模块动作，本模块只做入口，建单权限由工单模块二次校验 |'
    ),
}

MODULES['通道抽帧策略'] = {
    'name': '通道抽帧策略',
    'spec_name': '通道抽帧策略·功能说明书.md',
    'spec': 'SPEC_HEAD',
    'base': 5,
    'sections': FRAME_SECTION,
    'head': FRAME_HEAD,
    'check': FRAME_CHECK,
    'sect8': FRAME_SECT8,
    'calibers': FRAME_CALIBERS,
    'perm': FRAME_PERM,
}

# <<<INJ:节点管理>>>
# 节点管理模块素材片段：注入到 _gen_spec.py 后由 MODULES['节点管理'] 取用
# 说明：本文件只用模块级赋值，不含函数，避免注入后作用域问题。

NODE_SECTION = '''### 5.1 节点登记与启停

#### 5.1.1 代码位置

| 层 | 位置 | 说明 |
| --- | --- | --- |
| Controller | `ruoyi-modules/ruoyi-business/src/main/java/plus/ruoyi/business/nodemanage/controller/FrameNodeController.java` | `/node/node`，17 个接口 |
| 业务逻辑 | `service/impl/FrameNodeServiceImpl.java`（41711 B，约 1000 行） | 登记、修改、启停、删除、统计、心跳、判失联、补推订阅、节点分组 |
| DAO | `dao/IFrameNodeDao.java` + `dao/impl/FrameNodeDaoImpl.java` | `buildQueryWrapper` 承载全部查询条件 |
| 实体 | `domain/FrameNode.java`（`b_frame_node`） | 36 列 |
| 入参出参 | `domain/bo/FrameNodeBo.java`、`domain/vo/FrameNodeVo.java`、`domain/vo/NodeStatVo.java` | Bo 19 字段，Vo 36 字段（含 6 个派生列） |
| Mapper | `mapper/FrameNodeMapper.java`（`extends BaseMapper<FrameNode>`） | 无自定义 SQL |
| 前端页面 | `plus-ui/src/views/business/nodemanage/node/nodeList.vue`（24731 B / 540 行） | 6 张指标卡 + 4 项查询 + 13 列表格 + 两个弹窗 |
| 前端 API | `plus-ui/src/api/business/nodemanage/node/nodeApi.ts`、`nodeTypes.ts` | 与 Controller 一一对应 |

#### 5.1.2 数据表

`b_frame_node`（节点台账，主键 雪花 ID，`is_deleted` 逻辑删除、`@TableLogic`）：

| 字段 | 说明 |
| --- | --- |
| `node_code` | 节点编码，`N` + 三位序号（如 `N001`），系统生成，登记后不可改 |
| `node_name` | 节点名称，分组内唯一，是心跳与回调认机器的依据 |
| `host_ip` / `host_port` | 执行端地址，控制面下发指令的目的地 |
| `group_id` / `group_name` | 所属节点分组（`group_name` 是登记时写入的快照） |
| `guard_policy_id` | 绑定的过载保护策略；为空表示用默认策略 |
| `subscribe_topics` | 要求节点订阅的 Topic 清单（逗号串） |
| `actual_topics` | 执行端心跳回带的实际订阅清单，用于与上列对账 |
| `consumer_group` | 消费组名 |
| `max_concurrency` | 并发上限（派任务上限，恢复期折半） |
| `metric_items` / `metric_interval` / `metric_keep_days` | 采集项（`1,2,3,4,5`）、采集间隔秒、采样保留天数 |
| `enable_status` | 启用状态：0 停用 / 1 启用 |
| `run_status` | 运行状态：1 正常 / 2 告警 / 3 熔断 / 4 失联 / 5 恢复中 |
| `running_tasks` | 当前在跑任务数（心跳回写） |
| `cpu_usage` / `mem_usage` / `disk_usage` | 最近一次采样的资源占用（百分比，BigDecimal） |
| `last_heartbeat_time` / `last_offline_time` | 最后心跳、最后判失联时间 |
| `fuse_time` / `recover_time` | 进入熔断、进入恢复期的时间 |
| `register_time` | 登记时间 |
| `cpu_cores` / `mem_total` / `disk_free` | 硬件画像：核数、内存总量（MB）、磁盘剩余（GB） |
| `agent_version` | 执行端版本 |
| `image_root_dir` / `disk_warn_percent` | 图片落盘目录、磁盘水位告警线 |
| `last_command_time` | 最后一次指令下发时间，用于防抖 |
| `remark` | 备注 |

`b_node_group`（节点分组，树形）：`id`、`parent_id`、`group_name`、`group_path`、`order_num`、`remark`、`is_deleted`。

#### 5.1.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/node/node/listTopicOptions` | 订阅 Topic 候选，取消息中枢启用中的抽帧管道 |
| GET | `/node/node/pageNodes` | 节点分页列表 |
| GET | `/node/node/getNode/{id}` | 单节点台账 |
| POST | `/node/node/addNode` | 手工登记节点 |
| PUT | `/node/node/updateNode` | 修改节点（编码与运行态不可改） |
| DELETE | `/node/node/deleteNodes/{ids}` | 批量删除，有在途任务则整批拒绝 |
| PUT | `/node/node/changeNodeStatus/{id}/{enableStatus}` | 启用 / 停用，停用前拦在途任务 |
| PUT | `/node/node/pushSubscribe/{id}` | 下发订阅清单（整体覆盖，非增量） |
| GET | `/node/node/getNodeStatistics` | 顶部 6 张指标卡 |
| POST | `/node/node/exportNodes` | 导出全量节点 |
| POST | `/node/node/heartbeat` | 执行端心跳（`@SaIgnore` + `@RateLimiter(LimitType.IP)`，已标记弃用） |
| GET | `/node/node/listNodeGroups` | 节点分组树 |
| POST | `/node/node/addNodeGroup` | 新增节点分组 |
| PUT | `/node/node/updateNodeGroup` | 修改节点分组 |
| DELETE | `/node/node/deleteNodeGroups/{ids}` | 删除节点分组，组内有节点则拒绝 |

#### 5.1.4 展示模块 ↔ 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 顶部指标卡（节点总数 / 正常 / 失联 / 告警 / 熔断 / 在跑任务） | `totalCount`、`onlineCount`、`offlineCount`、`alarmCount`、`fuseCount`、`totalRunningTasks` | `getNodeStatistics` |
| 指标卡点击 | 写入 `runStatus` 再查询（「节点总数」「在跑任务」两张卡传空，等于取消筛选） | `pageNodes` |
| 查询栏（节点名称 / 主机IP / 启用状态 / 运行状态） | `nodeName`、`hostIp`、`enableStatus`、`runStatus` | `pageNodes` |
| 表格 13 列 | 节点编码、节点名称、主机地址、采集项、过载策略、并发上限、运行任务、CPU/内存、运行状态、最后心跳、磁盘剩余、执行端版本、订阅对账 | `pageNodes` |
| 新增 / 修改弹窗 | 节点名称、主机IP、主机端口、启用状态、过载保护策略、订阅 Topic、并发上限、采集项、采集间隔、保留天数、备注 | `addNode` / `updateNode` / `listNodeGuardOptions` / `listTopicOptions` |
| 下发订阅清单弹窗 | 订阅 Topic（多选）、下发原因 | `pushSubscribe` |
| 详情入口 | 跳 `/nodemanage/nodeDetail?id=…` | 隐藏路由，见 5.2 |

#### 5.1.5 取数逻辑

1. `page(FrameNodeBo, PageQuery)` 先由 `FrameNodeDaoImpl.buildQueryWrapper` 拼条件：`like(nodeName)`、`eq(enableStatus)`、`eq(runStatus)`、`eq(groupId)`、`in(groupIds)`、`searchValue` 三字段 or（编码 / 名称 / IP），排序 `orderByAsc(nodeCode)`。
2. 分页结果逐条 `fillDerived`：`metricItemsName` 用 `NodeMetricItemEnum.labelListOf` 把 `1,2,3,4,5` 译成「CPU使用率/内存使用率/…」；`offlineSeconds = now - lastHeartbeatTime`（无心跳则为 null）；`canDisable` 由 `frameTaskDao.countUnfinishedByNode(nodeName)` 是否为零决定。
3. `getStatistics` 遍历 `frameNodeDao.list()` 全表：在线/失联**不用库里的 `run_status`**，而是用 `isOffline(node, now)` 实时判定（注释说明：定时任务判失联是分钟级的，页面数字不能跟着滞后）；告警/熔断读库；`runningTasks` 累加；平均 CPU/内存按「有值才计入分母」计算。
4. `add` 只做「已登记」语义：`runStatus` 直接置 `OFFLINE(4)`、`runningTasks=0`、`registerTime=now`，等第一次心跳才转正常；编码由 `generateNodeCode()` 自增生成（`count(*) + 1` 起，逐号探测 `getByCode` 直到空闲）。
5. `update` 用 `updateById`，**只允许改人工维护字段**；`nodeCode` 从库里还原（传进来也不采纳），`enableStatus` 空则沿用旧值，`groupName` 重新解析快照。
6. `batchDelete` / 停用前统一校验 `countUnfinishedByNode`：只要有一个节点有在途任务就整批抛错（注释说明：删到一半失败会留下「部分删掉」的台账）。
7. `changeStatus` 只写 `enable_status` 并追加一条 ENABLE / DISABLE 事件，**不清运行态**：停用只是让调度不再派新任务，心跳照常收，重新启用后延续原状态。
8. 导出用 `pageNum=1, pageSize=2147483647` 拉全量后由前端落 xlsx。

#### 5.1.6 枚举 · 字典

| 值 | 含义 | 来源 |
| --- | --- | --- |
| `node_run_status` = 1 | 正常 | 字典 `node_run_status` |
| `node_run_status` = 2 | 告警 | 同上 |
| `node_run_status` = 3 | 熔断 | 同上 |
| `node_run_status` = 4 | 失联 | 同上，表格额外显示「已失联 X 分钟」 |
| `node_run_status` = 5 | 恢复中 | 同上 |
| `sys_enable_status` = 0 / 1 | 停用 / 启用 | 字典 `sys_enable_status` |
| `metric_items` = 1 / 2 / 3 / 4 / 5 | CPU使用率 / 内存使用率 / 磁盘使用率 / 网络流量 / 运行任务数 | `NodeMetricItemEnum` |
| 前端兜底 | `NODE_RUN_STATUS_FALLBACK`、`METRIC_ITEM_FALLBACK` | `nodeTypes.ts`，字典为空时保证中文标签不丢 |

#### 5.1.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-NM-01 | 节点名称在同一分组内唯一，重名报「分组内已存在节点「X」，请换一个名称」 | `FrameNodeServiceImpl.checkNameUnique`(:841) |
| RULE-NM-02 | 节点编码系统生成（`N` + 三位序号），登记后不可修改，修改接口传进来也会被还原 | `update`(:186) 注释「编码是机器用的标识」 |
| RULE-NM-03 | 手工登记只是「已登记」，`run_status` 置 4 失联，首次心跳才转正常 | `add`(:161) |
| RULE-NM-04 | 删除与停用都拦在途任务；批量删除先整批校验再整批删 | `batchDelete`(:209-219)、`changeStatus`(:241-247) |
| RULE-NM-05 | 停用不清运行态、不追回在途任务，心跳照常接收 | `changeStatus` 注释(:226-228) |
| RULE-NM-06 | 在线与否按「最后心跳距今 > 90 秒」实时判定，不看库里的 `run_status` | `isOffline`(:788) + `NodeConstants.OFFLINE_THRESHOLD_SECONDS = 30*3` |
| RULE-NM-07 | 已停用节点一律不算失联（避免停用节点堆积红点） | `isOffline`(:789) |
| RULE-NM-08 | 下发订阅清单是**整体覆盖**，留空即停止订阅（执行端会退掉全部分区） | `nodeList.vue:176,185`、`submitSubscribe`(:506) |
| RULE-NM-09 | 订阅对账把两边逗号串归一化后比较，两边都为空也算一致 | `topicMatched`(:322) |
| RULE-NM-10 | 订阅 Topic 只能从消息中枢启用中的管道里选，不允许手填 | `listTopicOptions`、`nodeList.vue:154` tooltip |
| RULE-NM-11 | 并发上限取值 1~512，恢复期由后端折半下发 | `nodeList.vue:156`、`NodeConstants.RECOVERING_CONCURRENCY_RATIO = 2` |
| RULE-NM-12 | 采集项至少选一个，空串会被后端当作「不采集任何指标」 | `submitForm`(:448) |
| RULE-NM-13 | 节点分组同级名称唯一，删除分组时组内有节点则拒绝 | `checkGroupNameUnique`(:862)、`batchDeleteGroup`(:708) |
| RULE-NM-14 | 雪花 ID 全程按字符串传递，不得转 Number（19 位超出 JS 安全整数） | `nodeList.vue:402-404`、`nodeDetail.vue:150-157` |
| RULE-NM-15 | 资源占用 ≥80% 标橙、≥90% 标红；磁盘剩余 <30GB 标橙、<10GB 标红 | `resourceClass`(:297)、`diskClass`(:314) |

#### 5.1.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 节点 | 一个抽帧执行器进程实例 | 不是物理机；同一台机器起两个进程就是两个节点 | `FrameNode` 类注释 |
| 节点登记 | `b_frame_node` 的一次建档 | 只登记台账，不负责部署与启动执行端 | `add`(:155) |
| 心跳 | 执行端定时上报 + 回写硬件与运行列 | 已从 Kafka 改为直写库（`frame-node-heartbeat` 2026-11-25 取消） | `heartbeat`(:335) |
| 失联 | 启用状态 + 心跳静默超 90 秒 | 与「熔断」「停用」是三种不同状态，互不覆盖 | `isOffline`(:788) |
| 在途任务 | `b_frame_task` 中该节点名下未到终态的任务 | 计数按 `node_name` 匹配，不是按节点主键 | `countUnfinishedByNode(node.getNodeName())` |
| 订阅对账 | 要求订阅 vs 实际订阅的差异检测 | 只报「一致 / 待对齐」，不会自动改执行端配置 | `topicMatched`、`pushSubscribeIfNeeded` |
| 采集项 | 节点自采的性能指标集合 | 仅 CPU / 内存 / 磁盘 / 网络 / 任务数五项，不含进程级指标 | `NodeMetricItemEnum` |
| 节点分组 | 节点归属的树形分组 | 只影响列表筛选与展示，不参与调度决策 | `b_node_group` |

#### 5.1.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 台账与运行态同表分列 | 一个节点既要人维护的属性也要机器上报的属性 | `FrameNode` 单表，人工列与上报列字段分离 | 人工列只由控制面写，上报列只由心跳写 | `b_frame_node` | 心跳更新分支逐列 set，漏列会静默丢数据 |
| 编码系统生成且不可改 | 编码是心跳认机器的依据 | `generateNodeCode` + `update` 还原旧值 | 编码唯一性只靠「探测空闲号」，无唯一索引 | `FrameNodeServiceImpl`(:808) | 并发登记可能撞号（无 `uk_node_code`） |
| 在线判定实时计算 | 定时判失联是分钟级，页面不能滞后 | `isOffline` 在 `getStatistics` 与 `fillDerived` 里各算一次 | 库里 `run_status` 与页面「在线」可能不一致 | `getStatistics`(:269) | 两处口径要同步维护 |
| 停用与删除都拦在途任务 | 带着任务停用会让调度与执行端判断打架 | `countUnfinishedByNode` 前置校验 | 只拦「未到终态」，不区分任务类型 | `batchDelete`、`changeStatus` | 任务表状态卡住时会阻塞运维操作 |
| 订阅清单整体覆盖 | 增量下发会在「删了一个 Topic」时留下旧订阅 | `pushSubscribe(id, topics, reason)` | 空串是合法输入，表示停止订阅 | `FrameNodeController.pushSubscribe` | 误操作清空会导致节点停收任务 |

**模块设计八问**

1. **限界上下文**：节点台账（人维护）与节点运行态（机器上报）同属「节点管理」，但判失联与过载判定属「运行保障」子域。
2. **统一语言**：节点 / 节点分组 / 编码 / 心跳 / 失联 / 熔断 / 订阅对账 / 采集项 / 在途任务。
3. **切分依据**：按「人配什么（登记）、人看什么（详情）、人调什么（过载保护）」切三个二级模块。
4. **实体**：`FrameNode`（台账）、`NodeGroup`（分组）、`NodeMetric`（采样）、`NodeTopicSub`（订阅位点）、`NodeEvent`（事件）。
5. **聚合根**：`b_frame_node` 是台账聚合根；`b_node_metric`、`b_node_event` 是随节点产生的事实记录，不独立成聚合。
6. **依赖方向**：节点管理依赖 `framestrategy`（在途任务计数）与 `mq`（Topic 候选），反向不依赖。
7. **子域归类**：节点台账属支撑子域，过载保护属运行保障子域，性能采样属可观测子域。
8. **表意接口**：`pageNodes`、`getNodeDetail`、`changeNodeStatus`、`pushSubscribe`、`getNodeStatistics` 均以业务动作命名。

**模块边界自检**

- 是否写其它模块的表：是，`b_frame_task` 只读计数（`countUnfinishedByNode`），未写入。
- 是否读其它模块的表：是，`b_mq_pipeline`（Topic 候选，经 `INodeTopicSubService` 间接读）。
- 是否有循环依赖：`nodemanage` → `framestrategy`（只读任务计数），`framestrategy` 不反向依赖 `nodemanage`，无环。
- 对外稳定契约：`listTopicOptions`、`listNodeGuardOptions`、`getNodeStatistics`、`heartbeat`。
- 内部实现是否外泄：`FrameNodeVo` 暴露了 `canDisable`、`offlineSeconds` 等派生列，前端不得自行重算。

### 5.2 节点详情

#### 5.2.1 代码位置

| 层 | 位置 | 说明 |
| --- | --- | --- |
| Controller | `controller/FrameNodeController.java` | `getNodeDetail/{id}`、`pageNodeMetrics/{id}` |
| 业务逻辑 | `FrameNodeServiceImpl.getDetail`(:131)、`NodeMetricServiceImpl.pageMetrics`(:70) | 四块信息一次拼齐 |
| DAO | `IFrameNodeDao`、`INodeMetricDao`、`INodeTopicSubDao`、`INodeEventDao` | 各取一块 |
| 实体 | `b_frame_node`、`b_node_metric`、`b_node_topic_sub`、`b_node_event` | 四张表 |
| 入参出参 | `NodeDetailVo`、`NodeMetricVo`、`NodeTopicSubVo`、`NodeEventVo` | — |
| 前端页面 | `plus-ui/src/views/business/nodemanage/node/nodeDetail.vue`（10778 B / 217 行） | 12 项描述 + 3 个页签 |
| 前端 API | `nodeApi.ts` 的 `getNodeDetail`、`pageNodeMetrics` | — |

#### 5.2.2 数据表

`b_node_metric`（性能采样点）：`node_id`、`node_code`、`cpu_usage`、`mem_usage`、`disk_usage`、`net_in_kbps`、`net_out_kbps`、`running_tasks`、`collect_time`。

`b_node_topic_sub`（订阅位点）：`node_id`、`node_code`、`topic_name`、`consumer_group`、`partition_count`、`current_offset`、`latest_offset`、`backlog_count`、`last_consume_time`、`collect_time`。

`b_node_event`（节点事件）：`node_id`、`node_code`、`event_type`、`event_level`、`event_content`、`operator_name`、`create_time`。

#### 5.2.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/node/node/getNodeDetail/{id}` | 节点 + 订阅 + 事件 + 生效策略 + 生效并发 |
| GET | `/node/node/pageNodeMetrics/{id}` | 性能采样分页（`hours`、`pageNum`、`pageSize`） |
| GET | `/node/node/getNode/{id}` | 单节点台账（详情页头部的兜底取数） |

#### 5.2.4 展示模块 ↔ 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 头部描述 12 项 | 节点编码、主机地址、所属分组、采集项、采集间隔、并发上限、恢复中有效并发、运行任务、最后心跳、CPU/内存/磁盘、当前生效策略、策略阈值 | `getNodeDetail` |
| 页签「性能采集」 | 采集时间、CPU、内存、磁盘、网络（入/出）、运行任务 | `pageNodeMetrics` |
| 阈值着色 | `cpuWarnLine` / `cpuFuseLine` / `memWarnLine` / `memFuseLine` | `pageNodeMetrics` 自带 |
| 页签「订阅关系」 | 主题、消费组、分区数、当前位点、最新位点、积压、最近消费时间、状态 | `getNodeDetail` 的 `topics` |
| 页签「事件」 | 时间、事件内容、操作人 | `getNodeDetail` 的 `events` |

#### 5.2.5 取数逻辑

1. `getDetail` 一次拼四块：`fillDerived(getById)` → `nodeTopicSubService.listByNode` → `listEvents`（按 `createTime` 倒序）→ `nodeGuardService.resolve` + `effectiveConcurrency`。性能采样**不在详情接口里返回**，避免一次拖动整段历史指标。
2. `pageMetrics(nodeId, hours, pageQuery)`：`hours` 为空取 `DEFAULT_HOURS = 24`；`pageSize` 上限 `MAX_PAGE_SIZE = 200`（前端限 100）；按 `collectTime` 倒序。
3. 每个采样点带四条阈值线（`cpuWarnLine` / `cpuFuseLine` / `memWarnLine` / `memFuseLine`），阈值取自 `nodeGuardService.resolve(nodeId)`，页面据此着色：超过熔断线标红、超过告警线标橙。
4. `hours` 换算用 `HOUR_MILLIS` / `DAY_MILLIS`，查询窗口起点为 `now - hours * HOUR_MILLIS`。
5. 事件时间轴按 `event_level` 映射颜色：3 危险、2 警告、1 成功，其余默认。
6. 采样保留天数由节点自身 `metric_keep_days` 决定，`NodeMetricServiceImpl.cleanExpired` 按该值清理。

#### 5.2.6 枚举 · 字典

| 值 | 含义 | 来源 |
| --- | --- | --- |
| `node_topic_state` = 1 | 正常 | 字典 `node_topic_state` |
| `node_topic_state` = 2 | 积压增长 | 同上 |
| `node_topic_state` = 3 | 消费停滞 | 同上 |
| `node_topic_state` = 4 | 未订阅 | 同上 |
| `event_level` = 1 / 2 / 3 | 提示 / 警告 / 危险 | 事件表字段，前端映射时间轴颜色 |
| 采样窗口 | 近 1 / 6 / 24 / 72 小时 | `nodeDetail.vue:143-148` |

#### 5.2.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-NMD-01 | 详情页必须能回答「这台节点绑的是哪条策略」，停用策略仍显示绑定项 | `resolveDisplay`(:299) |
| RULE-NMD-02 | 策略被删除时，详情页回落到默认策略；判定链路同样回落 | `resolveDisplay` 注释 |
| RULE-NMD-03 | 性能采样必须分页，禁止一次拉全量（24 小时约 2880 行） | `pageMetrics` + `nodeDetail.vue:136-138` |
| RULE-NMD-04 | 采样点颜色由后端下发的阈值线决定，前端不硬编码 80/90 | `NodeMetricVo.cpuWarnLine` 等四列 |
| RULE-NMD-05 | 订阅位点为空时显示「还没有订阅位点数据」而不是空表 | `nodeDetail.vue:84` |
| RULE-NMD-06 | 事件页签按时间倒序，附带操作人 | `listEvents`(:743) |
| RULE-NMD-07 | 详情页节点主键保留字符串，转 Number 会精度丢失导致查不到 | `nodeDetail.vue:150-157` |

#### 5.2.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 性能采集 | OSHI 在控制面进程内自采本机指标 | 只能采到「本进程所在机器」，不是远程采集 | `NodeMetricCollector` |
| 订阅关系 | `b_node_topic_sub` 的位点快照 | 位点由执行端上报，控制面不主动查 Kafka | `NodeTopicSubServiceImpl.collect` |
| 事件时间轴 | `b_node_event` 按类型与级别记录 | 不含指令报文原文 | `NodeEventWriter` |
| 生效并发 | `max_concurrency`，恢复期折半 | 只是下发给执行端的建议值，执行端可另行收窄 | `effectiveConcurrency`(:520) |

#### 5.2.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 详情一次拼四块 | 排查一个节点要同时看台账、订阅、事件、策略 | `getDetail` 单接口 | 采样点另走分页接口 | `FrameNodeServiceImpl`(:131) | 四块查询串行，节点多时慢 |
| 阈值线随采样点下发 | 前端不该硬编码阈值 | `NodeMetricVo` 四列 | 阈值来自生效策略，随策略变更即时变化 | `pageMetrics` | 策略为空时阈值线为 null，页面不着色 |
| 采样按节点保留天数清理 | 不同机器规模不同 | `metric_keep_days` | 清理只删过期采样，不动事件与位点 | `cleanExpired` | 保留天数改小会立刻删掉历史 |
| 详情页与判定链路策略口径分离 | 判定要回落，展示要如实 | `resolve` vs `resolveDisplay` | 两个方法同源不同用途 | `NodeGuardServiceImpl` | 两个口径需同步维护 |

**模块设计八问**

1. **限界上下文**：节点详情属「可观测」上下文，只读不写台账。
2. **统一语言**：采样点 / 阈值线 / 订阅位点 / 积压 / 事件级别 / 生效并发。
3. **切分依据**：详情页是隐藏路由页，但用户会独立打开，故单列一个二级模块。
4. **实体**：`NodeMetric`、`NodeTopicSub`、`NodeEvent` 三个事实实体。
5. **聚合根**：无独立聚合根，三者都以 `node_id` 挂在节点台账上。
6. **依赖方向**：详情依赖 `nodemanage` 自身 dao + `INodeGuardService`，不外溢。
7. **子域归类**：可观测子域（只读）。
8. **表意接口**：`getNodeDetail`、`pageNodeMetrics`、`listByNode`、`listEvents`。

**模块边界自检**

- 是否写其它模块的表：否，全部只读。
- 是否读其它模块的表：读 `b_node_guard_policy`（经 `INodeGuardService.resolve`）。
- 是否有循环依赖：否。
- 对外稳定契约：`getNodeDetail` 的 `NodeDetailVo` 五字段结构。
- 内部实现是否外泄：阈值线计算逻辑收敛在 `pageMetrics`，前端不得自行推导。

### 5.3 过载保护

#### 5.3.1 代码位置

| 层 | 位置 | 说明 |
| --- | --- | --- |
| Controller | `controller/NodeGuardController.java`（6544 B） | `/node/guard`，9 个接口 |
| 业务逻辑 | `service/impl/NodeGuardServiceImpl.java`（38716 B，约 900 行） | 阈值校验、策略解析、判定、下发、指纹比对 |
| DAO | `dao/INodeGuardPolicyDao.java` + `dao/impl/NodeGuardPolicyDaoImpl.java` | `buildQueryWrapper` + `listEnabled` |
| 实体 | `domain/NodeGuardPolicy.java`（`b_node_guard_policy`） | 20 列（含 5 个遗留范围列） |
| 入参出参 | `domain/bo/NodeGuardPolicyBo.java`、`domain/vo/NodeGuardPolicyVo.java` | Bo 11 字段，Vo 15 字段（含 3 个派生列） |
| Mapper | `mapper/NodeGuardPolicyMapper.java` | 无自定义 SQL |
| 前端页面 | `plus-ui/src/views/business/nodemanage/guard/nodeGuard.vue`（10816 B / 257 行） | 2 项查询 + 8 列表格 + 阈值表单 |
| 下发通道 | `support/NodeControlClient.java`（12969 B） | H1 过载指令 + 五类配置指令 |

#### 5.3.2 数据表

`b_node_guard_policy`：

| 字段 | 说明 |
| --- | --- |
| `policy_name` | 策略名称，全表唯一 |
| `cpu_warn` / `cpu_fuse` / `cpu_recover` | CPU 告警线 / 熔断线 / 恢复线（百分比，含等于） |
| `mem_warn` / `mem_fuse` / `mem_recover` | 内存告警线 / 熔断线 / 恢复线 |
| `continuous_count` | 连续命中熔断级的轮数，达到才真正熔断 |
| `status` | 启用状态：0 停用 / 1 启用 |
| `remark` | 备注 |
| `scope_type` / `group_id` / `node_id` / `group_ids` / `node_ids` | **遗留列**：策略曾经自带生效范围，现已改为「由节点登记时选定」，这五列不再参与任何判定 |

#### 5.3.3 接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/node/guard/pageNodeGuardPolicies` | 策略分页 |
| GET | `/node/guard/getNodeGuardPolicy/{id}` | 单条策略 |
| POST | `/node/guard/addNodeGuardPolicy` | 新增策略（默认启用，不自动绑节点） |
| PUT | `/node/guard/updateNodeGuardPolicy` | 修改策略，保存即下发 |
| DELETE | `/node/guard/deleteNodeGuardPolicies/{ids}` | 批量删除，删后回落默认策略并下发 |
| PUT | `/node/guard/changeNodeGuardStatus/{id}/{status}` | 启用 / 停用，立即下发 |
| PUT | `/node/guard/triggerNodeGuardJudge` | 手动触发一轮判定 |
| GET | `/node/guard/listNodeGuardOptions` | 下拉候选（只列启用中的策略） |
| POST | `/node/guard/exportNodeGuardPolicies` | 导出策略列表 |

#### 5.3.4 展示模块 ↔ 接口对照

| 页面区域 | 字段 | 接口 |
| --- | --- | --- |
| 查询栏（策略名称 / 状态） | `policyName`、`status` | `pageNodeGuardPolicies` |
| 表格 8 列 | 策略名称、关联节点、CPU（告警/熔断/恢复）、内存（告警/熔断/恢复）、连续次数、命中节点、状态 | `pageNodeGuardPolicies` |
| 「命中节点」标红 | `hitNodeCount` + `hasFusingNode` | 同上 |
| 新增 / 修改弹窗 | 策略名称、CPU 三线、内存三线、连续次数、状态、备注 | `addNodeGuardPolicy` / `updateNodeGuardPolicy` |
| 「立即判定一次」 | 返回本轮状态变化节点数 | `triggerNodeGuardJudge` |
| 节点登记弹窗的「过载保护策略」下拉 | `id`、`policyName` | `listNodeGuardOptions` |

#### 5.3.5 取数逻辑

1. `page` 走 `NodeGuardPolicyDaoImpl.buildQueryWrapper`（`like(policyName)`、`eq(status)`、`searchValue` 组合），结果逐条 `fillDerived`。
2. `fillDerived` 派生三列：`boundNodeNames`（遍历启用节点，`guardPolicyId` 等于本策略的节点名，用「、」连接，空则「—」）、`hitNodeCount`、`hasFusingNode`（这几台里是否有处于熔断态的）。
3. `resolve(nodeId)` 是判定链路用的解析：节点绑定的策略**且处于启用** → 用它；否则回落默认策略（`DEFAULT_POLICY_ID = 1`，缺失时 `ensureDefaultPolicy` 按内置阈值补建）。
4. `resolveDisplay(nodeId)` 是详情页用的解析：绑定策略**停用但未删除**时仍显示它；只有被删除才回落默认策略（注释说明：页面要回答「绑的是哪条」，显示成默认会让用户以为自己没绑）。
5. `listOptions` 只列 `status = 1` 的策略：停用策略不参与判定，列进下拉会出现「选了策略却完全没有保护」。
6. `judge()` 遍历 `listEnabled()` 节点，逐个四种去向：心跳超时→判失联并 `continue`（不再判过载）；策略为空→打 `log.warn` 跳过（「宁可不动，也不拿一套隐藏默认值瞎熔断」）；命中熔断级→连续计数 +1，达到 `continuousCount` 才置熔断，未到则先置告警；命中告警级→清零计数并置告警；两项都回落到恢复线以下→熔断态进恢复期、恢复期或告警态回正常；落在「恢复线~告警线」之间保持现状（避免阈值附近抖动）。
7. `pushChangedPolicies()` 每轮把「指纹有变化」的节点的策略重发：指纹 = 策略 ID + 六条阈值 + 连续次数 + 生效并发，存 Redis（`node:policy:<nodeId>`，存活 1 天），一致则跳过；从未上报心跳的节点跳过。
8. 策略保存（新增除外）/ 删除 / 停用后立即 `syncPolicyToNodes(policyId)`：受影响的节点有两类——绑定这条策略的，以及停用/删除后回落默认策略的；下发失败不回滚保存。

#### 5.3.6 枚举 · 字典

| 值 | 含义 | 来源 |
| --- | --- | --- |
| `sys_enable_status` = 0 / 1 | 停用 / 启用 | 字典 `sys_enable_status` |
| 节点 `run_status` = 1 / 2 / 3 / 4 / 5 | 正常 / 告警 / 熔断 / 失联 / 恢复中 | `NodeRunStatusEnum` |
| `HIT_NONE` = 0 / `HIT_WARN` = 1 / `HIT_FUSE` = 2 | 未命中 / 告警级 / 熔断级 | `NodeConstants` |
| 事件类型 `COMMAND` / `COMMAND_FAIL` | 指令下发成功 / 失败 | `NodeEventTypeEnum` |

#### 5.3.7 业务规则

| 编号 | 规则 | 代码证据 |
| --- | --- | --- |
| RULE-NG-01 | 熔断线必须大于告警线，否则「一超过告警就立刻熔断」 | `validateThreshold`(:642) |
| RULE-NG-02 | 恢复线必须小于告警线，否则「告警永远不会解除」 | `validateThreshold`(:648) |
| RULE-NG-03 | 策略名称全表唯一，重名报「已存在同名策略「X」，请换一个名称」 | `checkNameUnique`(:661) |
| RULE-NG-04 | 熔断要连续命中达到 `continuousCount` 轮，未达轮数先给告警 | `judge`(:572-584) |
| RULE-NG-05 | 解除熔断要求 CPU 与内存**同时**低于各自恢复线 | `isRecovered`(:741) |
| RULE-NG-06 | CPU 与内存任一项越线即算命中，取更高一档 | `judgeLevel`(:719) |
| RULE-NG-07 | 拒绝阈值在「恢复线 ~ 告警线」之间时改状态，保持现状 | `judge`(:604) |
| RULE-NG-08 | 没有任何可用策略的节点跳过判定，不拿隐藏默认值熔断 | `judge`(:565-568) |
| RULE-NG-09 | 绑定的策略停用或删除时不静默降级为「无保护」，继续回落默认策略 | `resolve`(:278-284) |
| RULE-NG-10 | 判定链路回落默认策略，展示链路保留绑定项（两套口径） | `resolve` vs `resolveDisplay` |
| RULE-NG-11 | 停用态策略不出现在下拉候选里 | `listOptions`(:212) |
| RULE-NG-12 | 策略增删改停用后立即下发，不等定时轮询 | `update`(:156)、`batchDelete`(:176)、`changeStatus`(:200) |
| RULE-NG-13 | 定时补推按 Redis 指纹比对，未变化不下发 | `pushChangedPolicies`(:405)、`policyFingerprint`(:488) |
| RULE-NG-14 | 恢复期生效并发折半，至少保留 1 | `effectiveConcurrency`(:520) |
| RULE-NG-15 | H1 报文必须同时给告警线、熔断线与恢复线，否则执行端不知何时恢复 | `buildOverloadBody`(:466) |
| RULE-NG-16 | 未配置 `node.control.secret` 时跳过指令下发，只打 warn 日志 | `NodeControlClient.post`(:221) |
| RULE-NG-17 | 下发失败写 `COMMAND_FAIL` 事件并带 `lastError()`，不影响策略保存 | `pushPolicy`(:390) |
| RULE-NG-18 | 前端保存前先拦一次阈值关系，减少往返 | `nodeGuard.vue:204-211` |
| RULE-NG-19 | 新增策略默认启用，但不自动绑定任何节点 | `add`(:131) 注释 |
| RULE-NG-20 | 连续次数为空按 1 处理 | `judge`(:574) |

#### 5.3.8 业务术语别名与能力边界

| 业务术语 | 本项目实现 | 能力边界 | 代码证据 |
| --- | --- | --- | --- |
| 过载保护 | 按 CPU / 内存阈值判定并下发 H1 指令 | **不做熔断后的强制杀任务**，只控制「领取新任务」 | `isFusable`(:504) |
| 告警线 / 熔断线 / 恢复线 | 六条百分比阈值 | 只对本节点生效，不跨节点聚合 | `b_node_guard_policy` |
| 连续次数 | 命中熔断级的连续轮数 | 一轮由定时任务驱动，不是实时判定 | `addFuseCount`(:781) |
| 生效并发 | 恢复期折半后的并发上限 | 只是下发给执行端的建议值 | `effectiveConcurrency`(:520) |
| 默认策略 | `DEFAULT_POLICY_ID = 1` 的兜底策略 | 缺失时自动补建，存在隐性默认值（见第八章） | `ensureDefaultPolicy`(:340) |
| 策略指纹 | 阈值 + 并发的字符串摘要 | 只用于「是否需要重发」，不落库 | `policyFingerprint`(:488) |

#### 5.3.9 设计要点

| 设计动作 | 依据 | 接口与实现 | 数据与职责边界 | 落地位置 | 残余风险 |
| --- | --- | --- | --- | --- | --- |
| 策略不自带生效范围 | 一条策略可被多个节点选择，避免范围与节点两张表打架 | 节点表 `guard_policy_id` 承载绑定关系 | 绑定关系只在 `b_frame_node` 一侧，策略侧不存 | `b_node_guard_policy` + `b_frame_node` | 实体仍留 5 个范围列，易误读 |
| 阈值关系在服务端强校验 | 前端可绕过，页面上限也挡不住接口直调 | `validateThreshold` 四条 | 只校验大小关系，不校验取值范围 | `NodeGuardServiceImpl`(:640) | 负值、超过 100 未拦 |
| 判定与下发解耦 | 判定每 60 秒一轮，下发要按变化触发 | `judge()` 只改状态，`pushChangedPolicies()` 负责下发 | 状态落库，下发留痕在事件表 | `NodeOfflineJob` + `NodeGuardServiceImpl` | 下发失败只留事件，无告警 |
| 指纹缓存放 Redis | 全量重发会刷爆日志与网络 | `node:policy:<nodeId>` + 1 天 TTL | 缓存过期后会重发一次，属预期行为 | `pushChangedPolicies`(:405) | Redis 不可用时每轮全量下发 |
| 恢复期并发折半 | 刚解熔断按原并发领取容易被积压再压回去 | `effectiveConcurrency` | 折半值随 H1 下发 | `NodeGuardServiceImpl`(:520) | 折半只持续到状态回正常，无固定观察时长 |

**模块设计八问**

1. **限界上下文**：过载保护属「运行保障」上下文，输入是节点资源指标，输出是节点运行状态与 H1 指令。
2. **统一语言**：告警线 / 熔断线 / 恢复线 / 连续次数 / 熔断 / 恢复期 / 生效并发 / 策略指纹。
3. **切分依据**：策略由人配置，判定由定时任务执行，二者共用一张策略表但触发器不同。
4. **实体**：`NodeGuardPolicy`（策略）、`FrameNode.run_status`（状态位）。
5. **聚合根**：`b_node_guard_policy` 是策略聚合根；节点运行状态是节点聚合的一部分，不单独成聚合。
6. **依赖方向**：过载保护依赖节点台账（读 `guard_policy_id`、写 `run_status`），节点管理只在详情与下拉处依赖过载保护，双向但非循环（一个写一个读）。
7. **子域归类**：运行保障子域（核心支撑）。
8. **表意接口**：`resolve`、`resolveDisplay`、`judge`、`pushPolicy`、`pushChangedPolicies`、`effectiveConcurrency`。

**模块边界自检**

- 是否写其它模块的表：写 `b_frame_node.run_status` / `fuse_time` / `recover_time`（同一模块内，属节点台账列）。
- 是否读其它模块的表：读 `b_frame_node`（同模块）、`b_node_event` 写入（同模块）。
- 是否有循环依赖：`FrameNodeServiceImpl` 与 `NodeGuardServiceImpl` 互相注入，属同包内双向依赖，未形成跨模块环。
- 对外稳定契约：`listNodeGuardOptions`、`resolve`、`effectiveConcurrency`、H1 报文九字段。
- 内部实现是否外泄：默认策略 ID 与内置阈值常量被多个类直接引用，见第八章危险信号。

'''

NODE_HEAD = {
    'TITLE': '节点管理·功能说明书',
    'CHANGELOG': '| 2026-12-07 | 首版建立：从 `nodemanage` 包的两个 Controller、三个页面与六张表反推 | 代码盘点 |',
    'READ': (
        '- 本模块回答一个业务问题：**哪些抽帧执行器在活着、跑得怎么样、什么时候该自我保护**。\n'
        '- 三个二级模块按「人配什么 / 人看什么 / 人调什么」切开：节点登记与启停、节点详情、过载保护。\n'
        '- **节点 = 一个抽帧执行器进程实例**，不是物理机；同一台机器起两个进程就是两个节点，编码是认机器的唯一依据。\n'
        '- **注册语义已变更**：执行端启动时向 `b_frame_node` 建档一次，其余所有列此后由控制面维护；旧的 HTTP 心跳接口保留但已标记弃用。\n'
        '- 失联、熔断、停用是**三种互不覆盖的状态**：失联看心跳，熔断看资源，停用看人。\n'
        '- 本模块有三条与 1207 需求直接相关的待改点：节点登记缺过载保护策略筛选、策略停用/删除不检查是否被节点关联、内置默认阈值常量应删除。'
    ),
    'APSD': (
        '| APSD-03 | 把变化的部分隔离出去 | 换执行端地址要改几处 | 一处：节点台账 `host_ip` / `host_port`，指令下发统一走 `NodeControlClient` |\n'
        '| APSD-07 | 依赖抽象而非细节 | 控制面是否直接拼 HTTP 报文 | 否，收敛在 `NodeControlClient.post` |\n'
        '| APSD-11 | 同一概念只有一种表达 | 「节点」是否有多个叫法 | 代码 `FrameNode`、页面「节点」、事件文案「节点」，一致 |\n'
        '| APSD-19 | 让错误尽早暴露 | 下发失败时是否静默 | 部分静默：未配置 `node.control.secret` 时只打 warn 日志，页面无提示 |'
    ),
    'RF': (
        '| RF-01 | 冗余重复 | 是否有两套生效范围定义 | 是：`b_node_guard_policy` 仍留 `scope_type`/`group_id`/`node_id` 等 5 个遗留列 |\n'
        '| RF-04 | 隐藏默认值 | 是否有隐性默认 | 是：`DEFAULT_POLICY_ID = 1` + 七条内置阈值常量，缺失时自动补建 |\n'
        '| RF-06 | 耦合过紧 | 是否跨模块直连 | 是：节点管理直接读 `b_frame_task` 计数（跨模块表） |\n'
        '| RF-09 | 重复知识 | 失联是否有两份判定 | 是：页面实时 `isOffline` 与定时任务 `judgeOffline` 各算一套 |\n'
        '| RF-11 | 一致性漂移 | 菜单权限码与接口是否一致 | 否：菜单 3714/3724 用 `changeStatus`，接口用 `update` |'
    ),
    'DDD': (
        '| DDD-01 | 限界上下文 | 节点台账（人写）与节点运行态（机器写） |\n'
        '| DDD-02 | 统一语言 | 节点 / 节点分组 / 编码 / 心跳 / 失联 / 熔断 / 恢复中 / 订阅对账 / 采集项 / 在途任务 |\n'
        '| DDD-08 | 实体 | `FrameNode`、`NodeGroup`、`NodeMetric`、`NodeTopicSub`、`NodeEvent`、`NodeGuardPolicy` |\n'
        '| DDD-13 | 聚合 | 聚合根 = `b_frame_node`；策略是独立聚合根 `b_node_guard_policy` |\n'
        '| DDD-16 ~ DDD-18 | 表意接口 | `pageNodes` / `getNodeDetail` / `changeNodeStatus` / `pushSubscribe` / `judge` / `pushChangedPolicies` |\n'
        '| DDD-27 ~ DDD-29 | 防腐层 | 指令下发收敛在 `NodeControlClient`，任务计数收敛在 `IFrameTaskDao` |\n'
        '| DDD-34 / DDD-35 | 子域判定 | 支撑子域（节点台账）+ 运行保障子域（过载保护） |'
    ),
    'FLOW': (
        '```\n'
        '【执行端启动】POST /node/node/heartbeat（@SaIgnore，已弃用）→ FrameNodeServiceImpl.heartbeat\n'
        '    │  首次：按 nodeName 认领，查不到则 insert 建档并生成 node_code\n'
        '    ▼\n'
        '【控制面】节点登记与启停（nodeList.vue）→ b_frame_node（人工列）\n'
        '    │\n'
        '    ├─ 绑定过载保护策略 → guard_policy_id\n'
        '    └─ 选择订阅 Topic（候选来自 b_mq_pipeline 启用管道）\n'
        '    ▼\n'
        '【SnailJob 每分钟】nodeOfflineJob\n'
        '    ├─ judgeOffline：心跳静默 > 90 秒 → run_status = 4 失联 + 事件\n'
        '    ├─ judgeRecover：失联节点心跳回来 → run_status = 1 正常\n'
        '    ├─ syncSubscribeTopics：期望 vs 实际订阅不一致 → 补发 switchTopic\n'
        '    └─ pushChangedPolicies：策略指纹变化 → 下发 H1 过载阈值\n'
        '    ▼\n'
        '【过载判定】NodeGuardServiceImpl.judge（60 秒一轮）\n'
        '    ├─ 命中熔断级 → 连续计数 +1，达 continuousCount → run_status = 3 熔断\n'
        '    ├─ 命中告警级 → run_status = 2 告警\n'
        '    └─ 两项都回到恢复线以下 → 熔断进 5 恢复期，告警/恢复期回 1 正常\n'
        '```\n'
        '\n'
        '三条链路共享一个锚点：`b_frame_node`。控制面写人工列，执行端心跳写运行列，定时任务读运行列改状态。'
    ),
    'MODTAB': (
        '| 节点登记与启停 | 节点台账（人写） | `plus-ui/src/views/business/nodemanage/node/nodeList.vue` | `FrameNodeController`（`/node/node`） | `b_frame_node`、`b_node_group` | 采集项的英文枚举、指令报文原文 | DDD-08 |\n'
        '| 节点详情 | 可观测（只读） | `plus-ui/src/views/business/nodemanage/node/nodeDetail.vue` | `FrameNodeController`（`/node/node`） | `b_node_metric`、`b_node_topic_sub`、`b_node_event` | 指令下发历史细节 | DDD-01 |\n'
        '| 过载保护 | 运行保障 | `plus-ui/src/views/business/nodemanage/guard/nodeGuard.vue` | `NodeGuardController`（`/node/guard`） | `b_node_guard_policy` | 指纹缓存、Redis 键名 | DDD-13 |'
    ),
    'BEDIR': (
        '节点相关类集中在 `nodemanage` 包（约 55 个文件）。\n'
        '\n'
        '| 目录 | 节点相关内容 |\n'
        '| --- | --- |\n'
        '| `controller` | `FrameNodeController`（11607 B）、`NodeGuardController`（6544 B） |\n'
        '| `service` / `service.impl` | `IFrameNodeService`、`INodeGuardService`、`INodeMetricService`、`INodeTopicSubService` 及四个实现，其中 `FrameNodeServiceImpl`（41711 B）与 `NodeGuardServiceImpl`（38716 B）是本模块主逻辑 |\n'
        '| `dao` / `dao.impl` | 六个 DAO：节点、节点分组、性能采样、订阅位点、事件、过载策略 |\n'
        '| `domain` | `FrameNode`、`NodeGroup`、`NodeMetric`、`NodeTopicSub`、`NodeEvent`、`NodeGuardPolicy` |\n'
        '| `domain.bo` | `FrameNodeBo`、`NodeGuardPolicyBo`、`NodeGroupBo`、`NodeHeartbeatBo` |\n'
        '| `domain.vo` | `FrameNodeVo`、`NodeDetailVo`、`NodeStatVo`、`NodeMetricVo`、`NodeTopicSubVo`、`NodeTopicOptionVo`、`NodeEventVo`、`NodeGroupVo`、`NodeGuardPolicyVo`、`NodeHeartbeatResultVo` |\n'
        '| `enums` | 六个：运行状态、事件类型、采集项、订阅状态、策略范围、节点范围 |\n'
        '| `support` | `NodeControlClient`（指令下发）、`NodeMetricCollector`（OSHI 本机采样）、`NodeEventWriter`（事件留痕） |\n'
        '| `constant` | `NodeConstants`（心跳 30 秒、失联 90 秒、判定 60 秒、默认策略 ID 等） |\n'
        '| `job` | `NodeOfflineJob`（`@JobExecutor(name = "nodeOfflineJob")`，四步巡检） |\n'
        '\n'
        '注意：`FrameNodeServiceImpl.heartbeat` 是历史入口，代码保留并已标记弃用，新链路为执行端启动建档 + 控制面维护。'
    ),
    'FEDIR': (
        '| 目录 | 内容 |\n'
        '| --- | --- |\n'
        '| `api/business/nodemanage/node` | `nodeApi.ts`、`nodeTypes.ts`（含 `METRIC_ITEM_FALLBACK`、`NODE_RUN_STATUS_FALLBACK`） |\n'
        '| `views/business/nodemanage/node/nodeList.vue` | 24731 B / 540 行，6 张指标卡 + 4 项查询 + 13 列表格 + 登记弹窗 + 下发订阅弹窗 |\n'
        '| `views/business/nodemanage/node/nodeDetail.vue` | 10778 B / 217 行，12 项描述 + 性能采集 / 订阅关系 / 事件三页签 |\n'
        '| `views/business/nodemanage/guard/nodeGuard.vue` | 10816 B / 257 行，2 项查询 + 8 列表格 + 六阈值表单 |'
    ),
    'TERMS': (
        '| 节点 | 抽帧执行器进程实例 | 已实现 | 页面·`b_frame_node` | `FrameNode` 类注释 | 不是物理机 |\n'
        '| 节点编码 | `N` + 三位序号 | 已实现 | 页面·`node_code` | `generateNodeCode`(:808) | 系统生成，不可改 |\n'
        '| 心跳 | 执行端定时上报 | 已实现（HTTP 已弃用） | 接口·`/node/node/heartbeat` | `heartbeat`(:335) | 改为启动建档 + 控制面维护 |\n'
        '| 失联 | 启用且心跳静默 > 90 秒 | 已实现 | 页面·`run_status = 4` | `isOffline`(:788) | 与熔断、停用互斥 |\n'
        '| 熔断 | CPU 或内存连续命中熔断线 | 已实现 | 页面·`run_status = 3` | `judge`(:551) | 只停领任务，不杀任务 |\n'
        '| 恢复中 | 熔断后首次回落到恢复线以下 | 已实现 | 页面·`run_status = 5` | `judge`(:595-601) | 并发折半 |\n'
        '| 过载保护策略 | 六条阈值 + 连续次数 | 已实现 | 页面·`b_node_guard_policy` | `NodeGuardPolicy` | 由节点选定，策略不自带范围 |\n'
        '| 在途任务 | 未到终态的任务 | 已实现 | 日志·`b_frame_task` | `countUnfinishedByNode` | 按 node_name 计 |'
    ),
    'SQLLIST': (
        '- `sql/p10_batch5_nodemanage.sql`：六张表 + 字典（`node_*` 共 6 类 29 条）+ 菜单 37xx（3700 目录 / 3710 登记与启停 / 3711~3715 按钮 / 3716 隐藏详情 / 3720 过载保护 / 3721~3724 按钮）。\n'
        '- 段 9 注记：`3740 节点任务迁移` 已于 2026-11-25 整体下线（任务在 Kafka 里，不存在迁移动作），该行不再插入；已执行过本脚本的库需补删 `sys_role_menu` 与 `sys_menu` 中的 3740。\n'
        '- 段 10 上线核对：六张表存在、字典 6 类 29 条、菜单 37xx 条数、既有同 ID 菜单未被覆盖。\n'
        '- 相关文档：《数据采集面·通信点清单》《07-节点管理.md》。'
    ),
    'SUPPORT': (
        '本模块依赖三个公共支撑：\n'
        '\n'
        '| 支撑 | 用途 | 落点 |\n'
        '| --- | --- | --- |\n'
        '| `NodeControlClient` | 向执行端下发 H1 过载阈值、订阅切换、图片配置、指标配置、ping | `support/NodeControlClient.java` |\n'
        '| `NodeMetricCollector` | 用 OSHI 在控制面进程内采集本机 CPU / 内存 / 磁盘 / 网络 / 任务数 | `support/NodeMetricCollector.java` |\n'
        '| `NodeEventWriter` | 所有状态变化与指令结果写 `b_node_event`，分「系统」与「人」两类操作人 | `support/NodeEventWriter.java` |\n'
        '\n'
        '另有两个外部依赖：Redis（策略指纹缓存与任务号序列）与 SnailJob（`nodeOfflineJob` 定时触发）。'
    ),
    'AUTH': (
        '| `/node/node/**` | `@SaCheckPermission` 按动作分码 | 查询类 `node:node:query`，写类 `node:node:add` / `update` / `delete`，导出 `node:node:export` |\n'
        '| `/node/node/heartbeat` | `@SaIgnore` + `@RateLimiter(LimitType.IP)` | 执行端调用，无登录态，按 IP 限流 |\n'
        '| `/node/guard/**` | `@SaCheckPermission` 按动作分码 | 查询 `node:guard:query`，写类 `add` / `update` / `delete` |\n'
        '| 节点详情页 | `node:node:query` | 隐藏路由，权限码与列表页一致 |'
    ),
    'MENUTAB': (
        '| 节点管理（目录） | 3700 | `/nodemanage` | 目录 | `node:node:view` |\n'
        '| 节点登记与启停 | 3710 | `/nodemanage/nodeList` | `business/nodemanage/node/nodeList` | `node:node:query` |\n'
        '| 节点详情（隐藏） | 3716 | `/nodemanage/nodeDetail` | `business/nodemanage/node/nodeDetail` | `node:node:query` |\n'
        '| 过载保护 | 3720 | `/nodemanage/nodeGuard` | `business/nodemanage/guard/nodeGuard` | `node:guard:query` |\n'
        '| 节点新增 / 修改 / 删除 / 启停 / 导出 | 3711~3715 | 按钮 | — | `node:node:add` / `update` / `delete` / `changeStatus` / `export` |\n'
        '| 策略新增 / 修改 / 删除 / 启停 | 3721~3724 | 按钮 | — | `node:guard:add` / `update` / `delete` / `changeStatus` |'
    ),
}

NODE_CHECK = {
    'LAYER': 'Controller 只注入 `IFrameNodeService` / `INodeGuardService`，未注入 DAO；合格',
    'WRAPPER': '查询条件在 `FrameNodeDaoImpl.buildQueryWrapper` 与 `NodeGuardPolicyDaoImpl.buildQueryWrapper`；合格',
    'CONVERT': '实体与 Vo 之间统一 `MapstructUtils.convert()`；合格',
    'RETURN': '全部返回 `R<Vo>` 或 `R<PageResult<Vo>>`，无 `Map<String, Object>`；合格',
    'NAMING': '沿用「节点 / 分组 / 心跳 / 失联 / 熔断 / 恢复中」；菜单名「节点登记与启停」与页面首行注释一致',
    'MAGIC': '`NodeConstants` 收敛了心跳、失联、判定周期常量；但 `NodeGuardServiceImpl` 仍内置七条阈值常量（见第八章）',
    'COMMENT': '类与方法注释均写业务职责与取舍理由，无「设置值」这类空泛注释；合格',
    'BOUNDARY': '指令下发经 `NodeControlClient`、任务计数经 `IFrameTaskDao`；但直接读 `b_frame_task` 属跨模块表依赖（见第八章）',
}

NODE_SECT8 = (
    '| 1207-① 节点登记缺「过载保护策略」筛选 | `nodeList.vue:19-24` 查询栏只有节点名称 / 主机IP / 启用状态 / 运行状态四项，`queryParams`(:238-245) 无 `guardPolicyId`；`FrameNodeDaoImpl.buildQueryWrapper`(:29-47) 也无该条件 | 无法按策略筛出「哪些节点正在用这条策略」，只能一条条翻 | RF-01 | 查询栏加 `AFormSelect label="过载保护策略"`、`queryParams.guardPolicyId`、DAO 追加 `eq(FrameNode::getGuardPolicyId, bo.getGuardPolicyId())`，`resetQuery` 同步清空 |\n'
    '| 主机IP 查询条件失效 | 页面有「主机IP」输入框绑 `queryParams.hostIp`(`nodeList.vue:21`)，但 `buildQueryWrapper` 只把 `hostIp` 放进 `searchValue` 的 or 分支，**单独填主机IP 不产生任何过滤** | 运维按 IP 定位节点时会得到全量列表，误以为节点重复登记 | RF-04 | DAO 增加 `like(FrameNode::getHostIp, bo.getHostIp())`，与 `searchValue` 分支并存 |\n'
    '| 1207-② 策略停用/删除不检查是否被节点关联 | `NodeGuardServiceImpl.changeStatus`(:190-202) 只改状态后 `syncPolicyToNodes`，不查绑定；`batchDelete`(:170-178) 直接 `deleteByIds` 后同步；`checkAssignable`(:230) 全模块**无任何调用点**（仅接口声明与 javadoc 引用） | 停用/删除正在被节点使用的策略会让节点悄悄回落到默认策略，阈值与预期不符 | RF-01 | 停用前查 `b_frame_node.guard_policy_id` 计数，有绑定则拒绝并提示「该策略正被 N 个节点使用（节点名…），请先在这些节点上改绑其它策略后再停用」；删除整批拒绝；`checkAssignable` 在节点 `add`/`update` 中真正调用（行为变更已由需求提出人 2026-12-08 确认） |\n'
    '| 1207-③ 内置默认阈值常量 | `NodeGuardServiceImpl` 内置 `DEFAULT_CPU_WARN = 80`、`DEFAULT_CPU_FUSE = 90`、`DEFAULT_CPU_RECOVER = 60`、`DEFAULT_MEM_WARN = 80`、`DEFAULT_MEM_FUSE = 90`、`DEFAULT_MEM_RECOVER = 60`、`DEFAULT_CONTINUOUS_COUNT = 3`；`DEFAULT_POLICY_ID = 1` 缺失时 `ensureDefaultPolicy`(:340) 自动补建并 `log.warn` | 页面上删掉所有策略后系统仍按隐藏阈值熔断节点，运维无法感知也无法解释 | RF-04 | 删除七条常量与 `ensureDefaultPolicy`；`resolve` 找不到策略时返回 null，`judge` 已有的「跳过判定并 warn」分支自然生效；同步删除 `NodeConstants.DEFAULT_POLICY_ID` |\n'
    '| 策略实体遗留 5 个生效范围列 | `NodeGuardPolicy` 仍有 `scope_type` / `group_id` / `node_id` / `group_ids` / `node_ids`，`NodeGuardPolicyBo` 已不再接收，页面注释也写明「策略不再自带生效范围」 | 读表的人会误以为策略还能按分组/节点生效，写出错误的 SQL 或对接口径 | RF-01 | 确认无引用后从实体与建表脚本移除这 5 列，或至少在表注释中标「已废弃」 |\n'
    '| 菜单权限码与接口不一致 | 菜单 3714 用 `node:node:changeStatus`、3724 用 `node:guard:changeStatus`；但 `/changeNodeStatus` 接口注解为 `node:node:update`、`/changeNodeGuardStatus` 为 `node:guard:update`；同理 `/exportNodeGuardPolicies` 用 `node:guard:query` 而非 `guard:export` | 只被授了 `changeStatus` 的角色按钮可见、点击 403；只被授 `update` 的角色按钮不可见却能用接口改状态 | RF-11 | 三处统一：菜单 perms、Controller 注解、前端 `v-permi` 取同一码；导出接口改用 `node:guard:export` |\n'
    '| 目录菜单权限码 `node:node:view` 不存在 | 3700 目录 perms 写 `node:node:view`，代码里只有 `node:node:query` | 目录本身不校验可忽略，但权限矩阵与授权脚本按码匹配时会漏授 | RF-11 | 3700 改为 `node:node:query` 或留空 |\n'
    '| `p10` 自检口径与 3740 下线冲突 | 段 10.3 写「菜单 37 区间期望 14 条」，但 3740 已不再插入，实际为 13 条 | 照脚本核对会得出「少了 1 条」的错误结论，进而误补一条废弃菜单 | RF-11 | 自检改为 13 条并注明 3740 已下线 |\n'
    '| 未配置指令密钥时静默跳过 | `NodeControlClient.post`(:221) 在 `node.control.secret` 为空时只打 `log.warn` 并返回 false；调用方 `pushPolicy` 会写一条 `COMMAND_FAIL` 事件，但页面无任何提示 | 阈值、订阅、图片配置全部下发不出去，运维只能从日志或事件时间轴里发现 | RF-04 | 启动时校验密钥并打 ERROR 横幅，或在节点详情页顶部提示「指令通道未配置」 |\n'
    '| `isOffline` 注释与实现相反 | `isOffline`(:788) 注释写「已停用或从未心跳过的节点按在线处理」，但实现是对 `lastHeartbeatTime == null` 返回 **true**（判失联） | 新登记未启动的节点在列表里显示为失联红色，与注释、与「刚登记就是离线」的业务预期都不一致 | RF-09 | 二者取一：要么改实现为「无心跳不算失联」，要么把注释改成「未心跳视为未上线」并在页面区分「未上线」与「失联」 |\n'
    '| 直接读跨模块任务表 | `FrameNodeServiceImpl` 注入 `IFrameTaskDao`，用 `countUnfinishedByNode(nodeName)` 判断在途任务 | 任务表结构变化会直接影响节点的删除与停用判断，且按 `node_name` 而非 `node_code` 匹配，改名即失配 | RF-06 | 改由 `framestrategy` 暴露稳定的 `countUnfinished(nodeCode)` 契约，或改为按 `node_code` 匹配 |\n'
    '| 节点编码无唯一索引 | `generateNodeCode`(:808) 用 `count(*) + 1` 起逐号探测，`b_frame_node` 无 `uk_node_code`、`uk_node_name` | 并发登记（两个执行端同时首次心跳）可能生成同一编码，后续心跳认领到错误节点 | RF-04 | 加 `uk_node_code`；或改为数据库序列 / Redis 自增；`node_name` 的唯一性按业务口径决定（当前只在应用层按分组校验） |\n'
    '| 采样与位点采集依赖进程内自采 | `NodeMetricCollector.sample` 只采本机；`NodeTopicSubServiceImpl.collect` 在未启用时 `log.debug` 直接返回，`nodeDetail.vue:84` 文案仍写「等「消息中枢」落地后接入」 | 多节点部署时每台执行器的指标要各自的本机采集进程上报，控制面自采只能覆盖自己那台；订阅位点页签长期为空 | RF-06 | 明确「指标由执行端上报、控制面不再自采」，或保留自采仅用于控制面自身；位点采集接入后删掉过时文案 |'
)

NODE_CALIBERS = (
    '| RULE-NM-01 | 节点名称唯一性 | 同一分组内唯一，应用层校验 | 5.1.7 | `FrameNodeServiceImpl.checkNameUnique` | RF-11 | 登记、修改、执行端首次心跳 |\n'
    '| RULE-NM-02 | 节点编码生成 | `N` + 三位序号，探测空闲号 | 5.1.7 | `FrameNodeServiceImpl.generateNodeCode` | RF-04 | 登记、心跳建档 |\n'
    '| RULE-NM-03 | 登记即离线 | 手工登记后 `run_status = 4`，首次心跳转正常 | 5.1.7 | `FrameNodeServiceImpl.add` | DDD-02 | 登记 |\n'
    '| RULE-NM-04 | 删除/停用拦在途任务 | 有未到终态任务则整批拒绝 | 5.1.7 | `FrameNodeServiceImpl.batchDelete` / `changeStatus` | RF-06 | 删除、停用 |\n'
    '| RULE-NM-05 | 停用不清运行态 | 只改 `enable_status`，心跳照收 | 5.1.7 | `FrameNodeServiceImpl.changeStatus` | DDD-02 | 停用、启用 |\n'
    '| RULE-NM-06 | 失联判定 | 启用 + 心跳静默 > 90 秒 | 5.1.7 | `FrameNodeServiceImpl.isOffline` | RF-09 | 列表、统计、定时巡检 |\n'
    '| RULE-NM-07 | 停用节点不算失联 | 停用一律返回 false | 5.1.7 | `isOffline` 首行 | RF-09 | 统计卡 |\n'
    '| RULE-NM-08 | 订阅清单整体覆盖 | 非增量，空串表示停止订阅 | 5.1.7 | `pushSubscribe` / `nodeList.vue` | DDD-16 | 下发订阅 |\n'
    '| RULE-NM-09 | 订阅对账口径 | 两边逗号串归一化后比较 | 5.1.7 | `topicMatched` | RF-11 | 列表「订阅对账」列 |\n'
    '| RULE-NM-10 | Topic 候选来源 | 只取消息中枢启用中的抽帧管道 | 5.1.7 | `NodeTopicSubServiceImpl.listTopicOptions` | DDD-27 | 登记、下发订阅 |\n'
    '| RULE-NM-11 | 并发上限 | 1~512，恢复期折半 | 5.1.7 | `effectiveConcurrency` | DDD-08 | 登记、H1 下发 |\n'
    '| RULE-NM-12 | 采集项不能为空 | 空串等于不采集任何指标 | 5.1.7 | `nodeList.vue:448` | ALI-05 | 登记、修改 |\n'
    '| RULE-NM-13 | 节点分组 | 同级名称唯一，组内有节点不可删 | 5.1.7 | `checkGroupNameUnique` / `batchDeleteGroup` | DDD-13 | 分组维护 |\n'
    '| RULE-NM-14 | 雪花 ID 处理 | 全程字符串，禁止转 Number | 5.1.7 | `nodeList.vue:402` / `nodeDetail.vue:157` | ALI-05 | 所有节点 ID 传参 |\n'
    '| RULE-NMD-03 | 采样必须分页 | 页大小上限 200，前端 100 | 5.2.7 | `NodeMetricServiceImpl.pageMetrics` | RF-04 | 详情页性能采集 |\n'
    '| RULE-NMD-04 | 阈值线随数据下发 | 前端不硬编码 80/90 | 5.2.7 | `NodeMetricVo` 四列 | DDD-16 | 采样着色 |\n'
    '| RULE-NG-01 ~ 02 | 阈值大小关系 | 熔断 > 告警 > 恢复 | 5.3.7 | `NodeGuardServiceImpl.validateThreshold` | RF-04 | 策略新增/修改 |\n'
    '| RULE-NG-04 | 熔断需连续命中 | 达 `continuousCount` 才熔断 | 5.3.7 | `judge` | DDD-02 | 过载判定 |\n'
    '| RULE-NG-05 | 恢复需两项同时回落 | CPU 与内存都低于恢复线 | 5.3.7 | `isRecovered` | DDD-02 | 过载判定 |\n'
    '| RULE-NG-09 | 停用策略回落默认 | 不降级为无保护 | 5.3.7 | `resolve` | RF-09 | 判定链路 |\n'
    '| RULE-NG-10 | 判定与展示两套策略口径 | `resolve` vs `resolveDisplay` | 5.3.7 | `NodeGuardServiceImpl` | RF-09 | 详情页、判定 |\n'
    '| RULE-NG-13 | 指纹比对后才下发 | 未变化不重发 | 5.3.7 | `pushChangedPolicies` | ALI-11 | 定时补推 |\n'
    '| RULE-NG-14 | 恢复期并发折半 | 至少保留 1 | 5.3.7 | `effectiveConcurrency` | DDD-08 | H1 下发 |'
)

NODE_PERM = {
    'intro': '权限码分两组：`node:node:*`（节点台账与分组）与 `node:guard:*`（过载保护策略）。目录菜单 3700 的 `node:node:view` 在代码中并不存在，属历史遗留（见第八章）。',
    'tables': [
        {
            'title': '后端接口鉴权',
            'cols': ['接口', '方法', '权限码', '备注'],
            'rows': [
                ['`/node/node/listTopicOptions`', 'GET', '`node:node:query`', '订阅候选'],
                ['`/node/node/pageNodes`', 'GET', '`node:node:query`', '列表'],
                ['`/node/node/getNode/{id}`', 'GET', '`node:node:query`', '台账'],
                ['`/node/node/getNodeDetail/{id}`', 'GET', '`node:node:query`', '详情'],
                ['`/node/node/pageNodeMetrics/{id}`', 'GET', '`node:node:query`', '性能采样'],
                ['`/node/node/getNodeStatistics`', 'GET', '`node:node:query`', '指标卡'],
                ['`/node/node/addNode`', 'POST', '`node:node:add`', '登记'],
                ['`/node/node/updateNode`', 'PUT', '`node:node:update`', '修改'],
                ['`/node/node/deleteNodes/{ids}`', 'DELETE', '`node:node:delete`', '删除'],
                ['`/node/node/changeNodeStatus/{id}/{enableStatus}`', 'PUT', '`node:node:update`', '菜单 3714 用 `changeStatus`，不一致'],
                ['`/node/node/pushSubscribe/{id}`', 'PUT', '`node:node:update`', '下发订阅'],
                ['`/node/node/exportNodes`', 'POST', '`node:node:export`', '导出'],
                ['`/node/node/heartbeat`', 'POST', '`@SaIgnore` + IP 限流', '执行端调用，已弃用'],
                ['`/node/node/listNodeGroups`', 'GET', '`node:node:query`', '分组树'],
                ['`/node/node/addNodeGroup`', 'POST', '`node:node:add`', '新增分组'],
                ['`/node/node/updateNodeGroup`', 'PUT', '`node:node:update`', '修改分组'],
                ['`/node/node/deleteNodeGroups/{ids}`', 'DELETE', '`node:node:delete`', '删除分组'],
                ['`/node/guard/pageNodeGuardPolicies`', 'GET', '`node:guard:query`', '策略列表'],
                ['`/node/guard/getNodeGuardPolicy/{id}`', 'GET', '`node:guard:query`', '策略详情'],
                ['`/node/guard/addNodeGuardPolicy`', 'POST', '`node:guard:add`', '新增策略'],
                ['`/node/guard/updateNodeGuardPolicy`', 'PUT', '`node:guard:update`', '修改策略'],
                ['`/node/guard/deleteNodeGuardPolicies/{ids}`', 'DELETE', '`node:guard:delete`', '删除策略'],
                ['`/node/guard/changeNodeGuardStatus/{id}/{status}`', 'PUT', '`node:guard:update`', '菜单 3724 用 `changeStatus`，不一致'],
                ['`/node/guard/triggerNodeGuardJudge`', 'PUT', '`node:guard:update`', '手动判定'],
                ['`/node/guard/listNodeGuardOptions`', 'GET', '`node:node:query`', '节点登记页下拉复用'],
                ['`/node/guard/exportNodeGuardPolicies`', 'POST', '`node:guard:query`', '导出，未用 `export` 码'],
            ],
        },
        {
            'title': '前端按钮权限',
            'cols': ['页面', '按钮', '指令', '权限码'],
            'desc': '以下取自 `nodeList.vue`、`nodeGuard.vue` 的 `v-permi`。',
            'rows': [
                ['节点登记与启停', '新增节点', '`v-permi`', '`node:node:add`'],
                ['节点登记与启停', '导出', '`v-permi`', '`node:node:export`'],
                ['节点登记与启停', '详情', '`v-permi`', '`node:node:query`'],
                ['节点登记与启停', '修改', '`v-permi`', '`node:node:update`'],
                ['节点登记与启停', '停用 / 启用', '`v-permi`', '`node:node:changeStatus`（接口为 `update`）'],
                ['节点登记与启停', '下发订阅', '`v-permi`', '`node:node:update`'],
                ['节点登记与启停', '删除', '`v-permi`', '`node:node:delete`'],
                ['节点登记与启停', '刷新', '无', '无（仅重查列表）'],
                ['节点详情', '返回 / 刷新', '无', '无（页面级 `node:node:query`）'],
                ['过载保护', '新增策略', '`v-permi`', '`node:guard:add`'],
                ['过载保护', '立即判定一次', '无', '无（接口要求 `node:guard:update`，按钮未加指令）'],
                ['过载保护', '刷新', '无', '无'],
                ['过载保护', '修改', '`v-permi`', '`node:guard:update`'],
                ['过载保护', '停用 / 启用', '`v-permi`', '`node:guard:update`（菜单 3724 为 `changeStatus`）'],
                ['过载保护', '删除', '`v-permi`', '`node:guard:delete`'],
            ],
        },
        {
            'title': '菜单与按钮的挂载关系',
            'cols': ['菜单 ID', '菜单名', '父级', '类型', '权限码'],
            'rows': [
                ['3700', '节点管理', '根', 'M 目录', '`node:node:view`（代码无此码）'],
                ['3710', '节点登记与启停', '3700', 'C 菜单', '`node:node:query`'],
                ['3711', '节点新增', '3710', 'F 按钮', '`node:node:add`'],
                ['3712', '节点修改', '3710', 'F 按钮', '`node:node:update`'],
                ['3713', '节点删除', '3710', 'F 按钮', '`node:node:delete`'],
                ['3714', '节点启停', '3710', 'F 按钮', '`node:node:changeStatus`（接口用 `update`）'],
                ['3715', '节点导出', '3710', 'F 按钮', '`node:node:export`'],
                ['3716', '节点详情', '3700', 'C 隐藏菜单（`visible = 0`）', '`node:node:query`'],
                ['3720', '过载保护', '3700', 'C 菜单', '`node:guard:query`'],
                ['3721', '策略新增', '3720', 'F 按钮', '`node:guard:add`'],
                ['3722', '策略修改', '3720', 'F 按钮', '`node:guard:update`'],
                ['3723', '策略删除', '3720', 'F 按钮', '`node:guard:delete`'],
                ['3724', '策略启停', '3720', 'F 按钮', '`node:guard:changeStatus`（接口用 `update`）'],
                ['3740', '节点任务迁移', '3710', 'F 按钮（已下线 2026-11-25）', '`node:node:migrate`'],
            ],
        },
    ],
    'roles': (
        '| 角色 | 需要授予的码 | 说明 |\n'
        '| --- | --- | --- |\n'
        '| 运维管理员 | `node:node:query` / `add` / `update` / `delete` / `export`；`node:guard:query` / `add` / `update` / `delete` | 全量维护节点与策略 |\n'
        '| 值班运维 | `node:node:query`、`node:node:update`（含启停与下发订阅）、`node:guard:query` | 能看能停，不建不删 |\n'
        '| 只读观察 | `node:node:query`、`node:guard:query` | 只看列表与详情 |\n'
        '| 执行端（无登录态） | 无 | 心跳接口 `@SaIgnore`，按 IP 限流 |'
    ),
    'audit': (
        '| 核对项 | 结论 |\n'
        '| --- | --- |\n'
        '| Controller 注解与接口清单是否一致 | 逐条比对 26 个接口，一致 |\n'
        '| 菜单 perms 与 Controller 注解是否一致 | **两处不一致**：3714 `changeStatus` vs 接口 `update`；3724 `changeStatus` vs 接口 `update` |\n'
        '| 目录菜单码是否存在于代码 | **不存在**：3700 用 `node:node:view`，代码只有 `query` |\n'
        '| 前端 `v-permi` 与后端注解是否一致 | 新增 / 修改 / 删除 / 导出 / 下发订阅一致；启停两处不一致（见上）；「立即判定一次」按钮无指令 |\n'
        '| 导出接口是否使用 export 码 | 节点导出用 `node:node:export`，正确；策略导出用 `node:guard:query`，应为 `node:guard:export` |\n'
        '| 隐藏菜单是否可访问 | 3716 `visible = 0`，权限码与 3710 相同，可直接访问 |\n'
        '| 已下线菜单是否残留 | 3740 已不再插入；已执行过 p10 的库需手工补删 `sys_menu` 与 `sys_role_menu` 中的 3740 |'
    ),
}

MODULES['节点管理'] = {
    'name': '节点管理',
    'spec_name': '节点管理·功能说明书.md',
    'spec': 'SPEC_HEAD',
    'base': 5,
    'sections': NODE_SECTION,
    'head': NODE_HEAD,
    'check': NODE_CHECK,
    'sect8': NODE_SECT8,
    'calibers': NODE_CALIBERS,
    'perm': NODE_PERM,
}

def main():
    names = sys.argv[1:]
    total = 0
    for key, module in MODULES.items():
        if names and key not in names:
            continue
        body = render(module)
        n1 = w(os.path.join(key, '功能说明书.md'), body)
        perm = render_perm(module)
        n2 = w(os.path.join(key, '权限矩阵.md'), perm)
        total += n1 + n2
        print('%-12s 功能说明书.md %6d B / %4d 行   权限矩阵.md %5d B / %3d 行'
              % (key, n1, body.count('\n') + 1, n2, perm.count('\n') + 1))
    print('TOTAL', total, 'B')


if __name__ == '__main__':
    main()

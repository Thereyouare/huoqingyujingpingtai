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
5. 每台设备三种结局：跳过（写 `SKIPPED` 行 + 原因）、复用（写 `REUSE` 行 + 源图路径，不取流）、抽帧（解析地址固化进任务行）。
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

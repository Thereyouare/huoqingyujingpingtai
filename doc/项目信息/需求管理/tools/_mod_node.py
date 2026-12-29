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

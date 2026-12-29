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

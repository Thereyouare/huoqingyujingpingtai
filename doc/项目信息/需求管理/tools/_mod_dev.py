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

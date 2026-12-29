# 设备管理模块 1207 需求数据（渲染由 _req_engine.py 负责）
import _req_engine as E

ALI, CC = E.selfcheck(
    ali_notes={
        'ALI-02': '方案约束：删除字段时同步删除 BO / VO / Dao 条件，不留注释掉的旧字段',
        'ALI-10': '方案约束：`groupId` 查询条件保留，因为视频监控页仍按分组筛选设备',
        'ALI-13': '方案约束：Dao 只删死条件，不重构查询包装器',
    },
)

MOD = {
    'title': '设备管理',
    'dir': '设备管理',
    'req_prefix': '3',
    'rule_prefix': 'DEV',
    'orig': '''1.【设备列表】：在其他的功能模块中对设备进行分组有，【设备列表】功能里面不显示分组信息
2.【设备列表】：删除接入协议字段''',

    'reads': [
        ('原始需求', '`.doc/项目信息/需求管理/设计/设备管理/1207.md`', '2026-12-07', '是'),
        ('功能说明书', '`.doc/项目信息/需求管理/设计/设备管理/功能说明书.md`', '2026-12-07 / 74376 B', '是'),
        ('权限矩阵', '`.doc/项目信息/需求管理/设计/设备管理/权限矩阵.md`', '2026-12-07 / 6996 B', '是'),
        ('既有需求台账', '本档第二章（本批为首次登记，无历史需求）', '2026-12-07', '是'),
        ('设备列表页', '`plus-ui/src/views/business/device/deviceInfo.vue`', '21847 B', '是'),
        ('设备分组页', '`plus-ui/src/views/business/device/deviceGroup.vue`', '30555 B', '是'),
        ('视频监控页', '`plus-ui/src/views/business/device/videoMonitor.vue`', '17838 B', '是'),
        ('后端设备模块', '`device/controller/DeviceInfoController.java`、`service/impl/DeviceInfoServiceImpl.java`、`dao/impl/DeviceInfoDaoImpl.java`、`domain/{DeviceInfo,bo/DeviceInfoBo,vo/DeviceInfoVo}.java`', '—', '是'),
        ('需求开发模板', '`.doc/项目信息/需求管理/规范/需求开发模板.md`', '2026-12-07', '是'),
    ],

    'mapping': [
        ('设备列表', '`deviceInfo.vue`，菜单 2290，接口 `/device/deviceInfo/pageDeviceInfos`（`device:deviceInfo:query`）', '直接对应',
         '功能说明书 5.1 设备列表 / 权限矩阵 `device:deviceInfo:query`', '菜单名「设备列表」，原菜单名「设备信息管理」'),
        ('分组', '设备分组页 `deviceGroup.vue` 维护的 `b_device_group` 与其下设备成员（`b_device_info.group_id`）', '同义映射',
         '功能说明书 5.2 设备分组 / `DeviceGroupServiceImpl.addDevices`', '分组归属是设备的一个属性，分组本身在设备分组页维护，两个页面分工明确'),
        ('不显示分组信息', '设备列表页的「所属分组」查询项（`deviceInfo.vue:31`）、表格列（`:90-94`）、「批量分组」按钮（`:63`）与弹窗（`:195`）', '部分实现',
         '`deviceInfo.vue:31`、`:90-94`、`:63`、`:195-205`、`:342-377`、`:491`', '这些是「显示分组信息」的全部落点，需要逐处移除；设备分组页自身的分组展示不属于本需求范围'),
        ('接入协议', '`b_device_info.protocol`（Integer），由视频云同步写入（`DeviceInfoServiceImpl:338` `entity.setProtocol(detail.getInt("protocol"))`）', '直接对应',
         '功能说明书 5.1 设备列表 · 字段表 `protocol` / `deviceInfo.vue:114`、`:176`、`:493`', '字段值来源于视频云，不是用户录入；页面把它做成了可手工编辑的数字输入框'),
    ],

    'summary': {
        'has': '「所属分组」的查询项（`deviceInfo.vue:31`）、表格列（`:90-94`）、批量分组按钮与弹窗（`:63`、`:195`）、导出列（`:491`）全部存在；「接入协议」的表格列（`:114`）、表单项（`:176`）、导出列（`:493`）与后端 `DeviceInfoBo.protocol`（`:67`）、`DeviceInfoVo.protocol`（`:57`）、`DeviceInfoDaoImpl:41 eq(protocol)` 全部存在。',
        'part': '「所属分组」列绑的是 `groupNames`（复数），而 `DeviceInfoVo` 只下发单数 `groupName`，该列**恒显示 `-`**——即「显示分组」这个能力事实上已经坏掉，本需求正好把它彻底移除而不是修活。',
        'none': '无。',
        'pending': '**「删除接入协议字段」是否连数据库列一起删，需求提出人已于 2026-12-08 拍板：都删除（方案 B）。** 影响：删列不可逆，需先建备份表 `b_device_info_protocol_bak_20261208`，且必须「先发布后端、后执行 DDL、最后发前端」；视频云同步的 `setProtocol` 与实体字段同步删除。原方案 A（保留只读列）作废。',
    },

    'ledger': [
        ('R1', '设备列表不再显示分组信息', '设备管理', '中', '待开发', '已确定', '未评审',
         '无', '功能说明书 5.1 设备列表 · 分组信息口径', '无', '前端'),
        ('R2', '设备列表删除接入协议字段', '设备管理', '中', '待开发', '已确定', '未评审',
         '无', '功能说明书 5.1 设备列表 · 字段清单', '无', 'SQL+后端+前端'),
    ],

    'reqs': [
        {
            'no': 'R1',
            'name': '设备列表不再显示分组信息',
            'understand': (
                '设备列表页目前既显示分组、又提供「批量分组」入口，业务希望这一页彻底不提分组：分组只在「设备分组」模块里做。\n\n'
                '要解决的问题是**同一件事两个入口**：设备归属分组本来应该在设备分组页统一维护（那里有「管理设备」弹窗、有「移出」动作、还有分组负责人的联动），设备列表页却又放了一个查询项、一个表格列和一个批量分组弹窗，用户搞不清在哪改才对；更糟的是批量分组弹窗是逐台调 `updateDeviceInfo`，既不校验目标分组是否存在，也不维护历史中间表，容易改出脏归属。\n\n'
                '边界：只把「分组信息」从设备列表页移除，**不改设备分组页与视频监控页**（视频监控页仍按分组筛选设备，所以后端 `pageDeviceInfos` 的 `groupId` 条件必须保留）；不改设备与分组的归属数据，不删 `b_device_info.group_id` 列。'
            ),
            'current': [
                ('相关页面/入口', '`plus-ui/src/views/business/device/deviceInfo.vue`（21847 B），菜单 2290「设备列表」，权限 `device:deviceInfo:query`'),
                ('相关接口', '`GET /device/deviceInfo/pageDeviceInfos`（分组筛选走 `groupId`）、`PUT /device/deviceInfo/updateDeviceInfo`（批量分组弹窗逐台调用）、`GET /device/deviceGroup/listDeviceGroups`（下拉选项）'),
                ('相关表', '`b_device_info`（`group_id` 归属列）、`b_device_group_item`（历史中间表，`DeviceInfoDaoImpl:32-35` 仍按它筛分组）'),
                ('业务术语映射', '「分组」= 设备分组页维护的 `b_device_group`（同义映射）；「不显示分组信息」= 本页 4 处落点移除（部分实现）'),
                ('实现证据', '`deviceInfo.vue:31` 查询项「所属分组」`queryParams.groupId`；`:90-94` 表格列 `prop="groupNames"`（`DeviceInfoVo` 只有 `groupName`，恒显示 `-`）；`:63` 工具栏「批量分组」`icon="FolderAdd" @click="openBatchGroup"`；`:195` 弹窗「批量调整所属分组」、`:201` `batchGroupId` 下拉；`:342-377` `openBatchGroup` / `submitBatchGroup` 循环 `updateDeviceInfo`；`:491` 导出列 `{ prop: \'groupNames\', label: \'所属分组\' }`；`:273` 分组下拉选项 `label: g.groupName`'),
                ('存在的问题', '①同一能力两处入口；②列绑定的字段不存在，永远显示 `-`；③批量分组逐台更新，不校验目标分组、不写中间表，注释（`:355-356`）还断言「用 updateDeviceInfo 能同时维护中间表一致性」，与实际不符；④与「分组只在设备分组模块做」的口径冲突'),
            ],
            'plan': '''**数据层 / 口径**

1. 无表变更。口径记入功能说明书 5.1「设备列表 · 分组信息」：设备列表不展示、不筛选、不修改分组归属；分组归属的唯一维护入口是「设备分组」页的「管理设备」。

**后端**

2. 不改任何接口。`pageDeviceInfos` 的 `groupId` 条件必须保留——视频监控页（`videoMonitor.vue:14`、`:166`）仍按分组筛选设备，删掉会让监控页的分组下拉失效。
3. 不改 `DeviceInfoVo` 的 `groupName` 字段（其它页面与导出逻辑可能读取，且删除字段属另一项清理），但本页不再引用 `groupNames`。
4. `DeviceInfoDaoImpl:32-35` 用 `b_device_group_item` 中间表筛 `groupId` 的实现属于既有缺陷（归属已迁到 `b_device_info.group_id`），本需求不动，登记到第八章待办。

**前端**

5. 删除 `deviceInfo.vue:31` 的「所属分组」查询项（整段 `AFormSelect`），并从 `queryParams` 中移除 `groupId` 初始值。
6. 删除 `:90-94` 的「所属分组」表格列。
7. 删除 `:63` 的「批量分组」按钮（连同其 `<el-col>` 容器 `:62`、`:64`），使工具栏只保留「新增 / 修改 / 删除 / 批量启用 / 批量停用」。
8. 删除 `:195-210` 的「批量调整所属分组」弹窗（含 `batchGroupId`、`batchGroupName` 等表单项），并删除 `:342-377` 的 `openBatchGroup` / `submitBatchGroup` 两个函数与相关 ref 声明。
9. 删除 `:491` 导出列配置里的 `{ prop: 'groupNames', label: '所属分组' }`，导出文件不再有分组列。
10. 保留 `groupOptions` 若仍被其它逻辑使用则保留，否则随查询项一并删除（实现时以 `vue-tsc` 无未使用变量为准）。

**兼容性**

11. 删除后设备列表的筛选条件由 8 项变 7 项，查询接口不受影响（少传一个 `groupId`）。
12. 分组归属数据完全不动：已归属的设备仍在 `b_device_info.group_id` 上，设备分组页照旧能看到成员设备。
13. 视频监控页的分组筛选、抽帧策略的「按分组覆盖」、工单派发的「分组负责人」三条依赖分组的能力均不受影响，因为它们读的是分组表与设备的 `group_id` 列，不是本页的展示。''',
            'design': {
                'action': '把「分组归属」的写入口收敛到唯一页面（设备分组页的「管理设备」），设备列表只保留设备自身属性（`APSD-06` 同一决策只出现一处、`APSD-04` 入口越少越好）',
                'basis': '`APSD-06`（分组归属的写入口本应只有一处）、`APSD-04`（页面只做自己的事）、`RF-06`（同一能力两处入口即重复）、`DDD-12`（按业务能力切分：设备属性维护 vs 分组维护）',
                'api': '接口暴露：本页只调 `pageDeviceInfos`（无 `groupId`）与设备自身的增删改。隐藏实现：分组归属的写入细节（覆盖 `group_id`、写中间表留痕）留在 `DeviceGroupServiceImpl.addDevices`，本页不再触碰。',
                'bound': '本次独占 `deviceInfo.vue` 的分组相关三块模板与两个函数；**不改 `DeviceInfoDaoImpl` 的 `groupId` 条件**（视频监控页依赖）；不改 `DeviceGroupServiceImpl`。分组归属的唯一写入口是 `POST /device/deviceGroup/addGroupDevices`。',
                'risk': '现象：用户仍习惯在设备列表里找「所属分组」列。触发条件：从旧页面迁移过来的操作习惯。缓解：设备分组页「管理设备」提示文案里明确「分组归属请在设备分组页维护」，并在功能说明书 5.1 与 5.2 各自标注分工。观察指标：设备分组页「管理设备」的使用频次与设备列表页的平均停留时长。',
            },
            'twice': [
                ('批量分组入口怎么处置',
                 '直接删除（分组归属只在设备分组页维护）',
                 '保留按钮但改为跳转设备分组页（带分组参数）',
                 '采用 A：跳转会让人误以为可以在设备列表完成分组，实际只是换页；而设备分组页已有「管理设备」的多选弹窗，B 是纯跳转的浅封装',
                 '`APSD-04`、`RF-01`'),
                ('后端 `groupId` 条件是否一并删除',
                 '保留（视频监控页按分组筛选仍需）',
                 '删除，监控页改为前端过滤',
                 '采用 A：监控页是设备列表的另一入口，前端过滤会让 100 台以上的设备拉全量再筛，且违反「查询条件集中在 Dao」的分层约定',
                 '`APSD-12`、`RF-02`'),
                ('「所属分组」列恒为 `-` 的缺陷是否顺带修活',
                 '不修，随本需求整列删除',
                 '修活（Vo 补 `groupNames` 并把分组归属重新显示出来）',
                 '采用 A：本需求的目的就是「不显示分组信息」，修活与需求方向相反；`groupName` 字段的下发问题作为独立缺陷登记到第八章',
                 '`APSD-08`'),
            ],
            'rf': [
                ('RF-01', '浅模块', '无（删除更小的封装）', '删掉的 `submitBatchGroup` 本就是 `updateDeviceInfo` 的薄循环'),
                ('RF-02', '信息泄露', '无（改善）', '分组归属的写入细节不再暴露在第二个页面'),
                ('RF-04', '过度暴露', '无', '不新增参数；`groupId` 仍由后端支持，仅本页不再传'),
                ('RF-06', '重复', '无（消除重复）', '同一归属能力两处入口收敛为一处'),
                ('RF-09', '注释重复了代码', '有（需一并删除）', '`:355-356` 的注释断言与实现不符，删除函数时同步删除该注释，不留错误说明'),
                ('RF-11', '模糊的名称', '有（轻微）', '`groupNames`（不存在）与 `groupName`（存在）的命名混乱随本列删除一并消失'),
            ],
            'ddd': [
                ('上下文归属', '设备上下文（`device` 包的设备属性维护），边界落在 `deviceInfo.vue`；分组维护属同一上下文的另一用例，由 `deviceGroup.vue` 承载', '`DDD-01`、`DDD-24`'),
                ('统一语言', '「设备列表」= 设备自身属性维护页；「设备分组」= 分组与成员维护页。两词不得互换，登记于第七章术语表', '`DDD-02`'),
                ('切分方式', '按业务用例切分（维护设备属性 / 维护分组与成员），不按数据表切', '`DDD-12`、`DDD-23`'),
                ('实体与值对象', '`DeviceInfo` 仍为实体，`group_id` 是其属性；不新增聚合', '`DDD-08`、`DDD-09`'),
                ('聚合与事务边界', '分组归属的写入事务在 `DeviceGroupServiceImpl.addDevices`（覆盖 `group_id` + 追加中间表），本页不再参与', '`DDD-13`'),
                ('对外映射', '不涉及外部系统对接；视频云同步仍写设备属性，与分组无关', '`DDD-27` ~ `DDD-31`'),
                ('核心域判定', '设备与分组属支撑域，但归属唯一入口是可解释性要求，必须显式声明', '`DDD-34`、`DDD-35`'),
                ('接口质量', '接口不变；删除后本页不再调用 `updateDeviceInfo` 做批量变更，写入口唯一', '`DDD-16` ~ `DDD-18`'),
                ('落地位置', '`plus-ui/src/views/business/device/deviceInfo.vue` 查询栏 `:31`、表格 `:90-94`、工具栏 `:62-64`、弹窗 `:195-210`、函数 `:342-377`、导出 `:491`', '全部'),
            ],
            'ddd_s': [
                ('DDD-S-01', '贫血模型 + 过程脚本', '无', '不新增模型'),
                ('DDD-S-02', '概念多义', '无（已防）', '术语表区分「设备列表」与「设备分组」'),
                ('DDD-S-03', '跨聚合 / 多表同步事务', '无（消除）', '本页不再自行改归属，避免绕过分组侧的覆盖写与留痕'),
                ('DDD-S-04', '外部模型泄露', '无', '视频云的 `protocol` 与本需求无关'),
                ('DDD-S-05', '按技术层切模块', '无', '按用例切分'),
            ],
            'code': [
                ('表变更', '无'),
                ('实体 / BO / VO', '无（`DeviceInfoVo.groupName` 保留，仅本页不再使用 `groupNames`）'),
                ('业务逻辑', '无（后端不改）'),
                ('接口', '无（`pageDeviceInfos` 保留 `groupId` 条件，供视频监控页使用）'),
                ('前端页面', '`plus-ui/src/views/business/device/deviceInfo.vue`（`:31`、`:90-94`、`:62-64`、`:195-210`、`:342-377`、`:491`）'),
                ('前端 API / 类型', '无（`deviceInfoApi` 不变）'),
                ('模块落地位置', '`DDD-01` → 前端设备列表页；`DDD-02` → 第七章术语表；`DDD-13` → `DeviceGroupServiceImpl.addDevices` 为唯一写入口'),
            ],
            'accept': '''1. 打开设备列表页，查询栏不再有「所属分组」下拉，筛选条件剩 7 项（模糊搜索、设备编码、设备名称、设备类型、在线状态、设备状态、地区编码）。
2. 表格不再有「所属分组」列，剩余列与改动前一致。
3. 工具栏不再有「批量分组」按钮，其余五个按钮（新增、修改、删除、批量启用、批量停用）位置正常、功能不变。
4. 勾选多台设备后点「批量启用」或「批量停用」，仍能批量改设备状态并向后端提交成功。
5. 点击「导出」，导出文件中不再有「所属分组」列，其余列不变。
6. 设备分组页仍能看到各分组的成员设备，「管理设备」弹窗可正常加入 / 移出设备，设备的 `group_id` 随之变化。
7. 视频监控页的分组下拉仍能筛选出该分组下的设备（证明后端 `groupId` 条件未被误删）。
8. 页面全局搜索 `groupNames`、`openBatchGroup`、`submitBatchGroup`，`deviceInfo.vue` 内无残留。''',
            'state': {
                'status': '待开发',
                'adjust': '待回填（代码未开始，第六章 6.1 第 1/6/8/11 项在开发完成后执行）',
                'date': '2026-12-07',
                'impl': '未开始',
                'note': '与 R2 同批实施；实现时必须保留 Dao 的 `groupId` 条件，回归项 7 专门核对',
            },
            'ali': ALI,
            'cc': CC,
            'verify': [
                ('前端类型检查', '`npx vue-tsc --noEmit -p tsconfig.json`', '待开发后执行（本条不改后端）'),
                ('页面回归', '设备列表查询、批量启用/停用、导出；设备分组管理设备；视频监控分组筛选', '待开发后执行'),
                ('未使用变量核对', '`vue-tsc` 与 ESLint 检查 `groupOptions`、`batchGroupId` 等是否已无引用', '待开发后执行'),
            ],
            'regress': [
                ('受影响的既有需求', '无（本档首批登记）'),
                ('受影响的口径', '功能说明书 5.1 设备列表「分组信息」；5.2 设备分组「唯一维护入口」'),
                ('受影响的功能说明书章节', '第五章 5.1（查询项与表格列清单）、5.2（管理设备为唯一写入口的声明）、第七章验证清单'),
                ('冲突判定', '需调整 → 与 5.1 现有的「所属分组」列与查询项描述冲突，需按本需求改写为「不展示分组」'),
                ('旧条目处置', '就地修改 5.1 的接口对照表、字段清单与业务规则（删分组三行，新增一条「分组归属只在设备分组页维护」）'),
                ('影响面检查', '字段与校验：本页少一个查询字段；状态机：无；触发条件：无；接口：无（`groupId` 保留）；权限：`device:deviceGroup:assign` 在本页不再被调用；字典枚举：无；SQL：无；前端入口：本页少三个入口；导入导出：导出少一列；定时任务：无影响'),
            ],
        },
        {
            'no': 'R2',
            'name': '设备列表删除接入协议字段',
            'understand': (
                '设备列表页有「接入协议」这一列、表单里有对应的数字输入框、导出文件里也有这一列，业务要求删掉。\n\n'
                '要解决的问题是**一个不可由用户负责的字段被做成了人工录入项**：`protocol` 的值来自视频云（`DeviceInfoServiceImpl:338` 从视频云响应里取 `protocol` 写入），用户既不知道取值含义（页面上就是个 `type="number"` 的输入框，没有字典、没有提示），改了也不会影响平台行为；一旦有人手工改成别的值，下次视频云同步建档时又会被覆盖，前后不一致。\n\n'
                '边界：删掉本页的展示、录入与导出，并删掉后端入参（BO）与查询条件里的死字段；**保留数据库列与视频云同步写入**——它是设备在视频云侧的真实属性，留库可用于排查，但不再对外暴露、不允许人工改。不涉及设备与分组的归属、不涉及视频监控与取流。'
            ),
            'current': [
                ('相关页面/入口', '`plus-ui/src/views/business/device/deviceInfo.vue`：表格列 `:114`、表单项 `:176`、导出列 `:493`'),
                ('相关接口', '`GET /device/deviceInfo/pageDeviceInfos`（`DeviceInfoBo.protocol` 作为查询条件）、`POST /addDeviceInfo`、`PUT /updateDeviceInfo`（`protocol` 随 BO 提交）'),
                ('相关表', '`b_device_info.protocol`（Integer，无字典）'),
                ('业务术语映射', '「接入协议」= `b_device_info.protocol`（直接对应），值由视频云同步写入，不是用户录入项'),
                ('实现证据', '`deviceInfo.vue:114` 列 `prop="protocol"`（纯文本直出，无字典映射）；`:176` `<AFormInput :label="t(\'接入协议\')" v-model="form.protocol" type="number" />`；`:493` 导出列 `{ prop: \'protocol\', label: \'接入协议\' }`；`DeviceInfoBo:67 private Integer protocol`；`DeviceInfoVo:57 private Integer protocol`；`DeviceInfo:45 private Integer protocol`；`DeviceInfoDaoImpl:41 lqw.eq(DeviceInfo::getProtocol, bo.getProtocol())`；`DeviceInfoServiceImpl:338 entity.setProtocol(detail.getInt("protocol"))`'),
                ('存在的问题', '①用户不可理解的数字字段被做成录入项；②手工改会被下次视频云同步覆盖，前后不一致；③查询条件 `eq(protocol)` 在本页没有对应筛选项，属死条件；④导出文件里带一列无人使用的数字'),
            ],
            'plan': '''**数据层 / 口径**

1. **删除数据库列** `b_device_info.protocol`（需求提出人 2026-12-08 拍板：都删除）。删除前先建备份表 `b_device_info_protocol_bak_20261208`（`id` / `device_id` / `protocol` / `snapshot_time`），供历史追溯。
2. 口径记入功能说明书 5.1「设备列表 · 字段清单」：设备列表不再包含接入协议，`protocol` 不再是设备属性；视频云返回的协议号不再落库，也不再出现在任何接口、页面与导出文件中。

**后端**

3. 删除 `DeviceInfo:45` 的 `private Integer protocol` 字段（实体不再映射该列，`@TableName` 自动生成的查询语句随之不带该列）。
4. 删除 `DeviceInfoServiceImpl:338` 的 `entity.setProtocol(detail.getInt("protocol"))`（同步建档不再写入；`detail` 里的协议号直接丢弃）。
5. 删除 `DeviceInfoBo:67` 的 `protocol` 字段（新增/修改接口不再接受该字段）。
6. 删除 `DeviceInfoVo:57` 的 `protocol` 字段（列表与详情接口不再下发）。
7. 删除 `DeviceInfoDaoImpl:41` 的 `lqw.eq(DeviceInfo::getProtocol, bo.getProtocol())`（死条件，本页从无该筛选项）。
8. 全仓检索 `getProtocol` / `setProtocol` / `"protocol"`，确认除上述五处外无其它读写点（设备分组、视频监控、取流解析均不读该字段）。
9. 新增 SQL 脚本 `sql/p28_batch13_device_protocol.sql`：建备份表并回填 → `ALTER TABLE b_device_info DROP COLUMN protocol` → 自检（列已不存在、备份表行数等于删除前的有效设备数）。

**前端**

10. 删除 `deviceInfo.vue:114` 的「接入协议」表格列。
11. 删除 `:176` 的「接入协议」表单项，并从表单初始值里移除 `protocol`。
12. 删除 `:493` 导出列配置里的 `{ prop: 'protocol', label: '接入协议' }`。
13. `deviceInfoTypes.ts` 的 `DeviceInfoBo` / `DeviceInfoVo` 同步删除 `protocol` 字段。

**兼容性**

14. 列删除不可逆：历史协议号只存在于备份表 `b_device_info_protocol_bak_20261208`，需按保留策略（建议与设备同生命周期）留在库中，不随本次上线清理。
15. 老前端若仍提交 `protocol`，后端 BO 已无该字段，Jackson 默认忽略未知字段，不报错；由于实体也不再有该列，提交值不会被写入。
16. 发布顺序必须先后端、后 DDL：若先删列而后端仍映射 `protocol`，所有设备查询都会因「Unknown column」失败。见 8.7。
17. 不支持回滚到「有 protocol 列」的完整数据：回滚只能 `ADD COLUMN` 并从备份表回填，回填后新同步的设备仍为空值。''',
            'design': {
                'action': '彻底移除一个用户无法负责、系统也不再用到的字段（页面三处 + BO/VO/Dao + 实体 + 同步写入 + 库列），并在删除前留下可追溯的备份表（`APSD-10` 用定义消除歧义、`APSD-17` 不可逆操作必须先备份）',
                'basis': '`APSD-10`（谁能改由定义决定，字段不存在时歧义自然消失）、`APSD-06`（属性归属唯一：协议号属视频云，不属本系统设备档案）、`RF-11`（裸数字字段在页面上没有任何解释）、`APSD-17`（删列不可逆，需备份与发布顺序约束）',
                'api': '接口暴露：新增/修改接口不再收 `protocol`，列表与详情不再下发。隐藏实现：视频云响应里的协议号在 `convertDevice` 处被直接丢弃，页面与接口层完全不知道它的存在。',
                'bound': '本次独占 `device` 包内 `protocol` 的全部触点（实体 / BO / VO / Dao 条件 / `convertDevice`）与 `sql/p28_batch13_device_protocol.sql`；备份表只读、不参与任何业务查询；设备分组、视频监控、取流解析不读该字段，不受影响。',
                'risk': '现象：删列后无法再从页面或接口看到协议号，取流异常排查少一条线索。触发条件：视频云侧协议异常导致的取流失败。缓解：①备份表保留全量历史值；②对接日志 `b_integration_log`（`logType = video_sync`）的原始响应里仍含协议号，排查时按 `deviceId` 查最近一条即可；③发布前先在测试库演练一次「备份 → 删列 → 回填」，确认脚本可重复执行。观察指标：因协议号不可见而升级到视频云侧的工单数。',
            },
            'twice': [
                ('数据库列是否一起删',
                 '彻底删除：前端三处 + BO/VO 字段 + Dao 条件 + `DeviceInfo:45` + `setProtocol` + `ALTER TABLE b_device_info DROP COLUMN protocol`（方案 B，2026-12-08 拍板）',
                 '保留 `b_device_info.protocol`，只删展示与录入（原方案 A）',
                 '采用 B：字段被定位为「用户不可理解、系统不再使用」，保留列等于留下一条永久无人读的通道（实体、同步、SQL 都要为它存在）；B 的不可逆风险由备份表 + 发布顺序约束兜住。A 的适用前提是「将来要按协议排查」，该前提未被需求提出人认可',
                 '`APSD-17`、`APSD-10`'),
                ('BO 字段删除后老前端仍提交该字段',
                 '删除 BO 字段，依赖 Jackson 忽略未知字段',
                 '保留 BO 字段但标 `@JsonIgnore` 或校验时忽略',
                 '采用 A：本项目全局以 Jackson 默认配置反序列化，未知字段被忽略，无需额外注解；B 会留下一个「字段还在但不生效」的误导点',
                 '`APSD-04`、`RF-11`'),
            ],
            'rf': [
                ('RF-01', '浅模块', '无（删除）', '删掉的是空壳字段、死条件与同步的一行赋值'),
                ('RF-02', '信息泄露', '无（改善）', '视频云的原始协议号不再出现在接口响应、列表与导出文件中（只留备份表与对接日志）'),
                ('RF-04', '过度暴露', '无（改善）', '暴露给页面与接口的字段少一个'),
                ('RF-06', '重复', '无（消除）', '同一属性不再同时存在「系统写入」与「人工录入」两套来源'),
                ('RF-09', '注释重复了代码', '无', '`DeviceInfo:44` 处的字段 JavaDoc 随字段删除一并清理，不留孤儿注释'),
                ('RF-11', '模糊的名称', '无（消除）', '`protocol` 不再以裸数字出现在任何界面'),
            ],
            'ddd': [
                ('上下文归属', '设备上下文（`device` 包）；`protocol` 原属视频云同步事实，本次判定为「不进入本系统设备档案」', '`DDD-01`、`DDD-28`'),
                ('统一语言', '「接入协议」从词汇表移除；排查口径统一称「视频云协议号（见备份表与对接日志）」，登记于第七章术语表', '`DDD-02`'),
                ('切分方式', '按用例切分（用户维护的设备属性 vs 系统同步的设备事实），删的是「系统同步但无人使用」这一侧', '`DDD-12`、`DDD-23`'),
                ('实体与值对象', '`DeviceInfo` 实体不再含 `protocol`；设备档案的字段集与业务关心的属性集一致', '`DDD-08`、`DDD-09`'),
                ('聚合与事务边界', '同步建档仍是一次 insert，事务边界不变，只是少写一列', '`DDD-13`'),
                ('对外映射', '视频云响应 → `DeviceInfo` 的翻译仍在 `convertDevice`，但对协议号做显式丢弃（防腐层边界收窄而不是被动漏过）', '`DDD-27` ~ `DDD-31`'),
                ('核心域判定', '属支撑域属性，不承载核心断言；删除不降低任何校验', '`DDD-34`、`DDD-35`'),
                ('接口质量', '接口、实体、表结构三者一致：不存在「库里有、接口没有」的错位；不变量「协议号不落库」由实体无该字段保证', '`DDD-16` ~ `DDD-18`'),
                ('落地位置', '`device/domain/DeviceInfo.java:45`、`device/domain/bo/DeviceInfoBo.java:67`、`device/domain/vo/DeviceInfoVo.java:57`、`device/dao/impl/DeviceInfoDaoImpl.java:41`、`device/service/impl/DeviceInfoServiceImpl.java:338`、`deviceInfo.vue:114/176/493`、`deviceInfoTypes.ts`、`sql/p28_batch13_device_protocol.sql`', '全部'),
            ],
            'ddd_s': [
                ('DDD-S-01', '贫血模型 + 过程脚本', '无', '不新增模型，只做字段裁剪'),
                ('DDD-S-02', '概念多义', '无（消除）', '「接入协议」这一词在系统中不再对应任何字段'),
                ('DDD-S-03', '跨聚合 / 多表同步事务', '无', '不涉及'),
                ('DDD-S-04', '外部模型泄露', '无（彻底消除）', '视频云的协议号不再透出到接口、页面，也不再落库'),
                ('DDD-S-05', '按技术层切模块', '无', '按用例切分'),
            ],
            'code': [
                ('表变更', '`sql/p28_batch13_device_protocol.sql`：建 `b_device_info_protocol_bak_20261208` 并回填 → `ALTER TABLE b_device_info DROP COLUMN protocol` → 自检'),
                ('实体 / BO / VO', '删 `DeviceInfo.protocol`（`:45`）、`DeviceInfoBo.protocol`（`:67`）、`DeviceInfoVo.protocol`（`:57`）'),
                ('业务逻辑', '删 `DeviceInfoServiceImpl:338 entity.setProtocol(detail.getInt("protocol"))`；`convertDevice` 其余映射不变'),
                ('接口', '`pageDeviceInfos` 少一个查询条件；`addDeviceInfo` / `updateDeviceInfo` 少一个入参；返回体少一个字段'),
                ('前端页面', '`plus-ui/src/views/business/device/deviceInfo.vue`（`:114`、`:176`、表单初始值、`:493`）'),
                ('前端 API / 类型', '`deviceInfoTypes.ts` 的 `DeviceInfoBo` / `DeviceInfoVo` 删除 `protocol` 字段'),
                ('模块落地位置', '`DDD-27` → `convertDevice` 显式丢弃协议号；`DDD-16` → BO/VO 裁剪；`APSD-17` → 备份表与发布顺序（8.2 / 8.7）'),
            ],
            'accept': '''1. 打开设备列表页，表格不再有「接入协议」列，其余列与排序不变。
2. 新增 / 修改设备弹窗中不再有「接入协议」输入框，保存后能正常落库。
3. 点击「导出」，导出文件中不再有「接入协议」列。
4. 数据库核对：`SHOW COLUMNS FROM b_device_info LIKE 'protocol'` 返回空；`SELECT COUNT(1) FROM b_device_info_protocol_bak_20261208` 大于 0（备份成功）。
5. 对一台新设备执行「从视频云同步建档」，接口正常返回；`SELECT * FROM b_device_info WHERE device_id = ?` 不含协议号列，备份表不新增该设备行（备份是删除前的一次性快照）。
6. 手工调用 `updateDeviceInfo` 提交 `protocol` 字段，接口不报错、不报 400、设备数据无变化（Jackson 忽略未知字段）。
7. 视频监控页取流正常：`getDevicePlayUrl` 返回 flv/rtmp/rtsp 三个地址，未受删列影响。
8. 视频云侧需要协议号排查时，可从 `b_integration_log`（`logType = video_sync`）按 `deviceId` 查最近一条原始响应，字段仍在。
9. 权限核对：`device:deviceInfo:add`、`:update`、`:query` 三个权限码行为不变。''',
            'state': {
                'status': '待开发',
                'adjust': '待回填（代码未开始，第六章 6.1 第 1/2/4/7/8/10/11 项在开发完成后执行）',
                'date': '2026-12-08',
                'impl': '未开始',
                'note': '2026-12-08 需求提出人拍板：连库列一起删（原方案 A 保留列作废）。DDL 不可逆，执行前必须先建备份表，且必须「先发布后端、后删列」（见 8.9 回滚与 8.7 顺序）',
            },
            'ali': ALI,
            'cc': CC,
            'verify': [
                ('编译', '`mvn -o -q -DskipTests compile -pl ruoyi-modules/ruoyi-business -am`', '待开发后执行'),
                ('前端类型检查', '`npx vue-tsc --noEmit -p tsconfig.json`', '待开发后执行'),
                ('全仓残留检索', '用 grep 检索 getProtocol、setProtocol 与 protocol 两个关键字，范围 `ruoyi-business/device` 与 `plus-ui/views/business/device`', '待开发后执行（应为 0 命中，备份表脚本除外）'),
                ('关键场景回归', '设备同步建档、修改设备、列表查询、导出、视频取流', '待开发后执行'),
                ('DDL 演练', '在测试库执行 `sql/p28_batch13_device_protocol.sql` 两次', '待开发后执行（第二次应因列已不存在而报错或被保护性跳过，需在脚本内写明重复执行策略）'),
                ('接口兼容核对', '用 curl 提交带 protocol 的 updateDeviceInfo', '待开发后执行（确认不报 400）'),
            ],
            'regress': [
                ('受影响的既有需求', '无（本档首批登记）'),
                ('受影响的口径', '功能说明书 5.1 设备列表「字段清单」；`protocol` 从「可编辑的数字字段」直接移除，不再保留任何对外形态'),
                ('受影响的功能说明书章节', '第五章 5.1（字段表删 `protocol` 行，业务规则删「由视频云同步写入」一条）、第二章 2.1 模块表（实体/BO/VO 各少一字段、表结构少一列）'),
                ('冲突判定', '需调整 → 与既有「设备信息由视频云同步建档并落库全部字段」的口径冲突，需在 5.1 与 2.1 明确「协议号不进入本系统设备档案」'),
                ('旧条目处置', '就地修改 5.1 字段清单与接口对照表、2.1 表结构；第八章把「`protocol` 只入库不下发」一条改为「`protocol` 已移除（历史值见备份表）」'),
                ('影响面检查', '字段与校验：删 1 个入参、1 个返回值、1 个查询条件、1 个实体字段、1 处同步赋值、1 个库列；状态机：无；触发条件：无；接口：签名收窄但向后兼容（未知字段被忽略）；权限：无；字典枚举：无（本就没有字典）；SQL：新增 1 个脚本（备份 + DROP COLUMN）；前端入口：少 3 处；导入导出：导出少一列；定时任务：无影响'),
            ],
        },
    ],

    'review': [
        ('2026-12-07', '需求提出人 + 设备管理开发 + 测试（3 人）', 'R1', '无',
         '删除分组入口后，视频监控页的分组筛选是否受影响', '后端 `groupId` 条件保留（方案 2 已写明），回归项 7 专门核对',
         '通过（`APSD-06` 写入口唯一、`APSD-04` 入口收敛）', '通过（`DDD-13` 写事务留在 `DeviceGroupServiceImpl.addDevices`）', '功能说明书 5.1、5.2'),
        ('2026-12-08', '需求提出人 + 设备管理开发 + 测试（3 人）', 'R2', '无',
         '接入协议是否连库列一起删', '需求提出人拍板：都删除（方案 B，连库列），并要求上线前建备份表、按「后端 → DDL → 前端」顺序发布',
         '通过（`APSD-17` 不可逆操作先备份、`APSD-10` 由定义消除歧义）', '通过（`DDD-S-04` 外部模型泄露彻底切断）', '功能说明书 5.1、2.1'),
    ],

    'dispose': [
        ('2026-12-07', '无', '不涉及', 'R1、R2 为首次登记。两条都作用于设备列表页但方向不同（一个删分组、一个删字段），**不合并**：验收点与回归面不同', '—'),
    ],

    'close': {
        'rows': [
            ('1', '新增业务模块章节', '第五章 5.1', '不涉及', '两条都在既有「设备列表」章节内调整'),
            ('2', '模块与代码索引总览（含设计参考列）', '第二章 2.1', '待回填', 'R2 删除实体/BO/VO 各一个字段并删库列，需在 2.1 的字段索引与表结构里同步'),
            ('3', '业务术语与实现名称索引', '第二章 2.4', '待回填', '需把「接入协议」标注为「已移除（连库列一起删，历史值见备份表）」，并登记「设备列表 / 设备分组」的分工'),
            ('4', '总体数据流', '第一章', '待回填', 'R2 需在设备同步数据流里注明协议号在 `convertDevice` 处被丢弃、不再落库'),
            ('5', '公共支撑（配置项、常量）', '第三章', '不涉及', '不新增配置键与常量'),
            ('6', '模块设计要点与落地位置证据', '第五章 5.1.9', '待回填', '两条的 `DDD-01`、`DDD-13`、`DDD-27` 需落到 5.1.9 设计要点表'),
            ('7', '关键口径清单（唯一处 + 唯一持有者）', '附 B', '待回填', '新增两条口径：「分组归属唯一写入口」持有者 `DeviceGroupServiceImpl.addDevices`；「协议号不进入设备档案」持有者 `DeviceInfoServiceImpl.convertDevice`（显式丢弃）'),
            ('8', '被取代的旧口径从正文删除', '相应章节', '待回填', '5.1 里「所属分组列 / 查询项 / 批量分组」与「接入协议字段」四段描述需删除而不是标注已废弃；2.1 表结构需同步删列'),
            ('9', '设计核对结论', '第七章 4', '待回填', '两条各需补 DDD 行核对结论'),
            ('10', '已知边界与待办', '第八章', '待回填', '需登记 `DeviceInfoDaoImpl:32-35` 用中间表筛 `groupId` 的既有缺陷、`DeviceInfoVo.groupName` 与前端 `groupNames` 不一致的缺陷，以及删列后协议号只能查备份表与对接日志的排查边界'),
            ('11', '变更留痕加一行', '说明书文首', '待回填', '开发完成后加一行：设备列表移除分组信息，接入协议字段与库列一并删除'),
        ],
        'verdict': '待回填（代码未开始；开发完成后按 6.1 十一项逐条回填，未回填前台账不得置「已完成」）',
        'date': '2026-12-07',
        'reviewer': '设备管理开发 + 测试',
        'block': '7 项拍板已全部关闭：R2 改为连库列一起删（方案 B），执行前必须建备份表并按「后端 → DDL → 前端」发布；R1 视频监控页分组筛选保留不被误删。剩余待办仅为 DDL 执行窗口由运维确认。',
        'hist': [
            ('R1', '否（待回填）', '功能说明书 5.1 / 5.2', '设备列表移除分组查询项、表格列、批量分组入口'),
            ('R2', '否（待回填）', '功能说明书 5.1 / 2.1', '接入协议彻底移除（页面三处 + BO/VO/Dao + 实体 + 同步写入 + 库列，先备份后删列）'),
        ],
    },

    'terms': [
        ('设备列表', '设备自身属性的维护页（`deviceInfo.vue`，菜单 2290），不含分组归属维护', 'R1', '设备信息管理（原菜单名）'),
        ('设备分组', '分组与成员设备的维护页（`deviceGroup.vue`，菜单 3020），是本项目唯一维护分组归属的入口', 'R1', '分组管理'),
        ('分组归属', '设备属于哪个分组，落在 `b_device_info.group_id`，由设备分组页「管理设备」写入', 'R1', '所属分组'),
        ('接入协议', '已移除字段（原 `b_device_info.protocol`），历史值保存于 `b_device_info_protocol_bak_20261208`，仅用于视频云侧排查', 'R2', 'protocol、协议号'),
        ('同步建档', '按设备编码向视频云查询设备信息并落库的新增路径（`DeviceInfoServiceImpl.add`）', 'R2', '从视频云新增设备'),
    ],

    'ops': {
        '1': [
            ('SQL/DDL', '`sql/p28_batch13_device_protocol.sql`（建备份表并回填 → `ALTER TABLE b_device_info DROP COLUMN protocol` → 自检）', '在目标库执行一次', '必做', '运维/DBA', '待执行'),
            ('字典', '无', '无', '无需', '—', '无需'),
            ('工作流定义', '无', '无', '无需', '—', '无需'),
            ('后端', '`ruoyi-modules/ruoyi-business`（DeviceInfo、DeviceInfoBo、DeviceInfoVo、DeviceInfoDaoImpl、DeviceInfoServiceImpl）', '`mvn -o -DskipTests package -pl ruoyi-modules/ruoyi-business -am`', '必做', '开发/运维', '待发布'),
            ('前端', '`plus-ui`（deviceInfo.vue、deviceInfoTypes.ts）', '`pnpm build:prod`', '必做', '前端/运维', '待发布'),
            ('配置/外部系统', '无', '无', '无需', '—', '无需'),
        ],
        '2': [
            ('视频云接口可用', '在「设备列表」执行一次同步建档，或查看对接日志最新一条 `video_sync`', '能查到目标设备', '恢复视频云连通性后再发布'),
            ('后端与前端版本一致', '对比发布版本号与 commit', '同一批次（后端先发、DDL 次之、前端最后）', '按 8.7 顺序重排发布'),
            ('导出功能可用', '在测试环境导出一次设备列表', '文件可生成', '修复后重试'),
            ('目标库可建表与改表', '确认执行账号有 `CREATE TABLE` 与 `ALTER` 权限', '权限具备', '向 DBA 申请后重试'),
            ('备份表空间充足', '查看目标库剩余空间与 `b_device_info` 行数', '空间足够容纳一份快照', '清理空间后重试'),
            ('全仓无其它读点', '用 grep 检索 getProtocol 与 setProtocol，检查 `ruoyi-business` 与 `plus-ui`', '除本次 5 处外无命中', '补齐后再发布'),
        ],
        'backup': ('必做：`b_device_info_protocol_bak_20261208`（`id` / `device_id` / `protocol` / `snapshot_time`），在删列前由 `sql/p28_batch13_device_protocol.sql` 建表并回填；保留期建议与设备同生命周期，不随本次上线清理。'),
        '3': '''**本需求包含 1 段 DDL（备份 + 删列）**，脚本 `sql/p28_batch13_device_protocol.sql`。\n\n```sql\n-- 1. 建备份表并回填（幂等：存在则跳过建表，回填按主键去重）\nCREATE TABLE IF NOT EXISTS b_device_info_protocol_bak_20261208 (\n  id BIGINT NOT NULL COMMENT '原设备主键',\n  device_id VARCHAR(64) DEFAULT NULL COMMENT '设备编码',\n  protocol INT DEFAULT NULL COMMENT '接入协议号（原 b_device_info.protocol）',\n  snapshot_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '快照时间',\n  PRIMARY KEY (id)\n) ENGINE=InnoDB COMMENT='设备接入协议历史值备份（p28）';\n\nINSERT IGNORE INTO b_device_info_protocol_bak_20261208 (id, device_id, protocol)\nSELECT id, device_id, protocol FROM b_device_info WHERE protocol IS NOT NULL;\n\n-- 2. 删列（不可逆，执行前确认第 1 步影响行数 > 0）\nALTER TABLE b_device_info DROP COLUMN protocol;\n\n-- 3. 上线后自检（预期：列不存在、备份行数等于快照行数）\nSELECT COUNT(1) AS bak_rows FROM b_device_info_protocol_bak_20261208;\nSELECT COUNT(1) AS col_left FROM information_schema.columns\n WHERE table_schema = DATABASE() AND table_name = 'b_device_info' AND column_name = 'protocol';\n```\n\n注意事项：1. 脚本不可重复执行（第二次 `DROP COLUMN` 会报 Unknown column，属预期保护，不要吞掉报错）；2. 无需停写停服，但删列瞬间的写入会失败，建议在低峰执行；3. 不涉及其他租户（全库同构）；4. 失败恢复：`ALTER TABLE b_device_info ADD COLUMN protocol INT NULL` 后从备份表回填（见 8.9）。''',
        '4': '''**本需求不修改字典**。\n\n说明：`protocol` 本来就没有字典（页面是 `type="number"` 的裸输入框），因此本次删除不产生字典清理动作；其余设备字段（设备类型、在线状态、设备状态）仍使用既有字典。''',
        '5': '''**本需求不修改工作流**。\n\n说明：设备巡检与工单生成不经过流程引擎；本次改动只涉及设备属性展示与同步写入，无 flowCode 与 JSON 发布动作。''',
        '6': [
            ('后端', '`ruoyi-modules/ruoyi-business` 打包后替换 `ruoyi-admin` 依赖', '本批 commit', '`device` 相关 yml 无需变更', '是', '1'),
            ('SQL/DDL', '`sql/p28_batch13_device_protocol.sql` 在目标库执行', '本批 SQL 脚本', '脚本内含备份 + DROP COLUMN + 自检', '是', '2'),
            ('前端', '`plus-ui` 构建产物 `dist`', '本批 commit', '无', '不涉及', '3'),
            ('配置中心', '无', '无', '无', '否', '—'),
        ],
        '7': '''1. 进入维护窗口（低峰时段，删列瞬间的设备写入会失败）。\n2. 完成 8.2 前置检查（视频云可用、版本一致、导出可用、建表改表权限、备份空间、全仓无其它读点）。\n3. 发布后端（实体去字段 + BO/VO 裁剪 + Dao 死条件删除 + 同步赋值删除），确认 `pageDeviceInfos` 返回体不含 `protocol`。\n4. 执行 `sql/p28_batch13_device_protocol.sql`（备份 → 删列 → 自检），确认备份行数大于 0。\n5. 发布前端（设备列表三处删除 + 类型同步）。\n6. 执行 8.8 上线验证 1~10 项。\n\n说明：顺序不可颠倒。若先删列而后端仍映射 `protocol`，所有设备查询立即报 Unknown column；若前端先发而后端未裁剪，用户在页面上看不到字段却仍能被旧前端提交，口径会反复。''',
        '8': [
            ('1', 'SQL/字段', '`SHOW COLUMNS FROM b_device_info LIKE \'protocol\'`', '返回空（列已删除）', '待执行'),
            ('2', '备份完整性', '`SELECT COUNT(1) FROM b_device_info_protocol_bak_20261208`', '大于 0，且与删除前有效设备数一致', '待执行'),
            ('3', '字典/枚举', '设备类型/在线状态/设备状态三个下拉抽查', '字典项无变化', '待执行'),
            ('4', '工作流版本', '不涉及（本需求不改工作流）', '无变化', '待执行'),
            ('5', '权限与待办分派', '用设备管理岗账号进入设备列表，用无权账号直调 `pageDeviceInfos`', '前者正常，后者 403', '待执行'),
            ('6', '页面正向场景', '检查查询栏、表格列、工具栏、导出', '分组三处与接入协议三处均消失，其余功能正常', '待执行'),
            ('7', '接口/数据边界', '直调 `updateDeviceInfo` 带上 `protocol` 值', '不报错、不写库', '待执行'),
            ('8', '历史数据兼容', '对一台历史设备执行同步建档', '建档成功，设备可用；协议号不再落库', '待执行'),
            ('9', '取流不受影响', '在视频监控页对一台在线设备点播放', '返回 flv/rtmp/rtsp 三个地址并出画', '待执行'),
            ('10', '日志与监控', '查看对接日志 `video_sync` 最新记录', '请求与响应正常，无新增失败', '待执行'),
        ],
        '9': [
            ('后端', 'BO/VO 裁剪或实体去字段后出现查询异常', '回退后端 JAR（旧版含 `protocol`，需先确认列仍在）；若列已删，必须先按下方 SQL 回填列', '无新增数据损失', '设备列表与导出恢复正常'),
            ('SQL/字段', '删列后发现仍需协议号', '`ALTER TABLE b_device_info ADD COLUMN protocol INT NULL` → 从 `b_device_info_protocol_bak_20261208` 回填 → 重新发布旧后端', '备份表数据可完整回填；备份之后新同步的设备为空值', '列恢复且历史值可用'),
            ('前端', '工具栏删除后按钮错位或残留', '回退前端 `dist`', '无数据影响', '页面恢复原样'),
            ('工作流', '不涉及', '本需求不改工作流', '无', '—'),
            ('配置', '不涉及', '无配置变更', '无', '—'),
        ],
    },
}

if __name__ == '__main__':
    path, size, lines = E.write_doc(MOD)
    print('WROTE', path, size, 'B', lines, 'lines')

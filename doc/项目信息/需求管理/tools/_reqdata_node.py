# 节点管理模块 1207 需求数据（渲染由 _req_engine.py 负责）
import _req_engine as E

ALI, CC = E.selfcheck(
    ali_notes={
        'ALI-02': '方案约束：阈值与策略查询一律走 DAO 的 buildQueryWrapper，不在 Service 里拼条件',
        'ALI-10': '方案约束：删除内置常量后不保留任何隐藏默认值，「没有策略」等于「不判过载」并打 warn',
        'ALI-13': '方案约束：策略与节点的绑定关系只由 `b_frame_node.guard_policy_id` 表达，不在策略侧再存范围',
    },
)

MOD = {
    'title': '节点管理',
    'dir': '节点管理',
    'req_prefix': '5',
    'rule_prefix': 'NM',
    'orig': '''1.【节点登记与启停】：节点登记增加过载保护策略筛选条件
2.【过载保护】：过载保护停用时要检查是否关联服务器节点，有则提示
3.【过载保护】：启用时只通知关联节点，删除 NodeGuardServiceImpl 里的内置默认阈值常量''',

    'reads': [
        ('原始需求', '`.doc/项目信息/需求管理/设计/节点管理/1207.md`', '2026-12-07', '是'),
        ('功能说明书', '`.doc/项目信息/需求管理/设计/节点管理/功能说明书.md`', '2026-12-07 / 63102 B', '是'),
        ('权限矩阵', '`.doc/项目信息/需求管理/设计/节点管理/权限矩阵.md`', '2026-12-07 / 6576 B', '是'),
        ('既有需求台账', '本档第二章（本批为首次登记，无历史需求）', '2026-12-07', '是'),
        ('节点台账页', '`plus-ui/src/views/business/nodemanage/node/nodeList.vue`', '24731 B / 540 行', '是'),
        ('过载保护页', '`plus-ui/src/views/business/nodemanage/guard/nodeGuard.vue`', '10816 B / 257 行', '是'),
        ('策略服务', '`nodemanage/service/impl/NodeGuardServiceImpl.java`', '38716 B', '是'),
        ('节点服务与 DAO', '`FrameNodeServiceImpl.java`（41711 B）、`FrameNodeDaoImpl.buildQueryWrapper`', ':29-47', '是'),
        ('需求开发模板', '`.doc/项目信息/需求管理/规范/需求开发模板.md`', '2026-12-07', '是'),
    ],

    'mapping': [
        ('节点登记与启停', '`nodeList.vue`，菜单 3710，接口 `/node/node/pageNodes`（`node:node:query`）', '同义映射',
         '功能说明书 5.1 节点登记与启停 / 权限矩阵 `node:node:query`', '菜单 3710 的 menu_name 是「节点登记与启停」，path `nodeList`'),
        ('过载保护策略筛选', '`FrameNodeBo.guardPolicyId` 存在，但页面查询栏没有该项、DAO 无该条件', '部分实现',
         '`nodeList.vue:19-24`、`nodeList.vue:238-245`、`FrameNodeDaoImpl:29-47`', '能力缺在查询侧，不在数据侧'),
        ('过载保护', '`nodeGuard.vue`，菜单 3720，接口 `/node/guard/*`（`node:guard:query`）', '同义映射',
         '功能说明书 5.3 过载保护 / 权限矩阵 `node:guard:*`', '菜单 3720 path `nodeGuard`'),
        ('停用时的关联检查', '`checkAssignable` 存在但全模块无调用点；`changeStatus`、`batchDelete` 都不查绑定', '部分实现',
         '`NodeGuardServiceImpl:230-242`、`:190-202`、`:170-178`', '校验方法写好了却没人调'),
        ('启用时通知关联节点', '`syncPolicyToNodes(policyId)` 遍历全部启用节点，`bound` 或 `inUse`（回落默认策略）任一成立即下发', '部分实现',
         '`NodeGuardServiceImpl:441-455`', '「inUse」分支让未绑定策略的节点也收到下发'),
        ('内置默认阈值常量', '`DEFAULT_CPU_WARN 80 / CPU_FUSE 90 / CPU_RECOVER 60 / MEM_WARN 80 / MEM_FUSE 90 / MEM_RECOVER 60 / CONTINUOUS_COUNT 3` + `NodeConstants.DEFAULT_POLICY_ID = 1` + `ensureDefaultPolicy()` 自动补建', '直接对应',
         '`NodeGuardServiceImpl:340-372`、`resolveDefault:325`', '隐藏默认值，页面上看不见'),
    ],

    'summary': {
        'has': '节点台账与过载保护都已完整落地：`b_frame_node` 有 `guard_policy_id`，`b_node_guard_policy` 有六条阈值与 `continuous_count`，`NodeGuardServiceImpl.judge()` 会按告警线/熔断线/恢复线三档判定并写 `b_node_event`，`NodeControlClient.overload()` 通过 H1 报文把阈值下发到执行端，`nodeGuard.vue` 有策略台账与六阈值表单，`nodeList.vue` 在登记弹窗里能选策略、表格里能看到「过载策略」。',
        'part': '三处缺在「边界」上：①`nodeList.vue` 查询栏只有节点名称/主机IP/启用状态/运行状态四项，`queryParams` 与 `buildQueryWrapper` 都没有 `guardPolicyId`，想按策略筛节点只能逐条翻；②`NodeGuardServiceImpl.checkAssignable()` 已写好（校验策略存在且启用）但全模块没有任何调用点，`changeStatus()` 与 `batchDelete()` 既不查绑定也不拦；③`resolve()` 在节点没有绑定或绑定策略停用时回落 `DEFAULT_POLICY_ID = 1` 的兜底策略，兜底策略由七条内置常量在缺失时自动补建，`syncPolicyToNodes()` 因此会把阈值下发给「回落默认策略」的节点而不只是显式绑定该策略的节点。',
        'none': '无。',
        'pending': '**三项口径已由需求提出人 2026-12-08 拍板，无待确认项。** 删掉内置常量与兜底策略后，未绑定任何策略的节点将「不判过载」（`judge()` 走 warn 跳过分支），也就是这类节点在过载时既不会告警也不会熔断。本档按需求口径执行，并在页面上把这类节点显式标为「未绑定（无过载保护）」。需求提出人 2026-12-08 已确认：不改成「登记时必须绑定策略」、不做登记阻断；若将来要收紧，追加一条登记校验即可，不在本条范围。',
    },

    'ledger': [
        ('R1', '节点登记增加按过载保护策略筛选', '节点管理', '中', '待开发', '已确定', '未评审',
         '无', '功能说明书 5.1 查询条件 · 表格「过载策略」列口径', '无', '后端+前端'),
        ('R2', '过载保护策略停用与删除前校验节点关联', '节点管理', '高', '待开发', '已确定', '未评审',
         '无', '功能说明书 5.3 策略停用/删除前置校验 · RULE-NG-09', '无', '后端+前端'),
        ('R3', '删除内置默认阈值与兜底策略，启用只下发绑定节点', '节点管理', '高', '待开发', '已确定', '未评审',
         '无', '功能说明书 5.3 判定链路回落口径 · RULE-NG-09/10、第三章常量表', 'R2（同一策略生命周期）', '后端+前端'),
    ],

    'reqs': [
        {
            'no': 'R1',
            'name': '节点登记增加按过载保护策略筛选',
            'understand': (
                '节点台账页现在只能按「节点名称 / 主机IP / 启用状态 / 运行状态」筛，业务要能按「过载保护策略」筛——也就是回答「这条策略正被哪些节点用着」。\n\n'
                '要解决的问题是**绑定关系不可查**：策略页虽然有一列「关联节点」，但它把所有节点名字拼成一个字符串，节点一多就看不清；反过来运维想知道「这条策略停了会影响谁」，只能一个个点开节点看。\n\n'
                '边界：只在查询栏加一项并把它落到 DAO（这是本项目「查询条件只写在 `buildQueryWrapper`」的硬规矩），不改表格列定义、不改登记弹窗、不改节点与策略的绑定语义。顺带明确「未绑定策略的节点」也要能被筛出来——否则删了兜底策略（R3）以后，这批节点在台账里根本定位不到。'
            ),
            'current': [
                ('相关页面/入口', '`plus-ui/src/views/business/nodemanage/node/nodeList.vue`（24731 B / 540 行），菜单 3710'),
                ('相关接口', '`GET /node/node/pageNodes`（`node:node:query`），入参 `FrameNodeBo`（已含 `guardPolicyId` 字段）'),
                ('相关表', '`b_frame_node.guard_policy_id`（绑定的策略 id，为空表示未绑定）；相关表 `b_node_guard_policy`'),
                ('业务术语映射', '「过载保护策略筛选」= `FrameNodeBo.guardPolicyId` 落到 `buildQueryWrapper`（部分实现）'),
                ('实现证据', '`nodeList.vue:19-24` 查询栏只有节点名称 / 主机IP / 启用状态 / 运行状态四项；`nodeList.vue:238-245` `queryParams` 四个字段，无 `guardPolicyId`；`FrameNodeDaoImpl.buildQueryWrapper`（`:29-47`）只有 `like(nodeName)` / `eq(enableStatus)` / `eq(runStatus)` / `eq(groupId)` / `in(groupIds)` / `searchValue` 三字段 or，**没有 `guardPolicyId` 条件，也没有单独的主机IP 条件**；`FrameNodeBo` 有 `guardPolicyId` 但只被登记弹窗 `nodeList.vue:135-137` 使用'),
                ('存在的问题', '①绑定关系只能在详情里逐个看；②`FrameNodeBo.guardPolicyId` 是一个「只写不读」的字段，容易被误以为查询已支持；③主机IP 输入框同样失效——`hostIp` 只在 `searchValue` 的 or 分支里出现，单独填不产生过滤（与本需求同源，一并修正）；④未绑定策略的节点无法被筛出，R3 之后这批节点的可发现性为零'),
            ],
            'plan': '''**数据层 / 口径**

1. 口径：查询栏新增「过载保护策略」下拉，取值范围 = 启用中的策略 + 一个特殊项「未绑定（无过载保护）」。后者用保留值 `none` 表达（策略 id 都是雪花数字，不会与 `none` 冲突）。
2. 字典：不新增字典，选项来自 `GET /node/guard/listNodeGuardOptions`（只列启用中的策略）。
3. SQL：无。

**后端**

4. `FrameNodeDaoImpl.buildQueryWrapper` 新增三条条件：
   - `eq(FrameNode::getGuardPolicyId, bo.getGuardPolicyId())`（`guardPolicyId` 非空且不是 `none` 时）；
   - `isNull(FrameNode::getGuardPolicyId)`（`guardPolicyId` 等于 `none` 时）；
   - `like(FrameNode::getHostIp, bo.getHostIp())`（`hostIp` 非空时，与既有 `searchValue` 的 or 分支并存）。
5. `FrameNodeBo.guardPolicyId` 的类型保持 `Long`，但查询侧要接受字符串 `none`：`FrameNodeBo` 加一个 `@TableField(exist = false) private String guardPolicyFilter`？——不采用。**改用** `guardPolicyId` 保持 `Long`，另加 `@TableField(exist = false) private Boolean unboundOnly`；页面选「未绑定」时只传 `unboundOnly=true`，选具体策略时只传 `guardPolicyId`。这样 BO 不需要把数字字段塞字符串，DAO 两个分支互斥且语义明确。
6. `getStatistics()` 不变（指标卡按运行态统计，加筛选会让六张卡与口径混淆，明确不做）。

**前端**

7. `nodeList.vue` 查询栏在「运行状态」之后追加 `AFormSelect label="过载保护策略"`：`options` = `listNodeGuardOptions()` 返回的策略 + `{ label: '未绑定（无过载保护）', value: 'none' }`；`v-model="queryParams.guardPolicyId"` 为字符串（选具体策略时值是 id 字符串，提交前转成 `Long` 由后端 Jackson 处理，页面不做数字转换——雪花 id 超过 JS 安全整数，必须保持字符串）。
8. `queryParams` 增加 `guardPolicyId: ''`；`resetQuery` 把它一并清空（现有实现是显式列出字段，漏一个就会残留）。
9. 表格「过载策略」列的兜底文案改为：`row.guardPolicyName` 为空时显示红色 tag「未绑定（无保护）」，而不是空白（与 R3 的展示口径一致）。

**兼容性**

10. 不传新参数时行为与现在完全一致（全量列表）。
11. 旧前端仍按四个字段查询，不受影响。
12. 「未绑定」分支依赖 R3（删兜底策略）才有业务意义，但 R1 可独立上线：上线后先能筛出「没有任何绑定」的节点，正好用来核对 R3 的影响面。''',
            'design': {
                'action': '把绑定关系从「只能逐个点开看」变成「可筛可数」（`APSD-04` 查询能力补齐、`APSD-10` 用两个互斥参数表达两种语义）',
                'basis': '`APSD-09`（一处信息只在一个地方定义——绑定关系在 `guard_policy_id` 一列，筛选就该落同一列）、`RF-04`（`FrameNodeBo.guardPolicyId` 只写不读属未用暴露）、`ALI-02`（查询条件必须在 DAO）',
                'api': '接口暴露：`pageNodes` 增两个可选查询参数（`guardPolicyId`、`unboundOnly`）。隐藏实现：`none` 这一保留值只在页面内出现，后端只看到 `unboundOnly=true`。',
                'bound': '本次独占 `FrameNodeDaoImpl.buildQueryWrapper` 与 `nodeList.vue` 查询栏；`getStatistics` 不动；`b_frame_node` 结构不动。',
                'risk': '现象：加上 `like(hostIp)` 后，主机IP 输入框从「无效」变成「生效」，原先靠输入IP却看到全量列表的用户会突然看到空列表（因为他们习惯了模糊搜索里带 IP）。触发条件：IP 只填了一部分。缓解：`like` 而非 `eq`；tooltip 写明「支持部分匹配」；发布说明里点出「主机IP 已从模糊搜索里独立出来」。',
            },
            'twice': [
                ('「未绑定」怎么表达',
                 '`guardPolicyId` 保持 Long + 新增 `unboundOnly` 布尔，两参数互斥',
                 '`guardPolicyId` 改成字符串，用 `none` 复用同一字段',
                 '采用 A：把数字字段改字符串会让 `FrameNodeBo` 与实体类型不一致（实体是 Long），且 `none` 会扩散到后端各处判断；A 让后端只处理两个语义清晰的参数',
                 '`APSD-10`、`ALI-02`'),
                ('筛选是否影响顶部六张指标卡',
                 '不影响（指标卡仍按全量统计）',
                 '跟着查询条件一起变',
                 '采用 A：指标卡是「当前全局运行概览」，跟着筛会让人以为集群只剩几台；台账页已有表格行数可看筛选结果',
                 '`APSD-05`、`APSD-09`'),
                ('主机IP 是否一并修',
                 '一并修（增加独立 like 条件）',
                 '只做策略筛选，IP 另开需求',
                 '采用 A：同一方法、同一次改动、同一类缺陷（`buildQueryWrapper` 少条件），分两次改反而要重新回归同一批用例',
                 '`APSD-12`、`RF-06`'),
            ],
            'rf': [
                ('RF-01', '浅模块', '无', '只在既有方法内加条件'),
                ('RF-02', '信息泄露', '无', '绑定关系仍只在 DAO 与页面出现'),
                ('RF-04', '过度暴露', '无（消除）', '`guardPolicyId` 原本只写不读，现在查询也用它'),
                ('RF-06', '重复', '无（消除）', '主机IP 不再只有 or 分支一处入口'),
                ('RF-09', '注释重复了代码', '无', '不新增注释性描述'),
                ('RF-11', '模糊的名称', '无（改善）', '`unboundOnly` 表意明确，不需要注释解释'),
            ],
            'ddd': [
                ('上下文归属', '节点管理上下文，边界落在 `FrameNodeDaoImpl` 的查询构造与台账页', '`DDD-01`'),
                ('统一语言', '「未绑定」= `guard_policy_id` 为空（不是「未配置」「无策略」），登记第七章术语表', '`DDD-02`'),
                ('切分方式', '按能力切（台账页是节点上下文的表现层，查询构造属于其仓储实现）', '`DDD-12`、`DDD-23`'),
                ('实体与值对象', '`guardPolicyId` 是 `FrameNode` 的属性；「未绑定」是空值而非新状态，不建枚举', '`DDD-08`、`DDD-09`'),
                ('聚合与事务边界', '纯查询，无事务', '`DDD-13`'),
                ('对外映射', '不涉及外部系统；`FrameNodeBo` 是入参 DTO，`unboundOnly` 属查询专用字段（`@TableField(exist=false)`）', '`DDD-27` ~ `DDD-31`'),
                ('核心域判定', '节点台账属核心域（抽帧执行器的可运维性依赖它），查询能力必须完整', '`DDD-34`、`DDD-35`'),
                ('接口质量', '两个互斥参数、名称表意；不变量「两者不可同时传」由 DAO 内分支先后顺序保证（同时传时以 `unboundOnly` 优先）', '`DDD-16` ~ `DDD-18`'),
                ('落地位置', '`FrameNodeDaoImpl.buildQueryWrapper`、`domain/bo/FrameNodeBo.java`、`nodeList.vue:19-24 / :238-245 / 表格过载策略列`', '全部'),
            ],
            'ddd_s': [
                ('DDD-S-01', '贫血模型 + 过程脚本', '无', '不新增模型'),
                ('DDD-S-02', '概念多义', '无（消除）', '「未绑定」唯一化'),
                ('DDD-S-03', '跨聚合 / 多表同步事务', '无', '纯查询'),
                ('DDD-S-04', '外部模型泄露', '无', '不涉及外部对接'),
                ('DDD-S-05', '按技术层切模块', '无', '按能力切分'),
            ],
            'code': [
                ('表变更', '无'),
                ('实体 / BO / VO', '`FrameNodeBo` 新增 `@TableField(exist = false) Boolean unboundOnly`'),
                ('业务逻辑', '`FrameNodeDaoImpl.buildQueryWrapper` 增 `guardPolicyId` 等值、`unboundOnly` 空值、`hostIp` 模糊三条分支'),
                ('接口', '`pageNodes` 入参扩展（向后兼容）'),
                ('前端页面', '`nodeList.vue` 查询栏加策略下拉、`queryParams` 加字段、`resetQuery` 清空、过载策略列兜底文案'),
                ('前端 API / 类型', '`nodeTypes.ts` 的 `NodeQuery` 加 `guardPolicyId` 与 `unboundOnly`'),
                ('模块落地位置', '`DDD-12` → 表现层；`ALI-02` → DAO 构造；`DDD-16` → BO 两参数互斥'),
            ],
            'accept': '''1. 台账页查询栏出现「过载保护策略」下拉，选项包含启用中的策略与「未绑定（无过载保护）」。
2. 选中某条策略查询，结果只剩 `guard_policy_id` 等于该策略的节点，条数与策略页「关联节点」列出的节点数一致。
3. 选「未绑定（无过载保护）」查询，结果只剩没有绑定策略的节点，且这些行的「过载策略」列显示红色「未绑定（无保护）」。
4. 点击「重置」后策略筛选被清空，列表恢复全量。
5. 单独填「主机IP」部分串（如 `192.168.100`）查询，结果按 IP 过滤；与「设备名称」同时填时两个条件同时生效。
6. 不填策略筛选时，查询结果与改动前一致（无隐式过滤）。
7. 顶部六张指标卡的数字不随策略筛选变化。''',
            'state': {
                'status': '待开发',
                'adjust': '待回填（代码未开始，第六章 6.1 第 2/4/6/11 项在开发完成后执行）',
                'date': '2026-12-07',
                'impl': '未开始',
                'note': '可与 R3 并行开发；建议先上 R1 再上 R3，用「未绑定」筛选量出 R3 的影响面',
            },
            'ali': ALI,
            'cc': CC,
            'verify': [
                ('编译', '`mvn -o -q -DskipTests compile -pl ruoyi-modules/ruoyi-business -am`', '待开发后执行'),
                ('单元测试', '`mvn -o test -pl ruoyi-modules/ruoyi-business -Dtest=FrameNodeDaoImplTest`', '待开发后执行（覆盖三个分支同时传入的优先级）'),
                ('前端类型检查', '`npx vue-tsc --noEmit -p tsconfig.json`', '待开发后执行'),
                ('页面核对', '策略页「关联节点」列 vs 台账筛选结果的条数比对', '待开发后执行'),
            ],
            'regress': [
                ('受影响的既有需求', '无（本档首批登记）'),
                ('受影响的口径', '功能说明书 5.1「查询条件」与「过载策略列」的兜底文案'),
                ('受影响的功能说明书章节', '第五章 5.1（查询栏四项→五项、取数逻辑第 1 条增加三条分支）、第二章 2.1（BO 字段）'),
                ('冲突判定', '需调整 → 原文「查询栏四项」与新实现冲突，需整体改写'),
                ('旧条目处置', '5.1.4 对照表补一行「查询栏（过载保护策略）」；5.1.5 第 1 条改写为含三个新分支的完整条件列表'),
                ('影响面检查', '字段与校验：加 1 个查询字段；状态机：无；触发条件：查询条件量变化；接口：入参扩展（兼容）；权限：沿用 `node:node:query`；字典枚举：无；SQL：无；前端入口：查询栏；导入导出：`FrameNodeController.exportNodes(FrameNodeBo, PageQuery, HttpServletResponse)` 与列表共用同一个 BO，新增筛选条件自动对导出生效，导出与列表口径天然一致（8.8 验证第 5 条核对）；定时任务：无'),
            ],
        },
        {
            'no': 'R2',
            'name': '过载保护策略停用与删除前校验节点关联',
            'understand': (
                '过载保护策略停用或删除前，要先检查有没有服务器节点正在用它；有就提示并拦住。\n\n'
                '要解决的问题是**策略消失得无声无息**：现在在策略页点「停用」，`changeStatus` 只改状态然后把阈值同步下去；节点那边没有绑定校验，于是这条策略下的节点会在下一轮判定里悄悄回落到内置默认策略（`DEFAULT_POLICY_ID = 1`）——阈值从 80/90/60 变成另一套，运维完全不知道自己的设备换了保护规则。删除更直接：`batchDelete` 一行都不查就 `deleteByIds`。\n\n'
                '边界：只加「停用前」与「删除前」的关联校验与提示文案，不改策略的启停语义、不改阈值判定链路、不改兜底策略本身（兜底策略的删除是 R3 的事）。`checkAssignable()` 这个已经写好却没人调用的方法在本需求里真正接进节点登记与修改。'
            ),
            'current': [
                ('相关页面/入口', '`nodeGuard.vue`（10816 B / 257 行）策略台账的「停用/启用」与「删除」按钮；`nodeList.vue` 登记/修改弹窗的「过载保护策略」下拉'),
                ('相关接口', '`PUT /node/guard/changeNodeGuardStatus/{id}/{status}`（`node:guard:update`）、`DELETE /node/guard/deleteNodeGuardPolicies/{ids}`（`node:guard:delete`）、`GET /node/guard/listNodeGuardOptions`、`POST /node/node/addNode`、`PUT /node/node/updateNode`'),
                ('相关表', '`b_node_guard_policy.status`；`b_frame_node.guard_policy_id`（绑定关系唯一来源）'),
                ('业务术语映射', '「是否关联服务器节点」= `b_frame_node.guard_policy_id` 指向该策略的节点数（部分实现：方法存在但无调用）'),
                ('实现证据', '`NodeGuardServiceImpl.checkAssignable(Long policyId)`（`:230-242`）校验策略存在并启用，报「所选的过载保护策略不存在或已被删除」/「过载保护策略「X」已停用，请先启用再关联节点」——**全模块无任何调用点**（只有接口声明与 javadoc 引用）；`changeStatus`（`:190-202`）只校验状态取值、改状态、`syncPolicyToNodes`；`batchDelete`（`:170-178`）校验非空后直接 `deleteByIds` 再同步；`fillDerived`（`:685`）里 `boundNodeNames` 已经统计了绑定节点名，页面表格因此**能看到**「关联节点」却拦不住操作'),
                ('存在的问题', '①停用正在使用的策略会让节点回落到默认阈值，且无任何提示；②删除同理，删除后 `resolve` 直接回落默认；③`checkAssignable` 是死代码，节点登记时可以选一条已停用的策略（下拉只列启用的，但直调接口可以传）；④页面已有 `boundNodeNames` 数据，却只用于展示，没有用于拦截'),
            ],
            'plan': '''**数据层 / 口径**

1. 口径：**停用**与**删除**是两种不同的阻断——停用要求「仍有节点绑定则拒绝，需先改绑」；删除要求「仍有节点绑定则拒绝，需先改绑或删除节点」。两者都给出具体节点名，最多列 5 个，超出用「等 N 个节点」。
2. SQL：无。

**后端**

3. `INodeGuardService` 新增 `int countBoundNodes(Long policyId)` 与 `List<String> listBoundNodeNames(Long policyId, int limit)`；DAO 用 `frameNodeDao.count(PlusLambdaQuery.of().eq(FrameNode::getGuardPolicyId, policyId))`（**注意**：`PlusLambdaQuery.of()` 后必须逐条 `lqw.eq(...)`，不能链式）。
4. `changeStatus(id, status)`（`:190`）在 `status = 0` 时先查绑定：`count > 0` → 抛 `ServiceException.of("策略「" + 名 + "」正被 " + count + " 个节点使用（" + names + "），请先在这些节点上改绑其它策略后再停用")`；`status = 1` 不校验绑定（启用不影响任何节点）。
5. `batchDelete(ids)`（`:170`）逐个策略查绑定，命中即整批拒绝并列出「策略「A」（3 个节点）、策略「B」（1 个节点）」，**不做部分删除**（部分成功会让台账与提示都对不上）。
6. `FrameNodeServiceImpl.add`（:155）与 `update`（:181）在 `guardPolicyId` 非空时调用 `nodeGuardService.checkAssignable(guardPolicyId)`，把这条死代码接活；报错文案沿用原文案。
7. 停用/删除被拒绝时都写一条 `b_node_event`（`COMMAND_FAIL` 不合适，用 `WARN`）？——**不写**：这是校验拒绝，不是下发失败，写事件会污染下发记录。改为 `log.warn("策略停用被拒：policyId={} 仍绑定 {} 个节点", ...)`。

**前端**

8. `nodeGuard.vue` 的停用/删除操作前先做一次前端预检（用行内已有的 `boundNodeNames`）：`boundNodeNames` 非「—」时直接弹确认框「该策略正被 N 个节点使用：…，停用后这些节点将没有过载保护。是否继续？」——**但后端才是真闸门**：前端预检只用于减少往返，不替代后端拦截（两者不一致时以后端为准）。
9. 由于后端会拒绝，前端把 `ApiError` 的 message 直接展示（现有 `handleStatusChange` 已有失败提示路径），并保持列表刷新。

**兼容性**

10. 原本「策略下有节点也可以停用」的行为被收紧，属**行为变更**：需要在上线说明里写明，并给出迁移路径（先改绑再停用）。
11. 未被任何节点绑定的策略，停用/删除行为不变。
12. `checkAssignable` 接活后，节点登记选已停用策略会被拒绝——与下拉只列启用项一致，不构成新限制。''',
            'design': {
                'action': '把「策略的生命周期」与「节点对策略的引用」之间的约束显式化，用后端闸门替代沉默降级（`APSD-10` 定义边界、`APSD-12` 拒绝比降级更可解释）',
                'basis': '`APSD-12`（边界要显式——回落默认是隐性行为）、`APSD-16`（不允许「操作成功但效果与预期不符」）、`RF-04`（隐藏默认值 + 死代码都属于隐性语义）',
                'api': '接口暴露：策略停用/删除的错误信息里带节点名（可读、可行动）。隐藏实现：绑定计数走 DAO，节点名截断规则与「等 N 个」措辞在 Service 内。',
                'bound': '本次独占 `NodeGuardServiceImpl.changeStatus`/`batchDelete` 的前置校验与 `checkAssignable` 的调用点；阈值判定（`judge`）、下发（`pushPolicy`/`syncPolicyToNodes`）不动；`b_node_guard_policy` 结构不动。',
                'risk': '现象：上线后一批「停用」操作开始失败，被当成回归缺陷报上来。触发条件：现场习惯直接停用而不改绑。缓解：错误文案给出「请先在这些节点上改绑」的具体节点名；发布说明单列一条行为变更；对已停用但仍有绑定的历史数据做一次盘查（`select p.policy_name, p.status, count(n.id) from ... group by`）。',
            },
            'twice': [
                ('删除时是整批拒绝还是部分删除',
                 '整批拒绝（有一条被绑定就不删任何一条）',
                 '能删的删掉，被绑定的跳过并提示',
                 '采用 A：部分删除会让「哪些真的没了」说不清，运维要重看一遍列表；A 的提示一次性列全部受阻策略',
                 '`APSD-12`、`APSD-16`'),
                ('绑定计数在哪一层做',
                 'Service 层（新增 `countBoundNodes`），DAO 只做条件',
                 '页面用 `boundNodeNames` 直接判断',
                 '采用 A：页面数据是上一次查询的缓存，可能过期；后端闸门必须在同一事务内以库为准',
                 '`ALI-02`、`APSD-09`'),
                ('被拒绝时是否写事件',
                 '不写事件，只 `log.warn`',
                 '写一条 `WARN` 事件便于追溯',
                 '采用 A：`b_node_event` 的语义是「控制面与执行端之间发生了什么」，校验拒绝没有跨端动作；写进去会让「下发记录」与「业务校验」混在一张表',
                 '`DDD-02`、`APSD-09`'),
            ],
            'rf': [
                ('RF-01', '浅模块', '无', '只加校验'),
                ('RF-02', '信息泄露', '无（改善）', '绑定关系只在 Service 内统计'),
                ('RF-04', '过度暴露', '无（消除）', '`checkAssignable` 从死代码接活'),
                ('RF-06', '重复', '有（需消除）', '前端预检与后端闸门是两处判断——前端只做提示、不做拦截判定，判定口径以后端为准并写进文档'),
                ('RF-09', '注释重复了代码', '有（需清理）', '`checkAssignable` 的 javadoc 需改为说明「在节点新增/修改时调用」'),
                ('RF-11', '模糊的名称', '无（改善）', '`countBoundNodes` / `listBoundNodeNames` 表意'),
            ],
            'ddd': [
                ('上下文归属', '节点管理上下文；策略与节点的引用关系属该上下文内的不变量', '`DDD-01`'),
                ('统一语言', '「关联节点」= `guard_policy_id` 指向该策略的节点；「同在」不等于「关联」，登记第七章术语表', '`DDD-02`'),
                ('切分方式', '按能力切（策略生命周期与节点台账同属节点管理上下文，不拆两个上下文）', '`DDD-12`、`DDD-23`'),
                ('实体与值对象', '`NodeGuardPolicy` 是实体，`FrameNode.guardPolicyId` 是对它的引用；计数结果不建值对象', '`DDD-08`、`DDD-09`'),
                ('聚合与事务边界', '停用/删除在同一事务内完成「校验 + 改状态 / 删除 + 下发」；下发失败不回滚（既有约定）', '`DDD-13`'),
                ('对外映射', '不涉及外部系统；节点名来自 `b_frame_node.node_name`，不引入外部模型', '`DDD-27` ~ `DDD-31`'),
                ('核心域判定', '过载保护属核心域的运行保障能力，其生命周期约束必须显式', '`DDD-34`、`DDD-35`'),
                ('接口质量', '错误信息是可行动的（含节点名与下一步动作）；不变量「有绑定不可停用/删除」由 Service 断言；页面不承担判定', '`DDD-16` ~ `DDD-18`'),
                ('落地位置', '`NodeGuardServiceImpl:170-202`、`:230-242`、`service/INodeGuardService.java`、`FrameNodeServiceImpl:155/181`、`nodeGuard.vue` 停用/删除按钮', '全部'),
            ],
            'ddd_s': [
                ('DDD-S-01', '贫血模型 + 过程脚本', '无', '不新增模型'),
                ('DDD-S-02', '概念多义', '无（改善）', '「关联节点」与「回落默认」区分开'),
                ('DDD-S-03', '跨聚合 / 多表同步事务', '有（受控）', '同一上下文内的两个表（策略、节点）在同一事务内校验，不涉及跨上下文同步'),
                ('DDD-S-04', '外部模型泄露', '无', '不涉及'),
                ('DDD-S-05', '按技术层切模块', '无', '按能力切分'),
            ],
            'code': [
                ('表变更', '无'),
                ('实体 / BO / VO', '`NodeGuardPolicyVo` 已有 `boundNodeNames`，无需新增；`INodeGuardService` 加两个方法'),
                ('业务逻辑', '`changeStatus` 停用前校验、`batchDelete` 逐条校验、`checkAssignable` 在节点 add/update 中调用'),
                ('接口', '`changeNodeGuardStatus` 与 `deleteNodeGuardPolicies` 的失败响应带上节点名（HTTP 500 业务异常，沿用 `ServiceException`）'),
                ('前端页面', '`nodeGuard.vue` 停用/删除的预检确认框 + 失败信息展示'),
                ('前端 API / 类型', '无需改动（错误信息由全局拦截器弹出）'),
                ('模块落地位置', '`DDD-13` → 同事务校验；`APSD-12` → 拒绝文案；`ALI-02` → 计数走 DAO'),
            ],
            'accept': '''1. 一条策略正被 2 个节点绑定时，点「停用」应失败，提示包含「正被 2 个节点使用」与这 2 个节点名，策略状态保持启用。
2. 把这两个节点改绑到另一条策略后，再停用应成功，状态变为停用，并向下发。
3. 一条策略正被 1 个节点绑定时，勾选它点「删除」应失败，提示含策略名与节点名，策略仍存在。
4. 一次勾选 2 条策略（其中 1 条被绑定）删除，两条都不被删除，提示列出受阻的那条。
5. 未被任何节点绑定的策略，停用与删除与改动前行为一致。
6. 节点登记时直调 `addNode` 传入一条已停用策略的 id，应失败并提示「已停用，请先启用再关联节点」。
7. 节点修改时把 `guardPolicyId` 改成一条不存在的 id，应失败并提示「不存在或已被删除」。
8. 所有被拒绝的操作在 `b_node_event` 中不产生新记录（只有 `log.warn`）。''',
            'state': {
                'status': '待开发',
                'adjust': '待回填（代码未开始，第六章 6.1 第 2/6/7/10/11 项在开发完成后执行）',
                'date': '2026-12-07',
                'impl': '未开始',
                'note': '属行为变更（原本可停用被绑定的策略），必须与 R3 同批发布，否则「拒绝停用」而「兜底策略仍在」会让现场以为无路可走',
            },
            'ali': ALI,
            'cc': CC,
            'verify': [
                ('编译', '`mvn -o -q -DskipTests compile -pl ruoyi-modules/ruoyi-business -am`', '待开发后执行'),
                ('单元测试', '`mvn -o test -pl ruoyi-modules/ruoyi-business -Dtest=NodeGuardServiceImplTest`', '待开发后执行（覆盖有绑定/无绑定、批量混合、checkAssignable 两分支）'),
                ('前端类型检查', '`npx vue-tsc --noEmit -p tsconfig.json`', '待开发后执行'),
                ('数据盘查', '上线前跑一次「已停用但仍有绑定」的策略清单', '上线前执行'),
            ],
            'regress': [
                ('受影响的既有需求', 'R3（同批发布：R3 删除兜底后，R2 的拦截是唯一保护）'),
                ('受影响的口径', '功能说明书 5.3 RULE-NG-12（「增删改停用后立即下发」）需补「停用前先校验绑定」；RULE-NG-11、RULE-NG-09 的描述受 R3 影响'),
                ('受影响的功能说明书章节', '第五章 5.3（业务规则加 2 条、取数逻辑第 8 条改写）、第八章（行为变更登记）'),
                ('冲突判定', '需调整 → 原文「停用后回落默认策略」与新实现冲突（停用直接被拒绝，不存在回落路径）'),
                ('旧条目处置', '5.3.7 新增 RULE-NG-21「有绑定的策略不可停用/删除」与 RULE-NG-22「节点新增/修改会校验策略可用」，5.3.5 第 8 条改写'),
                ('影响面检查', '字段与校验：加 2 个查询方法；状态机：策略启停被收紧；触发条件：停用/删除前置条件变化；接口：错误响应变化（成功响应不变）；权限：沿用 `node:guard:update` / `:delete`；字典枚举：无；SQL：无；前端入口：两个按钮的预检；导入导出：无；定时任务：`nodeOfflineJob` 与判定链路不受影响'),
            ],
        },
        {
            'no': 'R3',
            'name': '删除内置默认阈值与兜底策略，启用时只下发绑定节点',
            'understand': (
                '把 `NodeGuardServiceImpl` 里的七条内置默认阈值常量和兜底策略整套拿掉；启用某条策略时，只通知真正绑定了它的节点。\n\n'
                '要解决的问题是**隐藏默认值把错误藏起来了**：现在节点没绑策略（或绑定策略被停用/删除）时，`resolve()` 会回落到 `DEFAULT_POLICY_ID = 1` 的兜底策略，这套策略由 `DEFAULT_CPU_WARN 80 / CPU_FUSE 90 / CPU_RECOVER 60 / MEM_WARN 80 / MEM_FUSE 90 / MEM_RECOVER 60 / CONTINUOUS_COUNT 3` 七条常量在缺失时自动补建。结果是：页面上看不到任何配置，节点却按一套谁也没审过的阈值在熔断；运维删光了策略，系统依然「有保护」。\n\n'
                '边界：删除七条常量、`NodeConstants.DEFAULT_POLICY_ID`、`ensureDefaultPolicy()` 与 `resolveDefault()`；`resolve()` 找不到可用策略时返回 null，交给 `judge()` 已有的「跳过判定并 warn」分支；`syncPolicyToNodes()` 只向显式绑定该策略的节点下发（删掉「回落默认策略也算 inUse」那个分支）。**不动阈值判定算法本身**（三档 + 连续次数 + 双项恢复都要保留）。'
            ),
            'current': [
                ('相关页面/入口', '`nodeGuard.vue`「立即判定一次」、策略启停；`nodeList.vue` 表格「过载策略」列与登记弹窗下拉'),
                ('相关接口', '`PUT /node/guard/changeNodeGuardStatus/{id}/{status}`、`PUT /node/guard/updateNodeGuardPolicy`、`DELETE /node/guard/deleteNodeGuardPolicies/{ids}`、`PUT /node/guard/triggerNodeGuardJudge`'),
                ('相关表', '`b_node_guard_policy`（兜底策略行 id = 1）、`b_frame_node.guard_policy_id`、`b_node_event`（`WARN`/`FUSE`/`RECOVER`）'),
                ('业务术语映射', '「内置默认阈值」= `DEFAULT_CPU_WARN` 等七条常量 + `DEFAULT_POLICY_ID`；「只通知关联节点」= `syncPolicyToNodes` 的 `bound` 分支（部分实现：还有 `inUse` 分支）'),
                ('实现证据', '`NodeGuardServiceImpl` 常量：`DEFAULT_CPU_WARN = 80`、`DEFAULT_CPU_FUSE = 90`、`DEFAULT_CPU_RECOVER = 60`、`DEFAULT_MEM_WARN = 80`、`DEFAULT_MEM_FUSE = 90`、`DEFAULT_MEM_RECOVER = 60`、`DEFAULT_CONTINUOUS_COUNT = 3`；`resolve(nodeId)`（`:273`）绑定且启用则用它，否则回落 `resolveDefault()`（`:325`）；`ensureDefaultPolicy()`（`:340`）缺失时按常量补建并 `log.warn("默认过载保护策略缺失，已按内置阈值补建：id={}", NodeConstants.DEFAULT_POLICY_ID)`；`syncPolicyToNodes(Long policyId)`（`:441-455`）遍历 `frameNodeDao.listEnabled()`，`bound = Objects.equals(node.getGuardPolicyId(), policyId)`、`inUse = effective.getId() == policyId`，两者都不满足才跳过；`judge()`（`:551`）对策略为空的节点已有 `log.warn("节点「{}」没有可用的过载保护策略，跳过判定", ...)` 分支；`NodeConstants.DEFAULT_POLICY_ID = 1`'),
                ('存在的问题', '①页面上删掉所有策略后系统仍按隐藏阈值熔断节点，运维无法感知也无法解释；②兜底策略被自动补建，`b_node_guard_policy` 里会凭空多出一行「默认策略」；③`syncPolicyToNodes` 的 `inUse` 分支把阈值下发给「回落默认策略」的节点，也就是没绑策略的节点也在收指令，与「只通知关联节点」相悖；④`resolve()` 与 `resolveDisplay()` 口径不一致（判定用回落、展示用绑定），这个不一致在删掉兜底后自然收敛'),
            ],
            'plan': '''**数据层 / 口径**

1. 口径：**没有可用策略 = 不判过载**。节点未绑定策略，或绑定的策略已停用/已删除时，`judge()` 对它打 warn 并跳过——既不告警也不熔断。这是显式行为，页面必须把它显示出来（见前端第 9 条）。
2. SQL：新增 `sql/p26_batch11_node_guard.sql`，只做数据盘查与提示，不做 DDL：
   - 盘查一：`SELECT COUNT(1) FROM b_frame_node WHERE is_deleted = '0' AND (guard_policy_id IS NULL OR guard_policy_id NOT IN (SELECT id FROM b_node_guard_policy WHERE is_deleted = '0'))`——这些节点在本需求上线后进入「无保护」状态，需人工确认。
   - 盘查二：`SELECT id, policy_name, status FROM b_node_guard_policy WHERE id = 1`——原兜底策略行**不删**，它从此只是一条普通策略；若无人绑定，可人工删除。
   - 不给节点做任何自动改绑（自动改绑等于把「隐藏默认」换成「隐藏指定」，性质一样）。

**后端**

3. 删除 `NodeGuardServiceImpl` 中七条常量（`DEFAULT_CPU_WARN` / `DEFAULT_CPU_FUSE` / `DEFAULT_CPU_RECOVER` / `DEFAULT_MEM_WARN` / `DEFAULT_MEM_FUSE` / `DEFAULT_MEM_RECOVER` / `DEFAULT_CONTINUOUS_COUNT`）。
4. 删除 `NodeConstants.DEFAULT_POLICY_ID`（全仓检索引用点，只有 `resolveDefault` 与 `ensureDefaultPolicy` 使用）。
5. 删除 `resolveDefault()`（`:325`）与 `ensureDefaultPolicy()`（`:340`）；`resolve(nodeId)` 简化为：节点有 `guardPolicyId` 且该策略存在且 `status = 1` → 返回它；否则返回 null。
6. `resolveDisplay(nodeId)` 保留「绑定但停用的策略仍显示」的语义（页面要回答「绑的是哪条」），但**不再回落默认**：绑定不存在时返回 null。
7. `syncPolicyToNodes(Long policyId)`（`:441-455`）：删除 `inUse` 判断，只保留 `bound`；`listEnabled()` 遍历不变（停用节点不领指令）。
8. `judge()`（`:551`）保持既有四种去向，其中「策略为空 → warn 跳过」分支去掉对「默认策略」的暗示措辞，改为「节点「X」未绑定启用中的过载保护策略，本轮跳过判定」。
9. `isFusable(Long nodeId)`（`:504`）与 `effectiveConcurrency(FrameNode)`（`:520`）依赖 `resolve`，`resolve` 返回 null 时的兜底并发要明确：`effectiveConcurrency` 只用节点自身的 `maxConcurrency`（恢复期折半逻辑不变）。

**前端**

10. `nodeList.vue` 表格「过载策略」列：`row.guardPolicyName` 为空时显示红色 tag「未绑定（无保护）」（与 R1 的兜底文案同一处，避免写两遍）。
11. `nodeGuard.vue` 页头增加一条提示：「未绑定启用中策略的节点不参与过载判定（不告警、不熔断），请到节点登记页确认绑定情况」。
12. 「立即判定一次」的返回信息补一句「跳过 N 个未绑定策略的节点」。

**兼容性**

13. 原「兜底策略」行 id=1 的数据保留，若已有节点绑定到它，这些节点继续按该策略判定——**不会因为本需求突然失去保护**，只是它不再是「自动补建的默认值」。
14. 未绑定策略的节点从「按隐藏阈值熔断」变为「不判过载」，属**行为变更**，必须与 R2 同批发布并在发布说明中写明。
15. 下发侧：未绑定策略的节点不再收到 `overload` 指令，执行端会保留上一次的阈值缓存——执行端的过载自保护是按控制面下发的阈值执行的，因此需在功能说明书标注「执行端保留最后一次阈值直到被显式下发覆盖」，并建议对无保护节点手工下发一次「去保护」指令（下发的 body 允许把阈值置 0 或用一个显式的 `policyId = null` 表示停用）——**本需求不做自动去保护**，只登记为已知边界。''',
            'design': {
                'action': '删掉隐藏默认值，让「没有策略」成为一个显式的、可见的状态（`APSD-12` 边界显式、`RF-04` 消除隐性默认）',
                'basis': '`APSD-12`（隐性默认值是最难排查的那类问题）、`DDD-02`（「未绑定」必须是一个正式说法）、`DDD-27`（跨端契约要明确：控制面不下发时执行端保留最后值）',
                'api': '接口暴露：`判定一次` 的返回信息里带跳过节点数。隐藏实现：「无策略 → 跳过」的判定在 `judge()` 内，页面不判断；`resolve` 返回 null 是唯一约定。',
                'bound': '本次独占 `NodeGuardServiceImpl` 的常量组、`resolve`/`resolveDefault`/`ensureDefaultPolicy`/`syncPolicyToNodes` 与 `NodeConstants.DEFAULT_POLICY_ID`；阈值判定算法（`judgeLevel`/`isRecovered`/`addFuseCount`）不动；`b_node_guard_policy` 与 `b_frame_node` 结构不动。',
                'risk': '现象：一批节点从「有隐藏保护」变成「无保护」，过载时不再熔断，可能把节点压垮。触发条件：这些节点原本靠兜底策略。缓解：p26 的盘查一在上线前跑出受影响节点清单并人工确认；`judge` 每轮对该类节点打 warn；`nodeList.vue` 红色「未绑定（无保护）」tag 让它在台账上一眼可见；观察指标：`b_node_event` 中 `WARN`/`FUSE` 数量变化、节点 CPU 峰值。',
            },
            'twice': [
                ('无策略节点的判定行为',
                 '跳过判定并 warn（既不告警也不熔断）',
                 '仍按一套硬编码安全阈值熔断（就是现在常量做的事）',
                 '采用 A：需求明确要删掉内置常量；B 就是被否定的现状。A 的代价是「无保护」，但它是可见的、可被盘查的，比隐藏默认更可控',
                 '`APSD-12`、`RF-04`'),
                ('兜底策略行（id=1）怎么处置',
                 '保留为普通策略，不自动补建、不特殊对待',
                 '一并删除该行',
                 '采用 A：可能有节点正绑着它，直接删会让这些节点静默失去策略；A 保留数据，由人工决定改名或删除',
                 '`APSD-17`、`DDD-13`'),
                ('是否给无保护节点自动下发「去保护」指令',
                 '不下发（只登记为已知边界）',
                 '自动下发一次阈值置 0',
                 '采用 A：执行端契约里没有「去保护」这个明确语义，把阈值置 0 会被当成「0% 就熔断」的极端阈值；A 把这件事交给人工显式操作，并在文档写清「执行端保留最后阈值」',
                 '`DDD-27`、`APSD-12`'),
            ],
            'rf': [
                ('RF-01', '浅模块', '无', '删除为主，不新增类'),
                ('RF-02', '信息泄露', '无', '不新增接口'),
                ('RF-04', '过度暴露', '无（消除）', '七条常量与兜底策略属隐性默认值，删除后不复存在'),
                ('RF-06', '重复', '无（消除）', '`resolve` 与 `resolveDisplay` 的两套回落口径收敛'),
                ('RF-09', '注释重复了代码', '有（需清理）', '`ensureDefaultPolicy` 的 warn 文案与常量注释一并删除'),
                ('RF-11', '模糊的名称', '无（改善）', '「未绑定」取代「默认策略」成为正式说法'),
            ],
            'ddd': [
                ('上下文归属', '节点管理上下文；「策略 → 节点」的引用由节点侧持有', '`DDD-01`'),
                ('统一语言', '「未绑定」= 没有指向任何存在且启用的策略；「无保护」= 因此不判过载。登记第七章术语表，删除「默认策略」这一说法', '`DDD-02`'),
                ('切分方式', '按能力切（过载保护是运行保障能力，不独立成上下文）', '`DDD-12`、`DDD-23`'),
                ('实体与值对象', '`NodeGuardPolicy` 仍是实体；「有效策略」是解析结果（可空），不建新的值对象', '`DDD-08`、`DDD-09`'),
                ('聚合与事务边界', '`syncPolicyToNodes` 与策略保存同事务内触发，下发失败不回滚（既有约定）；`judge()` 的批量判定不跨事务', '`DDD-13`'),
                ('对外映射', 'H1 报文（`buildOverloadBody`）是与执行端的唯一契约：控制面不下发时执行端保留最后值——这条必须写进文档与报文注释', '`DDD-27` ~ `DDD-31`'),
                ('核心域判定', '过载保护直接影响节点存活与抽帧可用性，属核心域，不允许隐藏默认值', '`DDD-34`、`DDD-35`'),
                ('接口质量', '接口不变；不变量「无策略即不判定」由 `resolve` 返回 null 表达，调用方必须处理 null（`judge` 已处理）', '`DDD-16` ~ `DDD-18`'),
                ('落地位置', '`NodeGuardServiceImpl` 常量组 / `:273` resolve / `:325` resolveDefault / `:340` ensureDefaultPolicy / `:441` syncPolicyToNodes / `:551` judge、`constant/NodeConstants.java`、`nodeList.vue` 过载策略列、`nodeGuard.vue` 页头提示、`sql/p26_batch11_node_guard.sql`', '全部'),
            ],
            'ddd_s': [
                ('DDD-S-01', '贫血模型 + 过程脚本', '无', '删除为主'),
                ('DDD-S-02', '概念多义', '无（消除）', '「默认策略」从术语里删除'),
                ('DDD-S-03', '跨聚合 / 多表同步事务', '无（消除）', '不再有「回落另一条策略」的跨聚合读取'),
                ('DDD-S-04', '外部模型泄露', '有（已处置）', 'H1 报文的「保留最后值」语义写入文档'),
                ('DDD-S-05', '按技术层切模块', '无', '按能力切分'),
            ],
            'code': [
                ('表变更', '无 DDL；`sql/p26_batch11_node_guard.sql` 两条盘查 SQL（data-only）'),
                ('实体 / BO / VO', '无；`NodeConstants` 删 `DEFAULT_POLICY_ID`'),
                ('业务逻辑', '`NodeGuardServiceImpl` 删七常量与 `resolveDefault` / `ensureDefaultPolicy`；`resolve` 简化；`syncPolicyToNodes` 删 `inUse` 分支；`judge` 措辞改写'),
                ('接口', '`triggerNodeGuardJudge` 返回信息带跳过数'),
                ('前端页面', '`nodeList.vue` 过载策略列红色 tag、`nodeGuard.vue` 页头提示与判定结果文案'),
                ('前端 API / 类型', '`nodeTypes.ts` 无需改动'),
                ('模块落地位置', '`DDD-02` → 术语与措辞；`DDD-27` → H1 报文注释；`RF-04` → 常量删除'),
            ],
            'accept': '''1. `NodeGuardServiceImpl` 中不再存在 `DEFAULT_CPU_WARN`、`DEFAULT_CPU_FUSE`、`DEFAULT_CPU_RECOVER`、`DEFAULT_MEM_WARN`、`DEFAULT_MEM_FUSE`、`DEFAULT_MEM_RECOVER`、`DEFAULT_CONTINUOUS_COUNT` 七个常量，全仓检索 `DEFAULT_POLICY_ID` 为 0 命中。
2. 删除 `b_node_guard_policy` 中除原兜底行以外的全部策略后，不再自动新增「默认策略」行（连续两轮判定间隔后复查表行数不变）。
3. 一个未绑定策略的节点，CPU 打到 95%，连续多轮判定：不产生 `WARN`/`FUSE` 事件，节点状态保持正常，日志出现「未绑定启用中的过载保护策略，本轮跳过判定」。
4. 一条已被 2 个节点绑定的策略做阈值修改，`b_node_event` 只对这 2 个节点产生 `COMMAND` 记录；未绑定的节点不产生。
5. 「立即判定一次」返回信息包含跳过节点数，且与第 3 条的节点数一致。
6. 台账页对未绑定策略的节点显示红色「未绑定（无保护）」tag；过载保护页头出现未绑定提示。
7. 绑定到原兜底行（id=1）的节点行为不变（仍按该行阈值判定），该行不再是自动补建的默认值。
8. p26 的盘查一能列出所有「无保护」节点，行数与页面红色 tag 的行数一致。''',
            'state': {
                'status': '待开发',
                'adjust': '待回填（代码未开始，第六章 6.1 第 2/5/6/7/8/10/11 项在开发完成后执行）',
                'date': '2026-12-07',
                'impl': '未开始',
                'note': '行为变更最大的一条：上线前必须先跑 p26 盘查一并人工确认受影响节点；与 R2 同批发布',
            },
            'ali': ALI,
            'cc': CC,
            'verify': [
                ('编译', '`mvn -o -q -DskipTests compile -pl ruoyi-modules/ruoyi-business -am`', '待开发后执行'),
                ('单元测试', '`mvn -o test -pl ruoyi-modules/ruoyi-business -Dtest=NodeGuardServiceImplTest`', '待开发后执行（覆盖 resolve 返回 null、sync 只下发绑定节点）'),
                ('前端类型检查', '`npx vue-tsc --noEmit -p tsconfig.json`', '待开发后执行'),
                ('全仓检索', '检索七个常量名与 `DEFAULT_POLICY_ID` 应为 0 命中', '待开发后执行'),
            ],
            'regress': [
                ('受影响的既有需求', 'R2（同批发布，R2 的拦截是删除兜底后唯一的保护屏障）'),
                ('受影响的口径', '功能说明书 5.3 RULE-NG-09（「停用或删除时不静默降级为无保护，继续回落默认策略」）——**本需求把它反过来**；RULE-NG-10（判定与展示两套口径）随之收敛；第三章常量表删七条 + 1 条'),
                ('受影响的功能说明书章节', '第五章 5.3（业务规则改写 2 条、取数逻辑第 3/4/6/8 条改写）、第三章（常量表）、第八章（行为变更与已知边界）'),
                ('冲突判定', '取代 → 原「回落默认策略」口径被「无策略即跳过」取代，旧条目必须删除而非保留（保留会让读者以为兜底还在）'),
                ('旧条目处置', '5.3.7 的 RULE-NG-09 改为「无可用策略即跳过判定并 warn」、RULE-NG-10 删除；5.3.5 第 3/4 条合并；第三章删除七条常量行与 `DEFAULT_POLICY_ID`；第八章追加「无保护节点清单」「执行端保留最后阈值」两条'),
                ('影响面检查', '字段与校验：无字段变化；状态机：无策略节点的状态不再可能进入告警/熔断；触发条件：判定前多一个 null 分支（已有）；接口：`triggerNodeGuardJudge` 返回文案变化；权限：无；字典枚举：无；SQL：1 个 data-only 脚本；前端入口：台账列与页头提示；导入导出：导出沿用 BO；定时任务：`nodeOfflineJob` 内的 `guardService.pushChangedPolicies()` 不再给无绑定节点下发'),
            ],
        },
    ],

    'review': [
        ('2026-12-07', '需求提出人 + 节点管理开发 + 测试（3 人）', 'R1', '无',
         '「未绑定」怎么表达、是否影响指标卡', '用 `unboundOnly` 布尔而非把数字字段改字符串；指标卡不受筛选影响',
         '通过（`ALI-02` 查询进 DAO、`APSD-10` 两参数互斥）', '通过（`DDD-02` 「未绑定」统一语言）', '功能说明书 5.1'),
        ('2026-12-07', '需求提出人 + 节点管理开发 + 测试（3 人）', 'R2', '无',
         '停用被拒绝算不算破坏现有操作习惯', '算行为变更，按既定义务同批发布并在发布说明单列；错误文案给出节点名与下一步动作',
         '通过（`APSD-12` 拒绝优于静默降级、`APSD-16` 不允许操作成功但效果不符）', '通过（`DDD-13` 同事务校验、`DDD-02` 「关联节点」唯一化）', '功能说明书 5.3'),
        ('2026-12-07', '需求提出人 + 节点管理开发 + 测试（3 人）', 'R3', '无',
         '删兜底后无保护节点怎么办', '不自动改绑、不自动去保护指令；上线前跑 p26 盘查一人工确认，台账红色 tag 可见',
         '通过（`APSD-12` 边界显式、`RF-04` 消除隐性默认）', '通过（`DDD-27` H1 保留最后值写入文档、`DDD-02` 删除「默认策略」说法）', '功能说明书 5.3 / 第三章'),
    ],

    'dispose': [
        ('2026-12-07', '无', '不涉及', 'R1、R2、R3 首次登记。R3 在台账登记「受影响 R2」，实际是 R2 的配套（删除兜底后必须靠拦截保护），互不作废，因此不合并', '—'),
    ],

    'close': {
        'rows': [
            ('1', '新增业务模块章节', '第五章 5.1 / 5.3', '不涉及', '三条都在既有两节内调整，不新增章节'),
            ('2', '模块与代码索引总览（含设计参考列）', '第二章 2.1', '待回填', 'R1 加 BO 字段与 DAO 分支；R3 删 `NodeConstants` 常量，索引要同步删行'),
            ('3', '业务术语与实现名称索引', '第二章 2.4', '待回填', '新增「未绑定」「无保护」，删除「默认策略」'),
            ('4', '总体数据流', '第一章', '待回填', 'R3 让「策略下发」这条边只连到绑定节点，数据流图要改'),
            ('5', '公共支撑（配置项、常量）', '第三章', '待回填', '删七条内置阈值常量与 `DEFAULT_POLICY_ID`'),
            ('6', '模块设计要点与落地位置证据', '第五章 5.1.9 / 5.3.9', '待回填', '三条的 `ALI-02`、`DDD-13`、`DDD-27` 需落到设计要点表'),
            ('7', '关键口径清单（唯一处 + 唯一持有者）', '附 B', '待回填', '新增「未绑定=不判过载」「有绑定不可停用/删除」「下发只到绑定节点」三条口径，持有者分别为 `NodeGuardServiceImpl.resolve`、`changeStatus/batchDelete`、`syncPolicyToNodes`'),
            ('8', '被取代的旧口径从正文删除', '相应章节', '待回填', '「回落默认策略」「判定与展示两套口径」「缺策略自动补建」三处必须删除'),
            ('9', '设计核对结论', '第七章 4', '待回填', '三条各需补 DDD 行核对结论'),
            ('10', '已知边界与待办', '第八章', '待回填', '登记「无保护节点清单」「执行端保留最后阈值」「不做自动去保护下发」「兜底策略行转为普通策略」'),
            ('11', '变更留痕加一行', '说明书文首', '待回填', '开发完成后加一行：节点登记加策略筛选、策略停用/删除加绑定校验、删除内置默认阈值'),
        ],
        'verdict': '待回填（R1 的查询部分可先落文档；R2/R3 属行为变更，须在上线说明中单列，文档回填需与发布同批）',
        'date': '2026-12-07',
        'reviewer': '节点管理开发 + 测试',
        'block': '无阻塞项。三项行为变更已由需求提出人 2026-12-08 确认：①未绑定策略的节点「不判过载」接受，不改成「登记必须绑定策略」；②策略被节点绑定时停用/删除一律拒绝（接受）；③无保护节点不自动下发「去保护」指令（接受本档建议）',
        'hist': [
            ('R1', '否（待回填）', '功能说明书 5.1 / 第二章', '查询栏加策略筛选，DAO 增三分支，主机IP 一并修'),
            ('R2', '否（待回填）', '功能说明书 5.3 / 第八章', '停用与删除加绑定校验，`checkAssignable` 接活'),
            ('R3', '否（待回填）', '功能说明书 5.3 / 第三章', '删七常量与兜底策略，下发只到绑定节点，无保护状态显式化'),
        ],
    },

    'terms': [
        ('节点登记与启停', '节点台账页面（`nodeList.vue`，菜单 3710，path `nodeList`）', 'R1', '节点列表、节点管理'),
        ('过载保护策略', '六条阈值（CPU/内存各告警、熔断、恢复）+ 连续次数组成的策略（`b_node_guard_policy`）', 'R1/R2/R3', '过载策略、guardPolicy'),
        ('关联节点', '`b_frame_node.guard_policy_id` 指向某条策略的节点', 'R1/R2', '绑定节点、使用中节点'),
        ('未绑定', '节点的 `guard_policy_id` 为空，或指向的策略不存在 / 已停用', 'R3', '没有策略、无策略'),
        ('无保护', '因未绑定策略而不参与过载判定（不告警、不熔断）的状态', 'R3', '裸奔、无过载保护'),
        ('默认策略', '已删除的概念：原 `DEFAULT_POLICY_ID = 1` 的兜底策略（现仅作为一条普通策略存在）', 'R2/R3', '兜底策略、内置策略'),
    ],

    'ops': {
        '1': [
            ('SQL/DDL', '`sql/p26_batch11_node_guard.sql`（data-only：两条盘查）', '上线前先执行盘查一，结果作为人工确认依据', '必做', 'DBA/开发', '待执行'),
            ('字典', '无', '无', '无需', '—', '无需'),
            ('工作流定义', '无', '无', '无需', '—', '无需'),
            ('后端', '`ruoyi-modules/ruoyi-business`（NodeGuardServiceImpl、NodeConstants、INodeGuardService、FrameNodeServiceImpl、FrameNodeDaoImpl、FrameNodeBo）', '`mvn -o -DskipTests package -pl ruoyi-modules/ruoyi-business -am`', '必做', '开发/运维', '待发布'),
            ('前端', '`plus-ui`（nodeList.vue、nodeGuard.vue）', '`pnpm build:prod`', '必做', '前端/运维', '待发布'),
            ('配置/外部系统', '无（不涉及执行端契约变更，H1 报文结构不变）', '无', '无需', '—', '无需'),
            ('文档', '`.doc/项目信息/需求管理/设计/节点管理/功能说明书.md`（5.1 / 5.3 / 第三章 / 第八章）', '无需工具，直接维护', '必做', '需求/开发', '待执行'),
        ],
        '2': [
            ('盘查无保护节点', '执行 p26 盘查一', '结果集已导出并经需求提出人确认', '必须先确认再发布'),
            ('确认原兜底策略行的绑定情况', '`SELECT COUNT(1) FROM b_frame_node WHERE guard_policy_id = 1 AND is_deleted = 0`', '数量已知且已确认这些节点保留原策略', '若数量大，先改绑再发布'),
            ('确认无在途任务', '`SELECT COUNT(1) FROM b_frame_task WHERE node_name IN (…) AND status IN (0,1,2)`', '为 0', '等待或停用节点'),
            ('后端与前端版本', '对比发布版本号与 commit', '同一批次，后端先发', '调整发布顺序'),
        ],
        'backup': ('必做：`b_node_guard_policy` 需备份（`CREATE TABLE b_node_guard_policy_bak_20261207 AS SELECT * FROM b_node_guard_policy`）。本需求无 DDL，但 R3 会改变「未绑定节点是否判定」的行为，出问题时要能用备份与代码回退一起恢复。`b_frame_node` 不会被本需求修改，可不备份。'),
        '3': '''**本需求不涉及 DDL**，只有 data-only 盘查脚本 `sql/p26_batch11_node_guard.sql`，内容如下：\n\n```sql\n-- 盘查一：本需求上线后将进入「无保护」状态的节点（上线前必须人工确认）\nSELECT n.id, n.node_code, n.node_name, n.guard_policy_id, n.enable_status, n.run_status\nFROM b_frame_node n\nWHERE n.is_deleted = '0'\n  AND (n.guard_policy_id IS NULL\n       OR n.guard_policy_id NOT IN (SELECT id FROM b_node_guard_policy WHERE is_deleted = '0'));\n\n-- 盘查二：原兜底策略行是否仍存在、是否仍被节点绑定\nSELECT p.id, p.policy_name, p.status,\n       (SELECT COUNT(1) FROM b_frame_node n WHERE n.guard_policy_id = p.id AND n.is_deleted = '0') AS bound_nodes\nFROM b_node_guard_policy p\nWHERE p.id = 1 AND p.is_deleted = '0';\n\n-- 盘查三：已停用但仍被节点绑定的策略（R2 上线后会拦住这类停用操作的历史结果）\nSELECT p.id, p.policy_name, p.status, COUNT(n.id) AS bound_nodes\nFROM b_node_guard_policy p\nJOIN b_frame_node n ON n.guard_policy_id = p.id AND n.is_deleted = '0'\nWHERE p.is_deleted = '0' AND p.status = '0'\nGROUP BY p.id, p.policy_name, p.status;\n```\n\n注意事项：1. 脚本只读，不改数据；2. 盘查一的结果必须先给需求提出人确认，确认后才能发布 R3；3. 盘查三的结果说明 R2 上线后这些策略无法再被停用（它们已经是停用态），需人工决定改绑还是启用；4. 不自动改绑任何节点。''',
        '4': '''**本需求不修改字典**。\n\n说明：策略启用状态沿用 `sys_enable_status`，运行状态沿用 `node_run_status`，前端兜底常量 `NODE_RUN_STATUS_FALLBACK` 保留；「未绑定（无保护）」是页面文案而非字典项，避免为一句话新增一类字典。''',
        '5': '''**本需求不修改工作流**。\n\n说明：过载判定由 SnailJob 的 `nodeOfflineJob` 每轮调用 `NodeGuardServiceImpl.judge()`，不经过流程引擎。''',
        '6': [
            ('后端', '`ruoyi-modules/ruoyi-business` 打包后替换 `ruoyi-admin` 依赖', '本批 commit', '`node.control.secret` 等配置不变', '是', '2'),
            ('前端', '`plus-ui` 构建产物 `dist`', '本批 commit', '无', '不涉及', '3'),
            ('SQL', '`sql/p26_batch11_node_guard.sql`', '只读盘查，上线前执行', '无', '必做', '1'),
            ('配置中心', '无', '无', '无', '否', '—'),
            ('文档', '功能说明书 5.1 / 5.3 / 第三章 / 第八章', '直接维护', '无', '否', '4'),
        ],
        '7': '''1. 上线前执行 p26 盘查一、二、三，导出结果并让需求提出人确认「哪些节点将进入无保护状态」。\n2. 对盘查三中「已停用但仍被绑定」的策略，先人工决定改绑或启用（否则 R2 上线后这些策略无法再被操作）。\n3. 备份 `b_node_guard_policy`（8.2 第 1 项）。\n4. 确认无在途任务（8.2 第 3 项）。\n5. 发布后端（删常量与兜底、`resolve` 简化、`syncPolicyToNodes` 只下发绑定节点、停用/删除加校验、查询加两参数）。\n6. 发布前端（台账查询栏 + 红色 tag、过载保护页头提示）。\n7. 执行 8.8 验证 1~8 项，其中第 3 项（无保护节点不判过载）需至少跨两轮判定观察。\n8. 观察 24 小时：`b_node_event` 的 `WARN`/`FUSE` 数量、节点 CPU/内存峰值。\n\n说明：R2 与 R3 必须同批——先有拦截再删兜底，否则删掉兜底后仍能停用策略，节点会直接掉进无保护。''',
        '8': [
            ('1', 'SQL/字段', '执行 p26 三条盘查；`SELECT COUNT(1) FROM b_frame_node WHERE guard_policy_id IS NULL`', '结果与上线前导出清单一致', '待执行'),
            ('2', '字典/枚举', '检查策略页状态列与台账运行状态列', '字典标签正常显示，无新增字典项', '待执行'),
            ('3', '工作流版本', '不涉及（判定由定时任务驱动）', '无变化', '待执行'),
            ('4', '权限与待办分派', '用节点管理岗账号操作策略停用；用无权账号直调 `changeNodeGuardStatus`', '前者按业务拦截，后者 403', '待执行'),
            ('5', '页面正向场景', '台账按「未绑定」筛选；策略页停用一条被绑定的策略', '筛选生效且行显示红色 tag；停用被拒并提示节点名', '待执行'),
            ('6', '接口/数据边界', '直调 `deleteNodeGuardPolicies` 删除被绑定的策略；直调 `addNode` 传已停用策略 id', '均返回业务异常且文案含原因', '待执行'),
            ('7', '历史数据兼容', '绑定到原兜底行（id=1）的节点连续两轮判定', '仍按该行阈值判定，行为与上线前一致', '待执行'),
            ('8', '日志与监控', '观察两轮 `judge()` 日志与 `b_node_event`', '出现「未绑定启用中的过载保护策略，本轮跳过判定」，且无异常堆栈', '待执行'),
        ],
        '9': [
            ('SQL/数据', '盘查遗漏导致大量节点进入无保护', '回退后端版本即可恢复「回落默认策略」行为，无需改数据', '无数据损坏', '判定恢复为原行为'),
            ('后端', 'R2 拦截过严导致现场无法停用策略', '回退后端 JAR；若必须保留拦截，用 p26 盘查改绑后再操作', '无数据影响', '可停用策略'),
            ('后端', 'R3 删常量后编译或运行期找不到策略报 NPE', '回退后端 JAR，并检查 `resolve` 的 null 分支是否被所有调用方处理（`judge` 已处理，`isFusable`/`effectiveConcurrency` 需自查）', '无数据影响', '恢复正常'),
            ('前端', '红色 tag 或页头提示引起误解', '单独回退前端 `dist`（后端不依赖前端文案）', '无数据影响', '文案恢复'),
            ('字典/工作流', '不涉及', '本需求无字典与工作流变更', '无', '—'),
            ('配置', '不涉及', '`node.control.secret` 保持原值；未配置时下发仍跳过（既有行为）', '无', '—'),
        ],
    },
}

if __name__ == '__main__':
    path, size, lines = E.write_doc(MOD)
    print('WROTE', path, size, 'B', lines, 'lines')

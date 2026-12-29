# 通道抽帧策略模块 1207 需求数据（渲染由 _req_engine.py 负责）
import _req_engine as E

ALI, CC = E.selfcheck(
    ali_notes={
        'ALI-02': '方案约束：单位换算只在 DTO 与页面之间发生，禁止在 Service 里做隐式换算',
        'ALI-10': '方案约束：`reuseWindowHours` 为 0 表示不复用，不额外引入布尔字段',
        'ALI-13': '方案约束：复用判定集中在 `FrameReuseMatcher` 一处，调度服务只调用不复制条件',
    },
)

MOD = {
    'title': '通道抽帧策略',
    'dir': '通道抽帧策略',
    'req_prefix': '4',
    'rule_prefix': 'FR',
    'orig': '''1.【抽帧策略配置】：增加图片复用时间（单位小时）
2.【抽帧策略配置】：删除复用开关按钮
3.【抽帧策略配置】：需要说明图片复用规则逻辑''',

    'reads': [
        ('原始需求', '`.doc/项目信息/需求管理/设计/通道抽帧策略/1207.md`', '2026-12-07', '是'),
        ('功能说明书', '`.doc/项目信息/需求管理/设计/通道抽帧策略/功能说明书.md`', '2026-12-07 / 81017 B', '是'),
        ('权限矩阵', '`.doc/项目信息/需求管理/设计/通道抽帧策略/权限矩阵.md`', '2026-12-07 / 7123 B', '是'),
        ('既有需求台账', '本档第二章（本批为首次登记，无历史需求）', '2026-12-07', '是'),
        ('策略配置页', '`plus-ui/src/views/business/framestrategy/strategy/strategy.vue`', '39555 B / 1121 行', '是'),
        ('复用判定', '`framestrategy/support/FrameReuseMatcher.java`', '148 行', '是'),
        ('调度服务', '`framestrategy/service/impl/FrameScheduleServiceImpl.java`', '815 行', '是'),
        ('实体与常量', '`framestrategy/domain/FrameStrategy.java`、`constant/FrameConstants.java`', '—', '是'),
        ('需求开发模板', '`.doc/项目信息/需求管理/规范/需求开发模板.md`', '2026-12-07', '是'),
    ],

    'mapping': [
        ('抽帧策略配置', '`strategy.vue`，菜单 3060，接口 `/frame/frameStrategy/pageStrategies`（`frame:frameStrategy:query`）', '同义映射',
         '功能说明书 5.1 抽帧策略配置 / 权限矩阵 `frame:frameStrategy:update`', '菜单 3060 的 menu_name 是「抽帧策略配置」，路径 `strategy`'),
        ('图片复用时间', '`b_frame_strategy.reuse_window_minutes`（单位分钟，默认 5，页面可选 1~60）', '部分实现',
         '`FrameReuseMatcher:44-53`、`strategy.vue:491-501`、`FrameConstants:REUSE_WINDOW_DEFAULT_MINUTES`', '能力已存在，但计量单位是分钟，需求要求小时'),
        ('复用开关按钮', '`b_frame_strategy.reuse_enabled`（字符串 0/1）+ 页面 `AFormSwitch`', '直接对应',
         '`strategy.vue:481-489`、`FrameReuseMatcher:38` `!"1".equals(strategy.getReuseEnabled())`', '开关打开才复用，关闭则永不复用'),
        ('图片复用规则逻辑', '`FrameReuseMatcher` 的命中条件与 `FrameScheduleServiceImpl:257` 的复用任务生成', '部分实现',
         '`FrameReuseMatcher:36-147`、`FrameScheduleServiceImpl:236-262`', '规则存在但分散在代码与页面 tooltip 中，没有一处完整说明'),
        ('复用范围', '`b_frame_strategy.reuse_range`（DEVICE 同设备 / GROUP 同分组 / ALL 全部设备）', '直接对应',
         '`FrameReuseRangeEnum`、`reuseRangeOptions` 下拉', '范围枚举是字符串码，不是数字'),
    ],

    'summary': {
        'has': '「图片复用」能力已经完整落地：`b_frame_strategy` 有 `reuse_enabled` / `reuse_window_minutes` / `reuse_range` 三列，`FrameReuseMatcher.match()` 会按范围取窗口内「取流成功、识别成功、无告警」的最新一帧，`FrameScheduleServiceImpl:257` 命中后生成 `REUSE` 类型任务并写 `reuseOfRecordId` 与 `reuseImagePath`，页面 `strategy.vue:126-133` 有「复用」列、`:481-501` 有开关与窗口两个表单项。',
        'part': '窗口单位是**分钟**（`strategy.vue:491-501` 1~60，`FrameConstants.REUSE_WINDOW_DEFAULT_MINUTES = 5`），需求要的是小时；页面用布尔开关控制复用，需求要求删除开关；规则文字只散落在 tooltip 与代码注释里，功能说明书没有独立规则小节。',
        'none': '无。',
        'pending': '**三项口径已由需求提出人 2026-12-08 拍板，无待确认项。** ①删掉复用开关后「不想复用」怎么表达——本档采用「复用时间填 0 即不复用」，把控制权收到时间字段上（方案见 R2）；②单位从分钟改成小时后，历史数据 5 分钟等于不足 1 小时，本档按「不足 1 小时按 1 小时取整」迁移，会让实际复用窗口变大（从 5 分钟到 60 分钟），需求提出人 2026-12-08 已确认接受该默认行为。',
    },

    'ledger': [
        ('R1', '图片复用时间的计量单位由分钟改为小时', '通道抽帧策略', '高', '待开发', '已确定', '未评审',
         '无', '功能说明书 5.1 抽帧策略配置 · 复用字段与单位口径', '无', 'SQL+后端+前端'),
        ('R2', '删除复用开关，复用由复用时间控制', '通道抽帧策略', '中', '待开发', '已确定', '未评审',
         'R1（同一字段组）', '功能说明书 5.1 抽帧策略配置 · 复用开关口径', '无', '后端+前端'),
        ('R3', '补齐图片复用规则说明并让实现与说明一致', '通道抽帧策略', '高', '待开发', '已确定', '未评审',
         '无', '功能说明书 5.1 抽帧策略配置 · 新增「图片复用规则」小节', '无', '后端+文档'),
    ],

    'reqs': [
        {
            'no': 'R1',
            'name': '图片复用时间的计量单位由分钟改为小时',
            'understand': (
                '抽帧策略里的「复用窗口」现在按分钟填（1~60 分钟），业务要按小时填。\n\n'
                '要解决的问题是**单位与业务心智不匹配**：复用窗口描述的是「多久之内的一张旧图还能顶上」，现场调参时说的是「半小时、两小时、半天」，按分钟填 30、60、120 容易填错一位数（填 5 变成 5 小时还是 5 分钟？），而 60 分钟的上限也表达不了「一天内都复用」这种需求。\n\n'
                '边界：改单位与上限，不改「复用什么图」的判定条件（仍要求取流成功、识别成功、无告警）；不改复用范围枚举；不改任务表结构与调度流程。**`0` 的含义在 R2 引入后表示「不复用」，本需求把上限放到 168 小时（7 天）。**'
            ),
            'current': [
                ('相关页面/入口', '`plus-ui/src/views/business/framestrategy/strategy/strategy.vue`（39555 B / 1121 行），菜单 3060'),
                ('相关接口', '`GET /frame/frameStrategy/pageStrategies`、`GET /getStrategy/{id}`、`POST /addStrategy`、`PUT /updateStrategy`（`FrameStrategyBo.reuseWindowMinutes`）'),
                ('相关表', '`b_frame_strategy.reuse_window_minutes`（INT，单位分钟，默认 5）；任务表 `b_frame_task.reuse_window_minutes` 为生成时的快照列'),
                ('业务术语映射', '「图片复用时间」= `reuse_window_minutes`（部分实现：能力有、单位不对）'),
                ('实现证据', '`strategy.vue:491-501` `<AFormInput :label="t(\'复用窗口（分钟\')" v-model="form.reuseWindowMinutes" type="number" :min="1" :max="60" />`；`:126-133` 复用列显示 `开 · {reuseWindowMinutes}分钟 · {reuseRangeName}`；`:940-968` `toFormBo` 默认 `reuseWindowMinutes: 5`；`FrameReuseMatcher:44-53` 窗口计算 `now - windowMinutes * FrameConstants.MINUTE_MILLIS`；`FrameConstants:REUSE_WINDOW_DEFAULT_MINUTES = 5`；`FrameStrategyBo` 字段 `reuseWindowMinutes`（无单位校验）'),
                ('存在的问题', '①单位与业务语言不一致，上限 60 分钟表达不了「一天内复用」；②前端 `:min="1"` 不允许 0，导致「不想复用只能靠开关」；③任务快照列名 `reuse_window_minutes` 与策略列同名但语义将随本需求改变，需要一并说明'),
            ],
            'plan': '''**数据层 / 口径**

1. 口径：图片复用时间的单位改为**小时**，取值 `0~168`。`0` 表示不复用（语义在 R2 中启用），`1~168` 表示「最近 N 小时内的一张干净图可复用」。
2. `sql/p25_batch10_frame_reuse.sql`（新增）：`ALTER TABLE b_frame_strategy CHANGE COLUMN reuse_window_minutes reuse_window_hours INT NOT NULL DEFAULT 1 COMMENT '图片复用时间（小时，0 表示不复用）';`
3. 同文件数据迁移：`UPDATE b_frame_strategy SET reuse_window_hours = GREATEST(1, CEIL(reuse_window_minutes / 60)) WHERE is_deleted = '0';`（5 分钟 → 1 小时；30 分钟 → 1 小时；90 分钟 → 2 小时）。执行顺序：先 CHANGE 列名（保留旧值）再按旧值换算——因此**必须两步分开执行且中间不停业务**，若 MySQL 版本不支持 `CHANGE` 后立即读旧语义，则先 `ADD COLUMN reuse_window_hours INT` → 迁移 → `DROP COLUMN reuse_window_minutes`。
4. 字典：无（范围是数值，不是字典项）。
5. `b_frame_task` 的 `reuse_window_minutes` 快照列**不改名**（历史任务记录保留当时的分钟语义），仅在功能说明书注明「2026-12 之前生成的任务快照单位为分钟」。新增生成的任务按新列写入小时值，任务表新增 `reuse_window_hours` 快照列（可空）。

**后端**

6. `FrameStrategy` 实体：`reuseWindowMinutes` → `reuseWindowHours`（`@TableField("reuse_window_hours")`）。
7. `FrameStrategyBo` / `FrameStrategyVo`：字段改名并加校验 `@Min(0) @Max(168)`，错误文案「图片复用时间只能是 0~168 小时」。
8. `FrameReuseMatcher`：窗口计算改为 `windowStart = now - hours * 60 * 60 * 1000`；`FrameConstants` 新增 `HOUR_MILLIS = 3600_000L`、`REUSE_WINDOW_DEFAULT_HOURS = 1`，删除 `REUSE_WINDOW_DEFAULT_MINUTES`（唯一引用点就是这里）。
9. `FrameScheduleServiceImpl`：生成 `frame_task` 时写 `reuse_window_hours` 快照；`FrameTask` 实体新增该列映射。

**前端**

10. `strategy.vue:491-501` 改为 `<AFormInput :label="t(\'图片复用时间（小时）\')" v-model="form.reuseWindowHours" type="number" :min="0" :max="168" />`，tooltip 写明「0 表示不复用，窗口内可复用其他任务已取到的干净图」。
11. `strategy.vue:126-133` 复用列文案改为 `{reuseWindowHours} 小时 · {reuseRangeName}`，为 0 时显示「关」。
12. `strategy.vue:940-968` `toFormBo` 默认值 `reuseWindowHours: 1`。
13. `framestrategy` 的 types 与 api 同步改名（`strategyTypes.ts` 内 `reuseWindowMinutes` → `reuseWindowHours`）。

**兼容性**

14. 老数据按 3 条迁移后不丢：所有策略至少 1 小时。
15. 历史任务快照列保留分钟语义，报表按新列统计时只统计新任务（`reuse_window_hours is not null`）。
16. 不改复用范围枚举与判定条件，不改调度入口与手动执行。''',
            'design': {
                'action': '把计量单位改成业务语言（小时），并按「0 = 关闭」把控制权集中到一个可解释的数值上（`APSD-10` 用定义消除「开关 + 窗口」两个字段互相矛盾的可能、`APSD-12` 明确边界）',
                'basis': '`APSD-02`（复杂度应落在能被理解的地方——小时比分钟更接近现场语言）、`APSD-10`（0 与正数直接定义行为，不需要额外布尔字段）、`RF-11`（`reuse_window_minutes` 这类带单位的裸字段名最容易出错，改名后语义自解释）',
                'api': '接口暴露：`reuseWindowHours` 一个字段（0~168），页面不复知道分钟换算。隐藏实现：窗口计算、时区无关的毫秒换算、快照写入都在 `FrameReuseMatcher` 与调度服务内部。',
                'bound': '本次独占 `FrameStrategy` / `FrameStrategyBo` / `FrameStrategyVo` 的该字段与 `FrameReuseMatcher` 的窗口计算；`b_frame_task.reuse_window_minutes` 历史列保留不改；`FrameReuseRangeEnum` 不动。',
                'risk': '现象：迁移后复用窗口整体变大（5 分钟 → 1 小时），可能命中更旧的图，导致「现场已变化但仍在用旧图」。触发条件：设备刚恢复但图像未变。缓解：迁移脚本把换算结果打日志（`select id, reuse_window_hours from b_frame_strategy` 留档），并将默认值定为 1 小时而非更大；观察指标：复用命中率与「复用后仍产生告警」的比例。',
            },
            'twice': [
                ('字段如何从分钟改为小时',
                 '改列名 `reuse_window_minutes` → `reuse_window_hours` 并换算旧值',
                 '保留分钟列，新增小时列并双写',
                 '采用 A：双写必然有一处忘记同步，且页面只有一个输入框；A 的换算只在迁移脚本里发生一次，之后代码里只有小时',
                 '`APSD-06`、`RF-06`'),
                ('默认值定多少',
                 '默认 1 小时',
                 '默认 24 小时（一天内都复用）',
                 '采用 A：默认值越大越容易让人「没配也生效」，24 小时会让同一张图在一天内反复被复用为不同轮次的代表图，风险高于收益',
                 '`APSD-12`、`APSD-17`'),
                ('上限设多少',
                 '168 小时（7 天）',
                 '不设上限（交给后端只做 >0 校验）',
                 '采用 A：不设上限时一次误填 8760 就等于永久复用同一张图，且图像保留天数（`image_keep_days` 默认 7 天）本来就会把图清掉，超过 168 小时没有意义',
                 '`APSD-12`、`RF-04`'),
            ],
            'rf': [
                ('RF-01', '浅模块', '无', '只改字段与换算，未新增类'),
                ('RF-02', '信息泄露', '无（改善）', '换算只在迁移脚本与 `FrameReuseMatcher` 内，页面不接触毫秒'),
                ('RF-04', '过度暴露', '无（收窄）', '字段从「分钟 + 布尔」变为「小时」一个'),
                ('RF-06', '重复', '无（消除）', '窗口语义只在一列体现'),
                ('RF-09', '注释重复了代码', '有（需清理）', '`FrameConstants.REUSE_WINDOW_DEFAULT_MINUTES` 的注释随常量删除一并处理'),
                ('RF-11', '模糊的名称', '无（消除）', '带单位的字段名改为 `reuseWindowHours`，不再需要注释解释单位'),
            ],
            'ddd': [
                ('上下文归属', '抽帧策略上下文（`framestrategy` 包），边界落在 `FrameStrategy` 聚合与 `FrameReuseMatcher`', '`DDD-01`'),
                ('统一语言', '「图片复用时间」= 小时；分钟只作为历史快照单位出现在文档脚注，登记第七章术语表', '`DDD-02`'),
                ('切分方式', '按业务能力切（策略配置属于策略上下文，复用判定属于其领域服务）', '`DDD-12`、`DDD-23`'),
                ('实体与值对象', '`reuseWindowHours` 是策略实体的属性；组窗口的换算结果是方法局部变量，不建值对象', '`DDD-08`、`DDD-09`'),
                ('聚合与事务边界', '策略保存仍一次事务（策略行 + 分组关联整体替换）；迁移脚本独立执行，不进业务事务', '`DDD-13`'),
                ('对外映射', '不涉及外部系统对接', '`DDD-27` ~ `DDD-31`'),
                ('核心域判定', '抽帧策略属核心域，单位与边界必须能被现场直接解释', '`DDD-34`、`DDD-35`'),
                ('接口质量', '接口字段名表意（含单位）；不变量「0~168」由 BO 校验断言；页面不承担单位换算', '`DDD-16` ~ `DDD-18`'),
                ('落地位置', '`framestrategy/domain/FrameStrategy.java`、`domain/bo/FrameStrategyBo.java`、`domain/vo/FrameStrategyVo.java`、`support/FrameReuseMatcher.java`、`constant/FrameConstants.java`、`strategy.vue:491-501/126-133/940-968`、`sql/p25_batch10_frame_reuse.sql`', '全部'),
            ],
            'ddd_s': [
                ('DDD-S-01', '贫血模型 + 过程脚本', '无', '不新增模型'),
                ('DDD-S-02', '概念多义', '无（消除）', '单位歧义随字段改名消失'),
                ('DDD-S-03', '跨聚合 / 多表同步事务', '无', '迁移脚本独立，不进业务事务'),
                ('DDD-S-04', '外部模型泄露', '无', '不涉及外部对接'),
                ('DDD-S-05', '按技术层切模块', '无', '按能力切分'),
            ],
            'code': [
                ('表变更', '`sql/p25_batch10_frame_reuse.sql`：`b_frame_strategy` 列改名 + 值换算；`b_frame_task` 新增 `reuse_window_hours` 快照列（可空）'),
                ('实体 / BO / VO', '`FrameStrategy` / `FrameStrategyBo` / `FrameStrategyVo` 字段改名；`FrameTask` 新增 `reuseWindowHours`'),
                ('业务逻辑', '`FrameReuseMatcher.match` 窗口计算改小时；`FrameConstants` 增 `HOUR_MILLIS` 与 `REUSE_WINDOW_DEFAULT_HOURS`'),
                ('接口', '`addStrategy` / `updateStrategy` 入参字段改名，返回值字段改名'),
                ('前端页面', '`plus-ui/src/views/business/framestrategy/strategy/strategy.vue`（`:491-501`、`:126-133`、`:940-968`）'),
                ('前端 API / 类型', '`api/business/framestrategy/strategy/strategyTypes.ts` 字段改名'),
                ('模块落地位置', '`DDD-01` → `FrameStrategy`；`DDD-16` → `FrameStrategyBo` 校验；`DDD-13` → 迁移脚本独立执行'),
            ],
            'accept': '''1. 打开抽帧策略配置弹窗，复用相关输入框标签为「图片复用时间（小时）」，可填 0~168 的整数。
2. 保存 2 小时后，列表「复用」列显示「2 小时 · 同设备」（或所选范围），不再显示分钟。
3. 数据库中该策略的 `reuse_window_hours` 为 2，旧的 `reuse_window_minutes` 列已不存在。
4. 迁移后遍历所有策略，`reuse_window_hours` 全部 ≥1，且与原分钟值换算一致（5→1、30→1、90→2、1440→24，1440 超上限时按 168 截断并记录日志）。
5. 新建一轮抽帧、命中复用后，`b_frame_task` 新行 `reuse_window_hours` 与策略值一致。
6. 复用窗口行为正确：把时间设为 1 小时，构造一张 30 分钟前、取流成功且无告警的图，本轮应生成 `REUSE` 任务；构造一张 2 小时前的图，本轮应正常取流。
7. 任务表历史行 `reuse_window_minutes` 仍保留原值，不被迁移覆盖。''',
            'state': {
                'status': '待开发',
                'adjust': '待回填（代码未开始，第六章 6.1 第 1/2/6/7/11 项在开发完成后执行）',
                'date': '2026-12-07',
                'impl': '未开始',
                'note': '与 R2 强耦合，必须同批上线：R1 改单位、R2 删开关，若只上其中一条会出现「0 小时」语义缺失或开关与小时并存',
            },
            'ali': ALI,
            'cc': CC,
            'verify': [
                ('编译', '`mvn -o -q -DskipTests compile -pl ruoyi-modules/ruoyi-business -am`', '待开发后执行'),
                ('单元测试', '`mvn -o test -pl ruoyi-modules/ruoyi-business -Dtest=FrameReuseMatcherTest`', '待开发后执行（覆盖 1 小时命中、超出窗口未命中、0 小时不复用）'),
                ('前端类型检查', '`npx vue-tsc --noEmit -p tsconfig.json`', '待开发后执行'),
                ('迁移核对', '在测试库执行 `p25` 后跑换算对比查询', '待开发后执行'),
            ],
            'regress': [
                ('受影响的既有需求', '无（本档首批登记）'),
                ('受影响的口径', '功能说明书 5.1「复用字段与单位」；`FrameConstants` 常量表'),
                ('受影响的功能说明书章节', '第五章 5.1（字段表两处单位、业务规则窗口计算）、第二章 2.1（实体字段索引）、第三章（常量表条数）'),
                ('冲突判定', '需调整 → 原口径「1~60 分钟」与新口径「0~168 小时」直接冲突，必须整体替换而非并存'),
                ('旧条目处置', '就地改写 5.1 字段表与 5.1.7 业务规则中的窗口计算描述；常量表删 `REUSE_WINDOW_DEFAULT_MINUTES` 增两条'),
                ('影响面检查', '字段与校验：改 1 个字段名与取值范围；状态机：无；触发条件：复用窗口量化变化；接口：字段改名（前后端同批）；权限：无；字典枚举：无（范围枚举不变）；SQL：1 个脚本；前端入口：同一表单项；导入导出：无；定时任务：无（调度逻辑不改，仅窗口取值）'),
            ],
        },
        {
            'no': 'R2',
            'name': '删除复用开关，复用由复用时间控制',
            'understand': (
                '抽帧策略里有个「复用开关」，打开才复用、关闭就永不复用；业务要求把这个开关删掉。\n\n'
                '要解决的问题是**两个字段描述同一件事**：开关决定「要不要复用」，窗口决定「复用多久以内的图」，一旦开关关闭，窗口值就成了一个无效配置，用户看着填了却不生效；反过来窗口填 1 小时、开关却关着，也是一种自相矛盾的状态。\n\n'
                '边界：删开关这一控件与其判定分支；**「不想复用」仍有表达方式**——把图片复用时间填 0（R1 已把下限放到 0）。不改复用范围（同设备/同分组/全部设备），不改判定「干净图」的条件。`b_frame_strategy.reuse_enabled` 列保留但代码不再读，随 p9 段 10 的历史列清理一并删除。'
            ),
            'current': [
                ('相关页面/入口', '`strategy.vue:481-489` `AFormSwitch label="复用开关"`、`:503` 起的复用范围与窗口（`v-if="form.reuseEnabled === \'1\'"` 控制显隐）'),
                ('相关接口', '`POST /addStrategy`、`PUT /updateStrategy`（`FrameStrategyBo.reuseEnabled`）'),
                ('相关表', '`b_frame_strategy.reuse_enabled`（varchar 0/1）；`b_frame_task.reuse_enabled` 快照列'),
                ('业务术语映射', '「复用开关按钮」= `reuse_enabled` + `AFormSwitch`（直接对应）'),
                ('实现证据', '`strategy.vue:481-489` 复用开关 AFormSwitch 表单项；`:491` `v-if="form.reuseEnabled === \'1\'"` 才显示窗口与范围；`:940-968` 默认 `reuseEnabled: \'0\'`；`FrameReuseMatcher:38` 首判：策略为空或 `reuseEnabled` 不为 1 时直接 `return null`（该行源码即此判定，为避免表格竖线冲突此处转述）；`FrameStrategyBo` 字段 `reuseEnabled`'),
                ('存在的问题', '①开关与窗口两个字段共同决定一件事，组合出 4 种状态而只有 2 种有意义；②默认关闭意味着「配了窗口也不生效」，现场容易误判为功能失效；③任务快照里同样冗余存一份开关'),
            ],
            'plan': '''**数据层 / 口径**

1. 口径：复用是否生效由**图片复用时间**唯一决定——`0` = 不复用，`1~168` = 复用该小时窗口内的干净图。`reuse_enabled` 不再参与任何判定。
2. `b_frame_strategy.reuse_enabled` 列**本次不删**（`p9` 段 10 的历史列清理尚未执行，且删列不可逆）；在列注释上标注「已废弃，代码不再读取」：`ALTER TABLE b_frame_strategy MODIFY COLUMN reuse_enabled VARCHAR(1) DEFAULT '1' COMMENT '已废弃：复用由 reuse_window_hours 决定';`
3. 数据迁移：`UPDATE b_frame_strategy SET reuse_enabled = '1' WHERE is_deleted = '0';`（保证历史「关闭」行在删除开关后语义不丢——它们若窗口 >0 会开始复用，若窗口 =0 仍不复用；因此迁移同时把「原本关闭」的行窗口置 0：`UPDATE b_frame_strategy SET reuse_window_hours = 0 WHERE reuse_enabled = 0 AND is_deleted = 0;`，**这条必须在置 '1' 之前执行**）。
4. 字典：无。

**后端**

5. `FrameReuseMatcher.match(...)` 删除 `!"1".equals(strategy.getReuseEnabled())` 首判，改为 `if (strategy.getReuseWindowHours() == null || strategy.getReuseWindowHours() <= 0) return null;`。
6. `FrameStrategyBo` / `FrameStrategyVo` 删除 `reuseEnabled`；`FrameStrategy` 实体保留字段但标注 `@Deprecated`（与库列对齐，避免实体与表不一致）。
7. `FrameScheduleServiceImpl` 生成任务时不再写 `reuseEnabled` 快照（任务表列保留）。

**前端**

8. 删除 `strategy.vue:481-489` 的 `AFormSwitch` 整段。
9. 删除 `:491` 的 `v-if="form.reuseEnabled === \'1\'"`，让「图片复用时间」与「复用范围」始终可见（时间填 0 时范围下拉置灰并提示「不复用时范围不生效」）。
10. `:126-133` 复用列：`reuseWindowHours > 0` 显示 `{n} 小时 · {rangeName}`，否则显示「关」。
11. `toFormBo` 删除 `reuseEnabled` 默认值。

**兼容性**

12. 原本「开关关闭 + 窗口 5 分钟」的策略，迁移后窗口为 0，行为仍是不复用，语义等价。
13. 原本「开关打开」的策略，迁移后窗口保持，行为不变。
14. 老前端若仍提交 `reuseEnabled`，BO 已无该字段，Jackson 忽略，不报错。''',
            'design': {
                'action': '把「是否复用」与「复用多久」合并为一个可解释的数值字段，删除布尔开关（`APSD-10` 用定义消除非法组合、`APSD-06` 单一决策点）',
                'basis': '`APSD-10`（0 与正数已经完整定义行为，再加一个布尔字段只会造出 4 种组合里 2 种非法）、`APSD-04`（表单项越少越好）、`RF-06`（同一决策两个字段即重复）',
                'api': '接口暴露：一个 `reuseWindowHours`。隐藏实现：0 值语义、范围是否生效、任务快照怎么记，全部收敛在 `FrameReuseMatcher` 与 `FrameScheduleServiceImpl`。',
                'bound': '本次独占 `FrameReuseMatcher` 的首判与 `strategy.vue` 的开关表单项；`FrameStrategy` 实体的 `reuseEnabled` 保留为 `@Deprecated`（对齐未删的库列），不再参与判定；`reuseRange` 与 `REUSE（任务类型）` 不动。',
                'risk': '现象：原先靠开关关闭来「临时停用复用」的现场，删除开关后需要把时间填 0 才能达到同样效果，可能有人没改就继续复用。触发条件：迁移脚本未执行到位。缓解：迁移脚本第 3 步先把「关闭行」的窗口置 0 再统一置为 1 后执行并核对「窗口 = 0 的行数等于原开关关闭行数」。观察指标：迁移后复用任务数占抽帧任务数的比例是否与迁移前持平。',
            },
            'twice': [
                ('「不想复用」怎么表达',
                 '复用时间填 0 表示不复用（时间字段是唯一开关）',
                 '保留开关，只是把它从表单挪到列表行内的开关',
                 '采用 A：需求明确要删开关按钮，挪到列表行内仍是开关；0 值语义与 R1 的下限调整天然配套',
                 '`APSD-10`、`APSD-04`'),
                ('`reuse_enabled` 库列怎么处置',
                 '保留列并标注废弃，代码不再读',
                 '本需求内直接删列',
                 '采用 A：删列不可逆，且 p9 段 10 的历史列清理尚未执行，集中清理比零散删列更安全；实体保留 `@Deprecated` 字段保证实体与表一致',
                 '`APSD-12`、`APSD-17`'),
                ('时间填 0 时复用范围下拉是否隐藏',
                 '保留可见但置灰，并提示「不复用时范围不生效」',
                 '隐藏范围下拉',
                 '采用 B 的变体（置灰 + 提示）：隐藏会让用户不知道有这个配置项，置灰保留可发现性同时明确失效；最终取「保留 + 置灰 + 提示」',
                 '`APSD-05`、`APSD-09`'),
            ],
            'rf': [
                ('RF-01', '浅模块', '无', '删除动作'),
                ('RF-02', '信息泄露', '无', '判定条件仍只在 `FrameReuseMatcher`'),
                ('RF-04', '过度暴露', '无（收窄）', '对页面暴露的字段少一个'),
                ('RF-06', '重复', '无（消除）', '「要不要复用」与「复用多久」合并'),
                ('RF-09', '注释重复了代码', '有（需清理）', '开关相关注释随表单项删除'),
                ('RF-11', '模糊的名称', '无（消除）', '`reuseEnabled` 不再作为业务字段名出现在页面上'),
            ],
            'ddd': [
                ('上下文归属', '抽帧策略上下文，边界落在 `FrameReuseMatcher` 与策略页面', '`DDD-01`'),
                ('统一语言', '「不复用」的正式说法是「图片复用时间填 0」，不再有「开关关闭」这一说法，登记第七章术语表', '`DDD-02`'),
                ('切分方式', '按能力切（复用判定属策略上下文内的领域服务）', '`DDD-12`、`DDD-23`'),
                ('实体与值对象', '`reuseWindowHours` 为策略属性；0 是值而非状态，因此不需要状态枚举', '`DDD-08`、`DDD-09`'),
                ('聚合与事务边界', '不改变策略保存事务；迁移脚本独立', '`DDD-13`'),
                ('对外映射', '不涉及外部系统对接', '`DDD-27` ~ `DDD-31`'),
                ('核心域判定', '复用策略影响抽帧成本与告警时效，属核心域配置，必须有唯一可解释表达', '`DDD-34`、`DDD-35`'),
                ('接口质量', '接口不再暴露布尔开关，不变量「0=不复用」由 Matcher 断言；页面不自行判断是否复用', '`DDD-16` ~ `DDD-18`'),
                ('落地位置', '`framestrategy/support/FrameReuseMatcher.java:36-42`、`domain/FrameStrategy.java`、`domain/bo/FrameStrategyBo.java`、`domain/vo/FrameStrategyVo.java`、`strategy.vue:481-489/491/126-133`、`sql/p25_batch10_frame_reuse.sql`', '全部'),
            ],
            'ddd_s': [
                ('DDD-S-01', '贫血模型 + 过程脚本', '无', '不新增模型'),
                ('DDD-S-02', '概念多义', '无（消除）', '「复用」不再有两个表达'),
                ('DDD-S-03', '跨聚合 / 多表同步事务', '无', '不涉及'),
                ('DDD-S-04', '外部模型泄露', '无', '不涉及外部对接'),
                ('DDD-S-05', '按技术层切模块', '无', '按能力切分'),
            ],
            'code': [
                ('表变更', '`sql/p25_batch10_frame_reuse.sql` 追加：`reuse_enabled` 注释标废弃、关闭行窗口置 0、开关统一置 1（顺序固定）'),
                ('实体 / BO / VO', '`FrameStrategyBo` / `FrameStrategyVo` 删 `reuseEnabled`；`FrameStrategy` 保留字段标 `@Deprecated`'),
                ('业务逻辑', '`FrameReuseMatcher` 首判改为按 `reuseWindowHours <= 0` 返回 null；`FrameScheduleServiceImpl` 不再写开关快照'),
                ('接口', '`addStrategy` / `updateStrategy` 入参/返回体删 `reuseEnabled`'),
                ('前端页面', '`strategy.vue:481-489` 删开关、`:491` 去 `v-if`、`:126-133` 列文案改按小时、`toFormBo` 删默认值'),
                ('前端 API / 类型', '`strategyTypes.ts` 删 `reuseEnabled`'),
                ('模块落地位置', '`DDD-01` → `FrameReuseMatcher`；`DDD-16` → BO 字段收窄；`DDD-13` → 迁移脚本顺序'),
            ],
            'accept': '''1. 打开抽帧策略配置弹窗，不再有「复用开关」，只有「图片复用时间（小时）」与「复用范围」。
2. 把时间填 0 保存后，列表复用列显示「关」，该策略下一轮抽帧不产生 `REUSE` 任务。
3. 把时间填 2 保存后，列表显示「2 小时 · 同设备」，窗口内干净图可被复用。
4. 时间填 0 时，复用范围下拉可见但置灰，并提示「不复用时范围不生效」。
5. 迁移后核对：原先开关关闭的策略 `reuse_window_hours` 全为 0；原先开关打开的保持原换算值；不存在「开关关闭但窗口 >0」的行。
6. 老前端提交带 `reuseEnabled` 的请求不报错，且不影响保存结果。
7. 数据库中 `reuse_enabled` 列仍存在且注释为「已废弃」。''',
            'state': {
                'status': '待开发',
                'adjust': '待回填（代码未开始，第六章 6.1 第 1/2/6/7/11 项在开发完成后执行）',
                'date': '2026-12-07',
                'impl': '未开始',
                'note': '必须与 R1 同批上线；迁移脚本第 3 步的两条 UPDATE 顺序不可颠倒',
            },
            'ali': ALI,
            'cc': CC,
            'verify': [
                ('编译', '`mvn -o -q -DskipTests compile -pl ruoyi-modules/ruoyi-business -am`', '待开发后执行'),
                ('单元测试', '`mvn -o test -pl ruoyi-modules/ruoyi-business -Dtest=FrameReuseMatcherTest`', '待开发后执行（重点覆盖 0 小时）'),
                ('前端类型检查', '`npx vue-tsc --noEmit -p tsconfig.json`', '待开发后执行'),
                ('迁移核对', '统计「窗口 = 0 的行数」与迁移前「开关关闭的行数」是否相等', '待开发后执行'),
            ],
            'regress': [
                ('受影响的既有需求', 'R1（同字段组，本需求是其语义延伸）'),
                ('受影响的口径', '功能说明书 5.1「复用开关口径」→ 改为「复用时间 0 值口径」'),
                ('受影响的功能说明书章节', '第五章 5.1（字段表删 `reuseEnabled`、业务规则改写）、第二章 2.1（BO/VO 字段）、第八章（废弃列登记）'),
                ('冲突判定', '取代 → 原「开关控制复用」的口径被「时间 0 值控制复用」取代，旧描述必须删除'),
                ('旧条目处置', '在 5.1 字段表删除 `reuseEnabled` 行，业务规则改为按 `reuse_window_hours` 判定；第八章追加一条「`reuse_enabled` 已废弃待清理」'),
                ('影响面检查', '字段与校验：删 1 个字段；状态机：无；触发条件：复用判定条件变化（由开关改为 >0）；接口：入参/返回体收窄；权限：无；字典枚举：无；SQL：1 个脚本（与 R1 同一文件）；前端入口：少一个表单项；导入导出：无；定时任务：无'),
            ],
        },
        {
            'no': 'R3',
            'name': '补齐图片复用规则说明并让实现与说明一致',
            'understand': (
                '业务方要一份能讲清楚的「图片复用规则」，并且要求实现与说明一致。\n\n'
                '现状是规则散落在三处：`FrameReuseMatcher` 的代码注释、页面 tooltip、功能说明书只有一句「窗口内可直接复用其他任务的同一帧」——谁也说不出「哪些图能被复用、复用了还用不用重新识别、跨分组跨节点能不能复用、同一张图会不会被同一算法反复识别」。\n\n'
                '要解决的问题是**规则不可解释**：调参的人不知道把窗口调大有什么副作用，排查的人不知道复用图是否已经识别过，最后只能回到代码里读。\n\n'
                '边界：本需求做三件事——①在功能说明书 5.1 补一节完整的《图片复用规则》（7 条可判定规则）；②把实现里两处与规则不符的地方改对：同分组范围只取主分组（多分组设备会「横跳」）、复用时不校验源图是否存在（可能复用一张已被清理的图）；③补一条原文明确但实现完全缺失的判定——**同算法不得复用自己产出的图**（原文「该图片可以被其他抽帧任务复用，但是本算法不能进行复用」）。不改范围枚举、不改任务表结构。'
            ),
            'current': [
                ('相关页面/入口', '`strategy.vue` 复用相关表单项的 tooltip、列表「复用」列；文档侧为功能说明书 5.1'),
                ('相关接口', '无新增（只读规则说明 + 判定逻辑修正）'),
                ('相关表', '`b_frame_strategy`（三列复用配置）、`b_frame_grab_record`（被复用的源图，27 列）、`b_frame_task`（`taskType=2`、`reuseOfRecordId`、`reuseImagePath`）'),
                ('业务术语映射', '「图片复用规则逻辑」= `FrameReuseMatcher` 命中条件 + 调度分支（部分实现，未成文）'),
                ('实现证据', '`FrameReuseMatcher:36-60` 首判与窗口；`:62-96` 范围（DEVICE→`List.of(deviceId)`、GROUP→`groupIds.get(0)` 单主分组、ALL→空列表不限设备）；`:98-147` `findLatest` 条件 `success=1 + aiSuccess=1 + aiHasAlarm=0 + grabTime >= windowStart`、`orderByDesc(grabTime)`、`getOne(false)`；`describeHit` 文案；`FrameScheduleServiceImpl:236-262` 命中生成 `FrameTaskTypeEnum.REUSE` 任务（写 `reuseOfRecordId/frameNo/grabTime/reuseImagePath`，`round.reuseCount+1`），未命中才解析取流地址；本地盘不互通，跨节点复用不做'),
                ('存在的问题', '①规则未成文，只有零散注释；②GROUP 范围只取 `groupIds.get(0)`，多分组设备每轮的主分组若不同会命中不同图，调度结果不可复现；③`findLatest` 不校验 `imageKeepDays` 与图片规格（宽高/质量），可能命中一张已被清理的路径或与当前策略规格不符的图；④任务写 `reuseImagePath` 但不确认文件是否存在；⑤原文「本算法不能进行复用」在实现里没有任何落点——`findLatest` 不带 `algo_name` 条件，同一算法可以反复复用它自己产出的同一张图'),
            ],
            'plan': '''**数据层 / 口径**

1. 无表变更。在功能说明书 5.1 新增小节「图片复用规则」，成文如下（实现必须逐条对齐）：
   1. **触发条件**：仅当图片复用时间 `> 0` 时才可能复用（0 表示不复用）。
   2. **窗口**：取 `[now - 复用时间, now]` 内抓取的图；超出窗口不复用。
   3. **干净图定义**：源图必须 `success = 1`（取流成功）、`ai_success = 1`（识别成功）、`ai_has_alarm = 0`（未产生告警）。三者缺一不可——已告警的图一律不复用，否则同一火情会被算两次。
   4. **范围**：`同设备` 只在该设备的历史图里找；`同分组` 只在该设备**当前所属分组的全部成员设备**里找；`全部设备` 不限制设备。
   5. **取值**：范围内满足 1~4 的图中取 `grabTime` 最新的一张，只取一张。
   6. **算法口径（同算法不复用）**：源图的 `algo_name` 若出现在**本次任务的算法集合**里，该图不得被复用（原文「该图片可以被其他抽帧任务复用，但是本算法不能进行复用」）——同一算法对同一帧反复识别只会得到同一结论，纯属浪费调用；不同算法的源图可复用，复用后仍按当前策略的算法重新识别，识别出火情照样生成告警，因此**不需要**在 `b_frame_grab_record` 上按算法维度记「已识别过」，也不做「换个算法就跳过」的跨算法去重。
   7. **落盘与跨节点**：复用的源图必须仍在执行端本地磁盘上（复用不复制文件、不跨节点传输）；若源图已被保留天数清理，本轮视为未命中，正常取流。

**后端**

2. `FrameReuseMatcher.match` 的范围计算修正为：`GROUP` 取该设备**全部**所属分组（`groupIds` 全量），而不是 `groupIds.get(0)`；范围内设备按 `device_id` 去重，避免同一设备被多分组重复计入。
3. `findLatest` 的取数方式改为「先按窗口 + 干净图条件 `list` 出候选，再在内存里过滤，最后取 `grabTime` 最新一张」，新增三个过滤条件：①源图 `algo_name` 不在本次任务的算法集合内（原文「本算法不能进行复用」，实现上不把多值 `algo_names` 逗号串拼进 SQL，避免 `like` 误命中）；②源图 `image_url` 非空且执行端本地可读（存在性检查失败则视为未命中并打 `log.debug`）；③源图规格可与当前策略不同（复用不重新编码），但**必须在任务行记录源图规格**，便于事后核对（不改表，`frameNo` 已足够定位）。
4. 命中后任务行同时写 `reuseWindowHours` 快照（与 R1 同批），并保留 `reuseOfRecordId` 与 `reuseImagePath`。

**前端**

5. 复用相关 tooltip 改写为与规则一致的表述：「窗口内取流成功、识别成功且未告警的最新一张图可被复用；复用仍会按当前算法重新识别」。
6. 列表「复用」列如为 `REUSE` 任务（调度明细页），在「任务类型」列旁提供 tooltip「复用图来源于记录 #id」。

**文档**

7. 功能说明书 5.1 的 5.1.7 业务规则新增 RULE-FR-23~29 七条（对应上面 7 条规则），并在 5.1.8 术语表新增「干净图」「复用命中」两个词。
8. 第八章「已知边界」登记：跨节点复用不做；复用图被清理后不命中；同算法不复用（源图算法与本次任务算法集合有交集则排除），但不对同一帧做「换个算法就跳过」式的跨算法去重。''',
            'design': {
                'action': '把隐式规则显式化为 7 条可判定规则，并让实现逐条对齐（`APSD-02` 复杂度放在能被解释的地方、`APSD-06` 规则唯一处）',
                'basis': '`APSD-02`（规则若不写在能被读到的地方，就只能靠读代码）、`APSD-06`（规则与实现只能有一处不一致的可能）、`RF-02`（范围计算不能有两套：页面说同分组、代码只取主分组）、`DDD-02`（统一语言：干净图、复用命中）',
                'api': '接口暴露：不新增接口。隐藏实现：什么算干净图、范围怎么展开、源图是否存在，全部在 `FrameReuseMatcher` 内部，页面只负责展示与配置。',
                'bound': '本次独占 `FrameReuseMatcher` 的范围展开与存在性检查、`FrameScheduleServiceImpl` 的复用分支快照写入；`FrameReuseRangeEnum` 与三列配置不动；文档独占 5.1 新增小节。',
                'risk': '现象：改成「全部所属分组」后，多分组设备的复用命中率上升，可能复用到另一个分组场景的图。触发条件：设备同时属于生产区与生活区两个分组。缓解：命中后把源的 `deviceCode` 与分组写进任务行日志；规则第 4 条明确「同分组 = 当前所属分组全部成员」，若现场不接受，可改为「只取主分组」并把规则写清（二选一必须写进文档）。观察指标：复用命中率、复用后告警率。',
            },
            'twice': [
                ('GROUP 范围用主分组还是全部所属分组',
                 '用全部所属分组（`groupIds` 全量）',
                 '只取主分组（现状 `groupIds.get(0)`）',
                 '采用 A：现状的问题不是「取主分组」本身，而是主分组顺序不稳定导致命中结果不可复现；A 让范围与「设备属于哪些分组」这一事实一致，规则可解释。若现场确实只希望按一个分组复用，可改 B 但必须固定「主分组」的定义（按分组 id 最小）——本档不选 B',
                 '`APSD-06`、`DDD-02`'),
                ('源图被清理后是否回退取流',
                 '视为未命中，正常取流',
                 '视为失败，跳过本轮',
                 '采用 A：复用是优化而非必需，源图没了就应该正常抽帧，不能让优化失败演变成任务失败',
                 '`APSD-12`、`APSD-10`'),
                ('同算法能否复用自己产出的图',
                 '不能（原文口径）：源图 `algo_name` 在本次任务算法集合内则排除',
                 '能（不按算法限制，任意干净图都可复用）',
                 '采用 A：这是 1207 原文写明的口径（「本算法不能进行复用」），且同一算法对同一帧反复识别不产生新结论、只增加调用；B 会让「复用」变成同一算法的自循环，与原文冲突',
                 '`APSD-02`、`APSD-17`'),
            ],
            'rf': [
                ('RF-01', '浅模块', '无', '规则集中在 Matcher，未新增类'),
                ('RF-02', '信息泄露', '无（改善）', '范围展开与存在性检查只在 Matcher'),
                ('RF-04', '过度暴露', '无', '不新增可配置项（规则不是配置）'),
                ('RF-06', '重复', '无（消除）', '「同分组」不再有两套解释'),
                ('RF-09', '注释重复了代码', '有（需改写）', '`FrameReuseMatcher` 现有注释是规则的唯一载体，改写为指向文档小节并只解释「为什么」'),
                ('RF-11', '模糊的名称', '无（改善）', '「干净图」在文档与代码注释里统一'),
            ],
            'ddd': [
                ('上下文归属', '抽帧策略上下文（复用判定属其领域服务），规则说明属策略上下文文档', '`DDD-01`'),
                ('统一语言', '新增「干净图」（取流成功、识别成功、未告警）与「复用命中」（本轮采用历史图）两个词，登记第七章术语表', '`DDD-02`'),
                ('切分方式', '按能力切（复用判定是策略能力的一部分，不独立成模块）', '`DDD-12`、`DDD-23`'),
                ('实体与值对象', '`FrameGrabRecord` 是被读取的实体（跨 `fire.frame` 包）；本轮不修改它，只按其列做判定', '`DDD-08`、`DDD-09`'),
                ('聚合与事务边界', '复用命中后与任务入库同一事务（`FrameScheduleServiceImpl` 的轮次写入），不跨聚合', '`DDD-13`'),
                ('对外映射', '跨模块读取 `fire.frame` 的 `FrameGrabRecord` 属「共享内核式」读取，规则翻译留在 Matcher，不把 `fire.frame` 的列名泄露给页面', '`DDD-27` ~ `DDD-31`'),
                ('核心域判定', '复用直接影响抽帧成本与告警时效，属核心域；规则必须可判定、可复现', '`DDD-34`、`DDD-35`'),
                ('接口质量', '接口不变；规则以「7 条可判定断言」形式定义，每条都能被一个测试用例验证', '`DDD-16` ~ `DDD-18`'),
                ('落地位置', '`framestrategy/support/FrameReuseMatcher.java:36-147`、`framestrategy/service/impl/FrameScheduleServiceImpl.java:236-262`、`strategy.vue` tooltip、`功能说明书.md` 5.1 新增小节', '全部'),
            ],
            'ddd_s': [
                ('DDD-S-01', '贫血模型 + 过程脚本', '无', '不新增模型'),
                ('DDD-S-02', '概念多义', '无（消除）', '「同分组」与「干净图」唯一化'),
                ('DDD-S-03', '跨聚合 / 多表同步事务', '无', '只读判定 + 本聚合内写任务'),
                ('DDD-S-04', '外部模型泄露', '有（已处置）', '`FrameGrabRecord` 的列只在 Matcher 内使用'),
                ('DDD-S-05', '按技术层切模块', '无', '按能力切分'),
            ],
            'code': [
                ('表变更', '无（复用任务快照沿用 `reuse_window_hours`，与 R1 同批）'),
                ('实体 / BO / VO', '无新增；`FrameReuseMatcher` 内部逻辑调整'),
                ('业务逻辑', '`FrameReuseMatcher.match` 范围改为全部所属分组并按设备去重；`findLatest` 命中后做源图存在性检查'),
                ('接口', '无'),
                ('前端页面', '`strategy.vue` 复用 tooltip 文案；`schedule.vue` 任务类型 tooltip'),
                ('前端 API / 类型', '无'),
                ('模块落地位置', '`DDD-02` → 第七章术语表与 5.1.8；`DDD-27` → `FrameReuseMatcher` 内的列访问；`DDD-16` → 7 条规则对应 7 个测试'),
            ],
            'accept': '''1. 功能说明书 5.1 存在「图片复用规则」小节，包含 7 条编号规则，措辞与实现一致（逐条可在代码中找到落点）。
2. 设备同时属于分组 A 与分组 B 时，两个分组内都有干净图，本轮复用命中取 `grabTime` 最新的那一张（不再因为主分组顺序而随机）。
3. 窗口外（超出复用时间）的干净图不被复用，本轮正常取流。
4. 已有告警的图（`ai_has_alarm = 1`）不被复用，即使它在窗口内且更近。
5. 源图路径已被清理时，本轮视为未命中并正常取流，任务状态为已完成而非失败。
6. 复用任务仍按当前策略算法执行识别：若复用图被识别出火情，正常生成告警。
8. 同一算法在窗口内抽过一张干净图，下一轮仍用同一算法时**不得复用它**（本轮正常取流）；把任务算法换成另一个算法后，该图可被复用。
7. 页面 tooltip 与文档规则表述一致，不再出现「复用其他任务的同一帧」这类不完整说法。''',
            'state': {
                'status': '待开发',
                'adjust': '待回填（代码未开始，第六章 6.1 第 1/6/7/9/10/11 项在开发完成后执行）',
                'date': '2026-12-07',
                'impl': '未开始',
                'note': '文档部分可先行：先把 7 条规则写进功能说明书 5.1，再按规则改代码，避免实现先行导致文档追不上',
            },
            'ali': ALI,
            'cc': CC,
            'verify': [
                ('编译', '`mvn -o -q -DskipTests compile -pl ruoyi-modules/ruoyi-business -am`', '待开发后执行'),
                ('单元测试', '`mvn -o test -pl ruoyi-modules/ruoyi-business -Dtest=FrameReuseMatcherTest`', '待开发后执行（7 条规则各一条用例，外加多分组去重一条）'),
                ('前端类型检查', '`npx vue-tsc --noEmit -p tsconfig.json`', '待开发后执行'),
                ('文档核对', '`python -X utf8 _chk.py` 与人工比对 7 条规则与代码落点', '待开发后执行'),
            ],
            'regress': [
                ('受影响的既有需求', 'R1、R2（同字段组，规则里引用了复用时间与 0 值语义）'),
                ('受影响的口径', '功能说明书 5.1「图片复用」从一句话扩为 7 条规则；「同分组」的范围口径改变'),
                ('受影响的功能说明书章节', '第五章 5.1（新增小节 + 业务规则 7 条 + 术语 2 个）、第八章（新增 3 条已知边界）'),
                ('冲突判定', '需调整 → 原「只取主分组」的实现与「同分组 = 该设备所属分组」的新口径冲突，按本需求修正实现'),
                ('旧条目处置', '在 5.1 业务规则里替换关于复用的单条描述；8.x 已知边界追加跨节点、清理后不命中、同算法不复用三条'),
                ('影响面检查', '字段与校验：无；状态机：无；触发条件：复用命中范围扩大；接口：无；权限：无；字典枚举：无；SQL：无；前端入口：仅 tooltip 文案；导入导出：无；定时任务：调度逻辑内部分支调整'),
            ],
        },
    ],

    'review': [
        ('2026-12-07', '需求提出人 + 抽帧策略开发 + 测试（3 人）', 'R1', '无',
         '单位改小时后历史 5 分钟怎么办', '迁移按「不足 1 小时取 1 小时」并留档核对；上限 168 小时，超出截断',
         '通过（`APSD-02` 单位贴近现场语言、`APSD-12` 边界显式）', '通过（`DDD-09` 属性而非值对象，`DDD-06` 无新增概念）', '功能说明书 5.1'),
        ('2026-12-07', '需求提出人 + 抽帧策略开发 + 测试（3 人）', 'R2', '无',
         '删开关后如何表达「不复用」', '复用时间填 0；迁移脚本先置 0 再统一置 1，顺序不可颠倒',
         '通过（`APSD-10` 用定义消除非法组合）', '通过（`DDD-02` 「不复用=时间 0」统一语言）', '功能说明书 5.1'),
        ('2026-12-07', '需求提出人 + 抽帧策略开发 + 测试（3 人）', 'R3', '无',
         '同分组范围是否改为全部所属分组', '改为全部所属分组并按设备去重；若现场要求只取主分组需固定主分组定义，本档不选',
         '通过（`APSD-06` 规则唯一处、`RF-02` 消除两套范围计算）', '通过（`DDD-27` 跨模块只读、`DDD-02` 新增两术语）', '功能说明书 5.1'),
    ],

    'dispose': [
        ('2026-12-07', '无', '不涉及', 'R1、R2、R3 均为首次登记。R2 在台账登记「取代 R1（同一字段组）」，实际是 R1 的语义延伸而不作废 R1 的验收点，因此不合并', '—'),
    ],

    'close': {
        'rows': [
            ('1', '新增业务模块章节', '第五章 5.1', '不涉及', '三条都在「抽帧策略配置」章节内调整，R3 只在该节内新增「图片复用规则」小节'),
            ('2', '模块与代码索引总览（含设计参考列）', '第二章 2.1', '待回填', 'R1/R2 字段改名与删除，需同步 2.1 的方段索引'),
            ('3', '业务术语与实现名称索引', '第二章 2.4', '待回填', '新增「干净图」「复用命中」，删除「复用开关」'),
            ('4', '总体数据流', '第一章', '待回填', '复用分支需在调度数据流里画出「命中→生成 REUSE 任务」这一跳'),
            ('5', '公共支撑（配置项、常量）', '第三章', '待回填', '`FrameConstants` 删 `REUSE_WINDOW_DEFAULT_MINUTES`、增 `HOUR_MILLIS` 与 `REUSE_WINDOW_DEFAULT_HOURS`'),
            ('6', '模块设计要点与落地位置证据', '第五章 5.1.9', '待回填', '三条的 `DDD-01`、`DDD-16`、`DDD-27` 需落到 5.1.9 设计要点表'),
            ('7', '关键口径清单（唯一处 + 唯一持有者）', '附 B', '待回填', '新增「复用窗口单位=小时」「0=不复用」「干净图三条件」「同分组=全部所属分组」「同算法不复用」五条口径，持有者均为 `FrameReuseMatcher`'),
            ('8', '被取代的旧口径从正文删除', '相应章节', '待回填', '5.1 中「复用开关」「1~60 分钟」「只取主分组」三处描述必须删除而非标注废弃'),
            ('9', '设计核对结论', '第七章 4', '待回填', '三条各需补 DDD 行核对结论'),
            ('10', '已知边界与待办', '第八章', '待回填', '登记跨节点复用不做、源图被清理不命中、同算法不复用、不做「换算法跳过」式跨算法去重、`reuse_enabled` 废弃列待清理'),
            ('11', '变更留痕加一行', '说明书文首', '待回填', '开发完成后加一行：复用时间改小时、删除复用开关、补齐复用规则'),
        ],
        'verdict': '待回填（文档部分可先回填（R3 的 7 条规则可先写入 5.1），代码完成后补齐其余项；未回填前台账不得置「已完成」）',
        'date': '2026-12-07',
        'reviewer': '通道抽帧策略开发 + 测试',
        'block': '无阻塞项。三项口径已由需求提出人 2026-12-08 确认：①「不想复用」用复用时间填 0 表达（接受）；②历史 5 分钟迁移为 1 小时、窗口由 5 分钟放大到 60 分钟（接受）；③「同分组」范围展开为设备所属的全部分组（接受）',
        'hist': [
            ('R1', '否（待回填）', '功能说明书 5.1 / 第三章', '复用单位改小时，迁移与常量调整'),
            ('R2', '否（待回填）', '功能说明书 5.1 / 第八章', '删除复用开关，0 值表达不复用，废弃列登记'),
            ('R3', '否（待回填）', '功能说明书 5.1 新增小节 / 第七章', '7 条复用规则成文，实现对齐（全部所属分组 + 存在性检查 + 同算法不复用）'),
        ],
    },

    'terms': [
        ('抽帧策略配置', '抽帧策略的配置页面（`strategy.vue`，菜单 3060，path `strategy`）', 'R1/R2/R3', '策略配置'),
        ('图片复用时间', '策略里配置的复用窗口，单位小时，`0~168`，`0` 表示不复用', 'R1/R2', '复用窗口、reuse_window_hours'),
        ('复用开关', '已删除的布尔开关（原 `reuse_enabled`），其语义并入图片复用时间', 'R2', 'reuseEnabled'),
        ('干净图', '取流成功、识别成功、且未产生告警的历史帧（`success=1` 且 `ai_success=1` 且 `ai_has_alarm=0`）', 'R3', '可复用图'),
        ('复用命中', '本轮调度不取流，直接采用窗口内某张干净图生成 `REUSE` 任务', 'R3', '命中复用、复用取图'),
        ('复用范围', '可选同设备 / 同分组 / 全部设备三种之一，决定在哪些设备的历史图里找', 'R1/R3', 'reuseRange'),
        ('同算法不复用', '源图由哪个算法产出，就不能再被该算法使用；复用只允许跨算法发生（原文「本算法不能进行复用」）', 'R3', '本算法不能进行复用'),
    ],

    'ops': {
        '1': [
            ('SQL/DDL', '`sql/p25_batch10_frame_reuse.sql`（列改名 + 值换算 + 废弃列注释 + 关闭行置 0）', '按脚本内顺序分段执行，执行前备份 `b_frame_strategy`', '必做', 'DBA/开发', '待执行'),
            ('字典', '无', '无', '无需', '—', '无需'),
            ('工作流定义', '无', '无', '无需', '—', '无需'),
            ('后端', '`ruoyi-modules/ruoyi-business`（FrameStrategy/BO/VO、FrameReuseMatcher、FrameConstants、FrameScheduleServiceImpl、FrameTask）', '`mvn -o -DskipTests package -pl ruoyi-modules/ruoyi-business -am`', '必做', '开发/运维', '待发布'),
            ('前端', '`plus-ui`（strategy.vue、strategyTypes.ts、schedule.vue tooltip）', '`pnpm build:prod`', '必做', '前端/运维', '待发布'),
            ('配置/外部系统', '无', '无', '无需', '—', '无需'),
            ('文档', '`.doc/项目信息/需求管理/设计/通道抽帧策略/功能说明书.md`（5.1 新增小节）', '无需工具，直接维护', '必做', '需求/开发', '待执行'),
        ],
        '2': [
            ('备份策略表', '`CREATE TABLE b_frame_strategy_bak_20261207 AS SELECT * FROM b_frame_strategy`', '备份表行数与原表一致', '先备份再执行 DDL'),
            ('确认无正在执行的调度轮次', '查看 `b_frame_schedule_round` 最新一行的 `end_time`', '最新轮次已结束', '等待或暂停 SnailJob'),
            ('确认旧列无其它读取方', '全仓检索 `reuse_window_minutes` 与 `reuseEnabled`', '仅本批改动点残留', '先清理其它引用再执行'),
            ('后端与前端版本', '对比发布版本号与 commit', '同一批次，后端先发', '调整发布顺序'),
        ],
        'backup': ('必做：`b_frame_strategy` 需备份（`CREATE TABLE b_frame_strategy_bak_20261207 AS SELECT * FROM b_frame_strategy`），因为本需求改列名并换算值，属不可逆 DDL。`b_frame_task` 不改结构（只新增可空列），可不备份。'),
        '3': '''**本需求涉及数据库变更**，脚本 `sql/p25_batch10_frame_reuse.sql`，按以下顺序执行（不可跳步）：\n\n```sql\n-- 步骤 0：备份（必须）\nCREATE TABLE b_frame_strategy_bak_20261207 AS SELECT * FROM b_frame_strategy;\n\n-- 步骤 1：先把「原本开关关闭」的策略窗口置 0（保证语义不丢）\nUPDATE b_frame_strategy SET reuse_window_minutes = 0 WHERE reuse_enabled = 0 AND is_deleted = 0;\n\n-- 步骤 2：列改名，保留旧值（此时列名已是小时，但值仍是分钟）\nALTER TABLE b_frame_strategy CHANGE COLUMN reuse_window_minutes reuse_window_hours INT NOT NULL DEFAULT 1 COMMENT '图片复用时间（小时，0 表示不复用）';\n\n-- 步骤 3：按旧分钟值换算为小时（不足 1 小时取 1，0 保持 0，超 168 截断）\nUPDATE b_frame_strategy\nSET reuse_window_hours = CASE\n    WHEN reuse_window_hours <= 0 THEN 0\n    WHEN reuse_window_hours > 10080 THEN 168\n    ELSE GREATEST(1, CEIL(reuse_window_hours / 60))\n  END\nWHERE is_deleted = '0';\n\n-- 步骤 4：开关统一置 1 并标注废弃\nUPDATE b_frame_strategy SET reuse_enabled = '1' WHERE is_deleted = '0';\nALTER TABLE b_frame_strategy MODIFY COLUMN reuse_enabled VARCHAR(1) DEFAULT '1' COMMENT '已废弃：复用由 reuse_window_hours 决定';\n\n-- 步骤 5：任务表加快照列（可空，历史行为空）\nALTER TABLE b_frame_task ADD COLUMN reuse_window_hours INT DEFAULT NULL COMMENT '生成时的复用时间快照（小时）';\n\n-- 步骤 6：核对\nSELECT reuse_window_hours, COUNT(1) FROM b_frame_strategy WHERE is_deleted = '0' GROUP BY reuse_window_hours;\nSELECT COUNT(1) FROM b_frame_strategy WHERE is_deleted = '0' AND reuse_window_hours = 0;\n```\n\n注意事项：1. 步骤 2 之后、步骤 3 之前，列里的值仍是分钟，**此期间不要发布新后端**，否则会把 30 当成 30 小时；2. 步骤 1 与步骤 4 顺序不可颠倒；3. 只影响当前租户数据；4. 失败恢复：用备份表回灌 `b_frame_strategy` 后回退代码版本。''',
        '4': '''**本需求不修改字典**。\n\n说明：复用范围（`DEVICE`/`GROUP`/`ALL`）是后端枚举 `FrameReuseRangeEnum` 的字符串码，页面下拉来自枚举转换，不经字典；复用时间与开关都是数值/布尔配置，无字典项。''',
        '5': '''**本需求不修改工作流**。\n\n说明：抽帧调度由 SnailJob 的 `frameGrabJob` 触发，不经过流程引擎，因此无 flowCode、无 JSON 导入与发布动作。''',
        '6': [
            ('后端', '`ruoyi-modules/ruoyi-business` 打包后替换 `ruoyi-admin` 依赖', '本批 commit', '`frame.reuse` 相关无 yml 变更', '是', '2'),
            ('前端', '`plus-ui` 构建产物 `dist`', '本批 commit', '无', '不涉及', '3'),
            ('SQL', '`sql/p25_batch10_frame_reuse.sql`', '按 8.3 的步骤 0~6 执行', '无', '必做', '1'),
            ('配置中心', '无', '无', '无', '否', '—'),
            ('文档', '功能说明书 5.1 新增小节', '直接维护', '无', '否', '4'),
        ],
        '7': '''1. 进入维护窗口，暂停 SnailJob 的 `frameGrabJob`（避免调度中途读到「列已改名但值仍是分钟」的中间态）。\n2. 备份 `b_frame_strategy`（8.2 第 1 项）。\n3. 执行 8.3 的步骤 0~1（关闭行窗口置 0）。\n4. 执行步骤 2~3（列改名 + 换算）。\n5. 执行步骤 4~5（开关置废弃 + 任务表加列），并执行步骤 6 核对。\n6. 发布后端（字段改名 + Matcher 改为按小时与 0 值判定）。\n7. 发布前端（表单项改名、删开关、列文案）。\n8. 恢复 `frameGrabJob`，执行 8.8 验证 1~8 项。\n\n说明：SQL 必须在后端发布之前完成——后端不认识旧列名，若先发后端会让策略查询直接报错。''',
        '8': [
            ('1', 'SQL/字段', '执行步骤 6 的两条核对查询，并 `SHOW COLUMNS FROM b_frame_strategy LIKE \'reuse%\'`', '列名已是 `reuse_window_hours`，`reuse_enabled` 注释含「已废弃」', '待执行'),
            ('2', '字典/枚举', '检查复用范围下拉', '仍为同设备/同分组/全部设备三项', '待执行'),
            ('3', '工作流版本', '不涉及（本需求不改工作流）', '无变化', '待执行'),
            ('4', '权限与待办分派', '用策略管理岗账号打开策略页；用无权账号直调 `addStrategy`', '前者正常，后者 403', '待执行'),
            ('5', '页面正向场景', '新建一条策略填 2 小时、范围同设备并保存；再打开修改', '表单项与列文案均为小时，开关已消失，回显正确', '待执行'),
            ('6', '接口/数据边界', '直调 `updateStrategy` 提交 `reuseEnabled` 与 `reuseWindowHours=0`', '不报错；策略窗口为 0；下一轮不产生 REUSE 任务', '待执行'),
            ('7', '历史数据兼容', '随机抽 3 条历史策略核对 `reuse_window_hours` 与备份表的分钟换算关系', '换算一致（5→1、90→2、1440→24）', '待执行'),
            ('8', '日志与监控', '观察 2 轮调度的 `log.info("抽帧调度完成…")` 行', '复用数与改动前量级相当，无异常报错', '待执行'),
        ],
        '9': [
            ('SQL/DDL', '列改名或换算错误导致策略窗口异常', '用 `b_frame_strategy_bak_20261207` 回灌，再执行反向 `CHANGE COLUMN reuse_window_hours reuse_window_minutes INT DEFAULT 5` 与反向换算（小时 * 60）', '需重新备份回灌，属有损回滚（小时精度会丢）', '策略表恢复为分钟语义，窗口与备份一致'),
            ('后端', '字段改名后旧前端解析失败或调度报错', '回退后端 JAR 与前端 `dist`，同时按上一条回滚 SQL', '同上', '调度恢复正常'),
            ('前端', '删开关后表单提交缺字段', '回退前端 `dist`（后端已兼容无 `reuseEnabled`，可单独回退前端）', '无数据影响', '表单可保存'),
            ('字典/工作流', '不涉及', '本需求无字典与工作流变更', '无', '—'),
            ('配置', '不涉及', '无配置变更', '无', '—'),
        ],
    },
}

if __name__ == '__main__':
    path, size, lines = E.write_doc(MOD)
    print('WROTE', path, size, 'B', lines, 'lines')

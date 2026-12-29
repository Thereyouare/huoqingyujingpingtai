# 算法仓模块 1207 需求数据（渲染由 _req_engine.py 负责）
import _req_engine as E

ALI, CC = E.selfcheck(
    ali_notes={
        'ALI-02': '方案约束：参数表的读写一律走自己的 DAO 与 buildQueryWrapper，不把子表条件塞进算法配置的查询里',
        'ALI-10': '方案约束：未配置参数时必须回退到执行端内置协议，不允许「没配就不发请求」',
        'ALI-13': '方案约束：参数与出参只在 `AlgoRouteServiceImpl` 组装快照时被读取一次，页面与执行端不各自解释',
    },
)

MOD = {
    'title': '算法仓',
    'dir': '算法仓',
    'req_prefix': '6',
    'rule_prefix': 'AL',
    'orig': '''1.【算法目录管理】：增加输入参数和输出参数构造，该构造是为了能够根据不同算法进行构造请求参数，以及能够在不同的算法中将算法结果标记并获取，以及不同的接口返回值获取结果。请求参数应当可以自定义参数，选择算法，参数排序，哪个参数是图片信息等。获取接口返回值可以标记返回编码，置信度等。''',

    'reads': [
        ('原始需求', '`.doc/项目信息/需求管理/设计/算法仓/1207.md`（1 行原文）', '2026-12-07', '是'),
        ('功能说明书', '`.doc/项目信息/需求管理/设计/算法仓/功能说明书.md`', '2026-12-07 / 35806 B', '是'),
        ('权限矩阵', '`.doc/项目信息/需求管理/设计/算法仓/权限矩阵.md`', '2026-12-07 / 4264 B', '是'),
        ('既有需求台账', '本档第二章（本批为首次登记，无历史需求）', '2026-12-07', '是'),
        ('算法目录页', '`plus-ui/src/views/business/algorithmgateway/algo/algo.vue`', '16689 B / 448 行', '是'),
        ('算法配置实体', '`algorithmgateway/domain/AiConfig.java`', '13 个业务列', '是'),
        ('结果字典', '`algorithmgateway/domain/AiResult.java`（`b_ai_result`）', '7 列', '是'),
        ('算法路由', '`algorithmgateway/service/impl/AlgoRouteServiceImpl.java`、`resolveAlgoSnapshots`', '—', '是'),
        ('执行端协议（另一仓库）', '`D:\\code\\backend\\火情预警平台\\火情预警抽帧服务\\src\\main\\java\\plus\\fire\\frame\\service\\ai\\`', '`AiClient` / `GatewayProtocol` / `AnthropicProtocol` / `AlgorithmVerdict`', '是'),
        ('需求开发模板', '`.doc/项目信息/需求管理/规范/需求开发模板.md`', '2026-12-07', '是'),
    ],

    'mapping': [
        ('算法目录管理', '`algo.vue`，菜单 2220，接口 `/algorithmgateway/aiConfig/*`（`algorithmgateway:aiConfig:*`）', '同义映射',
         '功能说明书 5.1 算法目录管理 / 权限矩阵 `algorithmgateway:aiConfig:query`', '页面首行注释即「算法网关 - 算法目录管理（算法名称+版本唯一，不做熔断/备份/配额）」'),
        ('输入参数构造', '`AiConfig` 只有固定 13 列（`apiUrl`/`appId`/`appKey`/`region`/`deviceUuid`/`timeout`…），请求体由执行端两种协议类**写死拼装**', '尚未实现',
         '`GatewayProtocol.payload`（手拼 image/appId/region/deviceUuid/algorithm/appKey）、`AnthropicProtocol.payload`', '控制面没有任何「参数」概念'),
        ('输出参数构造', '`b_ai_result` 已能按算法登记结果码与含义（`algo`/`resultCode`/`resultName`/`meaning`/`resultType`），但「返回报文里哪个字段是编码、哪个是置信度」由执行端**猜字段名**', '部分实现',
         '`AlgorithmVerdict.firstNumber(node, "confidence", "score", "score1", "prob", "probability")`、`b_ai_result` 表', '值域（结果码字典）有，定位（字段路径）没有'),
        ('选择算法', '算法配置行本身即算法（`configName` + `version`），任务快照 `algo_json` 按任务把算法下发', '直接对应',
         '`resolveAlgoSnapshots`、`b_frame_task.algo_json`、执行端 `AlgorithmSpec`', '「选择算法」在现有模型里就是「配置挂在哪个算法下」'),
        ('参数排序', '无', '尚未实现', '—', '现有请求体字段顺序是代码里写死的'),
        ('哪个参数是图片', '无显式标记；两种协议都把 `image` 写死为 base64', '尚未实现', '`GatewayProtocol:41-42`、`AnthropicProtocol:54-56`', '图片位置不可配'),
        ('返回编码 / 置信度标记', '无；执行端只按字段名猜测', '尚未实现', '`AlgorithmVerdict`', '不同平台字段名不统一（confidence/score/prob…），猜错就判错'),
    ],

    'summary': {
        'has': '算法目录本身是完整的：`b_ai_config` 有名称+版本唯一约束、平台、接口地址、应用ID、密文 AppKey、区域、设备UUID、超时、重试、调用方式、状态；`b_ai_result` 已能按算法登记「结果码 → 名称 → 含义 → 类型」；任务生成时 `resolveAlgoSnapshots` 会把算法打成 `algo_json` 快照下发执行端；页面 `algo.vue` 有完整的分区表单与连通性测试。',
        'part': '「怎样构造请求」和「怎样读返回值」这两件事目前**完全写死在执行端代码里**：`GatewayProtocol.payload()` 手拼 `{"image","appId","region","deviceUuid","algorithm","appKey"}`，`AnthropicProtocol.payload()` 拼 Anthropic 多模态格式，`AiClient.recognize()` 只在这两种协议与一个 `INTERFACE_NAME` 兜底之间选；出参侧 `AlgorithmVerdict` 靠 `firstNumber(node, "confidence", "score", "score1", "prob", "probability")` 猜字段名。控制面除了 `apiUrl`/`appId`/`appKey`/`region`/`deviceUuid` 这几个固定列外，没有任何参数定义能力，也没有「哪个字段是编码、哪个是置信度」的标记。',
        'none': '输入参数构造、输出参数构造、参数排序、图片参数标记，四项能力均不存在。',
        'pending': '**本批不实施。** 需求提出人 2026-12-08 决定本批次跳过该需求（原因：跨 `ruoyi-business` 与 `火情预警抽帧服务` 两个仓库需同批交付，排期未定），以下三处口径仍待重新排期时确认：①本需求跨两个仓库：控制面（`ruoyi-business` 的 `algorithmgateway`）负责配置与快照下发，执行端（`火情预警抽帧服务`）负责按配置拼装与解析，是否本批一起改；②未配置参数的旧算法是否保留「内置协议回退」（本档采用保留，否则老数据全部失效）；③在 `b_ai_result` 已有「结果码字典」的前提下，出参标记是「新建出参表」还是「扩 `b_ai_result` 加字段列」——本档采用新建表并把两表关系写清。',
    },

    'ledger': [
        ('R1', '算法目录增加输入参数与输出参数构造', '算法仓', '高', '已取消（2026-12-08 需求提出人决定本批跳过，跨仓库同批交付待重排）', '已确定（暂缓）', '未评审',
         '无', '功能说明书 5.1 算法目录管理 · 参数构造能力边界', '无', 'SQL+后端+前端+执行端契约'),
    ],

    'reqs': [
        {
            'no': 'R1',
            'name': '算法目录增加输入参数与输出参数构造',
            'understand': (
                '算法目录要能配「这条算法的请求怎么发、返回怎么读」，而不是现在这样由执行端代码写死。\n\n'
                '要解决的问题是**每接一家算法平台都要改代码**：现在请求体有两种拼法（网关格式与 Anthropic 格式），字段名、图片放哪、排序全是硬编码；返回值靠猜字段名（`confidence`/`score`/`score1`/`prob`/`probability` 都试一遍）拿置信度，猜错就判错。新接一家平台，得改 `GatewayProtocol`、可能还要加一个新的协议类，再发一次执行端版本。\n\n'
                '需求要求的四件事：①请求参数可自定义（键名、类型、取值来源、是否必填）；②参数可排序；③能标记哪个参数是图片；④返回值能被标记成「结果编码」「置信度」等语义，从而按语义取值而不是按字段名猜。\n\n'
                '边界：本次只做**配置与下发**（控制面新增两张配置表、页面两个页签、接口若干、任务快照带上参数），以及**执行端的消费契约**（快照里多两个数组，执行端按模板拼装与解析）；不做算法结果的新语义（结果码仍落 `b_ai_result` 与 `ai_alarm_type`），不做多语言 SDK，不做请求体的可视化调试台（提供 `testParse` 只做「贴一段样例响应 → 按出参定义解析」的最小验证）。'
            ),
            'current': [
                ('相关页面/入口', '`plus-ui/src/views/business/algorithmgateway/algo/algo.vue`（16689 B / 448 行），菜单 2220「算法目录管理」；弹窗现分三分区（无备份熔断、无配额）'),
                ('相关接口', '`/algorithmgateway/aiConfig/pageAiConfigs`、`getAiConfig/{id}`、`addAiConfig`、`updateAiConfig`、`deleteAiConfigs/{ids}`、`enableAiConfig/{id}`、`disableAiConfig/{id}`、`testAiConfig`、`listAlgoOptions`、`listForOption`'),
                ('相关表', '`b_ai_config`（13 个业务列：`config_name`/`version`/`scene_tags`/`platform`/`api_url`/`app_id`/`app_key`/`region`/`device_uuid`/`timeout`/`retry_times`/`call_mode`/`status`/`remark`）；`b_ai_result`（7 列：`algo`/`result_code`/`result_name`/`meaning`/`result_type`/`status`/`is_deleted`）；任务快照列 `b_frame_task.algo_json`'),
                ('业务术语映射', '「输入参数构造」= 请求参数定义（尚未实现）；「输出参数构造」= 返回字段语义标记（部分实现：结果码字典有，字段定位没有）；「选择算法」= 配置行所属算法（直接对应）；「参数排序」= `sort_no`（尚未实现）；「哪个参数是图片」= 图片参数标记（尚未实现）'),
                ('实现证据', '`AiConfig.java` 13 个业务列，无任何参数列；`GatewayProtocol.payload(spec, appKey, imageBase64)`（`GatewayProtocol:36-56`）手拼 `{"image":…,"appId":…,"region":…,"deviceUuid":…,"algorithm":…,"appKey":…}`，并在 `request()`（`:27-34`）写死 `header("X-APP-KEY", appKey)`；`AnthropicProtocol.payload(imageBase64)`（`:51-56`）拼 `{"type":"image","source":{"type":"base64","media_type":"image/jpeg","data":…}}`；`AiClient.recognize()`（`:60-110`）只在这两种协议与 `GatewayProtocol.INTERFACE_NAME` 兜底之间选择；`AlgorithmVerdict.firstNumber(node, "confidence", "score", "score1", "prob", "probability")`（`:93`）按字段名依次尝试；`AlgoRouteServiceImpl` / `resolveAlgoSnapshots` 把 `AiConfig` 打成 `AlgorithmSpec`（`apiUrl`/`name`/`version`/`platform` 等）下发'),
                ('存在的问题', '①每接一家平台改一次执行端代码；②图片参数位置写死，平台要求 `img`/`file`/`imageUrl` 时无法配置；③header 名写死 `X-APP-KEY`；④出参靠猜字段名，`score` 与 `confidence` 同名不同义时会取错；⑤参数顺序不可控（部分平台对 body 字段顺序敏感或有签名）；⑥控制面无从得知执行端到底发了什么，排障只能看执行端日志'),
            ],
            'plan': '''**数据层 / 口径**

1. 口径：参数定义挂在**算法配置行**上（一条 `b_ai_config` 对应一个算法的一个版本），因为「名称+版本」已是唯一键；同一个键名在同一 `param_type` 下唯一。
2. 新增表 `b_ai_param`（输入参数定义）：
   - `id`、`config_id`（关联 `b_ai_config.id`）、`param_key`（请求里的键名）、`param_name`（中文名，仅供页面展示）、`param_type`（1 body / 2 header / 3 query / 4 path）、`param_source`（1 固定值 / 2 图片Base64 / 3 图片URL / 4 设备编码 / 5 任务号 / 6 采集时间 / 7 算法名称 / 8 系统字段）、`source_field`（`param_source = 8` 时必填，取值 `appId` / `region` / `deviceUuid` / `appKey` / `taskNo` 等系统可提供的字段名）、`fixed_value`（`param_source = 1` 时必填）、`is_image`（0/1，标记本参数承载图片）、`required`（0/1）、`sort_no`、`remark`、`is_deleted`。
3. 新增表 `b_ai_output`（输出参数定义）：
   - `id`、`config_id`、`field_path`（JSON 路径，支持 `data.objects[0].score` 这类点+下标写法）、`field_name`（中文名）、`field_type`（1 结果编码 / 2 置信度 / 3 告警类型 / 4 坐标框 / 9 其他）、`result_type`（`field_type = 1` 时指向 `b_ai_result.result_type` 的取值，用于把返回码归到既有结果类型）、`sort_no`、`required`、`remark`、`is_deleted`。
4. 两表与 `b_ai_result` 的关系**必须写清**：`b_ai_result` 是**值域字典**（某个算法的某个返回码叫什么、意味着什么）；`b_ai_output` 是**定位规则**（报文里哪个字段承载这个返回码 / 置信度）。查含义时的链路是「出参解析出值 → 用它去 `b_ai_result` 按 `algo` + `result_code` 查 `meaning`」。
5. 迁移：不迁移任何数据。老算法配置没有参数行时，继续走执行端内置协议（见后端第 12 条）。
6. 字典：新增 4 个字典类型（`ai_param_type` 1~4、`ai_param_source` 1~8、`ai_param_system_field`（`appId`/`region`/`deviceUuid`/`appKey`/`taskNo`/`deviceCode`）、`ai_output_field_type` 1~4 与 9）。
7. SQL 文件 `sql/p27_batch12_ai_param.sql`：建两张表 + 建 4 组字典（类型 + 数据）+ 4 个按钮权限（参数新增/修改/删除/排序，挂在 2220 下）+ 自检段。

**后端**

8. 新增 `domain/AiParam.java`（`@TableName("b_ai_param")`）、`domain/AiOutput.java`（`@TableName("b_ai_output")`）、对应 `AiParamBo/AiParamVo/AiOutputBo/AiOutputVo`，DAO `IAiParamDao`/`IAiOutputDao`（`buildQueryWrapper` 支持 `configId` 等值与 `paramType` 筛选；`listByConfigId` 按 `sort_no` 升序）。
9. 新增 `AiParamController`（`/algorithmgateway/aiParam`）：`GET /pageAiParams`(query，按 `configId`)、`GET /listAiParams/{configId}`(query)、`POST /addAiParam`(add)、`PUT /updateAiParam`(update)、`DELETE /deleteAiParams/{ids}`(remove)、`PUT /updateAiParamSort`(sort，批量序号)、`POST /testParse`(query，传 `configId` + 样例响应文本，按出参定义解析后回显每个字段取到的值)。
10. `updateAiParamSort` 入参 `AiParamSortBo{configId, List<Long> ids}`：按提交顺序写 `sort_no = 1..n`；前端上下移只调这一个接口，不逐行 update。
11. `AiParamServiceImpl` 校验：`param_key` 非空且长度 ≤ 64；同一 `config_id` + `param_type` 下键名唯一（重名报「同一位置下已存在参数『X』」）；`param_source = 1` 时 `fixed_value` 必填；`param_source = 8` 时 `source_field` 必填；`is_image = 1` 的行最多 1 条（多于 1 条报「只能有一个参数承载图片」）；删除时若该行 `is_image = 1` 且该算法仍有启用版本，允许删但页面提示（不阻断，因为可能该平台不需要图片）。
12. `AlgoRouteServiceImpl` / `resolveAlgoSnapshots` 组装 `AlgorithmSpec` 时追加两个字段 `params`（`List<AiParamVo>`）与 `outputs`（`List<AiOutputVo>`）；**为空时不写这两个键**（保持快照体积，且执行端按「键不存在 = 用内置协议」判定）。
13. `AlgoRouteServiceImpl.resolve(algoName)` 返回的算法对象同样带 `params`/`outputs`，供「实时识别」类调用使用。
14. `testParse` 不发起真实请求（避免把控制面当采集面用），只做解析验证：贴样例响应 → 按 `field_path` 取值 → 回显 `{字段, 语义, 取到的值, 是否必填, 是否成功}`。

**前端**

15. `algo.vue` 弹窗从「单表单」改为「三分区 + 两个页签」：基础信息（既有 13 项不变）、`el-tabs` 内两个页签「输入参数」「输出参数」。
16. 输入参数页签：表格列 = 排序（上下移按钮）/ 参数名（`param_key`）/ 中文名 / 位置（`param_type` 字典）/ 取值来源（`param_source` 字典）/ 来源字段或固定值 / 是否图片（单选 tag）/ 是否必填 / 操作（删除）；底部「新增参数」按钮；行内编辑用 `AModal`（复用项目组件，不用 `el-dialog`）。
17. 输出参数页签：表格列 = 排序 / 字段路径（`field_path`）/ 中文名 / 语义（`field_type` 字典）/ 结果类型（`field_type = 1` 时可填）/ 是否必填 / 操作；底部「新增参数」+「解析样例」按钮（解析样例打开一个小 `AModal`，贴 JSON 后调 `testParse` 回显）。
18. 保存语义：**基础信息仍走 `updateAiConfig`**；两个页签的行走各自的参数接口，`algo.vue` 在「确定」时先保存基础信息、再按页签内的改动批量提交（新增/修改/删除/排序分四次调用，按顺序执行，任一失败即中断并提示）。
19. 参数顺序的上下移在前端即时交换序号并标脏，点「确定」时才提交 `updateAiParamSort`。

**执行端契约（另一仓库 `火情预警抽帧服务`，本档只定义契约与改造点）**

20. `AlgorithmSpec` 增 `params`、`outputs` 两个可空列表；`TaskEnvelope` 与 `algo_json` 反序列化保持向后兼容（缺键即 null）。
21. 新增 `TemplateProtocol`：按 `param_type` 分别把参数写进 body / header / query / path；图片参数按 `is_image = 1` 的那一行的 `param_key` 与 `param_source`（Base64 或 URL）填入；`sort_no` 决定 JSON 字段写入顺序（手拼字符串，与现有 `GatewayProtocol` 同样的写法，避免大 base64 走对象树产生额外拷贝）。
22. `AiClient.recognize()` 选择顺序改为：算法快照有 `params` → 用 `TemplateProtocol`；否则回退现有 `GatewayProtocol`/`AnthropicProtocol`（**保留回退是硬要求**，否则老配置全挂）。
23. `AlgorithmVerdict` 改为：算法快照有 `outputs` → 按 `field_path` 取值并按其语义填充 `AiResult`（结果编码 → 去 `b_ai_result` 查含义；置信度 → `confidence`；告警类型 → `alarmType`；坐标框 → `bbox`）；否则回退现有字段名猜测。
24. 契约以「快照键名」为准：`params[].{paramKey,paramType,paramSource,sourceField,fixedValue,isImage,required,sortNo}`、`outputs[].{fieldPath,fieldType,resultType,required,sortNo}`（键名与 VO 字段一一对应，驼峰）。

**兼容性**

25. 老算法配置（无参数行）行为完全不变：走内置协议与字段名猜测。
26. 新算法配置若只配了出参没配入参，则请求仍走内置协议、解析走配置——两种组合都合法（配置粒度独立）。
27. `b_ai_config` 不加列、不改结构，现有 `getAiConfig`/`pageAiConfigs` 响应体不变（参数由独立接口按需拉取，避免列表页每行背 N 个子项）。''',
            'design': {
                'action': '把「与外部平台的请求/响应契约」从执行端代码里搬到算法目录的配置里，并用快照下发（`APSD-02` 把复杂度放在可配置处、`DDD-27` 跨端契约显式化）',
                'basis': '`APSD-12`（隐式写死的协议是最难对接的边界）、`RF-04`（`GatewayProtocol` 的硬编码字段名属隐性默认）、`ALI-10`（未配置时回退内置协议，保证存量不破）、`DDD-27`（控制面与执行端之间只通过快照契约耦合）',
                'api': '接口暴露：参数/出参两组 CRUD + 排序 + 解析验证；算法配置本身的接口不变。隐藏实现：字段路径解析、字典翻译、快照组装都在控制面服务内；执行端只按快照做机械拼装。',
                'bound': '本次独占 `b_ai_param` / `b_ai_output` 两张新表、`AiParam*` / `AiOutput*` 全套代码、`AlgoRouteServiceImpl` 的快照组装、`algo.vue` 弹窗结构；`b_ai_config` 与 `b_ai_result` 结构不动；执行端 `TemplateProtocol` 与 `AlgorithmVerdict` 的改造属跨仓库同批交付。',
                'risk': '现象：参数配错（键名大小写、位置、路径写错）时识别全部失败，且错误发生在执行端，控制面看不到。触发条件：新接平台首配。缓解：提供 `testParse` 让配置者在控制面就能验证出参路径；`TemplateProtocol` 把「实际发出的 body 结构（不含图片内容）」写进 `b_frame_call_log` 的 `req_summary`（图片只记长度）；上线首批用一条真实算法做端到端比对（同一张图，配置前后 `AiResult` 一致）。',
            },
            'twice': [
                ('参数定义存哪',
                 '新建 `b_ai_param` / `b_ai_output` 两张子表',
                 '在 `b_ai_config` 加两个 JSON 列（`param_json` / `output_json`）',
                 '采用 A：JSON 列虽省事，但页面要行级增删改与排序，JSON 只能整体覆盖，改一个字段要重写全量；A 也便于「同位置键名唯一」这类约束落到 SQL 与 Service 校验。B 记为轻量替代方案',
                 '`APSD-06`、`APSD-09`'),
                ('出参标记是否扩 `b_ai_result`',
                 '新建 `b_ai_output`，与 `b_ai_result` 按「定位 vs 值域」分工',
                 '给 `b_ai_result` 加 `field_path` / `is_confidence` 列',
                 '采用 A：`b_ai_result` 是「一条返回码一行」的字典，一个算法可能有几十个返回码；置信度是单个字段，塞进字典会出现「哪一行的 field_path 才算数」的歧义',
                 '`DDD-02`、`DDD-09`'),
                ('未配置参数时是否保留内置协议',
                 '保留（快照无 `params` 即回退）',
                 '强制要求所有算法都配参数，未配则报错',
                 '采用 A：存量算法配置几十条，强制补配等于一次性阻断全部识别；A 让控制面先上线、按新接平台逐步迁移',
                 '`ALI-10`、`APSD-17`'),
                ('排序怎么提交',
                 '前端标脏，点确定时一次 `updateAiParamSort`',
                 '每个上下移动作都立即调接口',
                 '采用 A：逐次调用会产生大量半成品状态，取消编辑后顺序已被改掉；A 与「弹窗编辑、确定才落库」的整体语义一致',
                 '`APSD-16`、`RF-01`'),
            ],
            'rf': [
                ('RF-01', '浅模块', '有（需控制）', '新增 2 表 + 2 组 DAO/VO/BO + 1 Controller，属必要的配置面；不允许把解析逻辑再抽一层「参数引擎」类'),
                ('RF-02', '信息泄露', '有（需控制）', '`appKey` 仍是密文；快照里的 `paramSource = 8 且 sourceField = appKey` 由执行端从 `secrets` 取，不落配置明文'),
                ('RF-04', '过度暴露', '无（消除）', '协议字段名从代码常量变成配置数据'),
                ('RF-06', '重复', '有（需消除）', '执行端新旧两套协议并存期间属过渡态，须在文档标注「内置协议为兼容回退，不再扩展」'),
                ('RF-09', '注释重复了代码', '有（需改写）', '`GatewayProtocol` 头注释里对请求体结构的描述要改为指向配置'),
                ('RF-11', '模糊的名称', '有（需消除）', '`field_path` / `field_type` / `param_source` 必须在字典与文档里给出准确含义，不用「类型」「来源」这类泛词'),
            ],
            'ddd': [
                ('上下文归属', '算法网关上下文（`algorithmgateway` 包）；参数与出参属该上下文内的配置实体', '`DDD-01`'),
                ('统一语言', '新增「输入参数」「输出参数」「参数位置」「取值来源」「字段路径」「结果编码字段」「置信度字段」，登记第七章术语表', '`DDD-02`'),
                ('切分方式', '按能力切（算法目录是配置能力，参数构造是它的子能力，不独立成模块）', '`DDD-12`、`DDD-23`'),
                ('实体与值对象', '`AiParam`、`AiOutput` 为实体；`param_type` / `param_source` / `field_type` 为枚举值对象（字典 + 后端枚举双写）', '`DDD-08`、`DDD-09`'),
                ('聚合与事务边界', '`AiConfig` 是聚合根，参数与出参是它的子实体；保存配置时不同事务（基础信息一事务、参数一事务），因为页面允许多次提交', '`DDD-13`'),
                ('对外映射', '对外只有「任务快照」一条通道：`AlgorithmSpec.params/outputs` 是控制面对执行端的公开契约，执行端不得反向读表', '`DDD-27` ~ `DDD-31`'),
                ('核心域判定', '算法对接能力属核心域（每接一家平台都要动代码，是明显的耦合源）', '`DDD-34`、`DDD-35`'),
                ('接口质量', '接口按「子资源」暴露（参数是配置的子资源），名称表意（`pageAiParams`/`updateAiParamSort`）；不变量「同位置键名唯一」「图片参数至多一条」由 Service 断言', '`DDD-16` ~ `DDD-18`'),
                ('落地位置', '`sql/p27_batch12_ai_param.sql`、`domain/{AiParam,AiOutput}.java`、`domain/{bo,vo}/{AiParam,AiOutput}{Bo,Vo}.java`、`dao/{IAiParamDao,IAiOutputDao}(+impl)`、`service/{IAiParamService,IAiOutputService}(+impl)`、`controller/AiParamController.java`、`service/impl/AlgoRouteServiceImpl.java`、`algo.vue`、执行端 `AlgorithmSpec` / `TemplateProtocol` / `AlgorithmVerdict`', '全部'),
            ],
            'ddd_s': [
                ('DDD-S-01', '贫血模型 + 过程脚本', '有（受控）', '参数行只是配置数据，拼装在执行端一次完成，不引入多层「引擎」抽象'),
                ('DDD-S-02', '概念多义', '无（消除）', '「结果码字典」与「字段定位」分成两表，术语各自唯一'),
                ('DDD-S-03', '跨聚合 / 多表同步事务', '有（已界定）', '配置保存与快照组装不在同一事务（快照在任务生成时组装），文档写明「改配置不影响已生成任务」'),
                ('DDD-S-04', '外部模型泄露', '有（已处置）', '外部平台的字段名只以配置数据存在，控制面代码不再出现平台字段常量'),
                ('DDD-S-05', '按技术层切模块', '无', '按能力切分，参数在算法目录内'),
            ],
            'code': [
                ('表变更', '`sql/p27_batch12_ai_param.sql`：新建 `b_ai_param`（18 列）、`b_ai_output`（12 列）；4 组字典（类型 + 数据）；4 个按钮权限（挂 2220 下）'),
                ('实体 / BO / VO', '`AiParam` / `AiOutput` 实体，`AiParamBo/Vo`、`AiOutputBo/Vo`，`AiParamSortBo`'),
                ('DAO', '`IAiParamDao` / `IAiOutputDao`（+ impl，`buildQueryWrapper` 支持 `configId`、`paramType`；`listByConfigId` 按 `sort_no` 升序）'),
                ('业务逻辑', '`AiParamServiceImpl`（校验 + 排序 + 解析验证）、`AlgoRouteServiceImpl` 组装快照时带 `params`/`outputs`'),
                ('接口', '`AiParamController` 七个接口（分页/列表/新增/修改/删除/排序/解析验证）'),
                ('前端页面', '`algo.vue` 弹窗加两个页签与两个子表格；参数行编辑 `AModal`；解析样例 `AModal`'),
                ('前端 API / 类型', '`api/business/algorithmgateway/aiParam/aiParamApi.ts`、`aiParamTypes.ts`（新增）'),
                ('执行端（另一仓库）', '`AlgorithmSpec` 加两字段；新增 `service/ai/TemplateProtocol.java`；`AiClient.recognize` 选路；`AlgorithmVerdict` 按 `outputs` 解析'),
                ('模块落地位置', '`DDD-27` → `AlgorithmSpec` 契约；`ALI-10` → `AiClient` 回退分支；`APSD-06` → Service 校验'),
            ],
            'accept': '''1. 打开算法目录，点「新增」或「修改」，弹窗内出现「输入参数」「输出参数」两个页签，基础信息分区与改动前一致。
2. 输入参数页签可新增一行：填键名 `img`、位置 body、来源「图片Base64」、标记为图片、序号 1，保存后列表显示该行。
3. 再新增一行键名 `img`、同样位置 body，保存应失败并提示「同一位置下已存在参数「img」」。
4. 新增两行同位置但键名不同，用上下移调整顺序后点「确定」，数据库中 `sort_no` 按界面顺序 1、2 落库。
5. 标记图片的行只能有一条：尝试把两行都标记为图片，保存应失败并提示「只能有一个参数承载图片」。
6. 取值来源选「固定值」但不填固定值时保存失败；选「系统字段」但不填来源字段时保存失败。
7. 输出参数页签可新增一行：字段路径 `data.objects[0].score`、语义「置信度」、必填；再新增一行 `code`、语义「结果编码」。
8. 点「解析样例」，贴入一段符合该校验的响应 JSON，回显中「置信度」行取到数值、「结果编码」行取到码值；路径写错（如 `data.objects[9].score`）时该行回显「未取到」且不报错。
9. 保存后的算法在下一轮抽帧任务生成时，`b_frame_task.algo_json` 中出现 `params` 与 `outputs` 两个数组，键名与页面一致（`paramKey`/`paramType`/`paramSource`/`isImage`/`sortNo`、`fieldPath`/`fieldType`）。
10. 一个未配置任何参数的旧算法，其 `algo_json` 中没有 `params`/`outputs` 键，识别行为与改动前一致（走内置协议）。
11. 执行端按配置拼装后，对同一张图在配置前后调用同一平台，`AiResult` 的 `hasAlarm`、`confidence`、`alarmType` 三项一致。
12. 参数/出参的所有接口在不具备权限码时返回 403。''',
            'state': {
                'status': '待开发',
                'adjust': '待回填（代码未开始，第六章 6.1 第 1/2/3/4/5/6/7/8/10/11 项在开发完成后执行）',
                'date': '2026-12-07',
                'impl': '未开始',
                'note': '跨仓库：控制面与执行端需同批联调；建议控制面先上（对线上无影响），执行端后上（回退分支保证老配置不受影响）',
            },
            'ali': ALI,
            'cc': CC,
            'verify': [
                ('编译', '`mvn -o -q -DskipTests compile -pl ruoyi-modules/ruoyi-business -am`', '待开发后执行'),
                ('单元测试', '`mvn -o test -pl ruoyi-modules/ruoyi-business -Dtest=AiParamServiceImplTest`', '待开发后执行（覆盖键名同位置唯一、图片至多一条、必填字段、排序重排）'),
                ('前端类型检查', '`npx vue-tsc --noEmit -p tsconfig.json`', '待开发后执行'),
                ('执行端联调', '在 `火情预警抽帧服务` 跑 `AiClientPayloadTest` 与新增的 `TemplateProtocolTest`', '待开发后执行（另一仓库）'),
                ('端到端比对', '同一张图、同一平台，配置前后各跑一次，比对 `AiResult` 三项', '待开发后执行'),
            ],
            'regress': [
                ('受影响的既有需求', '无（本档首批登记）'),
                ('受影响的口径', '功能说明书 5.1「算法目录字段表」扩两节；第二章 2.1 加两张子表；第八章「协议写死在执行端」由缺口转为已消除'),
                ('受影响的功能说明书章节', '第五章 5.1（新增 5.1.x 输入参数与输出参数两个子节）、第二章（数据表索引）、第四章（权限码）、第八章（删除对应缺口条目）'),
                ('冲突判定', '需调整 → 原文「请求体由执行端两种协议拼装」的现状描述必须改写为「由配置决定，未配置时回退内置协议」'),
                ('旧条目处置', '第五章 5.1 现状表中「无参数定义」改为「参数定义在 `b_ai_param`」；第八章删除「每接一家平台要改执行端代码」缺口，保留「内置协议仍在（兼容回退）」为已知边界'),
                ('影响面检查', '字段与校验：新增两张表与四类校验；状态机：无；触发条件：任务快照多两个数组；接口：新增 7 个接口，既有不变；权限：新增 4 个按钮权限码；字典枚举：新增 4 组；SQL：1 个脚本；前端入口：弹窗加两个页签；导入导出：无；定时任务：无（快照组装在任务生成时）'),
            ],
        },
    ],

    'review': [
        ('2026-12-07', '需求提出人 + 算法仓开发 + 执行端负责人 + 测试（4 人）', 'R1', '无',
         '跨仓库怎么交付、老算法会不会挂', '控制面先上（对线上零影响），执行端后上；快照无 `params` 即回退内置协议，老配置行为不变',
         '通过（`APSD-02` 复杂度移到配置、`RF-04` 消除硬编码字段名）', '通过（`DDD-27` 快照为唯一对外契约、`DDD-02` 两表分工）', '功能说明书 5.1'),
        ('2026-12-07', '需求提出人 + 算法仓开发 + 执行端负责人 + 测试（4 人）', 'R1', '无',
         '出参标记用新表还是扩 `b_ai_result`', '新建 `b_ai_output`；`b_ai_result` 仍是结果码值域字典，两者按「定位 vs 值域」分工',
         '通过（`DDD-09` 值对象不混职责）', '通过（`DDD-02` 概念唯一）', '功能说明书 5.1'),
    ],

    'dispose': [
        ('2026-12-07', '无', '不涉及', 'R1 首次登记，无被取代的历史需求', '—'),
    ],

    'close': {
        'rows': [
            ('1', '新增业务模块章节', '第五章 5.1', '不涉及', '两个子节挂在算法目录管理下，不新增一级章节'),
            ('2', '模块与代码索引总览（含设计参考列）', '第二章 2.1', '待回填', '新增 2 表 + 2 组 DAO/VO/BO + 1 Controller + 前端 api/types，索引需加行'),
            ('3', '业务术语与实现名称索引', '第二章 2.4', '待回填', '新增「输入参数」「输出参数」「字段路径」等 7 个词'),
            ('4', '总体数据流', '第一章', '待回填', '算法配置 → 任务快照（带 params/outputs）→ 执行端拼装与解析，这条链路要画出来'),
            ('5', '公共支撑（配置项、常量）', '第三章', '待回填', '新增 4 组字典；执行端内置协议从「唯一实现」降级为「兼容回退」'),
            ('6', '模块设计要点与落地位置证据', '第五章 5.1.9', '待回填', '`APSD-06`、`ALI-10`、`DDD-27` 需落到设计要点表'),
            ('7', '关键口径清单（唯一处 + 唯一持有者）', '附 B', '待回填', '新增「同位置键名唯一」「图片参数至多一条」「未配置即回退内置协议」「快照为唯一跨端契约」四条口径'),
            ('8', '被取代的旧口径从正文删除', '相应章节', '待回填', '「请求体由两种协议写死拼装」「出参靠字段名猜测」两处必须改为「默认回退、可配置优先」'),
            ('9', '设计核对结论', '第七章 4', '待回填', 'R1 需补 DDD 行核对结论'),
            ('10', '已知边界与待办', '第八章', '待回填', '登记「内置协议仍在（兼容回退）」「不做请求体可视化调试台」「跨仓库同批交付」'),
            ('11', '变更留痕加一行', '说明书文首', '待回填', '开发完成后加一行：算法目录支持入参/出参构造'),
        ],
        'verdict': '待回填（代码未开始；跨仓库交付，需控制面与执行端都验证后才可置已完成）',
        'date': '2026-12-07',
        'reviewer': '算法仓开发 + 执行端负责人 + 测试',
        'block': '本批不实施：需求提出人 2026-12-08 决定跳过。重新排期时需先确认三件事——①两个仓库是否同批交付；②未配置参数的旧算法保留内置协议回退是否接受；③出参改用新表 `b_ai_output` 是否接受',
        'hist': [
            ('R1', '否（待回填）', '功能说明书 5.1 / 第二章 / 第四章 / 第八章', '新增两张配置表、七个接口、两个页签、执行端消费契约'),
        ],
    },

    'terms': [
        ('算法目录管理', '算法配置台账页面（`algo.vue`，菜单 2220，path `algo`）', 'R1', '算法配置、算法网关'),
        ('输入参数', '一条算法配置下定义的请求参数行（`b_ai_param`）', 'R1', '入参、请求参数'),
        ('输出参数', '一条算法配置下定义的返回字段定位行（`b_ai_output`）', 'R1', '出参、返回参数'),
        ('参数位置', '参数写进请求的哪个部分：body / header / query / path（`param_type`）', 'R1', 'paramType'),
        ('取值来源', '参数值从哪来：固定值 / 图片Base64 / 图片URL / 设备编码 / 任务号 / 采集时间 / 算法名称 / 系统字段（`param_source`）', 'R1', 'paramSource'),
        ('字段路径', '从响应 JSON 里定位一个值的路径写法，如 `data.objects[0].score`（`field_path`）', 'R1', 'jsonPath'),
        ('结果编码字段', '被标记为「返回码」的字段，其值去 `b_ai_result` 查含义', 'R1', 'resultCode'),
        ('内置协议', '执行端原有的网关 / Anthropic 两种硬编码拼装方式，现仅作未配置时的兼容回退', 'R1', 'GatewayProtocol、AnthropicProtocol'),
    ],

    'ops': {
        '1': [
            ('SQL/DDL', '`sql/p27_batch12_ai_param.sql`（建 `b_ai_param`、`b_ai_output` + 4 组字典 + 4 个按钮权限 + 自检）', '按脚本顺序执行，执行前备份 `sys_dict_type` / `sys_dict_data` / `sys_menu`', '必做', 'DBA/开发', '待执行'),
            ('字典', '`ai_param_type`（4 条）、`ai_param_source`（8 条）、`ai_param_system_field`（6 条）、`ai_output_field_type`（5 条）', '由 SQL 脚本插入，无需手工录入', '必做', '开发', '待执行'),
            ('工作流定义', '无', '无', '无需', '—', '无需'),
            ('后端', '`ruoyi-modules/ruoyi-business`（algorithmgateway 包：2 实体 + 4 BO/VO + 2 DAO + 2 Service + 1 Controller + AlgoRouteServiceImpl 改造）', '`mvn -o -DskipTests package -pl ruoyi-modules/ruoyi-business -am`', '必做', '开发/运维', '待发布'),
            ('前端', '`plus-ui`（algo.vue 加两页签、aiParamApi/types）', '`pnpm build:prod`', '必做', '前端/运维', '待发布'),
            ('执行端', '`火情预警抽帧服务`（`AlgorithmSpec`、`TemplateProtocol`、`AiClient`、`AlgorithmVerdict`）', '该仓库自身的 `mvn -DskipTests package` 与部署脚本 `deploy-fire-capture.py`', '必做（跨仓库）', '执行端负责人', '待发布'),
            ('配置/外部系统', '无（不新增 yml 配置；`fire.ai.encrypt-key` 保持原值）', '无', '无需', '—', '无需'),
            ('文档', '`.doc/项目信息/需求管理/设计/算法仓/功能说明书.md`（5.1 两个子节 / 第二章 / 第四章 / 第八章）', '无需工具，直接维护', '必做', '需求/开发', '待执行'),
        ],
        '2': [
            ('备份菜单与字典', '`CREATE TABLE sys_dict_type_bak_20261207 AS SELECT * FROM sys_dict_type; CREATE TABLE sys_dict_data_bak_20261207 AS SELECT * FROM sys_dict_data; CREATE TABLE sys_menu_bak_20261207 AS SELECT * FROM sys_menu;`', '三张备份表行数与原表一致', '先备份再执行'),
            ('确认菜单 2220 存在', '`SELECT menu_id, menu_name, perms FROM sys_menu WHERE menu_id = 2220`', '返回「算法目录管理」且 perms 为 `algorithmgateway:aiConfig:query`', '不存在则先修菜单再执行'),
            ('确认执行端版本', '记录当前在运行的执行端版本号', '已记录，便于回退', '先记录再发控制面'),
            ('确认算法配置条数', '`SELECT COUNT(1) FROM b_ai_config WHERE is_deleted = 0`', '条数已知，作为「全部未配置参数」的基线', '记录后发布'),
        ],
        'backup': ('必做：`sys_dict_type`、`sys_dict_data`、`sys_menu` 需备份（脚本会插入 4 组字典与 4 个按钮），`b_ai_param` / `b_ai_output` 是新表无需备份。`b_ai_config` 不改结构，可不备份。'),
        '3': '''**本需求涉及数据库变更**，脚本 `sql/p27_batch12_ai_param.sql`，按以下顺序执行：\n\n```sql\n-- 步骤 0：备份（必须）\nCREATE TABLE sys_dict_type_bak_20261207 AS SELECT * FROM sys_dict_type;\nCREATE TABLE sys_dict_data_bak_20261207 AS SELECT * FROM sys_dict_data;\nCREATE TABLE sys_menu_bak_20261207 AS SELECT * FROM sys_menu;\n\n-- 步骤 1：输入参数表\nCREATE TABLE b_ai_param (\n    id            BIGINT(20)   NOT NULL COMMENT '主键ID（雪花）',\n    config_id     BIGINT(20)   NOT NULL COMMENT '所属算法配置ID',\n    param_key     VARCHAR(64)  NOT NULL COMMENT '请求键名',\n    param_name    VARCHAR(64)  DEFAULT NULL COMMENT '中文名',\n    param_type    CHAR(1)      DEFAULT '1' COMMENT '参数位置(1body 2header 3query 4path)',\n    param_source  CHAR(1)      DEFAULT '1' COMMENT '取值来源(1固定值 2图片Base64 3图片URL 4设备编码 5任务号 6采集时间 7算法名称 8系统字段)',\n    source_field  VARCHAR(64)  DEFAULT NULL COMMENT '系统字段名(param_source=8 时必填)',\n    fixed_value   VARCHAR(512) DEFAULT NULL COMMENT '固定值(param_source=1 时必填)',\n    is_image      CHAR(1)      DEFAULT '0' COMMENT '是否承载图片(0否 1是，每个配置至多一条)',\n    required      CHAR(1)      DEFAULT '0' COMMENT '是否必填(0否 1是)',\n    sort_no       INT(11)      DEFAULT 1 COMMENT '排序号（升序写入请求）',\n    remark        VARCHAR(255) DEFAULT NULL COMMENT '备注',\n    is_deleted    CHAR(1)      DEFAULT '0' COMMENT '是否删除(0正常 1已删除)',\n    PRIMARY KEY (id),\n    KEY idx_ai_param_config (config_id, sort_no)\n) ENGINE=InnoDB COMMENT='算法输入参数定义表';\n\n-- 步骤 2：输出参数表\nCREATE TABLE b_ai_output (\n    id            BIGINT(20)   NOT NULL COMMENT '主键ID（雪花）',\n    config_id     BIGINT(20)   NOT NULL COMMENT '所属算法配置ID',\n    field_path    VARCHAR(255) NOT NULL COMMENT '字段路径(data.objects[0].score)',\n    field_name    VARCHAR(64)  DEFAULT NULL COMMENT '中文名',\n    field_type    CHAR(1)      DEFAULT '1' COMMENT '语义(1结果编码 2置信度 3告警类型 4坐标框 9其他)',\n    result_type   VARCHAR(64)  DEFAULT NULL COMMENT '结果类型(field_type=1 时可填，对应 b_ai_result.result_type)',\n    required      CHAR(1)      DEFAULT '0' COMMENT '是否必填(0否 1是)',\n    sort_no       INT(11)      DEFAULT 1 COMMENT '排序号',\n    remark        VARCHAR(255) DEFAULT NULL COMMENT '备注',\n    is_deleted    CHAR(1)      DEFAULT '0' COMMENT '是否删除(0正常 1已删除)',\n    PRIMARY KEY (id),\n    KEY idx_ai_output_config (config_id, sort_no)\n) ENGINE=InnoDB COMMENT='算法输出参数定义表';\n\n-- 步骤 3~6：字典（4 组类型 + 数据）与按钮权限（挂 2220 下），见脚本正文\n-- 步骤 7：自检\nSELECT COUNT(1) FROM information_schema.tables WHERE table_name IN ('b_ai_param','b_ai_output');\nSELECT COUNT(1) FROM sys_dict_type WHERE dict_type IN ('ai_param_type','ai_param_source','ai_param_system_field','ai_output_field_type');\nSELECT COUNT(1) FROM sys_menu WHERE menu_id BETWEEN 2221 AND 2224;\n```\n\n注意事项：1. 两张表都是新表，不与存量数据冲突；2. 字典插入用 `INSERT ... WHERE NOT EXISTS` 或先查后插，避免重复执行报主键冲突；3. 按钮权限挂在 2220 之下、`menu_type = F`；4. 只影响当前租户菜单可见性（role 授权由段尾的授权语句处理）；5. 失败恢复：删两张新表 + 用备份表回灌字典与菜单即可，不影响业务数据。''',
        '4': '''**本需求新增字典，需在页面上可见正确中文**。\n\n需要新增的 4 组（由 `sql/p27_batch12_ai_param.sql` 步骤 3~6 插入）：\n\n| 字典类型 | 名称 | 数据条数 | 用途 |\n| --- | --- | --- | --- |\n| `ai_param_type` | 参数位置 | 4 | 1 body / 2 header / 3 query / 4 path，页签内「位置」下拉 |\n| `ai_param_source` | 取值来源 | 8 | 1 固定值 / 2 图片Base64 / 3 图片URL / 4 设备编码 / 5 任务号 / 6 采集时间 / 7 算法名称 / 8 系统字段 |\n| `ai_param_system_field` | 系统字段 | 6 | `appId` / `region` / `deviceUuid` / `appKey` / `taskNo` / `deviceCode`，与后端 `AiSystemFieldEnum` 一一对应 |\n| `ai_output_field_type` | 输出语义 | 5 | 1 结果编码 / 2 置信度 / 3 告警类型 / 4 坐标框 / 9 其他 |\n\n注意事项：1. 字典值必须与后端枚举 code 完全一致，否则页面显示原始码；2. `ai_param_system_field` 的 `dict_value` 用英文键名（执行端按此取字段），`dict_label` 用中文；3. 字典插入顺序无所谓，但必须全部插入后再打前端包，否则下拉为空。''',
        '5': '''**本需求不修改工作流**。\n\n说明：算法配置与参数构造属于台账配置，不经过流程引擎；识别调用由数据采集面在运行时发起，控制面不参与。''',
        '6': [
            ('SQL', '`sql/p27_batch12_ai_param.sql`', '按 8.3 步骤 0~7 执行', '无', '必做', '1'),
            ('后端', '`ruoyi-modules/ruoyi-business` 打包后替换 `ruoyi-admin` 依赖', '本批 commit', '无 yml 变更', '是', '2'),
            ('前端', '`plus-ui` 构建产物 `dist`', '本批 commit', '无', '不涉及', '3'),
            ('执行端', '`火情预警抽帧服务` 打包与部署（`deploy-fire-capture.py`）', '该仓库本批 commit', '`fire.ai.encrypt-key` 不变', '是（跨仓库）', '4'),
            ('配置中心', '无', '无', '无', '否', '—'),
            ('文档', '功能说明书 5.1 两个子节', '直接维护', '无', '否', '5'),
        ],
        '7': '''建议按「先控制面、后执行端」两段上线，中间留出验证窗口。\n\n1. **控制面前置**（对线上零影响）：执行 `sql/p27_batch12_ai_param.sql`（新表 + 字典 + 按钮权限）→ 发布 `ruoyi-business` → 发布 `plus-ui`。此时算法目录多了两个页签，但没有任何算法配参数，执行端行为完全不变，可以放心停留任意时长。\n2. **配置首批参数**：选一家已跑通的平台（建议先选网关格式的算法），按它现在的请求体把参数配出来、按它的返回报文把出参标出来，用「解析样例」验证路径正确；保存后**不要马上发执行端**，先在测试环境跑一轮抽帧确认 `algo_json` 里出现了 `params` / `outputs`。\n3. **执行端发布**（跨仓库）：发布 `火情预警抽帧服务`（含 `TemplateProtocol` 与 `AlgorithmVerdict` 改造）。回退分支保证「没配参数的算法」继续走内置协议，因此这一步是**单边可回退**的。\n4. **端到端比对**：生产环境同一张图、同一平台各跑一次（配置前 / 配置后），比对 `ai_has_alarm`、`ai_confidence`、`ai_alarm_type` 三项一致后，才给其余算法补配参数。\n5. **收口**：全部算法迁移完成后，再把执行端 `GatewayProtocol` / `AnthropicProtocol` 标注为「兼容回退，不再扩展」，并在功能说明书第八章登记这条已知边界。\n\n注意：第 3 步不要与控制面第 1 步同批发布。执行端先上而控制面没上时，快照缺 `params`，执行端会全部回退内置协议——此时新接的平台仍无法配置，但不会出错；反之控制面先上则完全无风险。两段之间必须有一次「配参数 → 看快照」的验证，否则执行端上线后无法判断参数是否生效。''',
        '8': [
            ('V1', '新表与字典就位', '执行 `SELECT COUNT(1) FROM information_schema.tables WHERE table_name IN (\'b_ai_param\',\'b_ai_output\')`；`SELECT COUNT(1) FROM sys_dict_data WHERE dict_type LIKE \'ai_%\'`', '表数 = 2；字典数据 = 23 条（4+8+6+5）', '待执行'),
            ('V2', '菜单与按钮权限', '打开「算法目录管理」，点「新增」，进入弹窗', '弹窗内出现「输入参数」「输出参数」两个页签；按钮权限足够时「新增参数」可点，权限不足时提示无权限', '待执行'),
            ('V3', '参数新增与唯一校验', '输入参数页签新增两条同位置同键名的行并保存', '第二次保存失败并提示「同一位置下已存在参数『img』」', '待执行'),
            ('V4', '图片参数唯一', '把两行都标记为图片后保存', '保存失败并提示「只能有一个参数承载图片」', '待执行'),
            ('V5', '排序落库', '新增三行不同键名，用上下移把顺序调成 B、A、C，点「确定」', '`SELECT param_key, sort_no FROM b_ai_param WHERE config_id = ? ORDER BY sort_no` 返回 B=1、A=2、C=3', '待执行'),
            ('V6', '出参解析样例', '输出参数页签配 `data.objects[0].score`（置信度）与 `code`（结果编码），点「解析样例」贴入真实响应', '两行分别取到数值与码值；把路径改成不存在的层级后该行回显「未取到」且不报错', '待执行'),
            ('V7', '快照下发', '配好参数后手动执行一轮抽帧，查任务行', '`b_frame_task.algo_json` 中出现 `params` 与 `outputs` 两个数组，键名为 `paramKey`/`paramType`/`paramSource`/`isImage`/`sortNo` 与 `fieldPath`/`fieldType`', '待执行'),
            ('V8', '存量算法不受影响', '挑一条未配参数的旧算法，手动执行一轮', '`algo_json` 中无 `params`/`outputs` 键；识别结果与改动前一致', '待执行'),
            ('V9', '执行端按配置拼装', '执行端发布后，用配好参数的算法跑一轮，查看控制面「对接日志」', '`req_summary` 中出现按配置拼出的字段（图片只记长度），`resp_code` 为成功码', '待执行'),
            ('V10', '端到端结果一致', '同一张图、同一平台在配置前后各跑一次', '`ai_has_alarm`、`ai_confidence`、`ai_alarm_type` 三项一致（置信度允许 1e-6 误差）', '待执行'),
            ('V11', '无权限拦截', '用无参数权限码的账号调用 `POST /algorithmgateway/aiParam/addAiParam`', '返回 403，不落库', '待执行'),
        ],
        '9': [
            ('控制面代码', '参数页签出现异常、或保存时报错影响既有算法配置', '回退 `ruoyi-business` 与 `plus-ui` 到发布前版本', '`b_ai_param` / `b_ai_output` 表保留不动（新代码不回退时不影响旧逻辑）；已配的参数不丢', '算法目录弹窗回到原三分区，算法配置可正常增删改'),
            ('数据库（表）', '新表影响既有查询（理论不会，均为新表）', '`DROP TABLE b_ai_param; DROP TABLE b_ai_output;`', '仅丢弃已配的参数定义，`b_ai_config` 与业务数据不受影响', '算法目录页两页签消失（如需可回退前端）'),
            ('字典', '字典值或标签错误导致下拉显示异常', '用备份表回灌：`DELETE FROM sys_dict_data WHERE dict_type LIKE \'ai_%\'; DELETE FROM sys_dict_type WHERE dict_type IN (\'ai_param_type\',\'ai_param_source\',\'ai_param_system_field\',\'ai_output_field_type\');` 后按 8.2 备份回灌', '仅影响四个下拉的显示，不影响已存数据', '页面下拉按旧字典显示'),
            ('菜单与按钮权限', '按钮不显示或多出无用按钮', '按 8.2 备份表回灌 `sys_menu` 中 2221~2224 四行', '仅影响菜单可见性', '算法目录的按钮恢复原状'),
            ('执行端', '执行端按配置拼装后识别全部失败，或误判告警', '回退 `火情预警抽帧服务` 到发布前版本并重启', '执行端恢复内置协议；控制面已配的参数仍在，但不生效（执行端不再读）', '识别结果恢复到配置前状态；`b_ai_param` 数据保留供下次发布复用'),
            ('全量回退', '控制面与执行端都需撤回', '先回退执行端 → 再回退控制面前后端 → 最后按需清表与字典', '顺序不可颠倒：先回退执行端可保证「快照有参数但执行端不认」不会发生', '抽帧与识别链路与发布前完全一致'),
        ],
    },
}

if __name__ == '__main__':
    path, size, lines = E.write_doc(MOD)
    print('WROTE', path, size, 'B', lines, 'lines')

-- ==================================================================
-- 08-新增字段补丁.sql
-- ------------------------------------------------------------------
-- 用途：把开发库补齐到「.doc/项目信息/表结构/00~07」描述的当前结构，
--       修复 QA 期间 27 个业务接口因缺列报 Unknown column 而失败的问题。
--
-- 数据来源：
--   1) .doc/项目信息/表结构/00-表结构总览.md ~ 07-示例表.sql（当前结构基准）
--   2) .doc/项目信息/测试/证据-缺失字段清单.txt（QA 现场缺失清单）
--   3) 实测对账：开发库 192.168.2.126:3307 / intelligent_fire_warning
--      （MySQL 8.0.21，2026-11-26 实测）
--
-- 规模：12 张表 ADD COLUMN 共 80 列 + 1 处列改名 + 1 张表新建
--       另含 3 处类型修正、25 个索引补齐
--
-- 【执行须知】
--   1) MySQL 8.0.21 不支持 ADD COLUMN IF NOT EXISTS，重复执行会报 1060
--      Duplicate column name。本脚本按「一次性执行」编写；

-- =====================================================================
-- 16. R25：b_ai_call_log 升级为算法结果表（每帧 × 每算法一行）
--
-- 执行端 TaskExecutor#writeAiLog 一次调用插一行，算法之间不覆盖；
-- b_frame_grab_record.ai_* 只保留主算法（algo_json 第一条）汇总。
-- 落库脚本见 sql/p14_batch9_ai_result.sql（幂等，可重复执行）。
-- =====================================================================
ALTER TABLE `b_ai_call_log`
    ADD COLUMN `task_no` varchar(32) DEFAULT NULL COMMENT '抽帧任务号（b_frame_task.task_no）' AFTER `device_code`,
    ADD COLUMN `grab_record_id` bigint(20) DEFAULT NULL COMMENT '抽帧记录ID（b_frame_grab_record.id）' AFTER `frame_no`,
    ADD COLUMN `algo_id` bigint(20) DEFAULT NULL COMMENT '算法资产ID（b_algorithm_asset.id）' AFTER `algo_name`,
    ADD KEY `idx_task_no` (`task_no`),
    ADD KEY `idx_grab_record` (`grab_record_id`);

--      如需可重复执行，用文末「附录 B：幂等版」的写法改写。
--   2) 每张表合并成一条 ALTER TABLE，表内要么全成功要么全回滚，
--      不会出现「加了一半」的中间态。
--   3) AFTER 子句全部沿用 .doc 表结构的原始定义，保证列顺序与文档一致。
--   4) 执行前建议先备份：
--      mysqldump -h<host> -P<port> -uroot -p --single-transaction \
--                intelligent_fire_warning > backup_before_patch.sql
--
-- 【与「证据-缺失字段清单.txt」的差异说明】
--   证据清单记 55 列 / 10 张表，实测缺 80 列 / 12 张表，差异如下：
--     + b_frame_grab_record  缺 15 列  证据清单未收录，但实体 FrameGrabRecord
--                                     映射了这 15 个字段，一查必炸
--     + b_frame_task         缺  4 列  stage_grab_ms / stage_decode_ms /
--                                     stage_encode_ms / stage_push_ms
--                                     FrameTaskMapper 裸 SQL 直接查这 4 列；
--                                     证据清单只记了 stage_grab_ms，且第 2 项
--                                     误记成列名「0」（扫描脚本的解析残留）
--     + b_ticket_disposal    缺  4 列  证据清单未收录
--                                     （work_order_id 为改名，不计入缺列）
--     + b_work_order         缺 21 列  证据清单记 19 列，漏了 source_id、source_desc
--     + b_frame_node         缺  1 列  tenant_id（实体继承 TenantEntity，
--                                     多租户拦截器会自动拼 tenant_id 条件）
--     + b_node_group         缺  1 列  tenant_id（同上）
--     = b_node_topic_sub     整表缺失  代码有 NodeTopicSub 实体/Mapper/Service，
--                                     线上完全没有这张表，需要 CREATE TABLE
--   说明：证据清单里 b_frame_task 的「0」不是列名，是扫描脚本的解析残留，
--         真实列是 4 个 stage_* 耗时列。
-- ==================================================================


-- ==================================================================
-- 0. b_node_topic_sub —— 整表缺失，需要新建
--    代码侧：NodeTopicSub 实体 + NodeTopicSubMapper + NodeTopicSubServiceImpl
--            均已就位（节点管理 / 节点详情页要用）
--    注意：该实体未继承 TenantEntity，因此本表不带 tenant_id
-- ==================================================================
CREATE TABLE IF NOT EXISTS `b_node_topic_sub` (
    `id` bigint(20) NOT NULL COMMENT '主键ID',
    `node_id` bigint(20) NOT NULL COMMENT '节点ID',
    `node_code` varchar(32) NOT NULL COMMENT '节点编码冗余',
    `topic_name` varchar(128) NOT NULL COMMENT '主题名称',
    `consumer_group` varchar(128) DEFAULT NULL COMMENT '消费组（不同组不重复消费）',
    `partition_count` int(11) DEFAULT NULL COMMENT '分区数',
    `current_offset` bigint(20) DEFAULT NULL COMMENT '当前已消费位点',
    `latest_offset` bigint(20) DEFAULT NULL COMMENT '最新位点',
    `lag` bigint(20) DEFAULT NULL COMMENT '积压量 = 库内未消费完的消息条数(b_mq_message 统计)',
    `last_consume_time` datetime DEFAULT NULL COMMENT '最近消费时间（长时间不动=停摆）',
    `collect_time` datetime DEFAULT NULL COMMENT '本次采集时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_node_topic` (`node_id`, `topic_name`, `consumer_group`),
    KEY `idx_topic` (`topic_name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '节点订阅关系与消费位点';


-- ==================================================================
-- 1. b_ai_config —— AI 接口配置表
--    对应失败接口：/fire/aiConfig/pageAiConfigs、optionAiConfigs、listAlgoOptions
--    缺 3 列：version、scene_tags、call_mode
-- ==================================================================
ALTER TABLE `b_ai_config`
    ADD COLUMN `version` VARCHAR(32) NOT NULL DEFAULT '1.0.0' COMMENT '算法版本，同一算法名称可多版本，与名称联合唯一' AFTER `config_name`,
    ADD COLUMN `scene_tags` VARCHAR(100) DEFAULT NULL COMMENT '适用场景，逗号分隔：1白天 2夜间 3林区 4草场 5多烟雾' AFTER `version`,
    ADD COLUMN `call_mode` CHAR(1) NOT NULL DEFAULT '0' COMMENT '调用方式：0同步 1异步（异步只落库留痕，由消息中枢消费者驱动）' AFTER `timeout`;

-- 存量行 version 回填为默认 '1.0.0'；config_name 无重复，唯一索引可建
ALTER TABLE `b_ai_config`
    ADD UNIQUE KEY `uk_algo_name_version` (`config_name`, `version`, `is_deleted`);


-- ==================================================================
-- 2. b_ai_call_log —— AI 调用日志表
--    对应失败接口：/fire/aiCallLog/pageAiCallLogs、getFailReasonStatistics
--    缺 6 列：call_no、device_code、frame_no、algo_name、algo_version、fail_reason
-- ==================================================================
ALTER TABLE `b_ai_call_log`
    ADD COLUMN `call_no` VARCHAR(40) DEFAULT NULL COMMENT '调用编号：AI + yyyyMMdd + 4位序号' AFTER `id`,
    ADD COLUMN `device_code` VARCHAR(64) DEFAULT NULL COMMENT '设备编号：设备编码（b_device_info.device_id），不是通道编号' AFTER `channel_name`,
    ADD COLUMN `frame_no` VARCHAR(64) DEFAULT NULL COMMENT '图像/帧编号，来自抽帧任务' AFTER `device_code`,
    ADD COLUMN `algo_name` VARCHAR(100) DEFAULT NULL COMMENT '本次实际调用的算法名称' AFTER `frame_no`,
    ADD COLUMN `algo_version` VARCHAR(32) DEFAULT NULL COMMENT '算法版本快照' AFTER `algo_name`,
    ADD COLUMN `fail_reason` CHAR(1) DEFAULT NULL COMMENT '失败原因：1超时 2服务不可达 3返回格式异常 4其他异常';

-- 存量 459 行 call_no 均为 NULL，MySQL 唯一索引允许多行 NULL，可直接建
ALTER TABLE `b_ai_call_log`
    ADD UNIQUE KEY `uk_call_no` (`call_no`),
    ADD KEY `idx_fail_reason` (`fail_reason`),
    ADD KEY `idx_algo_name` (`algo_name`);

-- 类型修正：线上是 longblob，文档要求 longtext（存 JSON 文本，blob 会在字符集转换时出错）
ALTER TABLE `b_ai_call_log`
    MODIFY COLUMN `request_data` longtext DEFAULT NULL COMMENT '请求数据(demo版含完整图片BASE64,后期优化为OSS地址)';


-- ==================================================================
-- 3. b_alarm_rule —— 告警规则表
--    对应失败接口：/workorder/alarmRule/pageAlarmRules
--    缺 4 列：algo、consecutive_hits、judge_window_minutes、notify_channel_ids
--    另需补生成列 algo_result_key（依赖 algo 列，必须在其之后执行）
-- ==================================================================
ALTER TABLE `b_alarm_rule`
    ADD COLUMN `algo` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '识别算法名称(对应算法网关配置的算法名)' AFTER `rule_name`,
    ADD COLUMN `consecutive_hits` int(8) DEFAULT 1 COMMENT '连续命中次数:判定窗口内命中满N次才产生告警' AFTER `dedup_window_minutes`,
    ADD COLUMN `judge_window_minutes` int(8) DEFAULT 10 COMMENT '判定窗口(分钟):统计连续命中回溯多长时间' AFTER `consecutive_hits`,
    ADD COLUMN `notify_channel_ids` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '触达方式:通知渠道ID列表(逗号分隔)' AFTER `judge_window_minutes`;

-- 生成列：把「算法 + 识别结果」固化成唯一键，供抽帧后唯一定位规则
-- 必须在 algo 列存在之后执行，否则报 3106 unknown column
ALTER TABLE `b_alarm_rule`
    ADD COLUMN `algo_result_key` varchar(160)
        GENERATED ALWAYS AS (CONCAT(`algo`, '#', `alarm_type`)) STORED
        COMMENT '算法+识别结果唯一键(生成列)';

ALTER TABLE `b_alarm_rule`
    ADD UNIQUE KEY `uk_algo_result` (`algo_result_key`, `is_deleted`),
    ADD INDEX `idx_status` (`status`),
    ADD INDEX `idx_algo_type` (`algo`, `alarm_type`);

-- 类型修正：线上是 decimal(4,3)，文档要求 double（实体是 Double，精度会被截断）
ALTER TABLE `b_alarm_rule`
    MODIFY COLUMN `min_confidence` double DEFAULT 0.6 COMMENT '置信度阈值(0-1),低于阈值不判定';


-- ==================================================================
-- 4. b_frame_grab_record —— 视频抽帧记录表
--    证据清单未收录，但实体 FrameGrabRecord 映射了这 15 个字段，
--    缺任意一个都会在「抽帧记录 / 识别记录」页面报 Unknown column
--    线上只有 19 列（旧结构），这里一次性补齐到 34 列
-- ==================================================================
ALTER TABLE `b_frame_grab_record`
    ADD COLUMN `device_id` bigint DEFAULT NULL COMMENT '设备主键(b_device_info.id)',
    ADD COLUMN `stream_type` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '流类型：flv/rtmp/rtsp',
    ADD COLUMN `task_no` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '抽帧任务号',
    ADD COLUMN `frame_no` int DEFAULT NULL COMMENT '抽帧序号',
    ADD COLUMN `algo_name` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '本次调用的算法名称',
    ADD COLUMN `algo_version` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '算法版本',
    ADD COLUMN `image_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '图片对象存储key',
    ADD COLUMN `image_width` int DEFAULT NULL COMMENT '图片宽度(像素)',
    ADD COLUMN `image_height` int DEFAULT NULL COMMENT '图片高度(像素)',
    ADD COLUMN `reuse_hit` tinyint NOT NULL DEFAULT 0 COMMENT '是否复用图：1复用 0本次取流',
    ADD COLUMN `reuse_of_record_id` bigint DEFAULT NULL COMMENT '复用的源记录ID',
    ADD COLUMN `stage_grab_ms` int DEFAULT NULL COMMENT '取流阶段耗时(毫秒)',
    ADD COLUMN `stage_decode_ms` int DEFAULT NULL COMMENT '解码阶段耗时(毫秒)',
    ADD COLUMN `stage_encode_ms` int DEFAULT NULL COMMENT '编码阶段耗时(毫秒)',
    ADD COLUMN `stage_push_ms` int DEFAULT NULL COMMENT '推送阶段耗时(毫秒)';

-- 存量 382 行 reuse_hit 由 DEFAULT 0 回填
ALTER TABLE `b_frame_grab_record`
    ADD INDEX `idx_device` (`device_id`, `grab_time`),
    ADD INDEX `idx_task_no` (`task_no`),
    ADD INDEX `idx_reuse` (`reuse_hit`, `success`, `ai_success`, `ai_has_alarm`, `grab_time`);


-- ==================================================================
-- 5. b_frame_strategy —— 抽帧策略表
--    对应失败接口：/frame/frameStrategy/pageStrategies、getGlobalStrategy
--    缺 11 列：strategy_name、is_global、group_names、algos、rule_ids、status、
--              pause_after_fail、reuse_enabled、reuse_window_minutes、
--              reuse_range、image_keep_days
--    另补文档中的 algo 列（代码当前用 algos 逗号串，algo 为兼容保留列）
-- ==================================================================
ALTER TABLE `b_frame_strategy`
    ADD COLUMN `strategy_name` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '策略名称，全局唯一' AFTER `id`,
    ADD COLUMN `is_global` tinyint NOT NULL DEFAULT 0 COMMENT '是否全局默认策略：1是 0否' AFTER `strategy_name`,
    ADD COLUMN `group_names` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '覆盖分组名称冗余(逗号分隔，列表展示用)' AFTER `is_global`,
    ADD COLUMN `algos` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '识别算法名称(逗号分隔)' AFTER `group_names`,
    ADD COLUMN `rule_ids` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '绑定的告警规则ID(逗号分隔，空=只识别不告警)' AFTER `algos`,
    ADD COLUMN `status` tinyint NOT NULL DEFAULT 0 COMMENT '策略状态：0草稿 1生效 2停用' AFTER `is_global`,
    ADD COLUMN `pause_after_fail` int NOT NULL DEFAULT 5 COMMENT '连续失败暂停阈值：连续抽帧失败达到该次数即置设备异常暂停' AFTER `backoff_seconds`,
    ADD COLUMN `reuse_enabled` char(1) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '0' COMMENT '画面复用开关：1开 0关' AFTER `pause_after_fail`,
    ADD COLUMN `reuse_window_minutes` int NOT NULL DEFAULT 5 COMMENT '复用窗口(分钟)' AFTER `reuse_enabled`,
    ADD COLUMN `reuse_range` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'GROUP' COMMENT '复用范围：DEVICE/GROUP/ALL' AFTER `reuse_window_minutes`,
    ADD COLUMN `image_keep_days` int NOT NULL DEFAULT 7 COMMENT '图片本地保留天数(1~365)，由执行端按此清理' AFTER `image_quality`,
    ADD COLUMN `algo` VARCHAR(100) DEFAULT NULL COMMENT '识别算法名称（引用算法目录），为空表示使用唯一启用算法' AFTER `channel_name`;

-- 存量 5 行 strategy_name 由 DEFAULT '' 回填，需按策略补名（见 §14 数据修正）
ALTER TABLE `b_frame_strategy`
    ADD INDEX `idx_algo` (`algo`),
    ADD INDEX `idx_is_global` (`is_global`),
    ADD INDEX `idx_status` (`status`);


-- ==================================================================
-- 6. b_frame_task —— 抽帧任务表
--    对应失败接口：/frame/frameObserve/*、/frame/frameOverview/*
--    缺 4 列：stage_grab_ms、stage_decode_ms、stage_encode_ms、stage_push_ms
--    FrameTaskMapper 的 deviceStats / grabStageSamples / decodeStageSamples /
--    encodeStageSamples / pushStageSamples 五处裸 SQL 都直接查这 4 列
-- ==================================================================
ALTER TABLE `b_frame_task`
    ADD COLUMN `stage_grab_ms` int DEFAULT NULL COMMENT '取流阶段耗时(毫秒)' AFTER `cost_ms`,
    ADD COLUMN `stage_decode_ms` int DEFAULT NULL COMMENT '解码阶段耗时(毫秒)' AFTER `stage_grab_ms`,
    ADD COLUMN `stage_encode_ms` int DEFAULT NULL COMMENT '编码阶段耗时(毫秒)' AFTER `stage_decode_ms`,
    ADD COLUMN `stage_push_ms` int DEFAULT NULL COMMENT '推送阶段耗时(毫秒)' AFTER `stage_encode_ms`;


-- ==================================================================
-- 7. b_frame_node —— 抽帧执行节点登记表
--    对应失败接口：/node/node/pageNodes、getNodeStatistics、listNodeGroups
--    缺 1 列：tenant_id
--    实体 FrameNode extends TenantEntity，多租户拦截器会自动拼 tenant_id 条件
-- ==================================================================
ALTER TABLE `b_frame_node`
    ADD COLUMN `tenant_id` varchar(20) NOT NULL DEFAULT '000000' COMMENT '租户id' AFTER `id`;


-- ==================================================================
-- 8. b_node_group —— 节点分组表
--    对应失败接口：/node/node/listNodeGroups、/node/guard/pageNodeGuardPolicies
--    缺 1 列：tenant_id（实体 NodeGroup extends TenantEntity）
-- ==================================================================
ALTER TABLE `b_node_group`
    ADD COLUMN `tenant_id` varchar(20) NOT NULL DEFAULT '000000' COMMENT '租户id' AFTER `id`;


-- ==================================================================
-- 9. b_notify_channel —— 通知渠道配置表
--    对应失败接口：/notify/notifyChannel/pageNotifyChannels、listAvailableChannels
--    缺 2 列：degrade_order、app_key_cipher
-- ==================================================================
ALTER TABLE `b_notify_channel`
    ADD COLUMN `degrade_order` INT(4) NOT NULL DEFAULT 0 COMMENT '渠道降级顺序(升序逐个尝试，成功即停；0 表示未设置)',
    ADD COLUMN `app_key_cipher` VARCHAR(500) NULL COMMENT '凭证密文(AES，ENC: 前缀；密钥/证书/密码等敏感字段，页面只回显掩码)';

-- 存量渠道 channel_type 无重复，唯一索引可建
ALTER TABLE `b_notify_channel`
    ADD UNIQUE KEY `uk_channel_type` (`channel_type`, `is_deleted`);


-- ==================================================================
-- 10. b_notify_record —— 通知发送记录表
--     对应失败接口：/notify/notifyRecord/pageNotifyRecords
--     缺 6 列：event_type、biz_id、biz_no、deliver_time、resend_time、resend_user
-- ==================================================================
ALTER TABLE `b_notify_record`
    ADD COLUMN `event_type` VARCHAR(20) NOT NULL DEFAULT 'ALARM' COMMENT '事件类型(字典 notify_event_type：ALARM火情告警 WORK_ORDER工单 NODE_OVERLOAD节点过载 QUEUE_LAG消息积压 TEST测试)',
    ADD COLUMN `biz_id` BIGINT NULL COMMENT '业务主键(告警id / 工单id / 节点id，按 event_type 解释)',
    ADD COLUMN `biz_no` VARCHAR(64) NULL COMMENT '业务编号(告警编号 / 工单编号，便于页面直达)',
    ADD COLUMN `deliver_time` DATETIME NULL COMMENT '送达时间(同步调用成功即写，等价已送达)',
    ADD COLUMN `resend_time` DATETIME NULL COMMENT '最近一次重发时间',
    ADD COLUMN `resend_user` VARCHAR(64) NULL COMMENT '最近一次重发操作人';

-- 存量 41 行 event_type 由 DEFAULT 'ALARM' 回填
ALTER TABLE `b_notify_record`
    ADD KEY `idx_event_time` (`event_type`, `send_time`),
    ADD KEY `idx_biz` (`event_type`, `biz_id`);


-- ==================================================================
-- 11. b_ticket_disposal —— 工单处置记录表
--     证据清单未收录，缺 4 列；另有 1 处列改名
--     改名原因：原 ticket_id 存的本来就是工单ID，改名消除与告警ID的歧义
--               （见 TicketDisposal 实体注释 + sql/p7_batch2_workorder_audit.sql）
--     改名是原地 CHANGE，数据与 NOT NULL 约束都保留，无需回填
-- ==================================================================
ALTER TABLE `b_ticket_disposal`
    CHANGE COLUMN `ticket_id` `work_order_id` BIGINT NOT NULL COMMENT '工单ID';

ALTER TABLE `b_ticket_disposal`
    MODIFY COLUMN `dispose_result` VARCHAR(20) DEFAULT NULL COMMENT '处置结论：1已扑灭 2已控制 3需支援 4其他',
    ADD COLUMN `fire_status` VARCHAR(20) DEFAULT NULL COMMENT '火情现状：1已熄灭 2明火 3阴燃 4无火情' AFTER `dispose_result`,
    ADD COLUMN `burned_area` DECIMAL(10,2) DEFAULT NULL COMMENT '过火面积（亩）' AFTER `fire_status`,
    ADD COLUMN `disposal_action` VARCHAR(500) DEFAULT NULL COMMENT '处置措施：1直接扑打 2开设隔离带 3以水灭火 4机械灭火 5等待支援（逗号多选）' AFTER `burned_area`,
    ADD COLUMN `need_support` CHAR(1) DEFAULT '0' COMMENT '是否需要增援(0否 1是)' AFTER `disposal_action`;

-- 索引跟着列名一起换
ALTER TABLE `b_ticket_disposal`
    DROP INDEX `idx_ticket_id`,
    ADD INDEX `idx_work_order_id` (`work_order_id`);


-- ==================================================================
-- 12. b_work_order —— 工单表
--     对应失败接口：/workorder/workOrder/pageWorkOrders、getWorkOrderStatistics、
--                 pageMyTodoWorkOrders、pagePendingAuditWorkOrders
--     缺 21 列（证据清单记 19 列，漏了 source_id、source_desc）
-- ==================================================================
ALTER TABLE `b_work_order`
    ADD COLUMN `source_type` VARCHAR(20) NOT NULL DEFAULT 'ALARM' COMMENT '工单来源：ALARM火情告警 DEVICE设备异常 DEVICE_FAULT设备故障 NODE节点异常',
    ADD COLUMN `source_id` bigint DEFAULT NULL COMMENT '来源业务ID（告警工单=告警ID，设备工单=设备ID）' AFTER `source_type`,
    ADD COLUMN `source_detail` VARCHAR(255) DEFAULT NULL COMMENT '来源说明：设备离线超时30分钟/连续5次抽帧失败等' AFTER `source_type`,
    ADD COLUMN `source_desc` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '来源描述（设备工单记录设备名称与异常原因）' AFTER `source_id`,
    ADD COLUMN `group_id` bigint DEFAULT NULL COMMENT '设备分组ID(快照)' AFTER `region_name`,
    ADD COLUMN `group_name` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '设备分组名称(快照)' AFTER `group_id`,
    ADD COLUMN `auditor_user_id` BIGINT DEFAULT NULL COMMENT '指定审核人ID（派单时确定，待审核列表按此列过滤）' AFTER `dispatch_remark`,
    ADD COLUMN `auditor_user_name` VARCHAR(64) DEFAULT NULL COMMENT '指定审核人姓名' AFTER `auditor_user_id`,
    ADD COLUMN `checkin_status` CHAR(1) DEFAULT '0' COMMENT '签到状态(0未签到 1已签到)，只记录不校验位置、不阻断提交处置' AFTER `finish_time`,
    ADD COLUMN `checkin_time` DATETIME DEFAULT NULL COMMENT '签到时间' AFTER `checkin_status`,
    ADD COLUMN `checkin_longitude` DECIMAL(10,6) DEFAULT NULL COMMENT '签到经度' AFTER `checkin_time`,
    ADD COLUMN `checkin_latitude` DECIMAL(10,6) DEFAULT NULL COMMENT '签到纬度' AFTER `checkin_longitude`,
    ADD COLUMN `audit_user_id` BIGINT DEFAULT NULL COMMENT '实际审核人ID（点通过/退回的人）' AFTER `checkin_latitude`,
    ADD COLUMN `audit_user_name` VARCHAR(64) DEFAULT NULL COMMENT '实际审核人姓名' AFTER `audit_user_id`,
    ADD COLUMN `audit_time` DATETIME DEFAULT NULL COMMENT '实际审核时间' AFTER `audit_user_name`,
    ADD COLUMN `reject_count` INT DEFAULT 0 COMMENT '被退回次数' AFTER `audit_time`,
    ADD COLUMN `last_reject_reason` VARCHAR(512) DEFAULT NULL COMMENT '最后一次退回意见' AFTER `reject_count`,
    ADD COLUMN `void_user_id` BIGINT DEFAULT NULL COMMENT '作废人ID' AFTER `close_time`,
    ADD COLUMN `void_user_name` VARCHAR(64) DEFAULT NULL COMMENT '作废人姓名' AFTER `void_user_id`,
    ADD COLUMN `void_time` DATETIME DEFAULT NULL COMMENT '作废时间' AFTER `void_user_name`,
    ADD COLUMN `void_reason` VARCHAR(512) DEFAULT NULL COMMENT '作废原因' AFTER `void_time`;

-- 存量 7 行 source_type 由 DEFAULT 'ALARM' 回填
ALTER TABLE `b_work_order`
    ADD INDEX `idx_source` (`source_type`, `source_id`),
    ADD INDEX `idx_status_dispatch` (`status`, `dispatch_time`),
    ADD INDEX `idx_assignee_status` (`assignee_user_id`, `status`),
    ADD INDEX `idx_auditor_status` (`auditor_user_id`, `status`),
    ADD INDEX `idx_audit_time` (`audit_time`),
    ADD INDEX `idx_group_id` (`group_id`),
    ADD INDEX `idx_source_type` (`source_type`);


-- ==================================================================
-- 13. § 数据修正（会改变业务数据，默认注释掉，确认后再放开）
-- ==================================================================
-- 13.1 存量告警规则没有 algo，无法参与判定，按原迁移口径置为停用
--      （见 sql/p6_batch1_alarm_rebuild.sql；线上 9 条规则命中）
-- UPDATE `b_alarm_rule` SET `status` = '0' WHERE `algo` IS NULL;

-- 13.2 工单处置结论删掉「2误报」，存量 2 统一归为 4其他，避免页面出现无对应标签的码值
-- UPDATE `b_ticket_disposal` SET `dispose_result` = '4' WHERE `dispose_result` = '2';

-- 13.3 抽帧策略 strategy_name 新列为空串，需按通道补名（否则策略页显示空白）
--      全局行（id=1）固定命名，通道级行按设备名生成
-- UPDATE `b_frame_strategy` SET `strategy_name` = '全局默认策略' WHERE `id` = 1;
-- UPDATE `b_frame_strategy` s
--     JOIN `b_device_info` d ON d.`id` = s.`channel_id`
--     SET s.`strategy_name` = CONCAT(d.`device_name`, '-抽帧策略')
--     WHERE s.`strategy_name` = '' AND s.`channel_id` IS NOT NULL;

-- 13.4 告警规则 algo 为空的存量规则，可按老字段 algo_ids 回填后再启用
--      （老字段 algo_ids / algo_match / algo_match_n / channel_scope 为历史遗留，
--        新代码不读，确认回填口径后可 DROP，详见 §14）
-- UPDATE `b_alarm_rule` SET `algo` = `algo_ids` WHERE `algo` IS NULL AND `algo_ids` IS NOT NULL;


-- ==================================================================
-- 14. § 历史遗留列（线上有、文档已废弃、当前代码不读写）
--     确认无需回填后再删；本脚本不主动执行
-- ==================================================================
-- b_alarm_rule    : algo_ids、algo_match、algo_match_n、channel_scope
-- b_work_order   : source、urge_time
-- b_ai_call_log  : algo_code、remark
-- b_alarm_ticket : claim_time、claim_user_id、claim_user_name、consensus_algos、
--                  disposal_path、frame_id、matched_rule_id、misjudge_source、
--                  route_area_id、route_area_name、route_time、route_user_id、
--                  route_user_name、urge_time
-- b_ticket_disposal : ticket_id（已改名为 work_order_id）、verify_conclusion、false_reason
-- b_device_group : parent_id
-- b_duty_schedule : group_id
-- b_duty_handover : group_id、group_name
--
-- ⚠️ b_alarm_ticket 的 route_* / claim_* / false_reason 列当前代码仍在使用
--    （AlarmTicket 实体 + AlarmTicketVo），不要删。


-- ==================================================================
-- 15. § 执行后核对查询
--     期望：以下查询返回的行数与「期望值」一致
-- ==================================================================
-- 15.1 逐表核对新增列是否齐全（返回 0 行 = 全部到位）
-- SELECT 'b_ai_config' AS tbl, COUNT(*) AS miss FROM information_schema.columns
--  WHERE table_schema = DATABASE() AND table_name = 'b_ai_config'
--    AND column_name IN ('version','scene_tags','call_mode')
-- UNION ALL SELECT 'b_ai_call_log', COUNT(*) FROM information_schema.columns
--  WHERE table_schema = DATABASE() AND table_name = 'b_ai_call_log'
--    AND column_name IN ('call_no','device_code','frame_no','algo_name','algo_version','fail_reason')
-- UNION ALL SELECT 'b_alarm_rule', COUNT(*) FROM information_schema.columns
--  WHERE table_schema = DATABASE() AND table_name = 'b_alarm_rule'
--    AND column_name IN ('algo','consecutive_hits','judge_window_minutes','notify_channel_ids','algo_result_key')
-- UNION ALL SELECT 'b_frame_grab_record', COUNT(*) FROM information_schema.columns
--  WHERE table_schema = DATABASE() AND table_name = 'b_frame_grab_record'
--    AND column_name IN ('device_id','stream_type','task_no','frame_no','algo_name','algo_version',
--                        'image_url','image_width','image_height','reuse_hit','reuse_of_record_id',
--                        'stage_grab_ms','stage_decode_ms','stage_encode_ms','stage_push_ms')
-- UNION ALL SELECT 'b_frame_strategy', COUNT(*) FROM information_schema.columns
--  WHERE table_schema = DATABASE() AND table_name = 'b_frame_strategy'
--    AND column_name IN ('strategy_name','is_global','group_names','algos','rule_ids','status',
--                        'pause_after_fail','reuse_enabled','reuse_window_minutes','reuse_range',
--                        'image_keep_days','algo')
-- UNION ALL SELECT 'b_frame_task', COUNT(*) FROM information_schema.columns
--  WHERE table_schema = DATABASE() AND table_name = 'b_frame_task'
--    AND column_name IN ('stage_grab_ms','stage_decode_ms','stage_encode_ms','stage_push_ms')
-- UNION ALL SELECT 'b_frame_node', COUNT(*) FROM information_schema.columns
--  WHERE table_schema = DATABASE() AND table_name = 'b_frame_node' AND column_name = 'tenant_id'
-- UNION ALL SELECT 'b_node_group', COUNT(*) FROM information_schema.columns
--  WHERE table_schema = DATABASE() AND table_name = 'b_node_group' AND column_name = 'tenant_id'
-- UNION ALL SELECT 'b_notify_channel', COUNT(*) FROM information_schema.columns
--  WHERE table_schema = DATABASE() AND table_name = 'b_notify_channel'
--    AND column_name IN ('degrade_order','app_key_cipher')
-- UNION ALL SELECT 'b_notify_record', COUNT(*) FROM information_schema.columns
--  WHERE table_schema = DATABASE() AND table_name = 'b_notify_record'
--    AND column_name IN ('event_type','biz_id','biz_no','deliver_time','resend_time','resend_user')
-- UNION ALL SELECT 'b_ticket_disposal', COUNT(*) FROM information_schema.columns
--  WHERE table_schema = DATABASE() AND table_name = 'b_ticket_disposal'
--    AND column_name IN ('work_order_id','fire_status','burned_area','disposal_action','need_support')
-- UNION ALL SELECT 'b_work_order', COUNT(*) FROM information_schema.columns
--  WHERE table_schema = DATABASE() AND table_name = 'b_work_order'
--    AND column_name IN ('source_type','source_id','source_detail','source_desc','group_id','group_name',
--                        'auditor_user_id','auditor_user_name','checkin_status','checkin_time',
--                        'checkin_longitude','checkin_latitude','audit_user_id','audit_user_name',
--                        'audit_time','reject_count','last_reject_reason','void_user_id','void_user_name',
--                        'void_time','void_reason');

-- 15.2 新建表是否到位（期望 1）
-- SELECT COUNT(*) AS tbl_exists FROM information_schema.tables
--  WHERE table_schema = DATABASE() AND table_name = 'b_node_topic_sub';

-- 15.3 全库总列数复核（期望与 .doc 表结构一致）
-- SELECT COUNT(*) AS total_columns FROM information_schema.columns
--  WHERE table_schema = DATABASE();


-- ==================================================================
-- 15. 采集面 R16：配置改读库，执行端不再从 application*.yml 读业务参数
--    背景：frame.image.* / grab.* / ai.* / report.* / self-protection.* 全部删除，
--          图片目录固定 {可执行 jar 所在目录}/frames；
--          保留天数、质量、拉流超时/重试、熔断分钟、算法建连超时随任务行；
--          算法地址按任务里的 algo_ids 回查 b_algorithm_asset.api_path；
--          过载阈值取 b_node_guard_policy；磁盘告警水位取 b_frame_node。
--    说明：线上 b_algorithm_asset 已存在（仓库 sql 目录尚未收录），
--          本次只补「任务侧携带算法 ID」与「阈值/清理所需列」。
-- ==================================================================

-- 15.1 b_frame_task：算法资产 ID、算法建连超时（均由控制面生成任务时写入）
ALTER TABLE `b_frame_task`
    ADD COLUMN `algo_ids` varchar(512) DEFAULT NULL COMMENT '算法资产ID列表(逗号分隔，对应 b_algorithm_asset.id，顺序与 algo_json 一致)' AFTER `algo_json`,
    ADD COLUMN `ai_connect_timeout_seconds` int DEFAULT NULL COMMENT '算法建连超时(秒，源自抽帧策略)' AFTER `algo_ids`;

-- 15.2 b_frame_strategy：算法建连超时（策略 -> 任务快照的源头）
ALTER TABLE `b_frame_strategy`
    ADD COLUMN `ai_connect_timeout_seconds` int NOT NULL DEFAULT 5 COMMENT '算法建连超时(秒)，生成任务时写入 b_frame_task.ai_connect_timeout_seconds' AFTER `read_timeout`;

-- 15.3 b_frame_grab_record：保留天数随记录落库，清理任务按「本行 image_keep_days + create_time」判断过期
ALTER TABLE `b_frame_grab_record`
    ADD COLUMN `image_keep_days` int DEFAULT NULL COMMENT '图片保留天数(取自任务 b_frame_task.image_keep_days)' AFTER `create_time`;

-- 清理 SQL 会按 create_time 扫区间，补普通索引（线上数据量小，建索引代价可忽略）
ALTER TABLE `b_frame_grab_record`
    ADD KEY `idx_create_time` (`create_time`);

-- 15.4 b_frame_node：磁盘可用率告警水位（H4 下发落库，节点级强制保护）
-- 注意：这一列不落 b_frame_node —— H4 下发的磁盘水位由执行端自己保存（节点表不存该值），
-- 控制面只需要「知道水位是多少」用于页面展示，所以落在控制面节点表的同名列上；
-- 仓库侧的幂等版本见 sql/p24_batch19_planner_columns.sql 段 4。
ALTER TABLE `b_frame_node`
    ADD COLUMN `disk_warn_percent` int NOT NULL DEFAULT 15 COMMENT '磁盘可用率告警水位(%)，低于该值停止领新任务；H4 可下发' AFTER `image_root_dir`;


-- 附录 B：幂等版写法（需要重复执行时用）
--   MySQL 8.0.21 没有 ADD COLUMN IF NOT EXISTS，重复执行会报
--   1060 Duplicate column name / 1061 Duplicate key name。
--   仓库既有做法见 sql/p9_batch4_frame_strategy.sql、sql/p12_batch7_notify_fulfill.sql：
--   先查 information_schema 再决定要不要执行。
--
--   单列模板：
--     SET @sql = (SELECT IF(
--         (SELECT COUNT(*) FROM information_schema.columns
--           WHERE table_schema = DATABASE() AND table_name = 'b_notify_channel'
--             AND column_name = 'degrade_order') = 0,
--         'ALTER TABLE `b_notify_channel` ADD COLUMN `degrade_order` INT(4) NOT NULL DEFAULT 0 COMMENT ''渠道降级顺序(升序逐个尝试，成功即停；0 表示未设置)''',
--         'SELECT 1'));
--     PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
--
--   索引模板（改查 information_schema.statistics）：
--     SET @sql = (SELECT IF(
--         (SELECT COUNT(*) FROM information_schema.statistics
--           WHERE table_schema = DATABASE() AND table_name = 'b_notify_channel'
--             AND index_name = 'uk_channel_type') = 0,
--         'ALTER TABLE `b_notify_channel` ADD UNIQUE KEY `uk_channel_type` (`channel_type`, `is_deleted`)',
--         'SELECT 1'));
--     PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
--
--   ⚠️ 注意：改写时，SQL 字符串内部的单引号要写成两个（''），
--      COMMENT 里的中文单引号也要一并处理。
-- ==================================================================

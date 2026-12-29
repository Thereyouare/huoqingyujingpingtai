-- ==================================================================
-- 04-节点与消息（9 张表）
-- 由仓库内 script/sql 与 sql/p*.sql 的 create+alter 合并而成，为「当前结构」
-- ==================================================================

-- b_frame_node 抽帧执行节点登记表
create table if not exists `b_frame_node` (
    `id` bigint(20) not null comment '主键ID',
    `node_code` varchar(32) not null comment '节点编码：N001 起，自增，注册后不再变',
    `node_name` varchar(64) not null comment '节点名称，唯一标识',
    `host_ip` varchar(64) not null comment 'IP/地址，不可达即判失联',
    `host_port` int(11) default 5500 comment '管理端口',
    `group_id` bigint(20) default null comment '所属节点分组(b_node_group.id)，空=默认分组',
    `group_name` varchar(64) default null comment '分组名称冗余',
    `subscribe_topics` varchar(512) default null comment '订阅 Topic，逗号分隔',
    `consumer_group` varchar(128) default null comment '消费组名（节点上报）',
    `max_concurrency` int(11) not null default 48 comment '处理能力：最多同时处理多少任务 1~512',
    `metric_items` varchar(128) default '1,2,3,4,5' comment '采集项，逗号：1CPU 2内存 3磁盘 4网络 5运行任务数',
    `metric_interval` int(11) not null default 30 comment '采集频率（秒）',
    `metric_keep_days` int(11) not null default 30 comment '性能数据保留天数',
    `enable_status` char(1) not null default '1' comment '启用状态：1启用 0停用（停用前必须先迁移任务）',
    `run_status` char(1) not null default '1' comment '运行状态：1正常 2告警 3熔断 4失联 5恢复中',
    `running_tasks` int(11) not null default 0 comment '当前运行任务数（心跳上报）',
    `cpu_usage` decimal(5,2) default null comment '最近一次 CPU 使用率(%)',
    `mem_usage` decimal(5,2) default null comment '最近一次内存使用率(%)',
    `disk_usage` decimal(5,2) default null comment '最近一次磁盘使用率(%)',
    `last_heartbeat_time` datetime default null comment '最后一次心跳时间（超 90 秒判失联）',
    `last_offline_time` datetime default null comment '最后一次掉线时间',
    `fuse_time` datetime default null comment '进入熔断的时间',
    `recover_time` datetime default null comment '进入恢复中的时间',
    `register_time` datetime default null comment '首次注册时间',
    `remark` varchar(255) default null,
    `create_dept` bigint(20) default null,
    `create_by` bigint(20) default null,
    `create_time` datetime default current_timestamp,
    `update_by` bigint(20) default null,
    `update_time` datetime default current_timestamp on update current_timestamp,
    `is_deleted` char(1) default '0',
    `cpu_cores` int(11) default null comment 'CPU 核数（心跳上报，算百分比用）',
    `mem_total` bigint(20) default null comment '内存总量(MB)',
    `disk_free` decimal(12,1) default null comment '磁盘剩余(GB)',
    `agent_version` varchar(32) default null comment '执行端版本',
    `image_root_dir` varchar(255) default null comment '图片根目录（与 H4 下发值对账用）',
    `actual_topics` varchar(512) default null comment '执行端实际生效的订阅清单（逗号分隔，用于对账）',
    `last_command_time` datetime default null comment '最近一次成功下发指令的时间（60 秒防抖）',
    primary key (id),
    unique key uk_node_code (node_code, is_deleted),
    unique key uk_node_name (node_name, is_deleted),
    key idx_group (group_id),
    key idx_run_status (run_status),
    key idx_heartbeat (last_heartbeat_time)
) engine=innodb default charset=utf8mb4 comment='抽帧执行节点登记表';

-- b_node_group 节点分组（树形，两级）
create table if not exists `b_node_group` (
    `id` bigint(20) not null comment '主键ID',
    `parent_id` bigint(20) default 0 comment '父分组，0=顶级（最多两级）',
    `group_name` varchar(64) not null comment '分组名称',
    `group_path` varchar(255) default null comment '层级路径，如 /华东/机房A',
    `order_num` int(11) default 0 comment '排序',
    `remark` varchar(255) default null,
    `create_dept` bigint(20) default null,
    `create_by` bigint(20) default null,
    `create_time` datetime default current_timestamp,
    `update_by` bigint(20) default null,
    `update_time` datetime default current_timestamp on update current_timestamp,
    `is_deleted` char(1) default '0',
    primary key (id),
    key idx_parent (parent_id)
) engine=innodb default charset=utf8mb4 comment='节点分组（树形，两级）';

-- b_node_guard_policy 节点过载保护策略（分组级/节点级，节点级优先）
create table if not exists `b_node_guard_policy` (
    `id` bigint(20) not null comment '主键ID',
    `policy_name` varchar(64) not null comment '策略名称',
    `scope_type` char(1) not null default '1' comment '生效范围：1节点分组 2单节点',
    `group_id` bigint(20) default null comment '节点分组ID（scope_type=1）',
    `node_id` bigint(20) default null comment '节点ID（scope_type=2）',
    `cpu_warn` int(11) not null default 80 comment 'CPU 告警阈值(%)，只提醒不暂停',
    `cpu_fuse` int(11) not null default 90 comment 'CPU 熔断阈值(%)',
    `mem_warn` int(11) not null default 80 comment '内存告警阈值(%)',
    `mem_fuse` int(11) not null default 90 comment '内存熔断阈值(%)',
    `cpu_recover` int(11) not null default 60 comment 'CPU 恢复阈值(%)，CPU 低于它才考虑解除熔断',
    `mem_recover` int(11) not null default 60 comment '内存恢复阈值(%)，内存低于它才考虑解除熔断',
    `continuous_count` int(11) not null default 3 comment '持续判定次数 1~20，连续命中才熔断',
    `fuse_action` char(1) not null default '1' comment '熔断动作：1暂停领取新任务 2暂停消费并挂起 3全部停止',
    `status` char(1) not null default '1' comment '启用状态：1启用 0停用',
    `remark` varchar(255) default null,
    `create_dept` bigint(20) default null,
    `create_by` bigint(20) default null,
    `create_time` datetime default current_timestamp,
    `update_by` bigint(20) default null,
    `update_time` datetime default current_timestamp on update current_timestamp,
    `is_deleted` char(1) default '0',
    primary key (id),
    key idx_scope (scope_type, group_id, node_id)
) engine=innodb default charset=utf8mb4 comment='节点过载保护策略（分组级/节点级，节点级优先）';

-- b_node_metric 节点性能采集（宽表，一行一个时刻）
create table if not exists `b_node_metric` (
    `id` bigint(20) not null comment '主键ID',
    `node_id` bigint(20) not null comment '节点ID',
    `node_code` varchar(32) not null comment '节点编码冗余',
    `cpu_usage` decimal(5,2) default null comment 'CPU 使用率(%)',
    `mem_usage` decimal(5,2) default null comment '内存使用率(%)',
    `disk_usage` decimal(5,2) default null comment '磁盘使用率(%)',
    `net_in_kbps` decimal(10,2) default null comment '入站流量(kbps)',
    `net_out_kbps` decimal(10,2) default null comment '出站流量(kbps)',
    `running_tasks` int(11) default null comment '运行任务数',
    `collect_time` datetime not null comment '采集时间',
    `disk_free` decimal(12,1) default null comment '磁盘剩余(GB)（磁盘保护阈值判定用）',
    primary key (id),
    key idx_node_time (node_id, collect_time)
) engine=innodb default charset=utf8mb4 comment='节点性能采集（宽表，一行一个时刻）';

-- b_node_topic_sub 节点订阅关系与消费位点
create table if not exists `b_node_topic_sub` (
    `id` bigint(20) not null comment '主键ID',
    `node_id` bigint(20) not null comment '节点ID',
    `node_code` varchar(32) not null comment '节点编码冗余',
    `topic_name` varchar(128) not null comment '主题名称',
    `consumer_group` varchar(128) default null comment '消费组（不同组不重复消费）',
    `partition_count` int(11) default null comment '分区数',
    `current_offset` bigint(20) default null comment '当前已消费位点',
    `latest_offset` bigint(20) default null comment '最新位点',
    `lag` bigint(20) default null comment '积压量 = 库内未消费完的消息条数(b_mq_message 统计)',
    `last_consume_time` datetime default null comment '最近消费时间（长时间不动=停摆）',
    `collect_time` datetime default null comment '本次采集时间',
    primary key (id),
    unique key uk_node_topic (node_id, topic_name, consumer_group),
    key idx_topic (topic_name),
    unique key uk_node_topic (node_id, topic_name)
) engine=innodb default charset=utf8mb4 comment='节点订阅关系与消费位点';

-- b_node_event 节点事件与订阅变更留痕
create table if not exists `b_node_event` (
    `id` bigint(20) not null comment '主键ID',
    `node_id` bigint(20) default null comment '节点ID（订阅变更也记节点）',
    `node_code` varchar(32) default null comment '节点编码冗余',
    `event_type` varchar(32) not null comment '事件类型：REGISTER/ENABLE/DISABLE/ONLINE/OFFLINE/WARN/FUSE/RECOVER/SUBSCRIBE_CHANGE/MIGRATE/POLICY_HIT',
    `event_level` char(1) default '1' comment '级别：1提示 2重要 3严重',
    `event_content` varchar(500) default null comment '事件内容（含变更前后值）',
    `operator_name` varchar(64) default null comment '操作人（系统事件填「系统」）',
    `create_time` datetime default current_timestamp comment '发生时间',
    primary key (id),
    key idx_node_time (node_id, create_time),
    key idx_type (event_type)
) engine=innodb default charset=utf8mb4 comment='节点事件与订阅变更留痕';

-- b_mq_pipeline 消息消费管道配置
create table if not exists `b_mq_pipeline` (
    `id` bigint(20) not null comment '主键ID',
    `tenant_id` varchar(20) default '000000' comment '租户编号',
    `pipeline_name` varchar(100) not null comment '管道名称',
    `biz_type` char(1) not null comment '业务类型(字典 mq_biz_type：1抽帧任务 2图片识别 3告警通知 4外部推送)',
    `topic_name` varchar(100) not null comment 'Kafka Topic 短名(不含前缀)',
    `consumer_group` varchar(100) not null comment '消费者组',
    `node_group_ids` varchar(500) default null comment '消费节点分组ID集合(逗号分隔，仅用于展示与筛选)',
    `retry_max` int(11) default 3 comment '最大重试次数(0表示不重试，直接最终失败)',
    `retry_interval_seconds` int(11) default 30 comment '重试间隔(秒)',
    `over_limit_action` char(1) default '1' comment '超过重试上限后的处理(字典 mq_over_limit_action：1标记失败并告警 2仅标记失败)',
    `lag_warn_threshold` bigint(20) default 10000 comment '积压预警阈值(条)',
    `lag_warn_interval_minutes` int(11) default 30 comment '积压预警抑制间隔(分钟)',
    `warn_receiver_ids` varchar(200) default null comment '积压预警接收人ID集合(逗号分隔)',
    `dispatch_batch_size` int(11) default 200 comment '单轮补投批量(条)',
    `message_keep_days` int(11) default 7 comment '终态消息保留天数',
    `status` char(1) default '1' comment '启用状态(0停用 1启用)',
    `remark` varchar(255) default null comment '备注',
    `create_dept` bigint(20) default null comment '创建部门',
    `create_by` bigint(20) default null comment '创建者',
    `create_time` datetime default current_timestamp comment '创建时间',
    `update_by` bigint(20) default null comment '更新者',
    `update_time` datetime default current_timestamp on update current_timestamp comment '更新时间',
    `is_deleted` char(1) default '0' comment '是否删除(0正常 1已删除)',
    primary key (id),
    unique key uk_pipeline_name (pipeline_name, is_deleted),
    key idx_topic (topic_name),
    key idx_status (status)
) engine=innodb default charset=utf8mb4 comment='消息消费管道配置';

-- b_mq_message 消息主表（队列只传 id）
create table if not exists `b_mq_message` (
    `id` bigint(20) not null comment '主键ID',
    `tenant_id` varchar(20) default '000000' comment '租户编号',
    `pipeline_id` bigint(20) not null comment '管道ID',
    `pipeline_name` varchar(100) default null comment '管道名称(冗余，便于列表直接展示)',
    `biz_type` char(1) not null comment '业务类型(字典 mq_biz_type)',
    `topic_name` varchar(100) not null comment 'Kafka Topic 短名',
    `consumer_group` varchar(100) default null comment '消费者组(冗余)',
    `msg_key` varchar(200) default null comment '业务键(如 设备编码#帧号)',
    `device_code` varchar(64) default null comment '设备编码',
    `frame_no` int(11) default null comment '帧号',
    `msg_status` char(1) not null default '0' comment '消息状态(字典 mq_message_status：0待消费 1消费中 2待重试 3已消费 4最终失败 5已取消)',
    `payload` longtext default null comment '完整报文(列表查询不读取本列)',
    `payload_preview` varchar(2048) default null comment '报文预览(列表页展示，超长截断)',
    `payload_size` int(11) default null comment '报文字节数(UTF-8)',
    `dispatch_count` int(11) not null default 0 comment '投递次数(首投1，每次补投/重试+1)',
    `last_dispatch_time` datetime default null comment '最近投递时间',
    `produce_time` datetime not null comment '生产时间(列表默认查询窗口)',
    `consume_start_time` datetime default null comment '消费开始时间',
    `consume_time` datetime default null comment '消费完成时间(含最终失败，表示处理结束)',
    `retry_count` int(11) not null default 0 comment '已重试次数',
    `next_retry_time` datetime default null comment '下次重投时间',
    `fail_reason` char(1) default null comment '失败原因(字典 mq_fail_reason)',
    `fail_detail` varchar(500) default null comment '失败详情(异常摘要，超长截断)',
    `remark` varchar(255) default null comment '备注',
    `create_time` datetime default current_timestamp comment '创建时间',
    `update_time` datetime default current_timestamp on update current_timestamp comment '更新时间',
    `is_deleted` char(1) default '0' comment '是否删除(0正常 1已删除)',
    primary key (id),
    key idx_status_time (msg_status, produce_time),
    key idx_pipeline_status (pipeline_id, msg_status),
    key idx_device (device_code),
    key idx_retry (msg_status, next_retry_time),
    key idx_consume_time (consume_time)
) engine=innodb default charset=utf8mb4 comment='消息主表（队列只传 id）';

-- b_mq_action_log 消息处置留痕（重投/取消）
create table if not exists `b_mq_action_log` (
    `id` bigint(20) not null comment '主键ID',
    `tenant_id` varchar(20) default '000000' comment '租户编号',
    `msg_id` bigint(20) not null comment '消息ID',
    `pipeline_id` bigint(20) not null comment '管道ID(冗余，便于按管道查处置记录)',
    `action_type` char(1) not null comment '动作类型(字典 mq_message_action：1单条重投 2取消消息)',
    `transition_desc` varchar(200) default null comment '状态流转描述',
    `reason` varchar(512) not null comment '处置原因',
    `result_status` char(1) not null default '1' comment '处置结果(字典 sys_success_flag：1成功 2失败)',
    `fail_detail` varchar(500) default null comment '失败详情',
    `apply_user_id` bigint(20) default null comment '操作人ID',
    `apply_user_name` varchar(64) default null comment '操作人姓名',
    `create_time` datetime default current_timestamp comment '创建时间',
    primary key (id),
    key idx_msg (msg_id),
    key idx_pipeline_time (pipeline_id, create_time)
) engine=innodb default charset=utf8mb4 comment='消息处置留痕（重投/取消）';

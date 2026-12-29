-- ==================================================================
-- 01-设备与巡检（6 张表）
-- 由仓库内 script/sql 与 sql/p*.sql 的 create+alter 合并而成，为「当前结构」
-- ==================================================================

-- b_device_info 设备信息表（库内既有表：仓库脚本里没有它的建表语句，
-- 这里的结构与「实体类 + 方案 02 的 4.1 字段定义 + 4.2 改造 SQL」一致，执行前请与库内实际结构比对）
create table if not exists `b_device_info` (
    `id` bigint(20) not null comment '主键id',
    `tenant_id` varchar(20) not null default '000000' comment '系统租户id',
    `member_key` varchar(100) default null comment '视频云租户唯一识别码',
    `device_id` varchar(64) not null comment '设备接入编码，全局唯一（注意：与 b_frame_task.device_id(bigint 主键) 同名不同义）',
    `device_name` varchar(100) not null comment '设备名称',
    `install_location` varchar(255) default null comment '安装位置(林区/塔杆/卡口等)，工单派单定位用',
    `device_type` int(11) not null default 1 comment '设备类型(0IPC 1Smart 4NVR 5天翼看家IPC)',
    `protocol` int(11) default null comment '设备接入协议',
    `online_status` int(11) not null default 1 comment '在线状态(0离线 1在线)，系统判定不可手改',
    `device_status` int(11) not null default 1 comment '设备状态(0禁用 1启用)',
    `area_code` varchar(20) not null comment '所在地区编码，决定数据权限与工单责任单位',
    `group_id` bigint(20) default null comment '所属分组ID（多对一，一台设备只归一个分组）',
    `address` varchar(255) default null comment '设备地址',
    `longitude` decimal(10,6) default null comment '经度',
    `latitude` decimal(10,6) default null comment '纬度',
    `device_model` varchar(100) default null comment '设备型号',
    `factory_code` varchar(100) default null comment '厂家编码',
    `factory_name` varchar(100) default null comment '厂家名称',
    `remark` varchar(255) default null comment '备注',
    `create_dept` bigint(20) default null comment '创建部门',
    `create_by` bigint(20) default null comment '创建人',
    `create_time` datetime default current_timestamp comment '创建时间',
    `update_by` bigint(20) default null comment '更新人',
    `update_time` datetime default current_timestamp on update current_timestamp comment '更新时间',
    `is_deleted` char(1) not null default '0' comment '是否删除(0正常 1已删除)',
    primary key (`id`),
    unique key `uk_device_id` (`device_id`, `is_deleted`),
    key `idx_group_id` (`group_id`),
    key `idx_online_status` (`online_status`),
    key `idx_area_code` (`area_code`)
) engine=innodb default charset=utf8mb4 comment='设备信息表';

-- b_device_group 设备分组表
create table if not exists `b_device_group` (
    `id` bigint NOT NULL COMMENT '主键id，使用雪花ID',
    `tenant_id` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '000000' COMMENT '系统租户id',
    `group_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '分组名称',
    `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
    `create_dept` bigint DEFAULT NULL COMMENT '创建部门',
    `create_by` bigint DEFAULT NULL COMMENT '创建人',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` bigint DEFAULT NULL COMMENT '更新人',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted` char(1) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '0' COMMENT '是否删除(0正常 1已删除)',
    `owner_user_ids` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '关联责任人用户ID，逗号分隔' AFTER `group_name`,
    `topics` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '订阅Topic，逗号分隔' AFTER `owner_user_ids`,
    `status` char(1) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '1' COMMENT '启用状态(0停用 1启用)' AFTER `topics`,
    `inspect_policy_id` bigint DEFAULT NULL COMMENT '关联的巡检策略ID（一个分组只能关联一条策略）' AFTER `status`,
    PRIMARY KEY (`id`),
    KEY `idx_group_name` (`group_name`),
    INDEX `idx_inspect_policy_id` (`inspect_policy_id`)
) engine=innodb default charset=utf8mb4 comment='设备分组表';

-- b_device_group_item 设备分组明细表
create table if not exists `b_device_group_item` (
    `id` bigint NOT NULL COMMENT '主键id，使用雪花ID',
    `tenant_id` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '000000' COMMENT '系统租户id',
    `group_id` bigint NOT NULL COMMENT '分组id(b_device_group.id)',
    `device_id` bigint NOT NULL COMMENT '设备id(b_device_info.id)',
    `create_dept` bigint DEFAULT NULL COMMENT '创建部门',
    `create_by` bigint DEFAULT NULL COMMENT '创建人',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` bigint DEFAULT NULL COMMENT '更新人',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tenant_group_device` (`tenant_id`,`group_id`,`device_id`),
    KEY `idx_device_id` (`device_id`)
) engine=innodb default charset=utf8mb4 comment='设备分组明细表';

-- b_device_inspect_policy 设备自动巡检策略表
create table if not exists `b_device_inspect_policy` (
    `id` bigint NOT NULL COMMENT '主键id，使用雪花ID',
    `tenant_id` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '000000' COMMENT '系统租户id',
    `policy_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '策略名称',
    `judge_mode` char(1) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '1' COMMENT '判定方式(1连续失败次数 2离线时长 3两者满足其一)',
    `fail_threshold` int NOT NULL DEFAULT '5' COMMENT '连续失败次数阈值(判定方式含1时生效)',
    `offline_minutes` int NOT NULL DEFAULT '30' COMMENT '离线时长阈值（分钟，判定方式含2时生效）',
    `inspect_start_time` time NOT NULL DEFAULT '08:00:00' COMMENT '巡检开始时间',
    `inspect_interval_minutes` int NOT NULL DEFAULT '60' COMMENT '巡检间隔（分钟）',
    `inspect_times` int NOT NULL DEFAULT '3' COMMENT '巡检次数（当天从开始时间起执行几次）',
    `suppress_hours` int NOT NULL DEFAULT '2' COMMENT '重复抑制窗口（小时），同一设备在此窗口内不重复生成工单',
    `auto_close` char(1) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '0' COMMENT '设备恢复在线时自动关闭工单(0否 1是)',
    `status` char(1) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '1' COMMENT '启用状态(0停用 1启用)',
    `last_run_time` datetime DEFAULT NULL COMMENT '最近一次执行时间',
    `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
    `create_dept` bigint DEFAULT NULL COMMENT '创建部门',
    `create_by` bigint DEFAULT NULL COMMENT '创建人',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` bigint DEFAULT NULL COMMENT '更新人',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted` char(1) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '0' COMMENT '是否删除(0正常 1已删除)',
    PRIMARY KEY (`id`),
    KEY `idx_status` (`status`),
    KEY `idx_policy_name` (`policy_name`)
) engine=innodb default charset=utf8mb4 comment='设备自动巡检策略表';

-- b_device_inspect_record 设备巡检记录表
create table if not exists `b_device_inspect_record` (
    `id` bigint NOT NULL COMMENT '主键id，使用雪花ID',
    `tenant_id` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '000000' COMMENT '系统租户id',
    `policy_id` bigint NOT NULL COMMENT '巡检策略ID',
    `policy_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '策略名称（冗余，策略删除后仍可查）',
    `round_no` int NOT NULL DEFAULT '1' COMMENT '本轮序号（当天第几次巡检）',
    `start_time` datetime NOT NULL COMMENT '巡检开始时间',
    `end_time` datetime DEFAULT NULL COMMENT '巡检结束时间',
    `total_count` int NOT NULL DEFAULT '0' COMMENT '巡检设备总数',
    `abnormal_count` int NOT NULL DEFAULT '0' COMMENT '异常设备数',
    `hit_count` int NOT NULL DEFAULT '0' COMMENT '实际生成工单数（扣除抑制窗口内的重复设备）',
    `suppress_count` int NOT NULL DEFAULT '0' COMMENT '因抑制窗口跳过数',
    `result` char(1) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '1' COMMENT '执行结果(0失败 1成功)',
    `fail_reason` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '失败原因',
    `create_dept` bigint DEFAULT NULL COMMENT '创建部门',
    `create_by` bigint DEFAULT NULL COMMENT '创建人',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` bigint DEFAULT NULL COMMENT '更新人',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted` char(1) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '0' COMMENT '是否删除(0正常 1已删除)',
    PRIMARY KEY (`id`),
    KEY `idx_policy_start` (`policy_id`,`start_time`),
    KEY `idx_start_time` (`start_time`)
) engine=innodb default charset=utf8mb4 comment='设备巡检记录表';

-- b_device_inspect_detail 设备巡检明细表
create table if not exists `b_device_inspect_detail` (
    `id` bigint NOT NULL COMMENT '主键id，使用雪花ID',
    `tenant_id` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '000000' COMMENT '系统租户id',
    `record_id` bigint NOT NULL COMMENT '巡检记录ID',
    `device_id` bigint NOT NULL COMMENT '设备ID',
    `device_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '设备名称（冗余）',
    `device_code` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '设备接入编码（冗余）',
    `group_id` bigint DEFAULT NULL COMMENT '所属分组ID（冗余）',
    `group_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '所属分组名称（冗余）',
    `online_status` int DEFAULT NULL COMMENT '巡检时在线状态(1在线 2离线 3异常)',
    `continuous_fail` int DEFAULT '0' COMMENT '巡检时连续失败次数',
    `offline_minutes` int DEFAULT '0' COMMENT '巡检时已离线分钟数',
    `abnormal` char(1) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '0' COMMENT '是否异常(0正常 1异常)',
    `hit_reason` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '命中原因描述',
    `suppressed` char(1) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '0' COMMENT '是否因抑制窗口跳过(0否 1是)',
    `work_order_id` bigint DEFAULT NULL COMMENT '生成的工单ID（未生成时为空）',
    `create_dept` bigint DEFAULT NULL COMMENT '创建部门',
    `create_by` bigint DEFAULT NULL COMMENT '创建人',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` bigint DEFAULT NULL COMMENT '更新人',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted` char(1) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '0' COMMENT '是否删除(0正常 1已删除)',
    PRIMARY KEY (`id`),
    KEY `idx_record_id` (`record_id`),
    KEY `idx_device_id` (`device_id`),
    KEY `idx_create_time` (`create_time`)
) engine=innodb default charset=utf8mb4 comment='设备巡检明细表';

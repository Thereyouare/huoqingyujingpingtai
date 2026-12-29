-- ==================================================================
-- 06-值班管理（5 张表）
-- 由仓库内 script/sql 与 sql/p*.sql 的 create+alter 合并而成，为「当前结构」
-- ==================================================================

-- b_duty_area 值班区域表
create table if not exists `b_duty_area` (
    `id` bigint NOT NULL COMMENT '主键id，使用雪花ID',
    `tenant_id` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '000000' COMMENT '系统租户id',
    `area_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '区域名称',
    `area_status` tinyint NOT NULL DEFAULT '1' COMMENT '区域状态(0禁用 1启用)，禁用后不参与告警路由',
    `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
    `create_dept` bigint DEFAULT NULL COMMENT '创建部门',
    `create_by` bigint DEFAULT NULL COMMENT '创建人',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` bigint DEFAULT NULL COMMENT '更新人',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted` char(1) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '0' COMMENT '是否删除(0正常 1已删除)',
    PRIMARY KEY (`id`),
    KEY `idx_area_name` (`area_name`)
) engine=innodb default charset=utf8mb4 comment='值班区域表';

-- b_duty_area_group 值班区域设备分组关联表
create table if not exists `b_duty_area_group` (
    `id` bigint NOT NULL COMMENT '主键id，使用雪花ID',
    `tenant_id` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '000000' COMMENT '系统租户id',
    `area_id` bigint NOT NULL COMMENT '值班区域id(b_duty_area.id)',
    `group_id` bigint NOT NULL COMMENT '设备分组id(b_device_group.id)',
    `create_dept` bigint DEFAULT NULL COMMENT '创建部门',
    `create_by` bigint DEFAULT NULL COMMENT '创建人',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` bigint DEFAULT NULL COMMENT '更新人',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tenant_area_group` (`tenant_id`,`area_id`,`group_id`),
    UNIQUE KEY `uk_tenant_group` (`tenant_id`,`group_id`),
    KEY `idx_area_id` (`area_id`)
) engine=innodb default charset=utf8mb4 comment='值班区域设备分组关联表';

-- b_duty_shift 值班班次定义表
create table if not exists `b_duty_shift` (
    `id` bigint NOT NULL COMMENT '主键id，使用雪花ID',
    `tenant_id` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '000000' COMMENT '系统租户id',
    `shift_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '班次名称(白班/夜班等)',
    `start_time` time NOT NULL COMMENT '班次开始时间',
    `end_time` time NOT NULL COMMENT '班次结束时间',
    `cross_day` tinyint NOT NULL DEFAULT '0' COMMENT '是否跨天(0否 1是)，结束时间小于开始时间时为跨天',
    `sort_order` int NOT NULL DEFAULT '0' COMMENT '显示排序',
    `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
    `create_dept` bigint DEFAULT NULL COMMENT '创建部门',
    `create_by` bigint DEFAULT NULL COMMENT '创建人',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` bigint DEFAULT NULL COMMENT '更新人',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted` char(1) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '0' COMMENT '是否删除(0正常 1已删除)',
    PRIMARY KEY (`id`),
    KEY `idx_shift_name` (`shift_name`)
) engine=innodb default charset=utf8mb4 comment='值班班次定义表';

-- b_duty_schedule 值班排班表
create table if not exists `b_duty_schedule` (
    `id` bigint NOT NULL COMMENT '主键id，使用雪花ID',
    `tenant_id` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '000000' COMMENT '系统租户id',
    `area_id` bigint NOT NULL COMMENT '值班区域id(b_duty_area.id)',
    `shift_id` bigint NOT NULL COMMENT '班次id(b_duty_shift.id)',
    `duty_date` date NOT NULL COMMENT '值班日期(按班次开始日期记)',
    `primary_user_id` bigint DEFAULT NULL COMMENT '主值班人员id(sys_user.user_id)',
    `backup_user_id` bigint DEFAULT NULL COMMENT '备值班人员id(sys_user.user_id)',
    `create_dept` bigint DEFAULT NULL COMMENT '创建部门',
    `create_by` bigint DEFAULT NULL COMMENT '创建人',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` bigint DEFAULT NULL COMMENT '更新人',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted` char(1) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '0' COMMENT '是否删除(0正常 1已删除)',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tenant_area_shift_date` (`tenant_id`,`area_id`,`shift_id`,`duty_date`),
    KEY `idx_duty_date` (`duty_date`),
    KEY `idx_primary_user` (`primary_user_id`),
    KEY `idx_backup_user` (`backup_user_id`)
) engine=innodb default charset=utf8mb4 comment='值班排班表';

-- b_duty_handover 交接班记录表（FR-7.4）
create table if not exists `b_duty_handover` (
    `id` BIGINT NOT NULL COMMENT '主键id',
    `tenant_id` VARCHAR(20) DEFAULT '000000' COMMENT '租户编号',
    `schedule_id` BIGINT NOT NULL COMMENT '排班id（交接对应的值班记录）',
    `area_id` BIGINT NOT NULL COMMENT '值班区域id',
    `area_name` VARCHAR(64) NULL COMMENT '值班区域名称（冗余）',
    `duty_date` DATE NOT NULL COMMENT '值班日期',
    `shift_id` BIGINT NOT NULL COMMENT '班次id',
    `shift_name` VARCHAR(64) NULL COMMENT '班次名称（冗余）',
    `from_user_id` BIGINT NOT NULL COMMENT '交班人id',
    `from_user_name` VARCHAR(64) NULL COMMENT '交班人姓名（冗余）',
    `handover_remark` VARCHAR(512) NOT NULL COMMENT '交接说明（待处理事项/注意事项）',
    `create_dept` BIGINT NULL COMMENT '创建部门',
    `create_by` BIGINT NULL COMMENT '创建者',
    `create_time` DATETIME NULL COMMENT '创建时间（即交接时间）',
    `update_by` BIGINT NULL COMMENT '更新者',
    `update_time` DATETIME NULL COMMENT '更新时间',
    `is_deleted` CHAR(1) DEFAULT '0' COMMENT '是否删除(0正常 1已删除)',
    PRIMARY KEY (id),
    INDEX idx_handover_schedule (schedule_id),
    INDEX idx_handover_area_date (area_id, duty_date)
) engine=innodb default charset=utf8mb4 comment='交接班记录表（FR-7.4）';

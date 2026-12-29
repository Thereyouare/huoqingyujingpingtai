-- ==================================================================
-- 07-示例表（4 张表）
-- 由仓库内 script/sql 与 sql/p*.sql 的 create+alter 合并而成，为「当前结构」
-- ==================================================================

-- b_ad 广告配置表
create table if not exists `b_ad` (
    `id` bigint(20) not null comment '主键id',
    `tenant_id` varchar(20) default '000000' comment '租户id',
    `appid` varchar(50) default null comment 'appid',
    `ad_unit_id` varchar(100) default null comment '广告位id',
    `ad_name` varchar(100) not null comment '广告名称',
    `ad_type` varchar(20) not null comment '广告类型',
    `position` varchar(50) default null comment '投放位置',
    `img` varchar(500) default null comment '广告图片',
    `description` varchar(255) default null comment '描述',
    `jump_appid` varchar(50) default null comment '跳转appid',
    `jump_path` varchar(255) default null comment '跳转路径',
    `style_config` varchar(255) default null comment '样式配置',
    `sort_order` int(4) default 999 comment '排序值',
    `status` char(1) default '1' comment '状态',
    `create_dept` bigint(20) default null comment '创建部门',
    `create_by` bigint(20) default null comment '创建人',
    `create_time` datetime default current_timestamp comment '创建时间',
    `update_by` bigint(20) default null comment '更新人',
    `update_time` datetime default current_timestamp on update current_timestamp comment '更新时间',
    `remark` varchar(255) default null comment '备注',
    `is_deleted` char(1) default '0' comment '是否删除',
    primary key (id)
) engine=innodb default charset=utf8mb4 comment='广告配置表';

-- b_bind 账号绑定表
create table if not exists `b_bind` (
    `id` bigint(20) not null comment '账号绑定id',
    `tenant_id` varchar(20) default '000000' comment '租户id',
    `user_id` bigint(20) default null comment '用户id',
    `platform_type` varchar(20) default null comment '平台类型',
    `appid` varchar(30) default null comment 'appid',
    `unionid` varchar(30) default null comment 'unionid',
    `openid` varchar(30) default null comment 'openid',
    `extra_data` varchar(255) default null comment '扩展数据',
    `create_dept` bigint(20) default null comment '创建部门',
    `create_by` bigint(20) default null comment '创建人',
    `create_time` datetime default null comment '创建时间',
    `update_by` bigint(20) default null comment '修改人',
    `update_time` datetime default null comment '更新时间',
    `remark` varchar(255) default null comment '备注',
    `is_deleted` char(1) default '0' comment '是否删除',
    primary key (id)
) engine=innodb default charset=utf8mb4 comment='账号绑定表';

-- b_payment 支付配置表
create table if not exists `b_payment` (
    `id` bigint(20) not null comment '支付配置id',
    `tenant_id` varchar(20) default '000000' comment '租户id',
    `type` varchar(30) default null comment '商户类型',
    `mch_name` varchar(30) default null comment '商户名称',
    `mch_id` varchar(20) default null comment '商户号',
    `mch_key` varchar(50) default null comment '商户密钥',
    `api_v3_key` varchar(50) default null comment 'APIv3密钥',
    `cert_path` varchar(2000) default null comment '证书路径(V3 PEM格式)',
    `key_path` varchar(2000) default null comment '密钥路径(V3 PEM格式)',
    `platform_cert_path` varchar(2000) default null comment '平台证书路径(V3 PEM格式)',
    `cert_serial_no` varchar(100) default null comment '证书序列号',
    `p12_cert_path` varchar(500) default null comment 'p12证书路径(V2退款专用)',
    `status` char(1) default '1' comment '状态',
    `create_dept` bigint(20) default null comment '创建部门',
    `create_by` bigint(20) default null comment '创建人',
    `create_time` datetime default null comment '创建时间',
    `update_by` bigint(20) default null comment '修改人',
    `update_time` datetime default null comment '更新时间',
    `remark` varchar(255) default null comment '备注',
    `is_deleted` char(1) default '0' comment '是否删除',
    primary key (id)
) engine=innodb default charset=utf8mb4 comment='支付配置表';

-- b_platform 平台配置表
create table if not exists `b_platform` (
    `id` bigint(20) not null comment '平台配置id',
    `tenant_id` varchar(20) default '000000' comment '租户id',
    `type` varchar(20) default null comment '平台类型',
    `name` varchar(20) default null comment '名称',
    `appid` varchar(30) default null comment 'appid',
    `secret` varchar(50) default null comment '密钥',
    `token` varchar(50) default null comment '接口token',
    `aeskey` varchar(50) default null comment '加密密钥',
    `payment_ids` varchar(100) default null comment '关联支付配置',
    `template_configs` varchar(2000) default null comment '模板配置',
    `status` char(1) default '1' comment '状态',
    `create_dept` bigint(20) default null comment '创建部门',
    `create_by` bigint(20) default null comment '创建人',
    `create_time` datetime default null comment '创建时间',
    `update_by` bigint(20) default null comment '修改人',
    `update_time` datetime default null comment '更新时间',
    `remark` varchar(255) default null comment '备注',
    `is_deleted` char(1) default '0' comment '逻辑删除',
    primary key (id)
) engine=innodb default charset=utf8mb4 comment='平台配置表';

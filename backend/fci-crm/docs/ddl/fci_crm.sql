-- ============================================================================
-- FCI 智慧零售 · CRM 会员经营与促销建表脚本（调整版 DDL）
-- 来源：实验四产物/ddl/schema.sql（CRM 部分），按分库方案调整为独立库 fci_crm
-- 调整说明：
--   * 已移除跨库物理外键，改为逻辑外键（跨服务以 /inner 接口校验）；
--   * 保留 CRM 内部表之间的物理外键；
--   * 其余字段、索引、注释与设计稿一致。
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `fci_crm` DEFAULT CHARACTER SET utf8mb4;
USE `fci_crm`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE `t_member` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_no` VARCHAR(12) NOT NULL COMMENT '会员编号＝M+手机号后8位（DI-01）',
  `phone` VARCHAR(20) NOT NULL COMMENT '手机号，全局唯一（BR-28）',
  `nickname` VARCHAR(50) COMMENT '昵称',
  `real_name` VARCHAR(50) COMMENT '姓名，开票/配送用',
  `gender` TINYINT DEFAULT 0 COMMENT '性别（枚举：0-未知 1-男 2-女）',
  `birthday` DATE COMMENT '生日（会员日权益与快赔信用输入）',
  `open_id` VARCHAR(80) COMMENT '小程序 openid',
  `union_id` VARCHAR(80) COMMENT '开放平台 unionid',
  `level_code` VARCHAR(20) NOT NULL DEFAULT "NORMAL" COMMENT '等级编码',
  `points_balance` INT NOT NULL DEFAULT 0 COMMENT '积分余额',
  `points_total` INT NOT NULL DEFAULT 0 COMMENT '累计获得积分',
  `growth_value` INT NOT NULL DEFAULT 0 COMMENT '成长值，等级判定依据',
  `register_channel` VARCHAR(20) COMMENT '注册渠道（枚举：STORE 门店 POS / MP 小程序 / PLATFORM 平台导流）',
  `register_store_id` BIGINT COMMENT '注册门店',
  `register_time` DATETIME NOT NULL COMMENT '注册日期（DS-05）',
  `last_order_time` DATETIME COMMENT '最近消费时间，RFM 标签输入',
  `order_count` INT DEFAULT 0 COMMENT '累计订单数（冗余统计）',
  `total_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '累计消费金额（冗余统计）',
  `credit_score` INT NOT NULL DEFAULT 60 COMMENT '会员信用分（BR-25 快赔判据）',
  `cancel_time` DATETIME COMMENT '注销时间（BR-30）',
  `anonymized_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已匿名化（BR-30）',
  `legal_retain_until` DATE COMMENT '法定留存截止日',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-冻结 1-正常 2-已注销）',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_member_no` (`member_no`),
  UNIQUE KEY `uk_member_phone` (`phone`),
  UNIQUE KEY `uk_member_open_id` (`open_id`),
  KEY `idx_member_level` (`level_code`, `points_balance`),
  KEY `idx_member_last_order` (`last_order_time`),
  KEY `idx_member_status` (`status`, `register_time`),
  CONSTRAINT `fk_member_level_code` FOREIGN KEY (`level_code`) REFERENCES `t_member_level_config` (`level_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员档案';

CREATE TABLE `t_member_level_config` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `level_code` VARCHAR(20) NOT NULL COMMENT '等级编码',
  `level_name` VARCHAR(30) NOT NULL COMMENT '等级名称：普通/银卡/金卡/铂金',
  `discount_rate` DECIMAL(5,4) NOT NULL DEFAULT 1.0000 COMMENT '会员价折扣率，0.9000＝九折',
  `threshold_growth` INT NOT NULL DEFAULT 0 COMMENT '升级所需成长值',
  `points_rate` DECIMAL(5,4) NOT NULL DEFAULT 1.0000 COMMENT '积分倍率（BR-31）',
  `birthday_bonus_json` JSON COMMENT '生日权益配置',
  `free_freight_threshold` DECIMAL(10,2) COMMENT '免运费门槛',
  `valid_from` DATE COMMENT '本配置生效日，历史等级变更留痕',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_level_config_level_code` (`level_code`),
  KEY `idx_level_threshold` (`threshold_growth`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员等级配置';

CREATE TABLE `t_points_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `change_type` TINYINT NOT NULL COMMENT '变动类型（枚举：1-消费获积 2-退款扣回 3-积分兑换 4-过期清零 5-人工调整 6-赔付赠送）',
  `points_change` INT NOT NULL COMMENT '变动积分（带符号）',
  `before_balance` INT NOT NULL COMMENT '变动前余额',
  `after_balance` INT NOT NULL COMMENT '变动后余额',
  `source` VARCHAR(20) NOT NULL COMMENT '来源（枚举：ORDER PROMOTION REFUND EXPIRE MANUAL COMPENSATION）',
  `ref_no` VARCHAR(32) COMMENT '关联单号：订单号/退款单号',
  `amount_base` DECIMAL(10,2) COMMENT '计算基数实付金额（每1元1分）',
  `expire_date` DATE COMMENT '本笔积分过期日（BR-31 过期周期）',
  `operator_emp_id` BIGINT COMMENT '人工调整经办人',
  `approval_id` BIGINT COMMENT '人工调整审批',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_points_member_time` (`member_id`, `create_time`),
  KEY `idx_points_expire` (`expire_date`, `change_type`),
  KEY `idx_points_ref` (`ref_no`),
  CONSTRAINT `fk_points_record_member_id` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分流水';

CREATE TABLE `t_coupon` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `coupon_no` VARCHAR(32) NOT NULL COMMENT '券模板编号',
  `coupon_name` VARCHAR(100) NOT NULL COMMENT '券名称',
  `coupon_type` TINYINT NOT NULL COMMENT '券类型（枚举：1-满减券 2-折扣券 3-无门槛券 4-运费券 5-果切体验券）',
  `discount_amount` DECIMAL(10,2) COMMENT '面额（满减/无门槛券）',
  `discount_rate` DECIMAL(5,4) COMMENT '折扣率（折扣券）',
  `threshold_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '使用门槛（MKT_003 判定依据）',
  `scope_type` TINYINT NOT NULL DEFAULT 1 COMMENT '适用范围（枚举：1-全场 2-分类 3-SKU 4-门店）',
  `scope_json` JSON COMMENT '范围明细ID列表',
  `valid_type` TINYINT NOT NULL DEFAULT 1 COMMENT '有效期方式（枚举：1-固定起止 2-领取后N天）',
  `valid_from` DATETIME COMMENT '固定生效开始',
  `valid_to` DATETIME COMMENT '固定生效结束',
  `valid_days` INT COMMENT '领取后有效天数',
  `total_num` INT NOT NULL DEFAULT 0 COMMENT '发行总量',
  `issued_num` INT NOT NULL DEFAULT 0 COMMENT '已发放量',
  `used_num` INT NOT NULL DEFAULT 0 COMMENT '已核销量',
  `per_member_limit` INT NOT NULL DEFAULT 1 COMMENT '每人限领张数',
  `stackable` TINYINT NOT NULL DEFAULT 0 COMMENT '是否可与活动叠加（BR-06）',
  `channel_limit` VARCHAR(50) COMMENT '渠道限制，如仅线上/仅门店',
  `promo_id` BIGINT COMMENT '归属促销活动',
  `cost_bearer` VARCHAR(20) COMMENT '成本归属：总部/门店/平台',
  `approval_id` BIGINT COMMENT '发行审批',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-草稿 1-发放中 2-已停发 3-已结束）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_coupon_coupon_no` (`coupon_no`),
  KEY `idx_coupon_status_time` (`status`, `valid_to`),
  KEY `idx_coupon_promo` (`promo_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券模板（券种）';

CREATE TABLE `t_member_coupon` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `coupon_id` BIGINT NOT NULL COMMENT '券模板ID',
  `coupon_code` VARCHAR(32) NOT NULL COMMENT '券码，核销凭据',
  `receive_time` DATETIME NOT NULL COMMENT '领取时间',
  `receive_channel` VARCHAR(20) COMMENT '领取渠道（枚举：MP 小程序领券中心 / STORE 门店发券 / TASK 触达直塞 / ORDER 下单返券）',
  `valid_from` DATETIME NOT NULL COMMENT '本张券生效开始（快照自模板规则）',
  `valid_to` DATETIME NOT NULL COMMENT '本张券失效时间',
  `use_time` DATETIME COMMENT '核销时间',
  `order_id` BIGINT COMMENT '核销所在订单',
  `verify_store_id` BIGINT COMMENT '核销门店',
  `verify_emp_id` BIGINT COMMENT '核销操作员（离线POS核销）',
  `discount_amount` DECIMAL(10,2) COMMENT '本张券实际抵扣金额',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-未使用 1-使用中 2-已使用 3-已过期 4-已退回）',
  `rollback_reason` VARCHAR(255) COMMENT '退回原因（BR-22 整单全额退且未过期）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_coupon_coupon_code` (`coupon_code`),
  KEY `idx_mc_member_status` (`member_id`, `status`, `valid_to`),
  KEY `idx_mc_order` (`order_id`),
  KEY `idx_mc_expire` (`status`, `valid_to`),
  CONSTRAINT `fk_member_coupon_member_id` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`),
  CONSTRAINT `fk_member_coupon_coupon_id` FOREIGN KEY (`coupon_id`) REFERENCES `t_coupon` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员持券实例';

CREATE TABLE `t_tag` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tag_code` VARCHAR(30) NOT NULL COMMENT '标签编码',
  `tag_name` VARCHAR(50) NOT NULL COMMENT '标签名称，如"浆果偏好""周末采购"',
  `tag_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型（枚举：1-人口属性 2-消费行为 3-RFM 4-品类偏好 5-价格敏感）',
  `calc_rule_json` JSON COMMENT '计算规则/口径',
  `refresh_freq` VARCHAR(20) COMMENT '刷新频率（枚举：DAILY WEEKLY MONTHLY REALTIME）',
  `source` VARCHAR(30) COMMENT '数据来源：订单/评价/浏览',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tag_tag_code` (`tag_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='画像标签定义';

CREATE TABLE `t_member_tag` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `tag_id` BIGINT NOT NULL COMMENT '标签ID',
  `tag_value` VARCHAR(50) COMMENT '标签取值，如RFM分层结果',
  `score` DECIMAL(5,4) COMMENT '命中强度0~1',
  `calc_date` DATE NOT NULL COMMENT '计算批次日期',
  `source` VARCHAR(20) COMMENT '来源：规则计算/人工标注/模型预测',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_tag` (`member_id`, `tag_id`, `calc_date`),
  KEY `idx_mt_tag` (`tag_id`, `tag_value`),
  CONSTRAINT `fk_member_tag_member_id` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`),
  CONSTRAINT `fk_member_tag_tag_id` FOREIGN KEY (`tag_id`) REFERENCES `t_tag` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员-标签关联（M:N 中间表）';

CREATE TABLE `t_outreach_task` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_no` VARCHAR(32) NOT NULL COMMENT '任务编号',
  `task_name` VARCHAR(100) NOT NULL COMMENT '任务名称',
  `crowd_type` TINYINT NOT NULL DEFAULT 1 COMMENT '人群来源（枚举：1-标签圈选 2-手工名单 3-RFM分层 4-沉睡唤醒）',
  `tag_id` BIGINT COMMENT '圈选标签',
  `crowd_json` JSON COMMENT '圈选条件快照',
  `member_count` INT DEFAULT 0 COMMENT '命中人数',
  `channel` VARCHAR(20) NOT NULL COMMENT '触达渠道（枚举：SMS 短信 / MP_MSG 小程序订阅消息 / WECOM 企业微信 / COUPON 券直塞）',
  `coupon_id` BIGINT COMMENT '随任务发放的券模板',
  `template_content` VARCHAR(500) COMMENT '内容模板',
  `plan_time` DATETIME NOT NULL COMMENT '计划执行时间',
  `budget_amount` DECIMAL(10,2) COMMENT '任务预算',
  `approval_id` BIGINT COMMENT '预算与内容审批（防骚扰合规）',
  `operator_emp_id` BIGINT NOT NULL COMMENT '发起人',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待执行 1-执行中 2-已完成 3-已终止）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_outreach_task_task_no` (`task_no`),
  KEY `idx_outreach_plan` (`status`, `plan_time`),
  KEY `idx_outreach_tag` (`tag_id`),
  CONSTRAINT `fk_outreach_task_tag_id` FOREIGN KEY (`tag_id`) REFERENCES `t_tag` (`id`),
  CONSTRAINT `fk_outreach_task_coupon_id` FOREIGN KEY (`coupon_id`) REFERENCES `t_coupon` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='触达任务';

CREATE TABLE `t_outreach_receipt` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_id` BIGINT NOT NULL COMMENT '任务ID',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `send_time` DATETIME NOT NULL COMMENT '发送时间',
  `send_status` TINYINT NOT NULL DEFAULT 0 COMMENT '发送状态（枚举：0-待发送 1-成功 2-失败 3-退订）',
  `fail_reason` VARCHAR(255) COMMENT '失败原因：无手机号/频控命中/模板审核未过',
  `arrive_time` DATETIME COMMENT '送达时间',
  `click_time` DATETIME COMMENT '点击时间',
  `coupon_received_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否领券',
  `convert_order_no` VARCHAR(22) COMMENT '转化订单号',
  `convert_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '转化金额',
  `cost` DECIMAL(10,2) DEFAULT 0.00 COMMENT '本条触达成本',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_receipt_task` (`task_id`, `send_status`),
  KEY `idx_receipt_convert` (`convert_order_no`),
  CONSTRAINT `fk_outreach_receipt_task_id` FOREIGN KEY (`task_id`) REFERENCES `t_outreach_task` (`id`),
  CONSTRAINT `fk_outreach_receipt_member_id` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='触达回执与转化';

-- 等级配置初始化（与实验四 ddl/init 数据一致）
INSERT INTO t_member_level_config
  (level_code, level_name, discount_rate, threshold_growth, points_rate, status, create_time) VALUES
  ('NORMAL', '普通会员', 1.0000, 0, 1.00, 1, NOW()),
  ('SILVER', '银卡会员', 0.9500, 300, 1.00, 1, NOW()),
  ('GOLD', '金卡会员', 0.9000, 800, 1.20, 1, NOW()),
  ('PLATINUM', '铂金会员', 0.8500, 2000, 1.50, 1, NOW());

SET FOREIGN_KEY_CHECKS = 1;

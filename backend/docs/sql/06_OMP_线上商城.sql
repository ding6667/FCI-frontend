-- ═══════════ OMP 线上商城（指导书口径：ORDER）═══════════
-- [OMP 线上商城] t_platform | 第三方平台档案
--   存储：D5 ｜ 业务规则：BR-29 ｜ 系统用例：UC-OMP-06
CREATE TABLE `t_platform` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `platform_code` VARCHAR(20) NOT NULL COMMENT '平台编码',
  `platform_name` VARCHAR(50) NOT NULL COMMENT '平台名称：自营小程序/美团/饿了么/抖音',
  `api_type` VARCHAR(30) COMMENT '对接方式（枚举：OPEN_API PUSH 推送 PULL 拉单）',
  `app_id` VARCHAR(80) COMMENT '应用ID（密钥不落库，走配置中心引用）',
  `commission_rate` DECIMAL(5,4) COMMENT '平台佣金率',
  `auto_accept` TINYINT NOT NULL DEFAULT 0 COMMENT '是否自动接单（映射齐全才允许）',
  `sync_status` TINYINT NOT NULL DEFAULT 1 COMMENT '同步状态（枚举：0-中断 1-正常 2-降级）',
  `last_sync_time` DATETIME COMMENT '最近同步时间',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_platform_platform_code` (`platform_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='第三方平台档案';

-- [OMP 线上商城] t_platform_sku_mapping | 平台商品与本地SKU映射
--   存储：D1 D5 ｜ 业务规则：BR-29 ｜ 系统用例：UC-OMP-07 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE `t_platform_sku_mapping` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `platform_id` BIGINT NOT NULL COMMENT '平台ID',
  `platform_sku_id` VARCHAR(80) NOT NULL COMMENT '平台侧商品/SKU标识',
  `platform_shop_id` VARCHAR(80) COMMENT '平台侧门店标识',
  `sku_id` BIGINT NOT NULL COMMENT '本地SKU ID',
  `store_id` BIGINT NOT NULL COMMENT '本地门店ID',
  `platform_price` DECIMAL(10,2) COMMENT '平台标价，用于价格校验',
  `price_diff_limit` DECIMAL(10,2) DEFAULT 2.00 COMMENT '允许价差，超出则挂起',
  `mapping_status` TINYINT NOT NULL DEFAULT 0 COMMENT '映射状态（枚举：0-待映射 1-已映射 2-挂起（BR-29） 3-已停用）',
  `last_sync_time` DATETIME COMMENT '最近同步时间',
  `hang_reason` VARCHAR(255) COMMENT '挂起原因：映射缺失/价差超限/平台改价',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_platform_sku` (`platform_id`, `platform_sku_id`, `store_id`),
  KEY `idx_psm_local_sku` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='平台商品与本地SKU映射';

-- [OMP 线上商城] t_channel_alloc | 渠道可售量分配与同步
--   存储：D3 ｜ 数据项：DI-06 ｜ 业务规则：BR-03 BR-10 BR-18 ｜ 系统用例：UC-STK-014 UC-OMP-03
CREATE TABLE `t_channel_alloc` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `channel` VARCHAR(20) NOT NULL COMMENT '渠道：POS/SELF_MP/MEITUAN/ELEME/DOUYIN',
  `alloc_ratio` DECIMAL(5,4) NOT NULL DEFAULT 0.5000 COMMENT '线上分配比例（BR-10）',
  `total_available` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '可用量快照',
  `alloc_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '分配给本渠道的量',
  `locked_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '本渠道已锁量',
  `sellable_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '对外可售量＝分配-已锁〔计算字段：alloc_qty - locked_qty〕',
  `conservative_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否按保守值下发（BR-18）',
  `sync_status` TINYINT NOT NULL DEFAULT 0 COMMENT '同步状态（枚举：0-待同步 1-已同步 2-同步失败）',
  `sync_time` DATETIME COMMENT '最近同步时间',
  `fail_reason` VARCHAR(255) COMMENT '失败原因，失败期间保守下发',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_channel_alloc` (`sku_id`, `store_id`, `channel`),
  KEY `idx_alloc_sync` (`sync_status`, `sync_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='渠道可售量分配与同步';

-- [OMP 线上商城] t_delivery_area | 配送范围与时效承诺
--   存储：D5 ｜ 业务规则：BR-15 BR-20 BR-21 ｜ 系统用例：UC-OMP-01
CREATE TABLE `t_delivery_area` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `area_code` VARCHAR(30) NOT NULL COMMENT '区域编码（街道/网格级）',
  `area_name` VARCHAR(100) NOT NULL COMMENT '区域名称',
  `polygon_json` JSON COMMENT '电子围栏坐标串',
  `radius_km` DECIMAL(5,2) COMMENT '直线半径兜底',
  `delivery_fee` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '配送费',
  `free_threshold` DECIMAL(10,2) COMMENT '免配送费门槛',
  `promise_minutes` INT NOT NULL DEFAULT 45 COMMENT '承诺时长分钟（BR-15）',
  `peak_promise_minutes` INT COMMENT '高峰时段承诺时长',
  `rider_strategy` VARCHAR(20) COMMENT '运力策略（BR-20）（枚举：SELF_FIRST 自营优先 COMPARE 比价择优 THIRD_ONLY 仅第三方）',
  `time_slots` VARCHAR(255) COMMENT '可约时段',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-关闭 1-开放）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_delivery_area` (`store_id`, `area_code`),
  KEY `idx_area_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配送范围与时效承诺';

-- [OMP 线上商城] t_review | 购买评价
--   业务规则：BR-21 BR-24 ｜ 系统用例：UC-OMP-05 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE `t_review` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` BIGINT NOT NULL COMMENT '订单ID（逻辑外键）',
  `order_item_id` BIGINT COMMENT '订单行',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `score_quality` TINYINT NOT NULL DEFAULT 5 COMMENT '品质评分1-5',
  `score_delivery` TINYINT COMMENT '配送评分1-5',
  `score_service` TINYINT COMMENT '服务评分1-5',
  `content` VARCHAR(1000) COMMENT '评价内容',
  `image_json` JSON COMMENT '图片地址列表',
  `issue_type` VARCHAR(20) COMMENT '识别到的问题类型（枚举：BAD_FRUIT 坏果 SHORT_WEIGHT 缺重 DAMAGE 破损 NONE 无）',
  `ticket_id` BIGINT COMMENT '自动转生成的售后工单',
  `reply_content` VARCHAR(500) COMMENT '门店回复',
  `reply_time` DATETIME COMMENT '回复时间',
  `visible_flag` TINYINT NOT NULL DEFAULT 1 COMMENT '是否展示',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_review_sku_time` (`sku_id`, `create_time`),
  KEY `idx_review_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购买评价';



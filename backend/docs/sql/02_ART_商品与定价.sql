-- ═══════════ ART 商品与定价（指导书口径：PROD）═══════════
-- [ART 商品与定价] t_category | 商品分类（自关联多级）
--   存储：D1 ｜ 数据结构：DS-01 ｜ 业务规则：BR-13 BR-05 ｜ 系统用例：UC-ART-001
CREATE TABLE `t_category` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `parent_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父分类ID，0为顶级（自关联）',
  `category_name` VARCHAR(100) NOT NULL COMMENT '分类名称',
  `category_code` VARCHAR(20) NOT NULL COMMENT '分类编码，参与 SKU 编码生成',
  `level_no` TINYINT NOT NULL DEFAULT 1 COMMENT '层级，从1开始',
  `path` VARCHAR(255) COMMENT '物化路径，如 /1/12/128/，加速子树查询',
  `near_expiry_days` INT NOT NULL DEFAULT 3 COMMENT '临期预警阈值天数（BR-13 按品类差异化）',
  `storage_type` VARCHAR(20) COMMENT '储存条件（枚举：常温 冷藏 冷冻 避光）',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_category_code` (`category_code`),
  KEY `idx_category_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品分类（自关联多级）';

-- [ART 商品与定价] t_brand | 商品品牌
--   存储：D1 ｜ 数据结构：DS-01 ｜ 系统用例：UC-ART-001
CREATE TABLE `t_brand` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `brand_name` VARCHAR(100) NOT NULL COMMENT '品牌名称',
  `logo_url` VARCHAR(255) COMMENT '品牌Logo',
  `supplier_id` BIGINT COMMENT '主供货供应商ID',
  `is_own` TINYINT NOT NULL DEFAULT 0 COMMENT '是否自有品牌（果切/礼盒）',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_brand_brand_name` (`brand_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品品牌';

-- [ART 商品与定价] t_product | 商品基本信息（SPU）
--   存储：D1 ｜ 数据结构：DS-01 ｜ 数据项：DI-02 ｜ 业务规则：BR-09 BR-28 ｜ 系统用例：UC-ART-001 UC-ART-009
CREATE TABLE `t_product` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `category_id` BIGINT NOT NULL COMMENT '分类ID',
  `brand_id` BIGINT NOT NULL DEFAULT 0 COMMENT '品牌ID，0为无品牌（散装农产品）',
  `product_code` VARCHAR(50) NOT NULL COMMENT '商品编码（SKU 父级）',
  `product_name` VARCHAR(200) NOT NULL COMMENT '商品名称',
  `pinyin_code` VARCHAR(50) COMMENT '拼音助记码，收银检索用',
  `origin` VARCHAR(100) COMMENT '产地（智利/广西/云南…），水果核心属性',
  `storage_condition` VARCHAR(50) COMMENT '储存条件：常温/0-4℃冷藏/-18℃冷冻',
  `default_grade` VARCHAR(10) COMMENT '默认等级（枚举：A B C 等外）',
  `is_fresh` TINYINT NOT NULL DEFAULT 1 COMMENT '是否生鲜（决定走批次效期管理）',
  `shelf_life_days` INT COMMENT '标准保质期天数，入库生成批次时的默认值',
  `food_cert_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '食安必填项是否齐备（BR-09）',
  `description` TEXT COMMENT '商品描述',
  `main_image_url` VARCHAR(255) COMMENT '主图',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-草稿 1-在库 2-销售中 3-已下架）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_product_code` (`product_code`),
  KEY `idx_product_category` (`category_id`),
  KEY `idx_product_status` (`status`),
  KEY `idx_product_name` (`product_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品基本信息（SPU）';

-- [ART 商品与定价] t_sku | 商品SKU（规格·价格·计量）
--   存储：D1 ｜ 数据结构：DS-01 ｜ 数据项：DI-02 DI-05 DI-07 ｜ 业务规则：BR-02 BR-14 BR-28 ｜ 系统用例：UC-ART-001 UC-ART-003 UC-ART-008
CREATE TABLE `t_sku` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `product_id` BIGINT NOT NULL COMMENT '商品ID',
  `sku_code` VARCHAR(50) NOT NULL COMMENT 'SKU编码（FRUIT+品类码+规格码）',
  `barcode` VARCHAR(50) COMMENT '商品条码（店内自打码也落此字段）',
  `spec_json` JSON COMMENT '规格JSON，如{"净重":"550ml","包装":"利乐包"}',
  `weigh_type` TINYINT NOT NULL DEFAULT 1 COMMENT '计量方式（枚举：1-散称按重 2-计件）',
  `sale_unit` VARCHAR(10) NOT NULL DEFAULT "500g" COMMENT '计价单位：500g/个/盒/箱',
  `tare_weight` DECIMAL(10,3) DEFAULT 0.000 COMMENT '单件皮重kg（BR-02 净重=毛重-皮重）',
  `pkg_weight` DECIMAL(10,3) COMMENT '整箱毛重kg，采购换算用',
  `grade` VARCHAR(10) COMMENT '等级：A/B/C，定级上架的分级维度（BR-08）',
  `shelf_life_days` INT COMMENT '本SKU保质期天数，覆盖商品默认值',
  `price` DECIMAL(10,2) NOT NULL COMMENT '标准售价（门店标价兜底）',
  `cost_price` DECIMAL(10,2) DEFAULT 0.00 COMMENT '最新成本价（BR-14 成本保护线基准）',
  `member_price` DECIMAL(10,2) COMMENT '会员价，为空则按等级折扣实时计算',
  `safety_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '安全余量（BR-03 可用量扣减项）',
  `stock_threshold` INT DEFAULT 10 COMMENT '库存预警阈值，低于触发补货建议',
  `min_order_qty` DECIMAL(10,3) COMMENT '线上最小购买量',
  `online_flag` TINYINT NOT NULL DEFAULT 1 COMMENT '是否上架线上渠道',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-草稿 1-在库 2-销售中 3-已下架）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sku_sku_code` (`sku_code`),
  UNIQUE KEY `uk_sku_barcode` (`barcode`),
  KEY `idx_sku_product` (`product_id`),
  KEY `idx_sku_online` (`online_flag`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品SKU（规格·价格·计量）';

-- [ART 商品与定价] t_price_plan | 价格方案（标价/会员价/活动价/临期折价）
--   存储：D4 ｜ 数据结构：DS-01 ｜ 数据项：DI-07 DI-11 ｜ 业务规则：BR-04 BR-05 BR-06 BR-07 BR-14 ｜ 系统用例：UC-ART-004 UC-STK-005
CREATE TABLE `t_price_plan` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL DEFAULT 0 COMMENT '门店ID，0为全部门店',
  `batch_id` BIGINT COMMENT '批次ID，临期折价按批次生效',
  `promo_id` BIGINT COMMENT '关联促销活动',
  `price_type` TINYINT NOT NULL COMMENT '价格类型（枚举：1-门店标价 2-会员价 3-活动价 4-临期折价）',
  `price` DECIMAL(10,2) NOT NULL COMMENT '到手价',
  `discount_rate` DECIMAL(5,4) COMMENT '折扣率，如0.7000表示七折（BR-05 阶梯档）',
  `effect_start` DATETIME NOT NULL COMMENT '生效开始',
  `effect_end` DATETIME NOT NULL COMMENT '生效结束',
  `stackable` TINYINT NOT NULL DEFAULT 0 COMMENT '是否可与券叠加（BR-06）',
  `priority` TINYINT NOT NULL DEFAULT 1 COMMENT '取用优先级，数值小者先',
  `approval_id` BIGINT COMMENT '改价审批单',
  `operator_emp_id` BIGINT NOT NULL COMMENT '维护人',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-生效 2-待生效 3-已过期）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_price_lookup` (`sku_id`, `store_id`, `effect_start`, `effect_end`),
  KEY `idx_price_batch` (`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='价格方案（标价/会员价/活动价/临期折价）';

-- [ART 商品与定价] t_promotion | 促销活动
--   存储：D4 ｜ 业务规则：BR-04 BR-06 ｜ 系统用例：UC-CRM-013
CREATE TABLE `t_promotion` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `promo_no` VARCHAR(32) NOT NULL COMMENT '活动编号',
  `promo_name` VARCHAR(100) NOT NULL COMMENT '活动名称',
  `promo_type` TINYINT NOT NULL COMMENT '活动类型（枚举：1-满减 2-满折 3-第二件半价 4-会员日 5-临期专区）',
  `rule_json` JSON NOT NULL COMMENT '规则明细，如{"满":99,"减":10,"scope":["category:12"]}',
  `stack_rule` VARCHAR(50) COMMENT '叠加互斥声明（BR-06）（枚举：EXCLUSIVE 互斥 / WITH_COUPON 可叠券 / WITH_MEMBER 可叠会员价）',
  `scope_type` TINYINT NOT NULL DEFAULT 1 COMMENT '适用范围（枚举：1-全场 2-分类 3-SKU 4-门店）',
  `scope_json` JSON COMMENT '范围明细ID列表',
  `start_time` DATETIME NOT NULL COMMENT '活动开始',
  `end_time` DATETIME NOT NULL COMMENT '活动结束',
  `budget_amount` DECIMAL(10,2) COMMENT '预算补贴上限',
  `used_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '已补贴金额（回写）',
  `approval_id` BIGINT COMMENT '活动审批单',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-草稿 1-待开始 2-进行中 3-已结束 4-已终止）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_promotion_promo_no` (`promo_no`),
  KEY `idx_promo_time_status` (`status`, `start_time`, `end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='促销活动';

-- [ART 商品与定价] t_shelf_position | 陈列位（区/架/层/列）
--   存储：D3 ｜ 业务规则：BR-11 ｜ 系统用例：UC-ART-005 UC-STK-003
CREATE TABLE `t_shelf_position` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `sku_id` BIGINT COMMENT '绑定SKU，空为空位',
  `position_code` VARCHAR(30) NOT NULL COMMENT '陈列位编码，如 A01-2-3',
  `area_code` VARCHAR(20) NOT NULL COMMENT '库区/卖区',
  `shelf_no` VARCHAR(20) NOT NULL COMMENT '货架号',
  `layer_no` INT NOT NULL DEFAULT 1 COMMENT '层号',
  `column_no` INT NOT NULL DEFAULT 1 COMMENT '列号',
  `temp_zone` VARCHAR(20) COMMENT '温区：常温/风幕柜/冷柜',
  `capacity` DECIMAL(10,3) COMMENT '标准陈列量kg',
  `bind_time` DATETIME COMMENT '最近绑定时间',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-已绑定 2-空位）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_shelf_position_position_code` (`position_code`),
  KEY `idx_position_store` (`store_id`, `status`),
  KEY `idx_position_sku` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='陈列位（区/架/层/列）';



-- ═══════════ FIN 账务与经营分析（指导书口径：BEHAV + BI）═══════════
-- [FIN 账务与经营分析] t_payment | 支付与收款流水
--   存储：D8 ｜ 数据结构：DS-08 ｜ 数据项：DI-08 DI-14 ｜ 业务规则：BR-01 BR-17 BR-26 BR-27 ｜ 系统用例：UC-STORE-002 UC-SUP-01
CREATE TABLE `t_payment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `pay_no` VARCHAR(32) NOT NULL COMMENT '系统支付流水号',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `store_id` BIGINT NOT NULL COMMENT '收款门店',
  `counter_id` BIGINT COMMENT '收银台',
  `member_id` BIGINT NOT NULL DEFAULT 0 COMMENT '会员ID，散客为0',
  `platform_trade_no` VARCHAR(64) COMMENT '平台支付流水号（DI-14）',
  `pay_channel` TINYINT NOT NULL COMMENT '支付渠道（枚举：1-现金 2-微信 3-支付宝 4-银联 5-平台代收 6-会员余额 7-离线POS挂账）',
  `pay_amount` DECIMAL(10,2) NOT NULL COMMENT '收款金额',
  `fee_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '手续费（D8）',
  `net_amount` DECIMAL(10,2) COMMENT '到账净额＝金额-手续费〔计算字段：pay_amount - fee_amount〕',
  `refund_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '累计已退金额',
  `pay_status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待支付 1-支付中 2-支付成功 3-支付失败 4-部分退款 5-全额退款）',
  `idempotent_key` VARCHAR(64) COMMENT '回调幂等键',
  `request_time` DATETIME COMMENT '发起时间',
  `callback_time` DATETIME COMMENT '回执时间',
  `callback_json` JSON COMMENT '平台原始回执，争议复盘依据',
  `recon_status` TINYINT NOT NULL DEFAULT 0 COMMENT '对账状态（枚举：0-待对账 1-已平 2-差异 3-挂账）',
  `operator_emp_id` BIGINT COMMENT '经手收银员',
  `create_time` DATETIME NOT NULL COMMENT '记账时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_pay_no` (`pay_no`),
  UNIQUE KEY `uk_payment_platform_trade_no` (`platform_trade_no`),
  UNIQUE KEY `uk_payment_idempotent_key` (`idempotent_key`),
  KEY `idx_payment_order` (`order_id`),
  KEY `idx_payment_recon` (`recon_status`, `create_time`),
  KEY `idx_payment_channel_date` (`pay_channel`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付与收款流水';

-- [FIN 账务与经营分析] t_invoice | 发票开具记录
--   业务规则：BR-01 ｜ 系统用例：UC-SUP-11 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE `t_invoice` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `invoice_no` VARCHAR(32) NOT NULL COMMENT '系统发票申请号',
  `tax_invoice_no` VARCHAR(50) COMMENT '税务发票号码（开票平台回填）',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `member_id` BIGINT NOT NULL DEFAULT 0 COMMENT '会员ID，非会员开票为0',
  `title_type` TINYINT NOT NULL DEFAULT 1 COMMENT '抬头类型（枚举：1-个人 2-企业）',
  `buyer_name` VARCHAR(100) NOT NULL COMMENT '购方名称',
  `buyer_tax_no` VARCHAR(30) COMMENT '购方税号，企业抬头必填',
  `buyer_phone` VARCHAR(20) COMMENT '购方手机',
  `buyer_email` VARCHAR(100) COMMENT '接收邮箱',
  `invoice_type` TINYINT NOT NULL DEFAULT 1 COMMENT '发票种类（枚举：1-电子普票 2-纸质专票 3-电子专票）',
  `amount_with_tax` DECIMAL(10,2) NOT NULL COMMENT '价税合计',
  `tax_rate` DECIMAL(5,4) COMMENT '税率，鲜活农产品多为免税0.0000',
  `tax_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '税额',
  `item_json` JSON COMMENT '开票行明细（商品名称/规格/数量/金额）',
  `apply_time` DATETIME NOT NULL COMMENT '申请时间',
  `issue_time` DATETIME COMMENT '开具时间',
  `issue_status` TINYINT NOT NULL DEFAULT 0 COMMENT '开票状态（枚举：0-申请中 1-已开具 2-开具失败 3-已红冲 4-已作废）',
  `red_invoice_no` VARCHAR(50) COMMENT '红冲对应原发票号',
  `pdf_url` VARCHAR(255) COMMENT '发票文件地址',
  `operator_emp_id` BIGINT COMMENT '经办人',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_invoice_invoice_no` (`invoice_no`),
  KEY `idx_invoice_order` (`order_id`),
  KEY `idx_invoice_status` (`issue_status`, `apply_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='发票开具记录';

-- [FIN 账务与经营分析] t_reconciliation | 渠道对账记录
--   存储：D8 ｜ 数据结构：DS-08 ｜ 数据项：DI-08 DI-14 ｜ 业务规则：BR-26 BR-27 ｜ 系统用例：UC-SUP-01
CREATE TABLE `t_reconciliation` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `recon_no` VARCHAR(32) NOT NULL COMMENT '对账批次明细号',
  `recon_date` DATE NOT NULL COMMENT '对账日期（T+1）',
  `channel` VARCHAR(20) NOT NULL COMMENT '对账渠道：WECHAT/ALIPAY/MEITUAN/ELEME/DOUYIN/CASH',
  `platform_id` BIGINT COMMENT '平台ID',
  `store_id` BIGINT NOT NULL DEFAULT 0 COMMENT '门店，平台级对账为0',
  `order_id` BIGINT COMMENT '匹配到的系统订单（逻辑外键）',
  `order_no` VARCHAR(22) COMMENT '匹配用订单号',
  `platform_amount` DECIMAL(10,2) NOT NULL COMMENT '平台侧金额',
  `system_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '系统侧金额',
  `platform_fee` DECIMAL(10,2) DEFAULT 0.00 COMMENT '平台手续费',
  `diff_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '差异金额',
  `match_status` TINYINT NOT NULL DEFAULT 0 COMMENT '匹配结果（枚举：0-待匹配 1-已匹配 2-平台单边 3-系统单边 4-金额不符 5-挂账）',
  `match_method` VARCHAR(30) COMMENT '匹配方式（BR-27）（枚举：ORDER_NO_AMOUNT_TIME 订单号+金额+时间窗 / FUZZY 模糊 / MANUAL 人工）',
  `time_window_minutes` INT COMMENT '匹配时间窗分钟数',
  `idempotent_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已幂等补账',
  `pool_enter_time` DATETIME COMMENT '进入待对账池时间（超3日转人工）',
  `resolve_time` DATETIME COMMENT '处理完成时间',
  `handler_emp_id` BIGINT COMMENT '处理人',
  `credit_limit_hit` TINYINT NOT NULL DEFAULT 0 COMMENT '是否触发 BR-26 挂账上限、限制继续发货',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reconciliation_recon_no` (`recon_no`),
  KEY `idx_recon_date_channel` (`recon_date`, `channel`, `match_status`),
  KEY `idx_recon_order` (`order_id`),
  KEY `idx_recon_pool` (`match_status`, `pool_enter_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='渠道对账记录';

-- [FIN 账务与经营分析] t_sku_cost | SKU 成本变动记录
--   存储：D8 ｜ 数据项：DI-08 ｜ 业务规则：BR-05 BR-14 ｜ 系统用例：UC-FIN-003
CREATE TABLE `t_sku_cost` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL DEFAULT 0 COMMENT '门店，0为全店口径',
  `batch_id` BIGINT COMMENT '批次实际成本快照',
  `cost_type` TINYINT NOT NULL COMMENT '成本口径（枚举：1-采购到货成本 2-移动加权成本 3-转制分摊成本 4-调拨入账成本）',
  `cost_price` DECIMAL(10,2) NOT NULL COMMENT '本次成本',
  `prev_cost_price` DECIMAL(10,2) COMMENT '上次成本',
  `change_reason` VARCHAR(255) COMMENT '变动原因：涨价/定级扣重/果切分摊',
  `ref_no` VARCHAR(32) COMMENT '来源单号：验收单/调拨单',
  `effective_date` DATE NOT NULL COMMENT '生效日',
  `approval_id` BIGINT COMMENT '成本调整审批（BR-14）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_cost_sku_date` (`sku_id`, `store_id`, `effective_date`),
  KEY `idx_cost_batch` (`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SKU 成本变动记录';

-- [FIN 账务与经营分析] t_bi_metric | BI 指标口径定义
--   存储：D5 D7 D8 ｜ 数据项：DI-13 ｜ 业务规则：BR-27 ｜ 系统用例：UC-FIN-005
CREATE TABLE `t_bi_metric` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `metric_code` VARCHAR(10) NOT NULL COMMENT '指标编码 BI+3位序号（DI-13）',
  `metric_name` VARCHAR(50) NOT NULL COMMENT '指标名称：销售额/损耗率/周转天数/缺货率/会员复购率',
  `metric_type` VARCHAR(20) NOT NULL COMMENT '指标类别（枚举：SALES 销售 STOCK 库存周转 WASTE 损耗 STOCKOUT 缺货 MEMBER 会员经营 PROFIT 毛利）',
  `calc_formula` VARCHAR(500) NOT NULL COMMENT '口径公式，如 损耗金额/进货金额',
  `unit` VARCHAR(20) COMMENT '单位：元/kg/天/次/%',
  `dim_json` JSON COMMENT '支持下钻维度：门店/区域/品类/SKU/批次/渠道/时段',
  `source_tables` VARCHAR(255) COMMENT '取数来源表清单',
  `refresh_freq` VARCHAR(20) NOT NULL DEFAULT "DAILY" COMMENT '刷新频率（枚举：REALTIME HOURLY DAILY WEEKLY）',
  `owner_dept` VARCHAR(50) COMMENT '口径归口部门',
  `version` INT NOT NULL DEFAULT 1 COMMENT '口径版本号，变更留痕',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_bi_metric_metric_code` (`metric_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='BI 指标口径定义';

-- [FIN 账务与经营分析] t_rpt_daily_sales | 销售日汇总（反范式宽表）
--   存储：D5 ｜ 数据项：DI-08 DI-13 ｜ 业务规则：BR-27 ｜ 系统用例：UC-FIN-005
CREATE TABLE `t_rpt_daily_sales` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stat_date` DATE NOT NULL COMMENT '统计日期',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `region` VARCHAR(50) NOT NULL COMMENT '区域（冗余，免 JOIN 出区域报表）',
  `channel` TINYINT NOT NULL COMMENT '渠道（冗余自 t_order）（枚举：1-门店POS 2-自营小程序 3-美团 4-饿了么 5-抖音）',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `category_id` BIGINT NOT NULL COMMENT '分类ID（冗余）',
  `brand_id` BIGINT NOT NULL DEFAULT 0 COMMENT '品牌ID（冗余）',
  `sale_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '销量',
  `net_weight` DECIMAL(10,3) DEFAULT 0.000 COMMENT '销售净重kg',
  `sale_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '销售额',
  `discount_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '优惠额',
  `cost_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '成本额',
  `gross_profit` DECIMAL(10,2) DEFAULT 0.00 COMMENT '毛利',
  `order_count` INT NOT NULL DEFAULT 0 COMMENT '订单笔数',
  `member_count` INT DEFAULT 0 COMMENT '会员购买人数',
  `new_member_count` INT DEFAULT 0 COMMENT '新会员数',
  `waste_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '当日损耗额（同一行内并列便于算损耗率）',
  `etl_time` DATETIME NOT NULL COMMENT 'ETL 写入时间',
  `metric_version` INT NOT NULL DEFAULT 1 COMMENT '取数时的指标口径版本',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rpt_sales` (`stat_date`, `store_id`, `sku_id`, `channel`),
  KEY `idx_rpt_sales_region` (`stat_date`, `region`),
  KEY `idx_rpt_sales_category` (`stat_date`, `category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售日汇总（反范式宽表）';

-- [FIN 账务与经营分析] t_rpt_batch_waste | 批次损耗与周转汇总（反范式宽表）
--   存储：D3 D7 ｜ 数据项：DI-12 DI-13 ｜ 业务规则：BR-12 ｜ 系统用例：UC-FIN-004
CREATE TABLE `t_rpt_batch_waste` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stat_date` DATE NOT NULL COMMENT '统计日期',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `batch_id` BIGINT NOT NULL COMMENT '批次ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID（冗余）',
  `supplier_id` BIGINT NOT NULL COMMENT '供应商ID（冗余，责任归集）',
  `in_qty` DECIMAL(10,3) NOT NULL COMMENT '入库量',
  `sold_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '已售量',
  `waste_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '损耗量',
  `stock_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '在库量',
  `waste_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '损耗金额',
  `loss_ratio` DECIMAL(5,4) COMMENT '损耗率＝损耗量/入库量',
  `stock_age_days` INT DEFAULT 0 COMMENT '库龄天数',
  `turnover_days` DECIMAL(10,2) COMMENT '周转天数',
  `remaining_days` INT COMMENT '剩余效期',
  `expire_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '到期未售量',
  `etl_time` DATETIME NOT NULL COMMENT 'ETL 写入时间',
  `metric_version` INT NOT NULL DEFAULT 1 COMMENT '指标口径版本',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rpt_waste` (`stat_date`, `batch_id`),
  KEY `idx_rpt_waste_supplier` (`stat_date`, `supplier_id`),
  KEY `idx_rpt_waste_store` (`stat_date`, `store_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='批次损耗与周转汇总（反范式宽表）';


SET FOREIGN_KEY_CHECKS = 1;



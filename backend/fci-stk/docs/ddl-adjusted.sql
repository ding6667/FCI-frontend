-- ═══════════════════════════════════════════════════════════════
-- fci-stk 调整后建表语句（DDL 调整说明见同目录 api-contract.md）
-- 调整原则：MySQL 物理外键不可跨库，跨库引用一律降级为逻辑外键（保留列与索引）
-- 保留同库外键；移除指向 t_sku(ART)/t_store(STORE)/t_shelf_position(STORE)/
-- t_employee(SYS)/t_approval_record(employee)/t_supplier/t_goods_receipt/
-- t_purchase_order(PUR) 的物理外键
-- 执行：CREATE DATABASE 后按序执行本文件
-- ═══════════════════════════════════════════════════════════════
CREATE DATABASE IF NOT EXISTS `fci_stk` DEFAULT CHARSET utf8mb4;
USE `fci_stk`;

-- ═══════════ STK 储鲜与损耗管控（指导书口径：INV）═══════════
-- [STK 储鲜与损耗管控] t_batch | 库存批次（效期与追溯主键）
--   存储：D3 ｜ 数据结构：DS-02 ｜ 数据项：DI-03 DI-04 DI-06 DI-12 ｜ 业务规则：BR-05 BR-11 BR-12 BR-13 BR-14 ｜ 系统用例：UC-STK-001 UC-STK-004 UC-STK-005
CREATE TABLE `t_batch` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `batch_no` VARCHAR(18) NOT NULL COMMENT '批次号＝SKU+入库日期+供应商码+序号',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL COMMENT '所在门店/仓',
  `shelf_position_id` BIGINT COMMENT '当前陈列位',
  `receipt_id` BIGINT COMMENT '来源验收单',
  `po_id` BIGINT COMMENT '来源采购单（追溯用）',
  `supplier_id` BIGINT NOT NULL COMMENT '供应商（BR-12 批次绑定）',
  `grade` VARCHAR(10) COMMENT '等级快照',
  `in_qty` DECIMAL(10,3) NOT NULL COMMENT '入库量',
  `available_qty` DECIMAL(10,3) NOT NULL COMMENT '可售量',
  `locked_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '锁定量',
  `sold_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '已售量（累计）',
  `waste_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '损耗量',
  `production_date` DATE COMMENT '生产日期/采摘日期',
  `expire_date` DATE NOT NULL COMMENT '到期日',
  `remaining_days` INT NOT NULL DEFAULT 0 COMMENT '剩余效期天数（DI-04，日终刷新）',
  `near_expiry_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已触发临期（BR-13）',
  `discount_rate` DECIMAL(5,4) COMMENT '当前折价率（BR-05 阶梯档）',
  `cost_price` DECIMAL(10,2) COMMENT '批次成本，毛利与赔付计算依据',
  `check_time` DATETIME COMMENT '最近盘点时间',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-在库 1-临期 2-折价中 3-停售 4-已清 5-已报损）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_batch_batch_no` (`batch_no`),
  KEY `idx_batch_pick` (`sku_id`, `store_id`, `remaining_days`),
  KEY `idx_batch_expiry` (`status`, `expire_date`),
  KEY `idx_batch_supplier` (`supplier_id`),
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存批次（效期与追溯主键）';

-- [STK 储鲜与损耗管控] t_inventory | 库存汇总（SKU×门店）
--   存储：D3 ｜ 数据结构：DS-02 ｜ 数据项：DI-06 ｜ 业务规则：BR-03 BR-10 BR-18 ｜ 系统用例：UC-STK-002 UC-STK-014
CREATE TABLE `t_inventory` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `warehouse_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '后仓库存（未上架）',
  `shelf_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '在架库存（可销售）',
  `frozen_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '冻结库存（已锁定待发货）',
  `available_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '可用库存〔计算字段：shelf_qty - frozen_qty〕',
  `in_transit_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '在途量（调拨未入库）',
  `safety_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '安全余量快照（BR-03）',
  `warn_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否低于补货阈值',
  `last_check_time` DATETIME COMMENT '最近盘点时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号，防超卖',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inventory_sku_store` (`sku_id`, `store_id`),
  KEY `idx_inventory_store` (`store_id`, `warn_flag`),
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存汇总（SKU×门店）';

-- [STK 储鲜与损耗管控] t_inventory_lock | 库存锁定与释放记录
--   存储：D3 ｜ 数据项：DI-06 ｜ 业务规则：BR-03 BR-11 BR-16 ｜ 系统用例：UC-OMS-002
CREATE TABLE `t_inventory_lock` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `lock_no` VARCHAR(32) NOT NULL COMMENT '锁定流水号',
  `order_id` BIGINT NOT NULL COMMENT '订单ID（逻辑外键，高写入表不建物理约束）',
  `order_no` VARCHAR(22) NOT NULL COMMENT '订单号冗余，便于对账',
  `batch_id` BIGINT NOT NULL COMMENT '锁定批次',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `lock_qty` DECIMAL(10,3) NOT NULL COMMENT '锁定量',
  `released_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '已释放量',
  `deducted_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '已扣减量',
  `lock_time` DATETIME NOT NULL COMMENT '锁定时间',
  `release_time` DATETIME NOT NULL COMMENT '计划释放时间（T+10min，BR-16）',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-锁定中 1-已扣减 2-已释放 3-部分扣减）',
  `release_reason` VARCHAR(50) COMMENT '释放原因（枚举：超时未支付 顾客取消 缺货关闭）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inventory_lock_lock_no` (`lock_no`),
  KEY `idx_lock_order` (`order_id`),
  KEY `idx_lock_timeout` (`status`, `release_time`),
  KEY `idx_lock_batch` (`batch_id`, `status`),
  CONSTRAINT `fk_inventory_lock_batch_id` FOREIGN KEY (`batch_id`) REFERENCES `t_batch` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存锁定与释放记录';

-- [STK 储鲜与损耗管控] t_inventory_log | 库存变动流水（审计与BI数据源）
--   存储：D3 ｜ 数据项：DI-06 DI-12 ｜ 业务规则：BR-12 ｜ 系统用例：UC-STK-016
CREATE TABLE `t_inventory_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `batch_id` BIGINT COMMENT '批次ID，散称/批次变动必填',
  `change_type` TINYINT NOT NULL COMMENT '变动类型（枚举：1-采购入库 2-销售扣减 3-锁定 4-释放 5-调拨入 6-调拨出 7-报损 8-转制果切 9-盘盈 10-盘亏 11-退货回库）',
  `before_qty` DECIMAL(10,3) NOT NULL COMMENT '变动前数量',
  `change_qty` DECIMAL(10,3) NOT NULL COMMENT '变动数量（带符号）',
  `after_qty` DECIMAL(10,3) NOT NULL COMMENT '变动后数量',
  `ref_type` VARCHAR(20) COMMENT '来源单据类型：ORDER/TRANSFER/RECEIPT/WASTE/STOCKTAKE',
  `ref_no` VARCHAR(32) COMMENT '来源单据号',
  `operator_emp_id` BIGINT COMMENT '操作人，系统任务为空',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_log_sku_time` (`sku_id`, `create_time`),
  KEY `idx_log_ref` (`ref_type`, `ref_no`),
  KEY `idx_log_store_time` (`store_id`, `change_type`, `create_time`),
  CONSTRAINT `fk_inventory_log_batch_id` FOREIGN KEY (`batch_id`) REFERENCES `t_batch` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存变动流水（审计与BI数据源）';

-- [STK 储鲜与损耗管控] t_transfer_order | 库存调拨单
--   存储：D3 ｜ 业务规则：BR-07 BR-10 BR-11 BR-12 ｜ 系统用例：UC-STK-008 UC-STK-013
CREATE TABLE `t_transfer_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `transfer_no` VARCHAR(32) NOT NULL COMMENT '调拨单号',
  `from_store_id` BIGINT NOT NULL COMMENT '调出门店',
  `to_store_id` BIGINT NOT NULL COMMENT '调入门店',
  `transfer_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型（枚举：1-店间调拨 2-仓到店 3-退仓 4-果切转制领用）',
  `apply_reason` VARCHAR(255) COMMENT '申请原因：缺货/临期消化/陈列调整',
  `apply_emp_id` BIGINT NOT NULL COMMENT '申请人',
  `approval_id` BIGINT COMMENT '审批单（BR-07 额度制）',
  `total_apply_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '申请总量',
  `total_out_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '实发量',
  `total_in_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '实收量',
  `diff_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '差异量（运损短少）',
  `carrier` VARCHAR(50) COMMENT '承运方式/自提',
  `out_time` DATETIME COMMENT '出库时间',
  `in_time` DATETIME COMMENT '入库时间',
  `deadline` DATETIME COMMENT '效期约束：调入后须在到期前售完',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-草稿 1-审批中 2-待出库 3-在途 4-已入库 5-差异处理中 6-已关闭 7-已驳回）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_order_transfer_no` (`transfer_no`),
  KEY `idx_transfer_from` (`from_store_id`, `status`),
  KEY `idx_transfer_to` (`to_store_id`, `status`),
  KEY `idx_transfer_status` (`status`, `create_time`),
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存调拨单';

-- [STK 储鲜与损耗管控] t_transfer_item | 调拨明细（按批次）
--   存储：D3 ｜ 数据项：DI-06 ｜ 业务规则：BR-11 BR-12 ｜ 系统用例：UC-STK-008
CREATE TABLE `t_transfer_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `transfer_id` BIGINT NOT NULL COMMENT '调拨单ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `batch_id` BIGINT NOT NULL COMMENT '批次ID，调拨以批次为最小单位',
  `apply_qty` DECIMAL(10,3) NOT NULL COMMENT '申请量',
  `out_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '实发量',
  `in_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '实收量',
  `diff_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '差异量',
  `cost_price` DECIMAL(10,2) COMMENT '批次成本，决定调拨结算价',
  `diff_reason` VARCHAR(255) COMMENT '差异原因：运损/失水/短装',
  `handle_type` TINYINT COMMENT '差异处置（枚举：1-报损 2-向承运索赔 3-调整入库 4-追查）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_batch` (`transfer_id`, `batch_id`),
  KEY `idx_ti_sku` (`sku_id`),
  CONSTRAINT `fk_transfer_item_transfer_id` FOREIGN KEY (`transfer_id`) REFERENCES `t_transfer_order` (`id`),
  CONSTRAINT `fk_transfer_item_batch_id` FOREIGN KEY (`batch_id`) REFERENCES `t_batch` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='调拨明细（按批次）';

-- [STK 储鲜与损耗管控] t_stocktake | 盘点单
--   存储：D3 ｜ 业务规则：BR-07 ｜ 系统用例：UC-STK-006
CREATE TABLE `t_stocktake` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stocktake_no` VARCHAR(32) NOT NULL COMMENT '盘点单号',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `stocktake_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型（枚举：1-全盘 2-循环盘 3-临期抽盘 4-交接班盘）',
  `scope_json` JSON COMMENT '盘点范围：分类/SKU/库区清单',
  `plan_date` DATE NOT NULL COMMENT '计划盘点日期',
  `start_time` DATETIME COMMENT '开始时间',
  `end_time` DATETIME COMMENT '结束时间',
  `diff_count` INT DEFAULT 0 COMMENT '差异行数',
  `diff_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '差异金额',
  `operator_emp_id` BIGINT NOT NULL COMMENT '盘点人',
  `checker_emp_id` BIGINT COMMENT '复盘/监盘人',
  `approval_id` BIGINT COMMENT '差异调整审批（BR-07）',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待盘 1-盘点中 2-差异待审 3-已完成 4-已作废）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stocktake_stocktake_no` (`stocktake_no`),
  KEY `idx_stocktake_store` (`store_id`, `plan_date`),
  KEY `idx_stocktake_status` (`status`),
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘点单';

-- [STK 储鲜与损耗管控] t_stocktake_item | 盘点明细
--   存储：D3 ｜ 数据项：DI-06 DI-12 ｜ 业务规则：BR-12 ｜ 系统用例：UC-STK-006
CREATE TABLE `t_stocktake_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stocktake_id` BIGINT NOT NULL COMMENT '盘点单ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `batch_id` BIGINT NOT NULL COMMENT '批次ID',
  `shelf_position_id` BIGINT COMMENT '陈列位',
  `book_qty` DECIMAL(10,3) NOT NULL COMMENT '账面数量',
  `real_qty` DECIMAL(10,3) NOT NULL COMMENT '实盘数量',
  `diff_qty` DECIMAL(10,3) NOT NULL COMMENT '差异＝实盘-账面',
  `unit_cost` DECIMAL(10,2) COMMENT '单位成本',
  `diff_amount` DECIMAL(10,2) COMMENT '差异金额',
  `reason` VARCHAR(255) COMMENT '差异原因：失水/偷盗/漏扫/错绑陈列位',
  `handle_type` TINYINT COMMENT '处置（枚举：1-盘盈调整 2-盘亏调整 3-转报损 4-追查中）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stocktake_batch` (`stocktake_id`, `batch_id`),
  KEY `idx_stki_sku` (`sku_id`),
  CONSTRAINT `fk_stocktake_item_stocktake_id` FOREIGN KEY (`stocktake_id`) REFERENCES `t_stocktake` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘点明细';

-- [STK 储鲜与损耗管控] t_waste_record | 报损与转制果切记录
--   存储：D3 ｜ 数据项：DI-12 ｜ 业务规则：BR-05 BR-07 BR-12 BR-14 ｜ 系统用例：UC-STK-007 UC-STK-012
CREATE TABLE `t_waste_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `waste_no` VARCHAR(32) NOT NULL COMMENT '报损/转制单号',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `sku_id` BIGINT NOT NULL COMMENT '原SKU',
  `batch_id` BIGINT NOT NULL COMMENT '批次ID',
  `target_sku_id` BIGINT COMMENT '转制产出的果切SKU（转制时必填）',
  `waste_type` TINYINT NOT NULL COMMENT '类型（枚举：1-报损 2-折价转制果切 3-过期下架 4-运损 5-盘点损失 6-试吃）',
  `waste_qty` DECIMAL(10,3) NOT NULL COMMENT '损耗数量',
  `net_weight` DECIMAL(10,3) COMMENT '损耗净重kg',
  `unit_cost` DECIMAL(10,2) COMMENT '批次成本',
  `waste_amount` DECIMAL(10,2) NOT NULL COMMENT '损耗金额（进入BI损耗率分子）',
  `reason_code` VARCHAR(30) COMMENT '原因码：ROT/CRUSH/EXPIRED/MISMATCH',
  `evidence_url` VARCHAR(255) COMMENT '照片凭证（超额报损必须留证）',
  `approval_id` BIGINT NOT NULL COMMENT '审批单（BR-07/BR-14）',
  `operator_emp_id` BIGINT NOT NULL COMMENT '经办人',
  `occur_time` DATETIME NOT NULL COMMENT '发生时间',
  `handle_status` TINYINT NOT NULL DEFAULT 0 COMMENT '处置状态（枚举：0-待处理 1-已下账 2-已转制 3-已索赔）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_waste_record_waste_no` (`waste_no`),
  KEY `idx_waste_store_time` (`store_id`, `occur_time`),
  KEY `idx_waste_batch` (`batch_id`),
  KEY `idx_waste_type` (`waste_type`, `waste_amount`),
  CONSTRAINT `fk_waste_record_batch_id` FOREIGN KEY (`batch_id`) REFERENCES `t_batch` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报损与转制果切记录';



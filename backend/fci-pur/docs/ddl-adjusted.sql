-- ═══════════════════════════════════════════════════════════════
-- fci-pur 调整后建表语句（DDL 调整说明见同目录 api-contract.md）
-- 调整原则：MySQL 物理外键不可跨库，跨库引用一律降级为逻辑外键（保留列与索引）
-- 保留同库外键；移除指向 t_sku(ART)/t_store(STORE)/t_employee(SYS)/
-- t_approval_record(employee)/t_batch(STK) 的物理外键
-- 执行：CREATE DATABASE 后按序执行本文件
-- ═══════════════════════════════════════════════════════════════
CREATE DATABASE IF NOT EXISTS `fci_pur` DEFAULT CHARSET utf8mb4;
USE `fci_pur`;

-- ═══════════ PUR 进货与供应商（指导书口径：SCM）═══════════
-- [PUR 进货与供应商] t_supplier | 供应商档案
--   存储：D2 ｜ 数据项：DI-09 ｜ 业务规则：BR-09 BR-08 ｜ 系统用例：UC-PUR-001 UC-PUR-007
CREATE TABLE `t_supplier` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `supplier_code` VARCHAR(20) NOT NULL COMMENT '供应商编码',
  `supplier_name` VARCHAR(100) NOT NULL COMMENT '供应商名称',
  `supplier_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型（枚举：1-产地合作社 2-一批商 3-二批商 4-品牌直供）',
  `contact_person` VARCHAR(50) COMMENT '联系人',
  `contact_phone` VARCHAR(20) COMMENT '联系电话',
  `tax_no` VARCHAR(30) COMMENT '纳税人识别号',
  `main_origin` VARCHAR(100) COMMENT '主营产地',
  `credit_days` INT NOT NULL DEFAULT 0 COMMENT '账期天数（D2 资质与结算口径）',
  `quote_discount` DECIMAL(5,4) COMMENT '报价折扣率',
  `qualification_expire_date` DATE COMMENT '主体资质到期日（BR-09 兜底校验）',
  `cooperation_score` DECIMAL(5,2) COMMENT '合作评分：到货及时率/合格率加权',
  `coop_status` TINYINT NOT NULL DEFAULT 1 COMMENT '合作状态（枚举：0-暂停 1-合作中 2-黑名单）',
  `audit_status` TINYINT NOT NULL DEFAULT 0 COMMENT '审核状态（枚举：0-待审 1-通过 2-驳回）',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_supplier_supplier_code` (`supplier_code`),
  KEY `idx_supplier_status` (`coop_status`, `audit_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商档案';

-- [PUR 进货与供应商] t_supplier_certificate | 供应商证照与索证记录
--   业务规则：BR-09 ｜ 系统用例：UC-PUR-007
CREATE TABLE `t_supplier_certificate` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `supplier_id` BIGINT NOT NULL COMMENT '供应商ID',
  `cert_type` VARCHAR(30) NOT NULL COMMENT '证照类型（枚举：BUSINESS_LICENSE 营业执照 / FOOD_LICENSE 食品经营许可 / QUARANTINE 检验检疫证明 / NUCLEAR 核酸检测 / IMPORT 报关单 / ORIGIN 产地证明）',
  `cert_no` VARCHAR(80) NOT NULL COMMENT '证照编号',
  `issue_org` VARCHAR(100) COMMENT '签发机构',
  `valid_from` DATE COMMENT '生效日',
  `valid_to` DATE NOT NULL COMMENT '到期日',
  `file_url` VARCHAR(255) NOT NULL COMMENT '扫描件地址',
  `verify_status` TINYINT NOT NULL DEFAULT 0 COMMENT '校验状态（枚举：0-待验 1-有效 2-过期 3-缺失）',
  `warn_days` INT NOT NULL DEFAULT 30 COMMENT '到期前预警天数',
  `last_check_date` DATE COMMENT '最近核查日期',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_cert_supplier_type` (`supplier_id`, `cert_type`),
  KEY `idx_cert_valid_to` (`valid_to`, `verify_status`),
  CONSTRAINT `fk_supplier_certificate_supplier_id` FOREIGN KEY (`supplier_id`) REFERENCES `t_supplier` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商证照与索证记录';

-- [PUR 进货与供应商] t_purchase_order | 采购订单
--   存储：D2 ｜ 数据结构：DS-06 ｜ 数据项：DI-09 ｜ 业务规则：BR-07 BR-08 BR-12 ｜ 系统用例：UC-PUR-003 UC-PUR-008
CREATE TABLE `t_purchase_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `po_no` VARCHAR(32) NOT NULL COMMENT '采购单号',
  `supplier_id` BIGINT NOT NULL COMMENT '供应商ID',
  `store_id` BIGINT NOT NULL COMMENT '收货门店/仓ID',
  `order_type` TINYINT NOT NULL DEFAULT 1 COMMENT '采购类型（枚举：1-中心仓集采 2-门店直采 3-临期补采 4-果切转制领料）',
  `suggest_source` VARCHAR(50) COMMENT '补货建议依据：安全库存/季节销量/缺货回补',
  `expect_arrive_date` DATE NOT NULL COMMENT '要求到货日期',
  `arrive_window` VARCHAR(30) COMMENT '到货时间窗，如 05:00-07:00',
  `total_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '含税总额',
  `tax_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '税额',
  `freight_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '运费',
  `arrived_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '已到货金额（回写）',
  `credit_days` INT COMMENT '本单账期，快照自供应商',
  `approval_id` BIGINT COMMENT '超额审批单（BR-07/BR-08）',
  `creator_emp_id` BIGINT NOT NULL COMMENT '创建人',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-草稿 1-待审批 2-已下达 3-部分到货 4-已完成 5-已关闭 6-已作废）',
  `cancel_reason` VARCHAR(255) COMMENT '关闭/作废原因',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_purchase_order_po_no` (`po_no`),
  KEY `idx_po_supplier` (`supplier_id`, `status`),
  KEY `idx_po_store_date` (`store_id`, `expect_arrive_date`),
  KEY `idx_po_status_time` (`status`, `create_time`),
  CONSTRAINT `fk_purchase_order_supplier_id` FOREIGN KEY (`supplier_id`) REFERENCES `t_supplier` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购订单';

-- [PUR 进货与供应商] t_purchase_order_item | 采购订单明细
--   存储：D2 ｜ 数据结构：DS-06 ｜ 业务规则：BR-08 ｜ 系统用例：UC-PUR-003
CREATE TABLE `t_purchase_order_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `po_id` BIGINT NOT NULL COMMENT '采购单ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `grade_required` VARCHAR(10) COMMENT '要求等级：A/B/C',
  `purchase_qty` DECIMAL(10,3) NOT NULL COMMENT '采购数量kg/件',
  `tax_price` DECIMAL(10,2) NOT NULL COMMENT '含税单价',
  `no_tax_price` DECIMAL(10,2) COMMENT '不含税单价',
  `amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '行金额',
  `arrived_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '已到货量（验收回写）',
  `rejected_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '拒收量',
  `last_arrive_time` DATETIME COMMENT '最近到货时间',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_po_item` (`po_id`, `sku_id`, `grade_required`),
  KEY `idx_poi_sku` (`sku_id`),
  CONSTRAINT `fk_purchase_order_item_po_id` FOREIGN KEY (`po_id`) REFERENCES `t_purchase_order` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购订单明细';

-- [PUR 进货与供应商] t_goods_receipt | 到货验收单
--   存储：D2 D3 ｜ 数据结构：DS-06 ｜ 数据项：DI-05 DI-06 ｜ 业务规则：BR-02 BR-08 BR-09 BR-12 ｜ 系统用例：UC-PUR-005
CREATE TABLE `t_goods_receipt` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `receipt_no` VARCHAR(32) NOT NULL COMMENT '验收单号',
  `po_id` BIGINT COMMENT '关联采购单，无单收货为空',
  `store_id` BIGINT NOT NULL COMMENT '收货门店/仓',
  `supplier_id` BIGINT NOT NULL COMMENT '供应商',
  `arrive_time` DATETIME NOT NULL COMMENT '到货时间',
  `vehicle_no` VARCHAR(20) COMMENT '车牌号，冷链追溯',
  `cold_chain_temp` DECIMAL(5,2) COMMENT '到货实测温度℃（冷链果品）',
  `total_gross_weight` DECIMAL(10,3) COMMENT '总毛重kg',
  `total_tare_weight` DECIMAL(10,3) COMMENT '总皮重kg（BR-02）',
  `total_net_weight` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '总净重kg',
  `total_amount` DECIMAL(10,2) COMMENT '验收合格金额',
  `cert_check_status` TINYINT NOT NULL DEFAULT 0 COMMENT '索证校验结果（BR-09）（枚举：0-未校验 1-齐全 2-缺失）',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待验收 1-合格入库 2-部分拒收 3-整批拒收）',
  `reject_reason` VARCHAR(255) COMMENT '拒收原因',
  `operator_emp_id` BIGINT NOT NULL COMMENT '验收人',
  `approver_emp_id` BIGINT COMMENT '超标扣重审批人（BR-07）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_goods_receipt_receipt_no` (`receipt_no`),
  KEY `idx_receipt_po` (`po_id`),
  KEY `idx_receipt_store_time` (`store_id`, `arrive_time`),
  CONSTRAINT `fk_goods_receipt_po_id` FOREIGN KEY (`po_id`) REFERENCES `t_purchase_order` (`id`),
  CONSTRAINT `fk_goods_receipt_supplier_id` FOREIGN KEY (`supplier_id`) REFERENCES `t_supplier` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='到货验收单';

-- [PUR 进货与供应商] t_receipt_item | 验收定级明细
--   存储：D3 ｜ 数据项：DI-05 DI-06 DI-12 ｜ 业务规则：BR-02 BR-08 BR-12 ｜ 系统用例：UC-PUR-005
CREATE TABLE `t_receipt_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `receipt_id` BIGINT NOT NULL COMMENT '验收单ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `grade` VARCHAR(10) NOT NULL COMMENT '实测定级（BR-08）（枚举：A B C 等外）',
  `gross_weight` DECIMAL(10,3) NOT NULL COMMENT '毛重kg',
  `tare_weight` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '皮重kg',
  `net_weight` DECIMAL(10,3) NOT NULL COMMENT '净重kg＝毛-皮（BR-02）',
  `deduction_weight` DECIMAL(10,3) DEFAULT 0.000 COMMENT '扣重kg（水分/破损/超标）',
  `qualified_ratio` DECIMAL(5,4) COMMENT '合格率，如0.9200',
  `unit_price` DECIMAL(10,2) COMMENT '实结单价（扣重后）',
  `amount` DECIMAL(10,2) COMMENT '实结金额',
  `batch_id` BIGINT COMMENT '验收生成的批次',
  `reject_weight` DECIMAL(10,3) DEFAULT 0.000 COMMENT '拒收量kg',
  `issue_type` VARCHAR(30) COMMENT '问题类型：腐烂/冻伤/规格不符/农残超标',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_ri_receipt` (`receipt_id`),
  KEY `idx_ri_sku_grade` (`sku_id`, `grade`),
  CONSTRAINT `fk_receipt_item_receipt_id` FOREIGN KEY (`receipt_id`) REFERENCES `t_goods_receipt` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='验收定级明细';



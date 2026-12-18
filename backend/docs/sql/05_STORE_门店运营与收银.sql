-- ═══════════ STORE 门店运营与收银（指导书口径：STORE）═══════════
-- ★ 权威源声明：本文件中的 `t_store` 是门店档案的唯一权威源，落库于 `fci-store` 库；
--   `fci_employee` 库不再建 t_store 表，其 `t_employee.store_id` 仅是指向本表的逻辑外键（不建外键约束）。
-- [STORE 门店运营与收银] t_store | 门店档案
--   存储：D5 ｜ 业务规则：BR-15 ｜ 系统用例：UC-STORE-001 UC-SUP-08
CREATE TABLE `t_store` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_code` VARCHAR(50) NOT NULL COMMENT '门店编码',
  `store_name` VARCHAR(100) NOT NULL COMMENT '门店名称',
  `region` VARCHAR(50) NOT NULL COMMENT '所属区域，BI 下钻维度',
  `address` VARCHAR(255) NOT NULL COMMENT '地址',
  `longitude` DECIMAL(10,6) COMMENT '经度，配送范围计算用',
  `latitude` DECIMAL(10,6) COMMENT '纬度',
  `contact_phone` VARCHAR(20) COMMENT '联系电话',
  `store_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型（枚举：1-直营 2-加盟 3-前置仓）',
  `area_m2` DECIMAL(10,2) COMMENT '营业面积㎡',
  `business_hours` VARCHAR(50) COMMENT '营业时段，如 07:30-22:00',
  `open_date` DATE COMMENT '开业日期',
  `manager_emp_id` BIGINT COMMENT '店长员工ID（逻辑外键，避免与 t_employee.store_id 互指成环）',
  `supports_delivery` TINYINT NOT NULL DEFAULT 1 COMMENT '是否支持配送',
  `supports_pickup` TINYINT NOT NULL DEFAULT 1 COMMENT '是否支持自提',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停业 1-营业 2-筹备中）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_store_store_code` (`store_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门店档案';

-- [STORE 门店运营与收银] t_store_license | 门店证照
--   业务规则：BR-09 ｜ 系统用例：UC-STORE-007 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE `t_store_license` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `license_type` VARCHAR(30) NOT NULL COMMENT '证照类型（枚举：BUSINESS 营业执照 / FOOD 食品经营许可证 / METER 计量器具检定证书 / FIRE 消防验收 / HEALTH 从业人员健康证汇总）',
  `license_no` VARCHAR(80) NOT NULL COMMENT '证照编号',
  `issue_org` VARCHAR(100) COMMENT '发证机关',
  `valid_from` DATE COMMENT '生效日',
  `valid_to` DATE NOT NULL COMMENT '到期日',
  `file_url` VARCHAR(255) NOT NULL COMMENT '扫描件地址',
  `verify_status` TINYINT NOT NULL DEFAULT 1 COMMENT '校验状态（枚举：0-待验 1-有效 2-过期 3-缺失）',
  `last_check_date` DATE COMMENT '门店最近自查日期',
  `regulator_check_date` DATE COMMENT '监管部门最近检查日期',
  `warn_days` INT NOT NULL DEFAULT 60 COMMENT '到期预警天数',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_license_store` (`store_id`, `license_type`),
  KEY `idx_license_expire` (`valid_to`, `verify_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门店证照';

-- [STORE 门店运营与收银] t_food_safety_ledger | 食安台账
--   业务规则：BR-09 BR-12 ｜ 系统用例：UC-STORE-007 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE `t_food_safety_ledger` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `ledger_type` VARCHAR(30) NOT NULL COMMENT '台账类型（枚举：INBOUND 进货查验 / MORNING 每日晨检 / TEMP 温控记录 / DISINFECT 消毒记录 / UNQUALIFIED 不合格品处置 / RETURN 退货销毁）',
  `biz_date` DATE NOT NULL COMMENT '业务日期',
  `sku_id` BIGINT COMMENT '涉及SKU',
  `batch_id` BIGINT COMMENT '涉及批次（逻辑外键）',
  `record_json` JSON COMMENT '台账内容：温度曲线/人员/处置方式等',
  `operator_emp_id` BIGINT NOT NULL COMMENT '记录人',
  `checker_emp_id` BIGINT COMMENT '复核人',
  `check_result` TINYINT COMMENT '监管核查结论（枚举：1-通过 2-限期整改 3-不合格）',
  `attachment_url` VARCHAR(255) COMMENT '凭证附件',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_ledger_store_date` (`store_id`, `biz_date`, `ledger_type`),
  KEY `idx_ledger_batch` (`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='食安台账';

-- [STORE 门店运营与收银] t_counter | 收银台与设备
--   系统用例：UC-STORE-001 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE `t_counter` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `counter_code` VARCHAR(10) NOT NULL COMMENT '收银台编号，如 A01',
  `counter_name` VARCHAR(50) COMMENT '收银台名称',
  `counter_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型（枚举：1-人工 2-自助 3-移动POS）',
  `device_no` VARCHAR(50) COMMENT 'POS 终端号',
  `scale_no` VARCHAR(50) COMMENT '电子秤编号（计量检定关联）',
  `printer_no` VARCHAR(50) COMMENT '小票打印机编号',
  `offline_capable` TINYINT NOT NULL DEFAULT 0 COMMENT '是否支持离线收银',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-可用 2-故障）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_counter_counter_code` (`counter_code`),
  KEY `idx_counter_store` (`store_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收银台与设备';

-- [STORE 门店运营与收银] t_counter_shift | 收银台班次岗位表（BCNF 分解表1）
--   业务规则：BR-07 ｜ 系统用例：UC-STORE-008 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE `t_counter_shift` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `counter_id` BIGINT NOT NULL COMMENT '收银台ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `shift_date` DATE NOT NULL COMMENT '班次日期',
  `shift_time` VARCHAR(10) NOT NULL COMMENT '班次时段（枚举：早班 中班 晚班）',
  `cashier_emp_id` BIGINT NOT NULL COMMENT '本班次唯一负责人',
  `scheduled_by` BIGINT NOT NULL COMMENT '排班人',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-排定 1-出勤 2-换班 3-缺勤）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_counter_shift` (`counter_id`, `shift_date`, `shift_time`),
  KEY `idx_shift_store_date` (`store_id`, `shift_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收银台班次岗位表（BCNF 分解表1）';

-- [STORE 门店运营与收银] t_cashier_shift_detail | 收银员排班明细表（BCNF 分解表2）
--   系统用例：UC-STORE-008 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE `t_cashier_shift_detail` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `cashier_emp_id` BIGINT NOT NULL COMMENT '收银员',
  `counter_id` BIGINT NOT NULL COMMENT '收银台ID',
  `shift_date` DATE NOT NULL COMMENT '班次日期',
  `shift_time` VARCHAR(10) NOT NULL COMMENT '班次时段（枚举：早班 中班 晚班）',
  `shift_start` DATETIME COMMENT '实际上岗时间',
  `shift_end` DATETIME COMMENT '实际离岗时间',
  `start_cash` DECIMAL(10,2) DEFAULT 0.00 COMMENT '开班钱箱备用金',
  `remark` VARCHAR(255) COMMENT '备注：顶班/换班说明',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cashier_shift` (`cashier_emp_id`, `counter_id`, `shift_date`, `shift_time`),
  KEY `idx_csd_emp` (`cashier_emp_id`, `shift_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收银员排班明细表（BCNF 分解表2）';

-- [STORE 门店运营与收银] t_shift_handover | 交接班记录
--   业务规则：BR-01 BR-07 ｜ 系统用例：UC-STORE-008 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE `t_shift_handover` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `counter_id` BIGINT NOT NULL COMMENT '收银台',
  `shift_date` DATE NOT NULL COMMENT '班次日期',
  `shift_time` VARCHAR(10) NOT NULL COMMENT '班次时段',
  `from_emp_id` BIGINT NOT NULL COMMENT '交班人',
  `to_emp_id` BIGINT NOT NULL COMMENT '接班人',
  `handover_cash` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '交接时钱箱现金',
  `sale_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '本班销售额',
  `cash_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '本班现金收款',
  `diff_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '本班长短款差异',
  `ticket_no_list` VARCHAR(255) COMMENT '未完结小票/退货单号',
  `checker_emp_id` BIGINT COMMENT '监交人（值班经理）',
  `sign_time` DATETIME COMMENT '双方签字时间',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待交接 1-已交接 2-差异待核）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_handover` (`counter_id`, `shift_date`, `shift_time`),
  KEY `idx_handover_store` (`store_id`, `shift_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交接班记录';

-- [STORE 门店运营与收银] t_weighing_record | 称重与复秤记录
--   存储：D5 ｜ 数据项：DI-05 DI-07 DI-08 ｜ 业务规则：BR-01 BR-02 BR-07 BR-19 BR-24 ｜ 系统用例：UC-STORE-001 UC-OMS-005 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE `t_weighing_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `weigh_no` VARCHAR(32) NOT NULL COMMENT '称重流水号',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `counter_id` BIGINT COMMENT '收银台',
  `order_id` BIGINT COMMENT '关联订单（逻辑外键）',
  `order_item_id` BIGINT COMMENT '关联订单行（逻辑外键）',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `batch_id` BIGINT COMMENT '批次（果切/预包装可空）',
  `weigh_source` TINYINT NOT NULL DEFAULT 1 COMMENT '称重来源（枚举：1-店内电子秤 2-拣货复秤 3-顾客争议复秤 4-手工改重）',
  `gross_weight` DECIMAL(10,3) NOT NULL COMMENT '毛重kg（DI-05）',
  `tare_weight` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '皮重kg',
  `net_weight` DECIMAL(10,3) NOT NULL COMMENT '净重kg＝毛-皮（BR-02）',
  `unit_price` DECIMAL(10,2) NOT NULL COMMENT '计价单价 元/500g（DI-07）',
  `calc_amount` DECIMAL(10,2) NOT NULL COMMENT '计价金额（BR-01 舍入后）',
  `diff_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '补差金额（BR-19）',
  `diff_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否超出补差阈值需顾客确认',
  `scale_no` VARCHAR(50) COMMENT '设备号，计量检定追溯',
  `operator_emp_id` BIGINT NOT NULL COMMENT '操作员',
  `approval_id` BIGINT COMMENT '手工改重审批（BR-07）',
  `create_time` DATETIME NOT NULL COMMENT '称重时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_weighing_record_weigh_no` (`weigh_no`),
  KEY `idx_weigh_order` (`order_id`),
  KEY `idx_weigh_sku_time` (`sku_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='称重与复秤记录';

-- [STORE 门店运营与收银] t_daily_settlement | 日结单与长短款核对
--   存储：D8 ｜ 数据结构：DS-08 ｜ 数据项：DI-08 ｜ 业务规则：BR-01 BR-26 BR-27 ｜ 系统用例：UC-STORE-006 UC-SUP-01
CREATE TABLE `t_daily_settlement` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `counter_id` BIGINT NOT NULL DEFAULT 0 COMMENT '收银台，0为全店汇总',
  `biz_date` DATE NOT NULL COMMENT '营业日期',
  `order_count` INT NOT NULL DEFAULT 0 COMMENT '订单笔数',
  `receivable_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '应收合计',
  `received_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '实收合计',
  `cash_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '现金',
  `wechat_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '微信',
  `alipay_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '支付宝',
  `platform_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '三方平台代收',
  `refund_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '当日退款',
  `diff_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '差异＝实收-应收',
  `diff_level` TINYINT COMMENT '差异分级（判定树）（枚举：1-平账 |Δ|≤0.50 2-复核平账 0.50<|Δ|≤5.00 3-挂账上报 |Δ|>5.00）',
  `diff_reason` VARCHAR(255) COMMENT '差异原因',
  `cashier_emp_id` BIGINT NOT NULL COMMENT '当班收银员',
  `checker_emp_id` BIGINT COMMENT '值班经理复核',
  `approval_id` BIGINT COMMENT '挂账上报审批',
  `sign_url` VARCHAR(255) COMMENT '签字版日结单',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待结 1-已平账 2-复核已平 3-挂账待核）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_settlement` (`store_id`, `counter_id`, `biz_date`, `cashier_emp_id`),
  KEY `idx_settlement_date` (`biz_date`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='日结单与长短款核对';

-- [STORE 门店运营与收银] t_reservation | 店内预订与定金锁货
--   业务规则：BR-03 BR-16 ｜ 系统用例：UC-STORE-005
CREATE TABLE `t_reservation` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `book_no` VARCHAR(32) NOT NULL COMMENT '预订单号',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `batch_id` BIGINT COMMENT '锁定的批次（定金即锁货）',
  `reserve_qty` DECIMAL(10,3) NOT NULL COMMENT '预订数量',
  `total_amount` DECIMAL(10,2) NOT NULL COMMENT '预估总额',
  `deposit_amount` DECIMAL(10,2) NOT NULL COMMENT '已收定金',
  `balance_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '待收尾款',
  `pickup_deadline` DATETIME NOT NULL COMMENT '自提截止时间',
  `pickup_code` VARCHAR(10) COMMENT '自提核销码',
  `order_id` BIGINT COMMENT '转正后的正式订单',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待付定金 1-已锁货 2-待自提 3-已核销 4-超时取消 5-违约没收）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reservation_book_no` (`book_no`),
  KEY `idx_reservation_member` (`member_id`, `status`),
  KEY `idx_reservation_deadline` (`status`, `pickup_deadline`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店内预订与定金锁货';



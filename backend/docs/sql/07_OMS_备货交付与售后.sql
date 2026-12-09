-- ═══════════ OMS 备货交付与售后（指导书口径：ORDER）═══════════
-- [OMS 备货交付与售后] t_order | 订单主表
--   存储：D5 ｜ 数据结构：DS-03 ｜ 数据项：DI-09 DI-10 ｜ 业务规则：BR-01 BR-03 BR-15 BR-16 BR-29 BR-31 ｜ 系统用例：UC-OMS-001 UC-OMP-02 UC-STORE-002
CREATE TABLE `t_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no` VARCHAR(22) NOT NULL COMMENT '订单号＝渠道码+yyyyMMddHHmmss+4位序号',
  `member_id` BIGINT NOT NULL DEFAULT 0 COMMENT '会员ID，0为散客',
  `store_id` BIGINT NOT NULL COMMENT '履约/成交门店',
  `platform_id` BIGINT NOT NULL DEFAULT 0 COMMENT '来源平台，自营为0',
  `channel` TINYINT NOT NULL COMMENT '下单渠道（枚举：1-门店POS 2-自营小程序 3-美团 4-饿了么 5-抖音）',
  `order_type` TINYINT NOT NULL DEFAULT 1 COMMENT '订单类型（枚举：1-即时配送 2-到店自提 3-店内消费）',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '订单状态（DI-10）（枚举：0-待支付 1-已支付 2-待拣货 3-拣货中 4-配送中 5-待自提 6-已完成 7-已取消 8-售后中）',
  `pay_status` TINYINT NOT NULL DEFAULT 0 COMMENT '支付状态（枚举：0-未支付 1-支付中 2-已支付 3-部分退款 4-已全额退款）',
  `goods_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '商品金额',
  `discount_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '优惠合计',
  `freight_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '配送费',
  `pack_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '包装/果切加工费',
  `receivable_amount` DECIMAL(10,2) NOT NULL COMMENT '应收金额',
  `received_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '实收金额',
  `member_coupon_id` BIGINT COMMENT '使用的会员券实例',
  `points_used` INT DEFAULT 0 COMMENT '本单使用积分数',
  `points_gained` INT DEFAULT 0 COMMENT '本单获得积分（BR-31）',
  `promise_arrive_time` DATETIME COMMENT '承诺送达/自提时点（BR-15）',
  `arrive_time` DATETIME COMMENT '实际送达/签收时间',
  `finish_time` DATETIME COMMENT '完成时间',
  `expire_pay_time` DATETIME COMMENT '支付超时时刻（BR-16，创建即 +10min）',
  `cancel_reason` VARCHAR(255) COMMENT '取消/关单原因',
  `receiver_name` VARCHAR(50) COMMENT '收货人',
  `receiver_phone` VARCHAR(20) COMMENT '收货电话（脱敏存储）',
  `receiver_address` VARCHAR(255) COMMENT '收货地址',
  `delivery_distance_km` DECIMAL(5,2) COMMENT '配送距离，运力择优依据（BR-20）',
  `pickup_code` VARCHAR(10) COMMENT '自提核销码',
  `invoice_status` TINYINT NOT NULL DEFAULT 0 COMMENT '开票状态（枚举：0-未开 1-已申请 2-已开具 3-已红冲）',
  `remark` VARCHAR(255) COMMENT '顾客备注，如"不要塑料袋"',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_order_no` (`order_no`),
  KEY `idx_order_member` (`member_id`, `create_time`),
  KEY `idx_order_store_status` (`store_id`, `status`, `create_time`),
  KEY `idx_order_timeout` (`status`, `expire_pay_time`),
  KEY `idx_order_channel_date` (`channel`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单主表';

-- [OMS 备货交付与售后] t_order_item | 订单明细行
--   存储：D5 ｜ 数据结构：DS-04 ｜ 数据项：DI-05 DI-08 DI-11 ｜ 业务规则：BR-01 BR-02 BR-04 BR-12 BR-19 ｜ 系统用例：UC-OMS-001 UC-OMS-005
CREATE TABLE `t_order_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `line_no` INT NOT NULL DEFAULT 1 COMMENT '行号',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `batch_id` BIGINT COMMENT '出库批次（散称锁批次后回填）',
  `product_name_snap` VARCHAR(200) NOT NULL COMMENT '成交时商品名快照',
  `sku_code_snap` VARCHAR(50) NOT NULL COMMENT '成交时SKU编码快照',
  `spec_json_snap` JSON COMMENT '成交时规格快照',
  `weigh_type` TINYINT NOT NULL DEFAULT 1 COMMENT '计量方式快照（枚举：1-散称按重 2-计件）',
  `qty` DECIMAL(10,3) NOT NULL COMMENT '数量：散称为kg，计件为件数',
  `est_net_weight` DECIMAL(10,3) COMMENT '预估净重（下单时）',
  `net_weight` DECIMAL(10,3) COMMENT '实际净重（拣货复秤，BR-02/BR-19）',
  `tare_weight` DECIMAL(10,3) COMMENT '皮重',
  `unit_price` DECIMAL(10,2) NOT NULL COMMENT '成交单价（散称为元/500g）',
  `origin_price` DECIMAL(10,2) COMMENT '原价，用于展示优惠力度',
  `discount_type` TINYINT COMMENT '优惠类型（DI-11）（枚举：0-无 1-会员价 2-活动价 3-券 4-满减 5-临期折价）',
  `discount_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '行优惠',
  `pay_amount` DECIMAL(10,2) NOT NULL COMMENT '行成交金额（DI-08）',
  `cost_amount` DECIMAL(10,2) COMMENT '行成本，毛利分析用',
  `return_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '已退数量',
  `return_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '已退金额',
  `sub_status` TINYINT NOT NULL DEFAULT 0 COMMENT '行状态（枚举：0-正常 1-缺货替换 2-已退 3-部分退 4-赔付）',
  `replace_sku_id` BIGINT COMMENT '等价替换后的SKU（BR-11 授权替换）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_line` (`order_id`, `line_no`),
  KEY `idx_oi_sku` (`sku_id`),
  KEY `idx_oi_batch` (`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细行';

-- [OMS 备货交付与售后] t_order_discount | 优惠与计价快照
--   存储：D4 D5 ｜ 数据项：DI-08 DI-11 ｜ 业务规则：BR-04 BR-06 ｜ 系统用例：UC-STORE-002 UC-CRM-008
CREATE TABLE `t_order_discount` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `discount_seq` INT NOT NULL DEFAULT 1 COMMENT '优惠计算顺序号',
  `discount_type` TINYINT NOT NULL COMMENT '类型（DI-11）（枚举：1-会员价 2-活动价 3-券抵扣 4-满减 5-临期折价 6-积分抵扣）',
  `ref_no` VARCHAR(32) COMMENT '来源单号：券码/活动号/积分流水',
  `base_amount` DECIMAL(10,2) NOT NULL COMMENT '计算基数',
  `discount_amount` DECIMAL(10,2) NOT NULL COMMENT '本条优惠金额',
  `priority` TINYINT NOT NULL COMMENT '取用优先级',
  `stack_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否叠加（BR-06）',
  `rule_snapshot_json` JSON COMMENT '命中的规则原文快照，供争议复盘',
  `rejected_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '曾候选但被互斥规则排除',
  `reject_reason` VARCHAR(255) COMMENT '排除原因',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_discount_seq` (`order_id`, `discount_seq`),
  KEY `idx_discount_ref` (`ref_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠与计价快照';

-- [OMS 备货交付与售后] t_order_status_log | 订单状态流转日志
--   存储：D5 ｜ 数据项：DI-10 ｜ 业务规则：BR-16 BR-17 ｜ 系统用例：UC-OMS-001
CREATE TABLE `t_order_status_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` BIGINT NOT NULL COMMENT '订单ID（逻辑外键）',
  `order_no` VARCHAR(22) NOT NULL COMMENT '订单号冗余',
  `from_status` TINYINT COMMENT '原状态',
  `to_status` TINYINT NOT NULL COMMENT '新状态',
  `event` VARCHAR(40) NOT NULL COMMENT '触发事件，如 PAY_SUCCESS / TIMEOUT_CLOSE',
  `operator_type` TINYINT NOT NULL DEFAULT 1 COMMENT '触发方（枚举：1-顾客 2-员工 3-系统任务 4-平台回调 5-骑手回传）',
  `operator_id` BIGINT COMMENT '触发方ID',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_osl_order` (`order_id`, `create_time`),
  KEY `idx_osl_event` (`event`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单状态流转日志';

-- [OMS 备货交付与售后] t_pick_task | 拣货与复核任务
--   存储：D5 ｜ 数据项：DI-05 ｜ 业务规则：BR-11 BR-19 BR-29 ｜ 系统用例：UC-OMS-005
CREATE TABLE `t_pick_task` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_no` VARCHAR(32) NOT NULL COMMENT '拣货任务号',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `picker_emp_id` BIGINT COMMENT '拣货员',
  `checker_emp_id` BIGINT COMMENT '复核员',
  `wave_no` VARCHAR(32) COMMENT '波次号，多单合拣',
  `pick_route` VARCHAR(500) COMMENT '按陈列位生成的拣货路径',
  `shortage_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否缺货',
  `shortage_json` JSON COMMENT '缺货明细与替换方案',
  `reweigh_diff_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '称重补差金额（BR-19）',
  `need_customer_confirm` TINYINT NOT NULL DEFAULT 0 COMMENT '超阈值需顾客确认',
  `start_time` DATETIME COMMENT '开始拣货',
  `finish_time` DATETIME COMMENT '完成/复核通过',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待拣 1-拣货中 2-待顾客确认 3-已复核 4-缺货挂起）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pick_task_task_no` (`task_no`),
  KEY `idx_pick_store_status` (`store_id`, `status`, `create_time`),
  KEY `idx_pick_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拣货与复核任务';

-- [OMS 备货交付与售后] t_delivery_order | 配送与签收
--   存储：D5 ｜ 数据项：DI-10 ｜ 业务规则：BR-15 BR-20 BR-21 ｜ 系统用例：UC-OMS-007
CREATE TABLE `t_delivery_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `delivery_no` VARCHAR(32) NOT NULL COMMENT '配送单号',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `store_id` BIGINT NOT NULL COMMENT '发货门店',
  `platform_id` BIGINT COMMENT '运力平台，自营运力为空',
  `area_id` BIGINT COMMENT '配送区域',
  `delivery_type` TINYINT NOT NULL DEFAULT 1 COMMENT '运力类型（枚举：1-自营骑手 2-第三方平台 3-顾客自提）',
  `rider_name` VARCHAR(50) COMMENT '骑手姓名',
  `rider_phone` VARCHAR(20) COMMENT '骑手电话（脱敏）',
  `rider_emp_id` BIGINT COMMENT '自营骑手员工ID',
  `package_no` VARCHAR(50) COMMENT '包裹号（DF-20）',
  `distance_km` DECIMAL(5,2) COMMENT '实际配送距离',
  `promise_arrive_time` DATETIME COMMENT '承诺送达时间',
  `dispatch_time` DATETIME COMMENT '派车时间',
  `pickup_time` DATETIME COMMENT '骑手取货时间',
  `arrive_time` DATETIME COMMENT '送达时间',
  `sign_status` TINYINT NOT NULL DEFAULT 0 COMMENT '签收状态（枚举：0-未签收 1-已签收 2-拒收 3-超时未签）',
  `overtime_minutes` INT DEFAULT 0 COMMENT '超时分钟数（BR-21 赔付依据）',
  `delivery_fee` DECIMAL(10,2) DEFAULT 0.00 COMMENT '运力成本',
  `abnormal_reason` VARCHAR(255) COMMENT '异常原因：联系不上/地址错误/交通管控',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待派单 1-已派单 2-取货中 3-配送中 4-已送达 5-已完成 6-已取消）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_delivery_order_delivery_no` (`delivery_no`),
  KEY `idx_delivery_order` (`order_id`),
  KEY `idx_delivery_overtime` (`sign_status`, `promise_arrive_time`),
  KEY `idx_delivery_rider` (`rider_emp_id`, `dispatch_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配送与签收';

-- [OMS 备货交付与售后] t_after_sale_ticket | 售后工单
--   存储：D7 ｜ 数据结构：DS-07 ｜ 业务规则：BR-17 BR-21 BR-22 BR-23 BR-24 BR-25 ｜ 系统用例：UC-OMS-009 UC-OMS-010
CREATE TABLE `t_after_sale_ticket` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `ticket_no` VARCHAR(32) NOT NULL COMMENT '工单号',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `order_item_id` BIGINT COMMENT '订单行，整单售后为空',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `store_id` BIGINT NOT NULL COMMENT '受理门店',
  `batch_id` BIGINT COMMENT '责任批次（追溯定责）',
  `supplier_id` BIGINT COMMENT '责任供应商',
  `type` TINYINT NOT NULL COMMENT '工单类型（枚举：1-退货退款 2-仅退款 3-坏果赔付 4-缺重退差 5-补发 6-补偿券 7-投诉）',
  `source_channel` TINYINT NOT NULL DEFAULT 1 COMMENT '发起渠道（BR-23）（枚举：1-线上申请 2-到店当面 3-客服外呼 4-评价自动转）',
  `apply_reason` VARCHAR(255) NOT NULL COMMENT '顾客描述',
  `issue_ratio` DECIMAL(5,4) COMMENT '问题占比，如0.3000 表示三成坏果（BR-24）',
  `evidence_json` JSON COMMENT '凭证图片/复秤记录',
  `expect_amount` DECIMAL(10,2) COMMENT '顾客期望赔付额',
  `approved_amount` DECIMAL(10,2) COMMENT '审核核定金额',
  `final_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '实际赔付金额',
  `fast_track_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否走快赔免凭证（BR-25）',
  `member_credit_score` INT COMMENT '受理时会员信用分快照（快赔判据）',
  `deadline` DATETIME COMMENT '处理时限（签收后24h／线下当日）',
  `handler_emp_id` BIGINT COMMENT '处理人',
  `approval_id` BIGINT COMMENT '超额赔付审批',
  `visit_result` VARCHAR(255) COMMENT '回访结论',
  `responsibility` VARCHAR(30) COMMENT '定责结论（枚举：SUPPLIER 供应商 / STORE 门店 / LOGISTICS 物流 / CUSTOMER 顾客 / FORCE 不可抗力）',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待受理 1-处理中 2-待顾客确认 3-已完结 4-已驳回 5-已关闭）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_after_sale_ticket_ticket_no` (`ticket_no`),
  KEY `idx_ticket_order` (`order_id`),
  KEY `idx_ticket_batch` (`batch_id`),
  KEY `idx_ticket_deadline` (`status`, `deadline`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='售后工单';

-- [OMS 备货交付与售后] t_refund_record | 退款流水
--   存储：D8 ｜ 数据项：DI-08 DI-14 ｜ 业务规则：BR-17 BR-22 BR-26 BR-31 ｜ 系统用例：UC-OMS-009
CREATE TABLE `t_refund_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `refund_no` VARCHAR(32) NOT NULL COMMENT '退款单号',
  `ticket_id` BIGINT COMMENT '来源售后工单',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `pay_id` BIGINT NOT NULL COMMENT '原支付流水ID',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `refund_amount` DECIMAL(10,2) NOT NULL COMMENT '退款金额',
  `refund_channel` TINYINT NOT NULL COMMENT '退款渠道（枚举：1-原路退回 2-现金 3-余额 4-转补偿券）',
  `idempotent_key` VARCHAR(64) NOT NULL COMMENT '幂等键（订单+行+序号哈希）',
  `platform_refund_no` VARCHAR(64) COMMENT '平台退款流水号',
  `coupon_returned` TINYINT NOT NULL DEFAULT 0 COMMENT '是否退券（BR-22）',
  `points_deducted` INT DEFAULT 0 COMMENT '同步扣回积分（BR-31）',
  `refund_status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-已发起 1-退款成功 2-退款失败 3-已退回处理 4-部分退款）',
  `apply_time` DATETIME NOT NULL COMMENT '发起时间',
  `finish_time` DATETIME COMMENT '到账时间',
  `fail_reason` VARCHAR(255) COMMENT '失败原因',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_refund_record_refund_no` (`refund_no`),
  UNIQUE KEY `uk_refund_record_idempotent_key` (`idempotent_key`),
  KEY `idx_refund_order` (`order_id`),
  KEY `idx_refund_status` (`refund_status`, `apply_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退款流水';

-- [OMS 备货交付与售后] t_compensation | 赔付与补偿发放
--   存储：D7 ｜ 数据项：DI-08 ｜ 业务规则：BR-21 BR-24 BR-25 ｜ 系统用例：UC-OMS-010
CREATE TABLE `t_compensation` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `comp_no` VARCHAR(32) NOT NULL COMMENT '赔付单号',
  `ticket_id` BIGINT NOT NULL COMMENT '售后工单ID',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `comp_type` TINYINT NOT NULL COMMENT '补偿方式（枚举：1-现金/原路退 2-发放优惠券 3-补发商品 4-赠送积分）',
  `comp_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '现金补偿金额',
  `coupon_id` BIGINT COMMENT '发放的券模板',
  `member_coupon_id` BIGINT COMMENT '发放的会员券实例',
  `points` INT DEFAULT 0 COMMENT '补偿积分数',
  `reason_code` VARCHAR(30) COMMENT '原因码：TIMEOUT/BAD_FRUIT/SHORT_WEIGHT/DAMAGE',
  `standard_amount` DECIMAL(10,2) COMMENT '按 BR-21 标准算出的应赔额',
  `diff_from_standard` DECIMAL(10,2) COMMENT '与标准的偏离额（超标准须审批）',
  `approval_id` BIGINT COMMENT '超标审批',
  `operator_emp_id` BIGINT NOT NULL COMMENT '经办人',
  `occur_time` DATETIME NOT NULL COMMENT '发放时间',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待发放 1-已发放 2-发放失败 3-已撤回）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_compensation_comp_no` (`comp_no`),
  KEY `idx_comp_member` (`member_id`, `occur_time`),
  KEY `idx_comp_reason` (`reason_code`, `comp_amount`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='赔付与补偿发放';



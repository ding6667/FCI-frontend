-- ═══════════ SYS 员工管理（指导书口径：SYS）═══════════
-- [SYS 员工管理] t_employee | 员工与账号
--   存储：D2 ｜ 业务规则：BR-07 ｜ 系统用例：UC-SUP-09/10
CREATE TABLE `t_employee` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `emp_no` VARCHAR(20) NOT NULL COMMENT '员工编号',
  `emp_name` VARCHAR(50) NOT NULL COMMENT '姓名',
  `phone` VARCHAR(20) NOT NULL COMMENT '手机号',
  `store_id` BIGINT COMMENT '所属门店ID',
  `login_name` VARCHAR(50) NOT NULL COMMENT '登录名',
  `pwd_hash` VARCHAR(128) NOT NULL COMMENT '口令散列（bcrypt，不存明文）',
  `job_title` VARCHAR(50) COMMENT '岗位：店长/值班经理/收银员/仓管/采购',
  `approval_limit` DECIMAL(10,2) DEFAULT 0.00 COMMENT '可自批额度（BR-07 额度制）',
  `health_cert_no` VARCHAR(50) COMMENT '健康证编号（食安从业要求）',
  `health_cert_expire` DATE COMMENT '健康证到期日',
  `entry_date` DATE COMMENT '入职日期',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-离职 1-在职 2-冻结）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_emp_no` (`emp_no`),
  UNIQUE KEY `uk_employee_phone` (`phone`),
  UNIQUE KEY `uk_employee_login_name` (`login_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工与账号';

-- [SYS 员工管理] t_role | 角色
--   系统用例：UC-SUP-09
CREATE TABLE `t_role` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_code` VARCHAR(50) NOT NULL COMMENT '角色编码',
  `role_name` VARCHAR(50) NOT NULL COMMENT '角色名称',
  `data_scope` VARCHAR(20) NOT NULL DEFAULT 'STORE' COMMENT '数据范围（枚举：ALL-总部 REGION-区域 STORE-本店 SELF-本人）',
  `is_builtin` TINYINT NOT NULL DEFAULT 0 COMMENT '是否内置角色（不可删）',
  `remark` VARCHAR(255) COMMENT '备注',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色';

-- [SYS 员工管理] t_permission | 权限点
--   系统用例：UC-SUP-09
CREATE TABLE `t_permission` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `perm_code` VARCHAR(80) NOT NULL COMMENT '权限编码，如 art:price:change',
  `perm_name` VARCHAR(50) NOT NULL COMMENT '权限名称',
  `perm_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型（枚举：1-菜单 2-按钮 3-接口）',
  `parent_id` BIGINT DEFAULT 0 COMMENT '父权限ID（自关联，0为根）',
  `api_path` VARCHAR(255) COMMENT '受控接口路径',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_permission_perm_code` (`perm_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限点';

-- [SYS 员工管理] t_employee_role | 员工-角色关联（M:N 中间表）
--   系统用例：UC-SUP-09
CREATE TABLE `t_employee_role` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `employee_id` BIGINT NOT NULL COMMENT '员工ID',
  `role_id` BIGINT NOT NULL COMMENT '角色ID',
  `grant_by` BIGINT COMMENT '授权人员工ID',
  `grant_time` DATETIME NOT NULL COMMENT '授权时间',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_role` (`employee_id`, `role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工-角色关联（M:N 中间表）';

-- [SYS 员工管理] t_role_permission | 角色-权限关联（M:N 中间表）
--   系统用例：UC-SUP-09
CREATE TABLE `t_role_permission` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_id` BIGINT NOT NULL COMMENT '角色ID',
  `perm_id` BIGINT NOT NULL COMMENT '权限ID',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_perm` (`role_id`, `perm_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色-权限关联（M:N 中间表）';

-- [SYS 员工管理] t_approval_record | 敏感操作审批留痕
--   业务规则：BR-07 BR-14 ｜ 系统用例：UC-ART-011 UC-STK-012 UC-PUR-008
CREATE TABLE `t_approval_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `approval_no` VARCHAR(32) NOT NULL COMMENT '审批单号',
  `biz_type` VARCHAR(30) NOT NULL COMMENT '业务类型（枚举：PRICE-改价 WASTE-报损 REFUND-退款 RETURN-退货 WEIGHT-手工改重 TRANSFER-调拨 PURCHASE-采购 EXPIRY-临期折价 INVOICE-开票）',
  `biz_id` BIGINT NOT NULL COMMENT '被审批业务主键',
  `biz_no` VARCHAR(32) COMMENT '被审批业务单据号（冗余便于检索）',
  `apply_emp_id` BIGINT NOT NULL COMMENT '申请人员工ID',
  `apply_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '申请涉及金额',
  `need_level` TINYINT NOT NULL DEFAULT 1 COMMENT '所需审批层级',
  `approver_emp_id` BIGINT COMMENT '审批人员工ID',
  `approve_result` TINYINT NOT NULL DEFAULT 0 COMMENT '审批结果（枚举：0-待审 1-通过 2-驳回 3-撤回）',
  `approve_time` DATETIME COMMENT '审批时间',
  `approve_remark` VARCHAR(255) COMMENT '审批意见（驳回必填）',
  `snapshot_json` JSON COMMENT '申请时业务快照，防止事后被改',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_approval_record_approval_no` (`approval_no`),
  KEY `idx_approval_biz` (`biz_type`, `biz_id`),
  KEY `idx_approval_approver` (`approver_emp_id`, `approve_result`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='敏感操作审批留痕';

-- [SYS 员工管理] t_operation_log | 操作审计日志
--   系统用例：UC-SUP-10
CREATE TABLE `t_operation_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `operator_emp_id` BIGINT COMMENT '操作人（顾客侧动作为空）',
  `operator_type` TINYINT NOT NULL DEFAULT 1 COMMENT '操作人类型（枚举：1-员工 2-顾客 3-系统任务 4-第三方平台回调）',
  `module` VARCHAR(30) NOT NULL COMMENT '模块：ART/PUR/STK/STORE/OMP/OMS/CRM/FIN',
  `action` VARCHAR(50) NOT NULL COMMENT '动作，如 PRICE_CHANGE',
  `target_type` VARCHAR(30) COMMENT '对象类型',
  `target_id` BIGINT COMMENT '对象主键',
  `before_json` JSON COMMENT '变更前内容',
  `after_json` JSON COMMENT '变更后内容',
  `client_ip` VARCHAR(50) COMMENT '来源IP',
  `create_time` DATETIME NOT NULL COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_oplog_module_time` (`module`, `create_time`),
  KEY `idx_oplog_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作审计日志';



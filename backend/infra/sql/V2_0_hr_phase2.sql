-- 二期人事 P0 增量脚本（hr-phase2-design.md §2 / §3 / §5）。
-- 用途：存量 fci_employee 库执行一次，补 t_employee 扩列、7 张 HR 新表、8 个 hr:* 权限点与班次/健康证种子。
-- 新库（docker 首次初始化）直接执行 fci_employee.sql 即可获得同样的最终结构，无需再跑本脚本。
-- 约束：只扩列与新增，不修改/删除现有列；本脚本的 ALTER 不可重复执行（存量库只跑一次）。
USE `fci_employee`;
SET NAMES utf8mb4;

-- ============================== §2.1 t_employee 扩列 ==============================
ALTER TABLE `t_employee`
  ADD COLUMN `id_card` VARCHAR(30) NULL COMMENT '身份证号（脱敏展示）' AFTER `health_cert_expire`,
  ADD COLUMN `gender` TINYINT NULL COMMENT '性别（枚举：1-男 2-女）' AFTER `id_card`,
  ADD COLUMN `birth_date` DATE NULL COMMENT '出生日期' AFTER `gender`,
  ADD COLUMN `emergency_contact` VARCHAR(50) NULL COMMENT '紧急联系人' AFTER `birth_date`,
  ADD COLUMN `emergency_phone` VARCHAR(20) NULL COMMENT '紧急联系电话' AFTER `emergency_contact`,
  ADD COLUMN `address` VARCHAR(255) NULL COMMENT '住址' AFTER `emergency_phone`,
  ADD COLUMN `employment_type` TINYINT NOT NULL DEFAULT 1 COMMENT '用工类型（枚举：1-全职 2-兼职 3-小时工）' AFTER `address`,
  ADD COLUMN `probation_end` DATE NULL COMMENT '试用期结束日' AFTER `employment_type`,
  ADD COLUMN `contract_start` DATE NULL COMMENT '合同起始日' AFTER `probation_end`,
  ADD COLUMN `contract_end` DATE NULL COMMENT '合同到期日' AFTER `contract_start`,
  ADD COLUMN `leave_date` DATE NULL COMMENT '离职日期' AFTER `contract_end`,
  ADD COLUMN `leave_reason` VARCHAR(255) NULL COMMENT '离职原因' AFTER `leave_date`,
  ADD COLUMN `supervisor_id` BIGINT NULL COMMENT '直属上级员工ID（逻辑外键）' AFTER `leave_reason`,
  ADD COLUMN `rehire_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否可复职（枚举：0-否 1-是）' AFTER `supervisor_id`;

-- ============================== §2.2 7 张 HR 新表 ==============================
CREATE TABLE IF NOT EXISTS `t_shift` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `store_id` BIGINT NOT NULL COMMENT '门店',
  `shift_code` VARCHAR(20) NOT NULL COMMENT '班次编码',
  `shift_name` VARCHAR(50) NOT NULL,
  `start_time` TIME NOT NULL,
  `end_time` TIME NOT NULL,
  `break_minutes` INT NOT NULL DEFAULT 0,
  `cross_day` TINYINT NOT NULL DEFAULT 0 COMMENT '是否跨天',
  `status` TINYINT NOT NULL DEFAULT 1,
  `remark` VARCHAR(255) NULL,
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL,
  `is_deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_shift_store_code` (`store_id`,`shift_code`),
  KEY `idx_shift_store` (`store_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='班次定义';

CREATE TABLE IF NOT EXISTS `t_work_schedule` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `store_id` BIGINT NOT NULL,
  `employee_id` BIGINT NOT NULL,
  `work_date` DATE NOT NULL,
  `shift_id` BIGINT NOT NULL,
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '0草稿 1发布 2锁定',
  `published_by` BIGINT NULL,
  `published_time` DATETIME NULL,
  `remark` VARCHAR(255) NULL,
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL,
  `is_deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_schedule_emp_date` (`employee_id`,`work_date`),
  KEY `idx_schedule_store_date` (`store_id`,`work_date`),
  KEY `idx_schedule_shift` (`shift_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='排班（一人一天最多一班）';

CREATE TABLE IF NOT EXISTS `t_attendance` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `employee_id` BIGINT NOT NULL,
  `store_id` BIGINT NOT NULL,
  `work_date` DATE NOT NULL,
  `should_minutes` INT NOT NULL DEFAULT 0 COMMENT '应出勤分钟',
  `actual_minutes` INT NOT NULL DEFAULT 0 COMMENT '实出勤分钟',
  `late_minutes` INT NOT NULL DEFAULT 0,
  `early_minutes` INT NOT NULL DEFAULT 0,
  `absent_flag` TINYINT NOT NULL DEFAULT 0,
  `overtime_minutes` INT NOT NULL DEFAULT 0,
  `locked_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '用于算薪后锁定',
  `source` TINYINT NOT NULL DEFAULT 1 COMMENT '1导入 2手工 3补卡',
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL,
  `is_deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_attendance_emp_date` (`employee_id`,`work_date`),
  KEY `idx_attendance_store_date` (`store_id`,`work_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤日汇总';

CREATE TABLE IF NOT EXISTS `t_attendance_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `employee_id` BIGINT NOT NULL,
  `punch_time` DATETIME NOT NULL,
  `device_id` VARCHAR(50) NULL,
  `source` TINYINT NOT NULL DEFAULT 1 COMMENT '1打卡机 2手工补卡',
  `create_time` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_punch_emp_time` (`employee_id`,`punch_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='打卡明细（外部导入）';

CREATE TABLE IF NOT EXISTS `t_leave_request` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `employee_id` BIGINT NOT NULL,
  `leave_type` VARCHAR(20) NOT NULL COMMENT 'ANNUAL/SICK/PERSONAL/MARRIAGE/FUNERAL/MATERNITY/COMPENSATORY',
  `start_time` DATETIME NOT NULL,
  `end_time` DATETIME NOT NULL,
  `duration_hours` DECIMAL(8,2) NOT NULL,
  `reason` VARCHAR(255) NULL,
  `attachment` VARCHAR(255) NULL,
  `approval_no` VARCHAR(32) NULL,
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '0待审 1通过 2驳回 3撤销',
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL,
  `is_deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_leave_emp_status` (`employee_id`,`status`),
  KEY `idx_leave_approval` (`approval_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='请假单';

CREATE TABLE IF NOT EXISTS `t_leave_balance` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `employee_id` BIGINT NOT NULL,
  `leave_type` VARCHAR(20) NOT NULL,
  `year` INT NOT NULL,
  `total_hours` DECIMAL(8,2) NOT NULL DEFAULT 0,
  `used_hours` DECIMAL(8,2) NOT NULL DEFAULT 0,
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL,
  `is_deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_balance_emp_type_year` (`employee_id`,`leave_type`,`year`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='假期余额';

CREATE TABLE IF NOT EXISTS `t_employee_certificate` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `employee_id` BIGINT NOT NULL,
  `cert_type` VARCHAR(30) NOT NULL COMMENT 'HEALTH/ONBOARD/TRAINING/OTHER',
  `cert_no` VARCHAR(50) NULL,
  `issuer` VARCHAR(100) NULL,
  `valid_from` DATE NULL,
  `valid_to` DATE NULL,
  `attachment` VARCHAR(255) NULL,
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL,
  `is_deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_cert_emp` (`employee_id`),
  KEY `idx_cert_valid_to` (`valid_to`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工证照台账';

-- ============================== §3 权限点（8 个，perm_type=3） ==============================
INSERT IGNORE INTO `t_permission` (`perm_code`, `perm_name`, `perm_type`, `parent_id`, `api_path`, `sort_order`,
                                   `create_time`, `update_time`, `is_deleted`)
VALUES ('hr:shift', '班次管理', 3, 0, '/shifts', 20, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       ('hr:schedule', '排班管理', 3, 0, '/schedules', 21, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       ('hr:attendance', '考勤管理', 3, 0, '/attendance', 22, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       ('hr:leave', '请假管理', 3, 0, '/leaves', 23, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       ('hr:cert', '证照管理', 3, 0, '/certificates', 24, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       ('hr:transfer', '换班管理', 3, 0, NULL, 25, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       ('hr:offboard', '离职交接', 3, 0, NULL, 26, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       ('hr:report', '人事报表', 3, 0, NULL, 27, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0);

-- 角色授权：ADMIN/STORE_MANAGER 全部 8 个；DUTY_MANAGER 仅 schedule/attendance/leave。
INSERT IGNORE INTO `t_role_permission` (`role_id`, `perm_id`, `create_time`, `update_time`, `is_deleted`)
SELECT r.`id`, p.`id`, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0
FROM `t_role` r
       JOIN `t_permission` p
WHERE r.`role_code` IN ('ADMIN', 'STORE_MANAGER')
  AND p.`perm_code` IN ('hr:shift', 'hr:schedule', 'hr:attendance', 'hr:leave',
                        'hr:cert', 'hr:transfer', 'hr:offboard', 'hr:report');

INSERT IGNORE INTO `t_role_permission` (`role_id`, `perm_id`, `create_time`, `update_time`, `is_deleted`)
SELECT r.`id`, p.`id`, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0
FROM `t_role` r
       JOIN `t_permission` p
WHERE r.`role_code` = 'DUTY_MANAGER'
  AND p.`perm_code` IN ('hr:schedule', 'hr:attendance', 'hr:leave');

-- ============================== 班次种子（3 店 × 早/中/晚） ==============================
INSERT IGNORE INTO `t_shift` (`store_id`, `shift_code`, `shift_name`, `start_time`, `end_time`, `break_minutes`,
                              `cross_day`, `status`, `remark`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, 'EARLY', '早班', '08:00:00', '16:00:00', 60, 0, 1, NULL, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (1, 'MID', '中班', '12:00:00', '20:00:00', 60, 0, 1, NULL, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (1, 'LATE', '晚班', '16:00:00', '00:00:00', 60, 1, 1, NULL, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (2, 'EARLY', '早班', '08:00:00', '16:00:00', 60, 0, 1, NULL, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (2, 'MID', '中班', '12:00:00', '20:00:00', 60, 0, 1, NULL, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (2, 'LATE', '晚班', '16:00:00', '00:00:00', 60, 1, 1, NULL, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (3, 'EARLY', '早班', '08:00:00', '16:00:00', 60, 0, 1, NULL, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (3, 'MID', '中班', '12:00:00', '20:00:00', 60, 0, 1, NULL, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (3, 'LATE', '晚班', '16:00:00', '00:00:00', 60, 1, 1, NULL, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0);

-- ============================== 健康证种子（5 名种子员工，兼作排班回退值） ==============================
UPDATE `t_employee`
SET `health_cert_no`     = CONCAT('HC-', `emp_no`),
    `health_cert_expire` = '2028-12-31'
WHERE `emp_no` IN ('1001', '1002', '1003', '1004', '1005')
  AND `health_cert_expire` IS NULL;

INSERT INTO `t_employee_certificate` (`employee_id`, `cert_type`, `cert_no`, `issuer`, `valid_from`, `valid_to`,
                                     `attachment`, `create_time`, `update_time`, `is_deleted`)
SELECT e.`id`, 'HEALTH', CONCAT('HC-', e.`emp_no`), '成都市市场监督管理局', '2026-01-01', '2028-12-31',
       NULL, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0
FROM `t_employee` e
WHERE e.`emp_no` IN ('1001', '1002', '1003', '1004', '1005')
  AND NOT EXISTS (SELECT 1
                  FROM `t_employee_certificate` c
                  WHERE c.`employee_id` = e.`id`
                    AND c.`cert_type` = 'HEALTH'
                    AND c.`is_deleted` = 0);
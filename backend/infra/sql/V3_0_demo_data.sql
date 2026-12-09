-- 拟真演示数据 + 权限树分组修复（存量库执行一次，可重复执行）。
-- 背景：t_permission 的 parent_id 原为全 0，/permissions/tree 会把 27 个权限点全部当成根节点，
--       前端按「业务域分组 → 权限点」渲染时出现「每组都显示全选、权限点总数 0」。
-- 本脚本补 6 个业务域分组节点，并把权限点挂到对应分组下，同时补充员工/审批/日志/人事数据。
-- 门店档案（t_store）唯一权威源为 fci-store 库（docs/sql/05_STORE_门店运营与收银.sql），本脚本不再读写该表。
-- 幂等：所有写入均使用 INSERT IGNORE 或固定 ID，重复执行不产生重复行。
USE `fci_employee`;
SET NAMES utf8mb4;

-- ============================== 1. 权限树分组 ==============================
-- 分组节点 perm_type=1（菜单/分组），不参与角色授权；子权限点 perm_type=3（接口）。
INSERT IGNORE INTO `t_permission` (`id`, `perm_code`, `perm_name`, `perm_type`, `parent_id`, `api_path`, `sort_order`,
                                   `create_time`, `update_time`, `is_deleted`)
VALUES (100, 'grp:employee', '员工档案', 1, 0, NULL, 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (200, 'grp:role', '角色与权限', 1, 0, NULL, 2, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (300, 'grp:approval', '审批中心', 1, 0, NULL, 3, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (400, 'grp:audit', '审计日志', 1, 0, NULL, 4, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (500, 'grp:biz', '业务域（其他域签发）', 1, 0, NULL, 5, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (600, 'grp:hr', '人事管理', 1, 0, NULL, 6, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0);

UPDATE `t_permission`
SET `parent_id` = CASE
                      WHEN `perm_code` LIKE 'employee:%' THEN 100
                      WHEN `perm_code` LIKE 'role:%' OR `perm_code` = 'perm:list' THEN 200
                      WHEN `perm_code` LIKE 'approval:%' THEN 300
                      WHEN `perm_code` = 'audit:read' THEN 400
                      WHEN `perm_code` IN ('art:price:change', 'stk:waste:record') THEN 500
                      WHEN `perm_code` LIKE 'hr:%' THEN 600
                      ELSE `parent_id`
    END
WHERE `perm_type` = 3
  AND `is_deleted` = 0;

-- ============================== 2. 补充角色 ==============================
INSERT IGNORE INTO `t_role` (`id`, `role_code`, `role_name`, `data_scope`, `is_builtin`, `remark`, `status`,
                             `create_time`, `update_time`, `is_deleted`)
VALUES (6, 'HR_SPECIALIST', '人事专员', 'STORE', 0, '排班考勤、请假与证照维护，不含审批裁决', 1,
        '2026-11-01 00:00:00', '2026-11-01 00:00:00', 0),
       (7, 'REGION_SUPERVISOR', '区域督导', 'REGION', 0, '跨店巡检与二次审批，可查审计日志', 1,
        '2026-11-01 00:00:00', '2026-11-01 00:00:00', 0);

INSERT IGNORE INTO `t_role_permission` (`role_id`, `perm_id`, `create_time`, `update_time`, `is_deleted`)
SELECT 6, p.`id`, '2026-11-01 00:00:00', '2026-11-01 00:00:00', 0
FROM `t_permission` p
WHERE p.`perm_code` IN ('employee:list', 'employee:add', 'employee:edit', 'employee:reset', 'perm:list',
                        'hr:shift', 'hr:schedule', 'hr:attendance', 'hr:leave', 'hr:cert',
                        'hr:transfer', 'hr:offboard', 'hr:report');

INSERT IGNORE INTO `t_role_permission` (`role_id`, `perm_id`, `create_time`, `update_time`, `is_deleted`)
SELECT 7, p.`id`, '2026-11-01 00:00:00', '2026-11-01 00:00:00', 0
FROM `t_permission` p
WHERE p.`perm_code` IN ('employee:list', 'role:list', 'perm:list', 'approval:list', 'approval:decide',
                        'audit:read', 'hr:report');

-- 值班经理需要查看本店员工来完成排班/考勤，补 employee:list（只读，不含增删改）
INSERT IGNORE INTO `t_role_permission` (`role_id`, `perm_id`, `create_time`, `update_time`, `is_deleted`)
SELECT 3, p.`id`, '2026-11-01 00:00:00', '2026-11-01 00:00:00', 0
FROM `t_permission` p
WHERE p.`perm_code` = 'employee:list';

-- ============================== 3. 员工（13 名补充，覆盖 3 店 / 多岗位 / 多状态）==============================
-- 口令统一 123456，pwd_hash 与既有种子一致。
INSERT IGNORE INTO `t_employee` (`emp_no`, `emp_name`, `phone`, `store_id`, `login_name`, `pwd_hash`, `job_title`,
                                 `approval_limit`, `health_cert_no`, `health_cert_expire`, `entry_date`, `status`,
                                 `employment_type`, `supervisor_id`, `create_time`, `update_time`, `is_deleted`)
VALUES ('1006', '周敏', '13800000006', 2, 'zhoumin',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '店长', 8000.00,
        'HC-1006', '2028-06-30', '2024-05-18', 1, 1, 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00', 0),
       ('1007', '吴强', '13800000007', 3, 'wuqiang',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '店长', 8000.00,
        'HC-1007', '2028-06-30', '2024-09-01', 1, 1, 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00', 0),
       ('1008', '孙悦', '13800000008', 1, 'sunyue',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '值班经理', 3000.00,
        'HC-1008', '2027-12-31', '2025-03-10', 1, 1, 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00', 0),
       ('1009', '郑浩', '13800000009', 2, 'zhenghao',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '值班经理', 3000.00,
        'HC-1009', '2027-12-31', '2025-02-01', 1, 1, 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00', 0),
       ('1010', '冯雪', '13800000010', 3, 'fengxue',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '收银员', 0.00,
        'HC-1010', '2026-11-30', '2025-08-15', 1, 2, 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00', 0),
       ('1011', '何静', '13800000011', 1, 'hejing',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '收银员', 0.00,
        'HC-1011', '2027-05-31', '2025-06-20', 1, 1, 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00', 0),
       ('1012', '高远', '13800000012', 2, 'gaoyuan',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '仓管', 500.00,
        'HC-1012', '2027-10-31', '2024-12-01', 1, 1, 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00', 0),
       ('1013', '林涛', '13800000013', 3, 'lintao',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '仓管', 500.00,
        'HC-1013', '2027-09-30', '2025-01-05', 1, 1, 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00', 0),
       ('1014', '黄丽', '13800000014', 1, 'huangli',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '果切加工', 0.00,
        'HC-1014', '2027-07-31', '2025-10-08', 1, 2, 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00', 0),
       ('1015', '罗丹', '13800000015', 3, 'luodan',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '收银员', 0.00,
        'HC-1015', '2026-11-15', '2025-04-12', 2, 1, 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00', 0),
       ('1016', '马超', '13800000016', 1, 'machao',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '理货员', 0.00,
        'HC-1016', '2026-08-31', '2023-06-01', 0, 1, 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00', 0),
       ('1017', '陈静', '13800000017', NULL, 'chenjing',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '人事专员', 2000.00,
        'HC-1017', '2028-03-31', '2024-02-19', 1, 2, 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00', 0),
       ('1018', '邓宇', '13800000018', 2, 'dengyu',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '夜班理货', 0.00,
        'HC-1018', '2027-11-30', '2026-03-02', 1, 3, 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00', 0);

UPDATE `t_employee` SET `leave_date` = '2026-10-31', `leave_reason` = '个人职业规划', `rehire_flag` = 1
WHERE `emp_no` = '1016';

-- ============================== 4. 员工-角色绑定 ==============================
INSERT IGNORE INTO `t_employee_role` (`employee_id`, `role_id`, `grant_by`, `grant_time`, `create_time`, `update_time`,
                                      `is_deleted`)
SELECT e.`id`, r.`id`, 5, '2026-11-01 09:30:00', '2026-11-01 09:30:00', '2026-11-01 09:30:00', 0
FROM `t_employee` e
         JOIN `t_role` r
WHERE (e.`emp_no`, r.`role_code`) IN (('1006', 'STORE_MANAGER'), ('1007', 'STORE_MANAGER'),
                                      ('1008', 'DUTY_MANAGER'), ('1009', 'DUTY_MANAGER'),
                                      ('1010', 'CASHIER'), ('1011', 'CASHIER'),
                                      ('1012', 'WAREHOUSE'), ('1013', 'WAREHOUSE'),
                                      ('1014', 'CASHIER'), ('1015', 'CASHIER'),
                                      ('1016', 'CASHIER'), ('1017', 'HR_SPECIALIST'),
                                      ('1018', 'WAREHOUSE'), ('1007', 'REGION_SUPERVISOR'));

-- ============================== 5. 审批单（18 条，覆盖 9 种业务类型与 3 种状态）==============================
INSERT IGNORE INTO `t_approval_record` (`approval_no`, `biz_type`, `biz_id`, `biz_no`, `apply_emp_id`,
                                        `apply_amount`, `need_level`, `approver_emp_id`, `approve_result`,
                                        `approve_time`, `approve_remark`, `snapshot_json`, `create_time`,
                                        `update_time`, `is_deleted`)
SELECT v.approval_no, v.biz_type, v.biz_id, v.biz_no, e.id, v.amount, v.need_level, a.id, v.result,
       v.approve_time, v.remark, v.snapshot, v.created, v.created, 0
FROM (SELECT 'AP20261120000101' AS approval_no, 'PRICE' AS biz_type, 90001 AS biz_id, 'BATCH-20261120-01' AS biz_no,
             '1008' AS apply_no, '1001' AS approver_no, 320.00 AS amount, 2 AS need_level, 0 AS result,
             '2026-11-20 09:12:00' AS created, NULL AS approve_time, NULL AS remark,
             '{"batchNo":"BATCH-20261120-01","goodsName":"红颜草莓 500g","oldPrice":39.9,"newPrice":19.9,"reason":"临期 2 天，申请折价"}' AS snapshot
      UNION ALL
      SELECT 'AP20261120000102', 'WASTE', 90002, 'WO-20261120-03', '1010', '1001', 180.00, 2, 1,
             '2026-11-20 09:20:00', '2026-11-20 10:05:00', '现场清点无误，同意报损',
             '{"workOrderNo":"WO-20261120-03","goodsName":"泰国龙眼 450g","qty":12,"amount":180,"reason":"果皮霉变"}'
      UNION ALL
      SELECT 'AP20261121000101', 'REFUND', 90003, 'ORD-20261121-118', '1002', '1003', 268.50, 2, 1,
             '2026-11-21 14:02:00', '2026-11-21 14:20:00', '已核对小票与商品',
             '{"orderNo":"ORD-20261121-118","memberName":"张女士","amount":268.5,"reason":"口感不符，整单退货"}'
      UNION ALL
      SELECT 'AP20261121000102', 'RETURN', 90004, 'ORD-20261121-120', '1011', '1003', 89.90, 2, 2,
             '2026-11-21 16:40:00', '2026-11-21 17:05:00', '商品已拆封，不符合退货条件',
             '{"orderNo":"ORD-20261121-120","memberName":"李先生","amount":89.9,"reason":"重复购买"}'
      UNION ALL
      SELECT 'AP20261122000101', 'WEIGHT', 90005, 'ORD-20261122-233', '1010', '1001', 45.60, 2, 0,
             '2026-11-22 10:30:00', NULL, NULL,
             '{"orderNo":"ORD-20261122-233","oldWeight":1.02,"newWeight":1.25,"diffAmount":45.6,"reason":"称重标签打印异常"}'
      UNION ALL
      SELECT 'AP20261122000102', 'TRANSFER', 90006, 'TR-20261122-07', '1012', '1001', 1200.00, 2, 1,
             '2026-11-22 11:15:00', '2026-11-22 11:40:00', '调出店与调入店均确认库存',
             '{"transferNo":"TR-20261122-07","fromStore":"玉林路店","toStore":"望江路店","amount":1200,"skus":6}'
      UNION ALL
      SELECT 'AP20261123000101', 'PURCHASE', 90007, 'PO-20261123-02', '1012', '1005', 8600.00, 2, 0,
             '2026-11-23 08:45:00', NULL, NULL,
             '{"purchaseNo":"PO-20261123-02","supplier":"成都鲜果供应链","amount":8600,"items":14}'
      UNION ALL
      SELECT 'AP20261123000102', 'EXPIRY', 90008, 'BATCH-20261123-15', '1008', '1001', 66.00, 2, 1,
             '2026-11-23 15:10:00', '2026-11-23 15:25:00', '同意按七折清货',
             '{"batchNo":"BATCH-20261123-15","goodsName":"海南香蕉 1kg","oldPrice":12.9,"newPrice":8.9,"reason":"明日到期"}'
      UNION ALL
      SELECT 'AP20261124000101', 'INVOICE', 90009, 'ORD-20261124-019', '1011', '1005', 1560.00, 2, 1,
             '2026-11-24 09:30:00', '2026-11-24 10:00:00', '抬头与税号已核验',
             '{"orderNo":"ORD-20261124-019","invoiceTitle":"成都锦城餐饮管理有限公司","taxNo":"91510100MA6C***","amount":1560}'
      UNION ALL
      SELECT 'AP20261124000102', 'PRICE', 90010, 'BATCH-20261124-08', '1010', '1002', 120.00, 2, 2,
             '2026-11-24 16:22:00', '2026-11-24 16:50:00', '折价幅度超过 50%，请重新申请',
             '{"batchNo":"BATCH-20261124-08","goodsName":"智利车厘子 JJ 500g","oldPrice":79.9,"newPrice":29.9,"reason":"临期清仓"}'
      UNION ALL
      SELECT 'AP20261125000101', 'WASTE', 90011, 'WO-20261125-01', '1013', '1002', 240.00, 2, 0,
             '2026-11-25 08:18:00', NULL, NULL,
             '{"workOrderNo":"WO-20261125-01","goodsName":"山东红富士 2.5kg","qty":8,"amount":240,"reason":"运输挤压破损"}'
      UNION ALL
      SELECT 'AP20261125000102', 'REFUND', 90012, 'ORD-20261125-076', '1002', '1003', 58.00, 2, 1,
             '2026-11-25 19:05:00', '2026-11-25 19:18:00', '商品未出店，原路退回',
             '{"orderNo":"ORD-20261125-076","memberName":"王女士","amount":58,"reason":"扫码重复支付"}'
      UNION ALL
      SELECT 'AP20261126000101', 'PRICE', 90013, 'BATCH-20261126-21', '1008', '1001', 480.00, 2, 0,
             '2026-11-26 09:40:00', NULL, NULL,
             '{"batchNo":"BATCH-20261126-21","goodsName":"阳光玫瑰葡萄 1kg","oldPrice":59.9,"newPrice":39.9,"reason":"临近保质期"}'
      UNION ALL
      SELECT 'AP20261126000102', 'RETURN', 90014, 'ORD-20261126-088', '1011', '1001', 129.00, 2, 0,
             '2026-11-26 13:12:00', NULL, NULL,
             '{"orderNo":"ORD-20261126-088","memberName":"赵先生","amount":129,"reason":"礼盒外观破损"}'
      UNION ALL
      SELECT 'AP20261126000103', 'TRANSFER', 90015, 'TR-20261126-09', '1012', '1005', 2200.00, 2, 0,
             '2026-11-26 17:30:00', NULL, NULL,
             '{"transferNo":"TR-20261126-09","fromStore":"玉林路店","toStore":"春熙路店","amount":2200,"skus":11}'
      UNION ALL
      SELECT 'AP20261127000101', 'WASTE', 90016, 'WO-20261127-02', '1010', '1001', 75.00, 2, 0,
             '2026-11-27 08:26:00', NULL, NULL,
             '{"workOrderNo":"WO-20261127-02","goodsName":"蓝莓 125g×4","qty":3,"amount":75,"reason":"发霉"}'
      UNION ALL
      SELECT 'AP20261127000102', 'REFUND', 90017, 'ORD-20261127-012', '1011', '1003', 36.80, 2, 0,
             '2026-11-27 09:02:00', NULL, NULL,
             '{"orderNo":"ORD-20261127-012","memberName":"陈女士","amount":36.8,"reason":"少发一件"}'
      UNION ALL
      SELECT 'AP20261127000103', 'PRICE', 90018, 'BATCH-20261127-05', '1013', '1002', 320.00, 2, 0,
             '2026-11-27 10:15:00', NULL, NULL,
             '{"batchNo":"BATCH-20261127-05","goodsName":"秘鲁蓝莓 250g","oldPrice":45.9,"newPrice":25.9,"reason":"明日至期"}') AS v
         JOIN `t_employee` e ON e.`emp_no` = v.apply_no
         JOIN `t_employee` a ON a.`emp_no` = v.approver_no;

-- ============================== 6. 操作日志（45 条）==============================
INSERT IGNORE INTO `t_operation_log` (`id`, `operator_emp_id`, `operator_type`, `module`, `action`, `target_type`,
                                      `target_id`, `before_json`, `after_json`, `client_ip`, `create_time`)
SELECT v.id, e.`id`, 1, v.module, v.action, v.target_type, v.target_id, v.before_json, v.after_json, v.ip, v.created
FROM (SELECT 1001 AS id, '1005' AS emp_no, 'SYS' AS module, 'EMP_CREATE' AS action, 'EMPLOYEE' AS target_type,
             6 AS target_id, NULL AS before_json, '{"empNo":"1006","empName":"周敏","jobTitle":"店长"}' AS after_json,
             '10.20.31.14' AS ip, '2026-11-20 09:02:00' AS created
      UNION ALL SELECT 1002, '1005', 'SYS', 'ROLE_ASSIGN', 'EMPLOYEE', 6, NULL, '{"roleIds":[2]}', '10.20.31.14', '2026-11-20 09:03:00'
      UNION ALL SELECT 1003, '1001', 'SYS', 'EMP_UPDATE', 'EMPLOYEE', 8, '{"phone":"13800000008"}', '{"phone":"13800000008","jobTitle":"值班经理"}', '10.20.31.21', '2026-11-20 09:15:00'
      UNION ALL SELECT 1004, '1010', 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90002, NULL, '{"bizType":"WASTE","amount":180}', '10.20.31.33', '2026-11-20 09:20:00'
      UNION ALL SELECT 1005, '1001', 'SYS', 'APPROVAL_DECIDE', 'APPROVAL', 90002, '{"approveResult":0}', '{"approveResult":1}', '10.20.31.21', '2026-11-20 10:05:00'
      UNION ALL SELECT 1006, '1001', 'SYS', 'QUOTA_CHANGE', 'EMPLOYEE', 8, '{"approvalLimit":2000}', '{"approvalLimit":3000}', '10.20.31.21', '2026-11-20 11:30:00'
      UNION ALL SELECT 1007, '1002', 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90003, NULL, '{"bizType":"REFUND","amount":268.5}', '10.20.31.35', '2026-11-21 14:02:00'
      UNION ALL SELECT 1008, '1003', 'SYS', 'APPROVAL_DECIDE', 'APPROVAL', 90003, '{"approveResult":0}', '{"approveResult":1}', '10.20.31.41', '2026-11-21 14:20:00'
      UNION ALL SELECT 1009, '1003', 'SYS', 'APPROVAL_DECIDE', 'APPROVAL', 90004, '{"approveResult":0}', '{"approveResult":2}', '10.20.31.41', '2026-11-21 17:05:00'
      UNION ALL SELECT 1010, '1011', 'SYS', 'PWD_RESET', 'EMPLOYEE', 11, NULL, '{"resetBy":"门店管理员"}', '10.20.31.21', '2026-11-21 18:10:00'
      UNION ALL SELECT 1011, '1008', 'SYS', 'PRICE_CHANGE', 'BATCH', 90005, '{"price":39.9}', '{"price":19.9}', '10.20.31.22', '2026-11-22 09:50:00'
      UNION ALL SELECT 1012, '1008', 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90005, NULL, '{"bizType":"WEIGHT","amount":45.6}', '10.20.31.22', '2026-11-22 10:30:00'
      UNION ALL SELECT 1013, '1012', 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90006, NULL, '{"bizType":"TRANSFER","amount":1200}', '10.20.31.51', '2026-11-22 11:15:00'
      UNION ALL SELECT 1014, '1001', 'SYS', 'APPROVAL_DECIDE', 'APPROVAL', 90006, '{"approveResult":0}', '{"approveResult":1}', '10.20.31.21', '2026-11-22 11:40:00'
      UNION ALL SELECT 1015, '1012', 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90007, NULL, '{"bizType":"PURCHASE","amount":8600}', '10.20.31.51', '2026-11-23 08:45:00'
      UNION ALL SELECT 1016, '1005', 'SYS', 'ROLE_PERM_ASSIGN', 'ROLE', 6, '{"permIds":[]}', '{"permIds":[1,2,3,5,13,20,21,22,23,24,25,26,27]}', '10.20.31.14', '2026-11-23 10:20:00'
      UNION ALL SELECT 1017, '1008', 'SYS', 'PRICE_CHANGE', 'BATCH', 90008, '{"price":12.9}', '{"price":8.9}', '10.20.31.22', '2026-11-23 15:05:00'
      UNION ALL SELECT 1018, '1001', 'SYS', 'APPROVAL_DECIDE', 'APPROVAL', 90008, '{"approveResult":0}', '{"approveResult":1}', '10.20.31.21', '2026-11-23 15:25:00'
      UNION ALL SELECT 1019, '1013', 'STK', 'STOCK_ADJUST', 'BATCH', 90011, '{"qty":18}', '{"qty":10}', '10.20.31.52', '2026-11-23 16:40:00'
      UNION ALL SELECT 1020, '1011', 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90009, NULL, '{"bizType":"INVOICE","amount":1560}', '10.20.31.35', '2026-11-24 09:30:00'
      UNION ALL SELECT 1021, '1005', 'SYS', 'APPROVAL_DECIDE', 'APPROVAL', 90009, '{"approveResult":0}', '{"approveResult":1}', '10.20.31.14', '2026-11-24 10:00:00'
      UNION ALL SELECT 1022, '1010', 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90010, NULL, '{"bizType":"PRICE","amount":120}', '10.20.31.33', '2026-11-24 16:22:00'
      UNION ALL SELECT 1023, '1002', 'SYS', 'APPROVAL_DECIDE', 'APPROVAL', 90010, '{"approveResult":0}', '{"approveResult":2}', '10.20.31.36', '2026-11-24 16:50:00'
      UNION ALL SELECT 1024, '1017', 'SYS', 'EMP_CREATE', 'EMPLOYEE', 18, NULL, '{"empNo":"1018","empName":"邓宇","jobTitle":"夜班理货"}', '10.20.31.14', '2026-11-24 18:05:00'
      UNION ALL SELECT 1025, '1013', 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90011, NULL, '{"bizType":"WASTE","amount":240}', '10.20.31.52', '2026-11-25 08:18:00'
      UNION ALL SELECT 1026, '1018', 'STK', 'INBOUND', 'BATCH', 90020, NULL, '{"qty":120,"supplier":"成都鲜果供应链"}', '10.20.31.53', '2026-11-25 08:40:00'
      UNION ALL SELECT 1027, '1002', 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90012, NULL, '{"bizType":"REFUND","amount":58}', '10.20.31.35', '2026-11-25 19:05:00'
      UNION ALL SELECT 1028, '1003', 'SYS', 'APPROVAL_DECIDE', 'APPROVAL', 90012, '{"approveResult":0}', '{"approveResult":1}', '10.20.31.41', '2026-11-25 19:18:00'
      UNION ALL SELECT 1029, '1017', 'SYS', 'SHIFT_SAVE', 'SHIFT', 3, NULL, '{"shiftCode":"LATE","crossDay":1}', '10.20.31.14', '2026-11-25 20:10:00'
      UNION ALL SELECT 1030, '1017', 'SYS', 'SCHEDULE_PUBLISH', 'SCHEDULE', 20261130, NULL, '{"week":"2026-11-30","employees":8}', '10.20.31.14', '2026-11-25 21:00:00'
      UNION ALL SELECT 1031, '1008', 'SYS', 'PRICE_CHANGE', 'BATCH', 90013, '{"price":59.9}', '{"price":39.9}', '10.20.31.22', '2026-11-26 09:35:00'
      UNION ALL SELECT 1032, '1008', 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90013, NULL, '{"bizType":"PRICE","amount":480}', '10.20.31.22', '2026-11-26 09:40:00'
      UNION ALL SELECT 1033, '1011', 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90014, NULL, '{"bizType":"RETURN","amount":129}', '10.20.31.35', '2026-11-26 13:12:00'
      UNION ALL SELECT 1034, '1012', 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90015, NULL, '{"bizType":"TRANSFER","amount":2200}', '10.20.31.51', '2026-11-26 17:30:00'
      UNION ALL SELECT 1035, '1017', 'SYS', 'ATTENDANCE_IMPORT', 'ATTENDANCE', 20261126, NULL, '{"rows":72,"late":3,"absent":1}', '10.20.31.14', '2026-11-26 20:15:00'
      UNION ALL SELECT 1036, '1005', 'SYS', 'ROLE_SAVE', 'ROLE', 7, NULL, '{"roleCode":"REGION_SUPERVISOR","roleName":"区域督导"}', '10.20.31.14', '2026-11-26 20:40:00'
      UNION ALL SELECT 1037, '1001', 'SYS', 'EMP_STATUS', 'EMPLOYEE', 15, '{"status":1}', '{"status":2}', '10.20.31.21', '2026-11-26 21:05:00'
      UNION ALL SELECT 1038, '1010', 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90016, NULL, '{"bizType":"WASTE","amount":75}', '10.20.31.33', '2026-11-27 08:26:00'
      UNION ALL SELECT 1039, '1011', 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90017, NULL, '{"bizType":"REFUND","amount":36.8}', '10.20.31.35', '2026-11-27 09:02:00'
      UNION ALL SELECT 1040, '1005', 'SYS', 'LOGIN', 'SESSION', NULL, NULL, '{"loginName":"admin","result":"success"}', '10.20.31.14', '2026-11-27 08:30:00'
      UNION ALL SELECT 1041, '1001', 'SYS', 'LOGIN', 'SESSION', NULL, NULL, '{"loginName":"manager","result":"success"}', '10.20.31.21', '2026-11-27 08:32:00'
      UNION ALL SELECT 1042, '1013', 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90018, NULL, '{"bizType":"PRICE","amount":320}', '10.20.31.52', '2026-11-27 10:15:00'
      UNION ALL SELECT 1043, '1008', 'SYS', 'QUOTA_CHANGE', 'EMPLOYEE', 9, '{"approvalLimit":2000}', '{"approvalLimit":3000}', '10.20.31.22', '2026-11-27 10:40:00'
      UNION ALL SELECT 1044, '1017', 'SYS', 'LEAVE_SUBMIT', 'LEAVE', 1002, NULL, '{"leaveType":"PERSONAL","durationHours":8}', '10.20.31.14', '2026-11-27 11:02:00'
      UNION ALL SELECT 1045, '1005', 'SYS', 'EMP_STATUS', 'EMPLOYEE', 16, '{"status":1}', '{"status":0,"leaveDate":"2026-10-31"}', '10.20.31.14', '2026-11-27 11:30:00') AS v
         JOIN `t_employee` e ON e.`emp_no` = v.emp_no;

-- ============================== 7. 排班（本周 2026-11-23 ~ 11-29）==============================
INSERT IGNORE INTO `t_work_schedule` (`store_id`, `employee_id`, `work_date`, `shift_id`, `status`, `published_by`,
                                      `published_time`, `remark`, `create_time`, `update_time`, `is_deleted`)
SELECT e.`store_id`, e.`id`, v.work_date,
       (SELECT s.`id` FROM `t_shift` s WHERE s.`store_id` = e.`store_id` AND s.`shift_code` = v.shift_code LIMIT 1),
       v.status, 1, '2026-11-22 20:00:00', NULL, '2026-11-22 20:00:00', '2026-11-22 20:00:00', 0
FROM (SELECT '1001' AS emp_no, '2026-11-23' AS work_date, 'EARLY' AS shift_code, 2 AS status
      UNION ALL SELECT '1001', '2026-11-24', 'MID', 2
      UNION ALL SELECT '1001', '2026-11-25', 'MID', 2
      UNION ALL SELECT '1001', '2026-11-26', 'EARLY', 2
      UNION ALL SELECT '1001', '2026-11-27', 'MID', 2
      UNION ALL SELECT '1002', '2026-11-23', 'MID', 2
      UNION ALL SELECT '1002', '2026-11-24', 'LATE', 2
      UNION ALL SELECT '1002', '2026-11-25', 'MID', 2
      UNION ALL SELECT '1002', '2026-11-26', 'LATE', 2
      UNION ALL SELECT '1002', '2026-11-27', 'MID', 2
      UNION ALL SELECT '1003', '2026-11-23', 'LATE', 2
      UNION ALL SELECT '1003', '2026-11-24', 'MID', 2
      UNION ALL SELECT '1003', '2026-11-25', 'LATE', 2
      UNION ALL SELECT '1003', '2026-11-26', 'MID', 2
      UNION ALL SELECT '1008', '2026-11-23', 'EARLY', 2
      UNION ALL SELECT '1008', '2026-11-24', 'MID', 2
      UNION ALL SELECT '1008', '2026-11-26', 'LATE', 2
      UNION ALL SELECT '1008', '2026-11-27', 'EARLY', 2
      UNION ALL SELECT '1011', '2026-11-23', 'LATE', 2
      UNION ALL SELECT '1011', '2026-11-24', 'MID', 2
      UNION ALL SELECT '1011', '2026-11-25', 'EARLY', 2
      UNION ALL SELECT '1011', '2026-11-26', 'MID', 2
      UNION ALL SELECT '1014', '2026-11-23', 'EARLY', 2
      UNION ALL SELECT '1014', '2026-11-24', 'EARLY', 2
      UNION ALL SELECT '1014', '2026-11-25', 'MID', 2
      UNION ALL SELECT '1004', '2026-11-23', 'EARLY', 2
      UNION ALL SELECT '1004', '2026-11-24', 'MID', 2
      UNION ALL SELECT '1004', '2026-11-25', 'MID', 2
      UNION ALL SELECT '1006', '2026-11-23', 'EARLY', 2
      UNION ALL SELECT '1006', '2026-11-24', 'MID', 2
      UNION ALL SELECT '1006', '2026-11-25', 'LATE', 2
      UNION ALL SELECT '1006', '2026-11-26', 'EARLY', 2
      UNION ALL SELECT '1009', '2026-11-24', 'LATE', 2
      UNION ALL SELECT '1009', '2026-11-25', 'MID', 2
      UNION ALL SELECT '1009', '2026-11-26', 'LATE', 2
      UNION ALL SELECT '1012', '2026-11-23', 'EARLY', 2
      UNION ALL SELECT '1012', '2026-11-24', 'EARLY', 2
      UNION ALL SELECT '1012', '2026-11-26', 'MID', 2
      UNION ALL SELECT '1018', '2026-11-23', 'LATE', 2
      UNION ALL SELECT '1018', '2026-11-25', 'LATE', 2
      UNION ALL SELECT '1018', '2026-11-27', 'LATE', 2
      UNION ALL SELECT '1007', '2026-11-23', 'EARLY', 2
      UNION ALL SELECT '1007', '2026-11-24', 'MID', 2
      UNION ALL SELECT '1007', '2026-11-26', 'EARLY', 2
      UNION ALL SELECT '1010', '2026-11-23', 'MID', 2
      UNION ALL SELECT '1010', '2026-11-24', 'MID', 2
      UNION ALL SELECT '1010', '2026-11-25', 'LATE', 2
      UNION ALL SELECT '1013', '2026-11-23', 'EARLY', 2
      UNION ALL SELECT '1013', '2026-11-24', 'MID', 2
      UNION ALL SELECT '1013', '2026-11-26', 'EARLY', 2) AS v
         JOIN `t_employee` e ON e.`emp_no` = v.emp_no;

-- ============================== 8. 考勤日汇总（2026-11-20 ~ 11-26）==============================
INSERT IGNORE INTO `t_attendance` (`employee_id`, `store_id`, `work_date`, `should_minutes`, `actual_minutes`,
                                   `late_minutes`, `early_minutes`, `absent_flag`, `overtime_minutes`, `locked_flag`,
                                   `source`, `create_time`, `update_time`, `is_deleted`)
SELECT e.`id`, e.`store_id`, v.work_date, 420, v.actual, v.late, v.early, v.absent, v.overtime, 0, 1,
       '2026-11-27 06:00:00', '2026-11-27 06:00:00', 0
FROM (SELECT '1001' AS emp_no, '2026-11-20' AS work_date, 420 AS actual, 0 AS late, 0 AS early, 0 AS absent, 30 AS overtime
      UNION ALL SELECT '1001', '2026-11-23', 420, 8, 0, 0, 0
      UNION ALL SELECT '1001', '2026-11-24', 415, 5, 0, 0, 0
      UNION ALL SELECT '1001', '2026-11-25', 420, 0, 0, 0, 45
      UNION ALL SELECT '1001', '2026-11-26', 400, 0, 20, 0, 0
      UNION ALL SELECT '1002', '2026-11-20', 420, 0, 0, 0, 0
      UNION ALL SELECT '1002', '2026-11-23', 420, 0, 0, 0, 0
      UNION ALL SELECT '1002', '2026-11-24', 430, 0, 0, 0, 10
      UNION ALL SELECT '1002', '2026-11-25', 405, 15, 0, 0, 0
      UNION ALL SELECT '1002', '2026-11-26', 420, 0, 0, 0, 0
      UNION ALL SELECT '1003', '2026-11-20', 420, 0, 30, 0, 0
      UNION ALL SELECT '1003', '2026-11-23', 420, 0, 0, 0, 0
      UNION ALL SELECT '1003', '2026-11-24', 420, 0, 0, 0, 60
      UNION ALL SELECT '1003', '2026-11-25', 420, 0, 0, 0, 0
      UNION ALL SELECT '1008', '2026-11-20', 420, 12, 0, 0, 0
      UNION ALL SELECT '1008', '2026-11-23', 420, 0, 0, 0, 0
      UNION ALL SELECT '1008', '2026-11-24', 418, 2, 0, 0, 0
      UNION ALL SELECT '1008', '2026-11-26', 420, 0, 0, 0, 25
      UNION ALL SELECT '1011', '2026-11-20', 420, 0, 0, 0, 0
      UNION ALL SELECT '1011', '2026-11-23', 420, 6, 0, 0, 0
      UNION ALL SELECT '1011', '2026-11-24', 420, 0, 0, 0, 0
      UNION ALL SELECT '1011', '2026-11-25', 420, 0, 0, 0, 30
      UNION ALL SELECT '1011', '2026-11-26', 420, 0, 0, 0, 0
      UNION ALL SELECT '1010', '2026-11-20', 420, 0, 0, 0, 0
      UNION ALL SELECT '1010', '2026-11-23', 420, 0, 0, 0, 0
      UNION ALL SELECT '1010', '2026-11-24', 0, 0, 0, 1, 0
      UNION ALL SELECT '1010', '2026-11-25', 420, 0, 60, 0, 0
      UNION ALL SELECT '1010', '2026-11-26', 420, 20, 0, 0, 0
      UNION ALL SELECT '1012', '2026-11-20', 420, 0, 0, 0, 0
      UNION ALL SELECT '1012', '2026-11-23', 420, 0, 0, 0, 90
      UNION ALL SELECT '1012', '2026-11-24', 420, 0, 0, 0, 0
      UNION ALL SELECT '1012', '2026-11-26', 420, 0, 0, 0, 0
      UNION ALL SELECT '1013', '2026-11-20', 420, 0, 0, 0, 0
      UNION ALL SELECT '1013', '2026-11-23', 420, 0, 0, 0, 0
      UNION ALL SELECT '1013', '2026-11-24', 420, 0, 0, 0, 0
      UNION ALL SELECT '1013', '2026-11-26', 420, 7, 0, 0, 0
      UNION ALL SELECT '1004', '2026-11-20', 420, 0, 0, 0, 0
      UNION ALL SELECT '1004', '2026-11-23', 420, 0, 0, 0, 0
      UNION ALL SELECT '1004', '2026-11-24', 420, 0, 0, 0, 0
      UNION ALL SELECT '1004', '2026-11-25', 420, 0, 0, 0, 0) AS v
         JOIN `t_employee` e ON e.`emp_no` = v.emp_no;

INSERT IGNORE INTO `t_attendance_record` (`id`, `employee_id`, `punch_time`, `device_id`, `source`, `create_time`)
SELECT v.id, e.`id`, v.punch_time, v.device_id, 1, v.punch_time
FROM (SELECT 1001 AS id, '1001' AS emp_no, '2026-11-20 07:58:00' AS punch_time, 'DEV-S001-01' AS device_id
      UNION ALL SELECT 1002, '1001', '2026-11-20 16:32:00', 'DEV-S001-01'
      UNION ALL SELECT 1003, '1001', '2026-11-26 07:56:00', 'DEV-S001-01'
      UNION ALL SELECT 1004, '1001', '2026-11-26 15:36:00', 'DEV-S001-01'
      UNION ALL SELECT 1005, '1002', '2026-11-23 12:05:00', 'DEV-S001-02'
      UNION ALL SELECT 1006, '1002', '2026-11-23 20:03:00', 'DEV-S001-02'
      UNION ALL SELECT 1007, '1002', '2026-11-25 12:14:00', 'DEV-S001-02'
      UNION ALL SELECT 1008, '1002', '2026-11-25 20:01:00', 'DEV-S001-02'
      UNION ALL SELECT 1009, '1010', '2026-11-26 08:19:00', 'DEV-S003-01'
      UNION ALL SELECT 1010, '1010', '2026-11-26 16:32:00', 'DEV-S003-01'
      UNION ALL SELECT 1011, '1012', '2026-11-23 08:00:00', 'DEV-S002-01'
      UNION ALL SELECT 1012, '1012', '2026-11-23 17:30:00', 'DEV-S002-01'
      UNION ALL SELECT 1013, '1004', '2026-11-24 07:57:00', 'DEV-S002-02'
      UNION ALL SELECT 1014, '1004', '2026-11-24 16:03:00', 'DEV-S002-02') AS v
         JOIN `t_employee` e ON e.`emp_no` = v.emp_no;

-- ============================== 9. 请假单与假期余额 ==============================
-- 固定 id 的演示数据：先清后插，修正早期草稿把 attachment 误写入 approval_no 的列错位
DELETE FROM `t_leave_request` WHERE `id` BETWEEN 1001 AND 1006;
INSERT INTO `t_leave_request` (`id`, `employee_id`, `leave_type`, `start_time`, `end_time`, `duration_hours`,
                               `reason`, `attachment`, `approval_no`, `status`, `create_time`, `update_time`,
                               `is_deleted`)
SELECT v.id, e.`id`, v.leave_type, v.start_time, v.end_time, v.hours, v.reason, v.attachment, v.approval_no, v.status,
       v.created, v.created, 0
FROM (SELECT 1001 AS id, '1003' AS emp_no, 'ANNUAL' AS leave_type, '2026-11-20 08:00:00' AS start_time,
             '2026-11-20 16:00:00' AS end_time, 8.00 AS hours, '年假调休，提前一周申请' AS reason, NULL AS attachment,
             NULL AS approval_no, 1 AS status, '2026-11-18 10:00:00' AS created
      UNION ALL SELECT 1002, '1002', 'PERSONAL', '2026-11-28 12:00:00', '2026-11-28 20:00:00', 8.00, '家中有事，申请半天调班', NULL, NULL, 0, '2026-11-27 11:02:00'
      UNION ALL SELECT 1003, '1012', 'ANNUAL', '2026-12-01 08:00:00', '2026-12-02 16:00:00', 16.00, '年假返乡', NULL, NULL, 1, '2026-11-25 09:30:00'
      UNION ALL SELECT 1004, '1008', 'COMPENSATORY', '2026-11-22 08:00:00', '2026-11-22 16:00:00', 8.00, '上周盘点加班调休', NULL, NULL, 1, '2026-11-20 18:00:00'
      UNION ALL SELECT 1005, '1013', 'MARRIAGE', '2026-12-10 08:00:00', '2026-12-12 16:00:00', 24.00, '婚假，附件为结婚证', 'marriage-cert-1013.jpg', NULL, 0, '2026-11-26 15:20:00'
      UNION ALL SELECT 1006, '1010', 'SICK', '2026-11-24 08:00:00', '2026-11-24 16:00:00', 8.00, '发热就医，已上传门诊病历', 'sick-note-1010.jpg', NULL, 1, '2026-11-23 21:10:00') AS v
         JOIN `t_employee` e ON e.`emp_no` = v.emp_no;

INSERT IGNORE INTO `t_leave_balance` (`employee_id`, `leave_type`, `year`, `total_hours`, `used_hours`,
                                      `create_time`, `update_time`, `is_deleted`)
SELECT e.`id`, v.leave_type, 2026, v.total_hours, v.used_hours, '2026-01-01 00:00:00', '2026-11-27 00:00:00', 0
FROM (SELECT 'ANNUAL' AS leave_type, 80.00 AS total_hours, 16.00 AS used_hours
      UNION ALL SELECT 'SICK', 24.00, 8.00
      UNION ALL SELECT 'PERSONAL', 16.00, 4.00) AS v
         JOIN `t_employee` e
WHERE e.`status` IN (0, 1, 2)
  AND e.`emp_no` BETWEEN '1001' AND '1018';

-- ============================== 10. 证照台账（含 1 张临期、1 张已过期）==============================
INSERT IGNORE INTO `t_employee_certificate` (`id`, `employee_id`, `cert_type`, `cert_no`, `issuer`, `valid_from`,
                                             `valid_to`, `attachment`, `create_time`, `update_time`, `is_deleted`)
SELECT v.id, e.`id`, v.cert_type, v.cert_no, v.issuer, v.valid_from, v.valid_to, v.attachment,
       '2026-11-01 00:00:00', '2026-11-01 00:00:00', 0
FROM (SELECT 1001 AS id, '1010' AS emp_no, 'HEALTH' AS cert_type, 'HC-1010' AS cert_no, '成都市市场监督管理局' AS issuer,
             '2024-12-01' AS valid_from, '2026-11-30' AS valid_to, 'health-1010.jpg' AS attachment
      UNION ALL SELECT 1002, '1015', 'HEALTH', 'HC-1015', '成都市市场监督管理局', '2024-11-16', '2026-11-15', 'health-1015.jpg'
      UNION ALL SELECT 1003, '1014', 'HEALTH', 'HC-1014', '成都市市场监督管理局', '2025-08-01', '2027-07-31', NULL
      UNION ALL SELECT 1004, '1017', 'ONBOARD', 'ONB-1017', 'FCI 人力资源部', '2024-02-19', NULL, NULL
      UNION ALL SELECT 1005, '1017', 'TRAINING', 'TRN-1017', '成都市食品安全协会', '2026-06-01', '2029-05-31', 'training-1017.pdf'
      UNION ALL SELECT 1006, '1006', 'HEALTH', 'HC-1006', '成都市市场监督管理局', '2026-07-01', '2028-06-30', NULL
      UNION ALL SELECT 1007, '1007', 'HEALTH', 'HC-1007', '成都市市场监督管理局', '2026-07-01', '2028-06-30', NULL
      UNION ALL SELECT 1008, '1008', 'TRAINING', 'TRN-1008', '成都市食品安全协会', '2026-03-01', '2029-02-28', NULL
      UNION ALL SELECT 1009, '1013', 'TRAINING', 'TRN-1013', '成都市食品安全协会', '2026-09-01', '2029-08-31', NULL) AS v
         JOIN `t_employee` e ON e.`emp_no` = v.emp_no;

UPDATE `t_employee` e
JOIN `t_employee_certificate` c ON c.`employee_id` = e.`id` AND c.`cert_type` = 'HEALTH' AND c.`is_deleted` = 0
SET e.`health_cert_expire` = c.`valid_to`
WHERE e.`emp_no` IN ('1006', '1007', '1010', '1014', '1015');

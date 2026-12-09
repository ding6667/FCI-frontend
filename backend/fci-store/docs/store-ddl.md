# STORE 门店运营与收银 — DDL 落地记录

> 口径：本文件为 STORE 模块数据库 DDL 落地记录。
> 依据：`design.md` §2.2 C-DB-ROUTING@1、§2.1 数据访问约定；权威 DDL `docs/sql/05_STORE_门店运营与收银.sql`。
> 纪律：`docs/sql/**` 任何任务不得修改；如需调整表结构，须在本模块 `docs/` 下新建调整后的 DDL 记录，禁止直接改共享 DDL。

---

## 1. 库名与连接口径

| 项 | 值 |
| --- | --- |
| 库名 | `fci-store`（与既有 `application.yml` 的 JDBC URL 一致） |
| 端口 | 服务 9300；MySQL 3306 |
| JDBC URL | `jdbc:mysql://${MYSQL_ADDR:127.0.0.1:3306}/fci-store?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true` |
| 引擎 / 字符集 | `InnoDB` / `utf8mb4` |
| DDL 自动策略 | `spring.jpa.hibernate.ddl-auto=none`（表结构只由 DDL 决定，JPA 不自动建表） |

---

## 2. 表清单（10 张）

| # | 表名 | 中文 | 关键唯一键 | 来源（§2.3.1 分库分表口径） |
| --- | --- | --- | --- | --- |
| 1 | `t_store` | 门店档案 | `uk_store_store_code(store_code)` | `05_STORE_门店运营与收银.sql` |
| 2 | `t_store_license` | 门店证照 | `idx_license_store` / `idx_license_expire` | 同上 |
| 3 | `t_food_safety_ledger` | 食安台账 | `idx_ledger_store_date` / `idx_ledger_batch` | 同上 |
| 4 | `t_counter` | 收银台与设备 | `uk_counter_counter_code(counter_code)` | 同上 |
| 5 | `t_counter_shift` | 收银台班次岗位表 | `uk_counter_shift(counter_id, shift_date, shift_time)` | 同上 |
| 6 | `t_cashier_shift_detail` | 收银员排班明细表 | `uk_cashier_shift(cashier_emp_id, counter_id, shift_date, shift_time)` | 同上 |
| 7 | `t_shift_handover` | 交接班记录 | `uk_handover(counter_id, shift_date, shift_time)` | 同上 |
| 8 | `t_weighing_record` | 称重与复秤记录 | `uk_weighing_record_weigh_no(weigh_no)` | 同上 |
| 9 | `t_daily_settlement` | 日结单与长短款核对 | `uk_settlement(store_id, counter_id, biz_date, cashier_emp_id)` | 同上 |
| 10 | `t_reservation` | 店内预订与定金锁货 | `uk_reservation_book_no(book_no)` | 同上 |

> 列定义以 `docs/sql/05_STORE_门店运营与收银.sql` 为唯一权威，本文件不复述逐列 DDL，只锁定表名、唯一键、来源与口径。

---

## 3. DDL 来源与落地规则

- 权威 DDL：`docs/sql/05_STORE_门店运营与收银.sql`（10 张 STORE 表）。
- 落地方式：在 MySQL 9.3（3306）建库 `fci-store` 后导入 `docs/sql` 中的 DDL。
- 实体映射：`com.fci.store.entity.*` 的 JPA 实体为只读消费，本计划**不修改实体字段**；`@Entity @Table(name="t_*")`、主键 `@Id @GeneratedValue(IDENTITY)`、列名依赖默认物理命名策略。
- 审计字段：`AuditEntity` 提供 `create_time` / `update_time` / `is_deleted`；`t_weighing_record` 属 `CreateOnlyEntity`，**无** `update_time` / `is_deleted`，只允许插入。
- 软删：除 `t_weighing_record` 外，其余表软删一律 `is_deleted = 1`，配合 `@SQLRestriction("is_deleted = 0")` 自动过滤。

---

## 4. 分库分表口径

| 维度 | 口径 |
| --- | --- |
| 分库 | 按模块分库：STORE → `fci-store`，OMP → `fci_omp` |
| 分表 | 模块内**不**水平分表（表即完整业务实体） |
| 跨模块 | 只保留逻辑外键列与 Feign 调用，**不建物理外键约束** |
| 全库 | 全库不建物理外键；关联字段仅作 ID 引用，由应用层保证一致性 |

> 跨模块主键关联（如 OMP 取门店）经 `fci-store-api` 的 Feign 契约完成，不直连 `fci-store` 库。

---

## 5. Swagger 默认值约定（C-SWAGGER@1）

DTO 字段与请求参数一律提供 Swagger 默认值，规则如下：

| 类型 | `defaultValue` / `example` 约定 |
| --- | --- |
| 金额（BigDecimal） | `"0.00"` |
| 整数（Integer/Long） | `"0"` |
| 日期（Date） | `"2026-12-08"` |
| 日期时间（DateTime） | `"2026-12-08 09:00:00"` |
| 枚举型整数段 | 合法最小枚举值 |
| 字符串（业务标识） | 业务样例，如门店编码 `"GX001"` |

- 注解形态：`@Schema(description="<中文>", defaultValue="<默认输入值>", example="<示例值>")`；
- 每个 `@PathVariable` / `@RequestParam` 加 `@Parameter(description="<中文>", example="<示例值>")`，可选参数额外给 `defaultValue`；
- 禁止空 `@Schema`（无 `description` 的注解视为未完成）；
- 与 springdoc 2.6.0 兼容，使用 `io.swagger.v3.oas.annotations.*`（`@Schema` 来自 `io.swagger.v3.oas.annotations.media`）。

---

## 6. 变更规则

1. 需要调整表结构时，在本模块 `docs/` 下**新建**调整后的 DDL 记录，不覆盖、不直改 `docs/sql` 共享文件。
2. 表结构以 DDL 为唯一权威；JPA `ddl-auto=none` 不生成、不迁移表。
3. 主键策略：`BIGINT AUTO_INCREMENT`，`@Id @GeneratedValue(IDENTITY)`。
4. 逻辑删除列固定命名 `is_deleted`（`TINYINT`，默认 0）。
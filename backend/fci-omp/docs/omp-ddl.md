# OMP 线上商城 — DDL 落地记录

> 口径：本文件为 OMP 模块数据库 DDL 落地记录。
> 依据：`design.md` §2.2 C-DB-ROUTING@1、§2.1 数据访问约定；权威 DDL `docs/sql/06_OMP_线上商城.sql`。
> 纪律：`docs/sql/**` 任何任务不得修改；如需调整表结构，须在本模块 `docs/` 下新建调整后的 DDL 记录，禁止直接改共享 DDL。

---

## 1. 库名与连接口径

| 项 | 值 |
| --- | --- |
| 库名 | `fci_omp`（与 `application.yml` 的 JDBC URL 一致） |
| 端口 | 服务 9400；MySQL 3306 |
| JDBC URL | `jdbc:mysql://${MYSQL_ADDR:127.0.0.1:3306}/fci_omp?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true` |
| 引擎 / 字符集 | `InnoDB` / `utf8mb4` |
| DDL 自动策略 | `spring.jpa.hibernate.ddl-auto=none`（表结构只由 DDL 决定，JPA 不自动建表） |

---

## 2. 表清单（5 张）

| # | 表名 | 中文 | 关键唯一键 | 来源（§2.2 分库分表口径） |
| --- | --- | --- | --- | --- |
| 1 | `t_platform` | 第三方平台档案 | `uk_platform_platform_code(platform_code)` | `06_OMP_线上商城.sql` |
| 2 | `t_platform_sku_mapping` | 平台商品与本地 SKU 映射 | `uk_platform_sku(platform_id, platform_sku_id, store_id)` | 同上 |
| 3 | `t_channel_alloc` | 渠道可售量分配与同步 | `uk_channel_alloc(sku_id, store_id, channel)` | 同上 |
| 4 | `t_delivery_area` | 配送范围与时效承诺 | `uk_delivery_area(store_id, area_code)` | 同上 |
| 5 | `t_review` | 购买评价 | `idx_review_sku_time` / `idx_review_order` | 同上 |

> 列定义以 `docs/sql/06_OMP_线上商城.sql` 为唯一权威，本文件不重复逐列 DDL，只锁定表名、唯一键、来源与口径。

---

## 3. DDL 来源与落地规则

- 权威 DDL：`docs/sql/06_OMP_线上商城.sql`（5 张 OMP 表）。
- 落地方式：MySQL 9.3（3306）建库 `fci_omp` 后导入 `docs/sql` 中的 DDL。
- 实体映射：`com.fci.omp.entity.*` 的 JPA 实体为只读消费，本计划不修改实体字段；`@Entity @Table(name="t_*")`、主键 `@Id @GeneratedValue(IDENTITY)`，列名依赖默认物理命名策略。
- 审计字段：`AuditEntity` 提供 `create_time` / `update_time` / `is_deleted`；`@SQLRestriction("is_deleted = 0")` 配合软删除。
- 软删除：各表统一 `is_deleted = 1` 软删，逻辑删除列 `TINYINT` 默认 0。

---

## 4. 分库分表口径

| 维度 | 口径 |
| --- | --- |
| 分库 | 按模块分库：STORE → `fci-store`，OMP → `fci_omp` |
| 分表 | 模块内**不**做水平分表（表即完整业务实体） |
| 跨模块 | 只保留逻辑外键列与 Feign 调用，**不建物理外键约束** |
| 全库 | 全库不建物理外键；关联字段仅作 ID 引用，一致性由应用层保证 |

> 跨模块主键引用（如 OMP 取门店）经 `fci-store-api` 的 Feign 契约完成，不直连 `fci-store` 库。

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
| 字符串（业务标识） | 业务样例，如平台编码 `"GX001"` |

- 注解形式：`@Schema(description="<中文>", defaultValue="<默认输入值>", example="<示例值>")`；
- 每个 `@PathVariable` / `@RequestParam` 加 `@Parameter(description="<中文>", example="<示例值>")`，可选参数额外给 `defaultValue`；
- 禁止空 `@Schema`（无 `description` 视为未完成）；
- 与 springdoc 2.6.0 兼容，使用 `io.swagger.v3.oas.annotations.*`（`@Schema` 来自 `io.swagger.v3.oas.annotations.media`）。

---

## 6. 变更规则

1. 需要调整表结构时，在本模块 `docs/` 下**新建**调整后的 DDL 记录，不覆盖、不直接修改 `docs/sql` 共享文件。
2. 表结构以 DDL 为唯一权威；JPA `ddl-auto=none` 不生成、不迁移表。
3. 主键策略：`BIGINT AUTO_INCREMENT`，`@Id @GeneratedValue(IDENTITY)`。
4. 逻辑删除列固定命名 `is_deleted`（`TINYINT`，默认 0）。
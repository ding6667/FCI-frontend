# fci-pur 采购域 · 接口契约与协作说明

> 模块：fci-pur（进货与供应商，指导书口径 SCM）
> 端口：9300 ｜ 独立库：`fci_pur` ｜ 服务名：`fci-pur`（Nacos 命名空间 fci-dev）
> 需求映射：REQ-SCM-001~008 ｜ 错误码：PUR_001~006 ｜ 直连 Swagger：`http://localhost:9300/swagger-ui.html`

## 1. 模块能力概览

| 能力 | 接口前缀 | 说明 |
|---|---|---|
| 供应商档案与证照 | `/suppliers` | 档案 CRUD、证照台账、到期预警、资质校验（BR-09） |
| 采购订单 | `/purchase-orders` | 创建/下达/关闭/作废、补货建议（REQ-SCM-001） |
| 到货验收 | `/goods-receipts` | 索证校验→定级扣重→生成 STK 批次→回写采购单（BR-02/08/09/12） |
| 内部接口 | `/inner/purchase/**` | 供 fci-stk 批次追溯反查（供应商/采购单/验收单摘要） |

## 2. 我需要其他模块提供的接口（TODO 占位清单）

以下跨域数据当前以 **TODO 注释占位**（代码内搜索 `TODO(ART` / `TODO(STORE` / `TODO(employee`），接口就绪后按本节 DTO 对接，均建议走 `@FeignClient` 直连或网关负载均衡，参考 fci-pur-api 的 `RemotePurchaseService` 写法。

### 2.1 ART 商品与定价域（队友负责）
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 采购明细 SKU 校验 | `GET /api/art/skus/{skuId}` → `SkuVO` | skuId；返回：skuName、category、shelfLifeDays、tempZone、status | Feign：`RemoteArtService.getsku(Long skuId)` |
| 验收定级标准 | `GET /api/art/grade-standards?categoryId=` → `GradeStandardVO` | categoryId；返回：grade 枚举、果径/糖度/合格率区间 | 同上 |
| 临期阈值（BR-13） | `GET /api/art/categories/{id}/near-expiry-days` | categoryId；返回 Integer 天数 | 同上，STK 域同样引用 |
| 保质期快照（验收生成批次用） | 同 SkuVO.shelfLifeDays | — | 同上 |

### 2.2 STORE 门店运营域（队友负责）
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 收货门店校验 | `GET /api/store/stores/{storeId}` → `StoreVO` | storeId；返回：storeName、status（营业中）、type | Feign：`RemoteStoreService.getStore(Long storeId)` |

### 2.3 SYS/employee 员工域（队友负责）
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 采购单超额审批（BR-07，PUR_002） | 复用 employee 审批中心：`POST /approvals/submit` → `approvalId` | bizType=PURCHASE_ORDER、amount、applicantEmpId；回调：approvalId→状态 | Feign `RemoteApprovalService.submit(ApprovalSubmitCmd)`；PUR 侧仅透传保存 `t_purchase_order.approval_id` |
| 审批人额度校验 | `GET /inner/employee/{empId}/approval-limit?module=PUR` | empId、module；返回 BigDecimal 额度 | Feign inner 接口 |
| 操作人身份 | 网关头 `X-User-Id`（已实现，OperatorContext.currentEmpId()） | — | HTTP Header，网关注入 |

## 3. 我能为其他模块提供的预留接口

### 3.1 Feign 契约（fci-pur-api，`RemotePurchaseService`，url 占位 `${fci.purchase.base-url:http://localhost:9300}`）
| 方法 | 说明 |
|---|---|
| `getSupplier(supplierId)` | 供应商摘要（STK 批次追溯 BR-12 用） |
| `checkSupplierQualification(supplierId)` | 资质校验（BR-09，返回缺失/过期证照清单） |
| `getPurchaseOrder(poId)` | 采购单摘要（批次追溯 po_id 反查） |
| `getReceipt(receiptId)` | 验收单摘要含定级明细（批次追溯 receipt_id 反查） |

### 3.2 REST 内部接口（`/inner/purchase/**`，需内部签名头）
同 3.1 四个端点；调用方须携带 `X-Inner-Service/Ts/Nonce/Sig`（fci-security 统一签名，secret=`fci.inner.secret`）。

### 3.3 业务 REST（管理后台/POS 直连或经网关 `/api/pur/**`）
见直连 Swagger，全部接口带 `@Operation`/`@Parameter` 默认值示例。

## 4. 数据库定义调整（相对 docs/sql/03_PUR）

调整后 DDL 见本目录 `ddl-adjusted.sql`，与 docs/sql 原文的差异：
- **移除跨库物理外键 9 个**（MySQL 外键不可跨库）：`fk_purchase_order_store_id`（t_store）、`fk_purchase_order_approval_id`（t_approval_record）、`fk_purchase_order_creator_emp_id`（t_employee）、`fk_purchase_order_item_sku_id`（t_sku）、`fk_goods_receipt_store_id`、`fk_goods_receipt_operator_emp_id`、`fk_goods_receipt_approver_emp_id`、`fk_receipt_item_sku_id`、`fk_receipt_item_batch_id`（t_batch 在 fci_stk 库）→ 全部降级为**逻辑外键**（列与索引保留）
- **保留同库外键 6 个**（supplier_certificate→supplier、purchase_order→supplier、purchase_order_item→purchase_order、goods_receipt→po/supplier、receipt_item→receipt）
- 补充实体映射缺口：`t_goods_receipt.po_id`、`t_purchase_order.supplier_id` 等关联列在实体层以标量 Long 字段映射

## 5. 分表策略声明（当前不分表）

- 当前仅分库（`fci_pur` 独立库），表按 docs/sql 原样落地；
- 预留分表声明：`t_goods_receipt`/`t_receipt_item` 为高频审计单据，若数据量超阈值（建议 ≥1000 万行），按 `create_time` 月份水平分表（`t_goods_receipt_yyyyMM`），以 `receipt_no` 为全局路由键，归档查询走 FIN 域 BI 宽表。现阶段不实现。

## 6. 已验证链路（2026-12-08）

`创建供应商 → 证照×3 → 资质校验(qualified=true) → 创建采购单 → 下达 → 提交验收（跨域 PUR→STK 生成批次+库存流水 type=1）→ STK 批次追溯反查（供应商/验收单/采购单全部命中）→ 渠道可售量计算` 全链路 PASS。
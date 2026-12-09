# fci-stk 库存域 · 接口契约与协作说明

> 模块：fci-stk（储鲜与损耗管控，指导书口径 INV）
> 端口：9200 ｜ 独立库：`fci_stk` ｜ 服务名：`fci-stk`（Nacos 命名空间 fci-dev）
> 需求映射：REQ-INV-001~009 ｜ 错误码：INV_001~006 / STK_001~002 / TRF_001~006 / BAT_001~002
> 直连 Swagger：`http://localhost:9200/swagger-ui.html`

## 1. 模块能力概览

| 能力 | 接口前缀 | 说明 |
|---|---|---|
| 批次 CRUD | `/batches` | 批次台账（原有 CRUD，create 保留兼容） |
| 库存契约 | `/contract` | 锁定/扣减/释放（BR-03/11/16）、可售量、报损转制、调拨工作流、临期扫描、效期刷新、批次追溯、停售 |
| 内部接口 | `/inner/stk/**` | 供 fci-pur 验收入库（生成批次 + stock-in）与订单域查库存汇总 |
| 领域 CRUD | `/inventories`、`/inventory-locks`、`/inventory-logs`、`/transfer-orders`、`/stocktakes`、`/waste-records` | 原有基础 CRUD 保留 |

契约服务实现（`service/contract/` 包）与《架构图与接口设计》§2.3 方法级契约对应：
- `StockContractService` ↔ InventoryService（lockInventory/deductInventory/releaseInventory/calcSellable/recordWaste + lockBatch 分摊合并进 lockInventory 返回值 `List<LockResult>` + releaseByOrder）
- `BatchLifecycleService` ↔ BatchService（listByExpiry/scanNearExpiry/refreshRemainingDays/traceBatch/listAffectedOrders/markStopSale）
- `TransferWorkflowService` ↔ TransferService（applyTransfer/approve/ship/receive/handleDiff）

## 2. 我需要其他模块提供的接口（TODO 占位清单）

代码内搜索 `TODO(ART` / `TODO(STORE` / `TODO(employee` / `TODO(OMP`。

### 2.1 ART 商品与定价域
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 临期阈值按品类（BR-13） | `GET /api/art/categories/{id}/near-expiry-days` | categoryId → Integer | Feign `RemoteArtService`；当前统一 3 天 |
| SKU 保质期/温区（生成批次校验） | `GET /api/art/skus/{skuId}` | skuId → SkuVO（shelfLifeDays/tempZone） | 同上 |

### 2.2 STORE 门店运营域
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 调拨门店校验 | `GET /api/store/stores/{storeId}` | storeId → StoreVO（status/type） | Feign `RemoteStoreService` |
| 陈列位（shelf_position_id） | `GET /api/store/shelf-positions?storeId=` | storeId → List\<ShelfPositionVO\> | 同上 |

### 2.3 SYS/employee 员工域
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 调拨审批额度（BR-07，TRF_003） | 复用 employee 审批中心：`POST /approvals/submit` | bizType=TRANSFER、amount；回写 approval_id | Feign；STK 仅透传 `t_transfer_order.approval_id` |
| 差异处置审批（TRF_006）/ 超额报损审批（BR-07/14） | 同上 | bizType=WASTE/HANDLE_DIFF | 同上；当前校验 approvalId 非空（STK_001） |

### 2.4 OMP 订单与渠道域
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 渠道可售量分配比例（BR-10/BR-18） | `GET /api/omp/channels/{channel}/ratio?storeId=` | channel、storeId → BigDecimal 比例 | Feign `RemoteChannelService`；当前比例恒为 1 |
| 订单锁库存调用方 | 订单域直接调用本域契约 `/contract/inventory/lock`（见 §3.3） | — | REST/Feign 由订单域封装 |
| 停售触发渠道下架 | `POST /api/omp/channel-sync/off-shelf` | batchNo/skuId → void | Feign；markStopSale 内 TODO 占位 |

## 3. 我能为其他模块提供的预留接口

### 3.1 Feign 契约（fci-stk-api，`RemoteStkBatchService`，url 占位 `${fci.stk.base-url:http://localhost:9200}`）
| 方法 | 说明 |
|---|---|
| `createBatch(BatchCreateCmd)` | 验收合格行生成批次（PUR 验收调用，返回 BatchSummaryVO：id/batchNo/remainingDays） |
| `stockIn(StockAdjustCmd)` | 批次入库写流水（changeType=1 采购入库 / 11 退货回库） |
| `getInventory(skuId, storeId)` | SKU×门店库存汇总 Map（warehouse/shelf/frozen/available/inTransit/safety） |

### 3.2 REST 内部接口（`/inner/stk/**`，需内部签名头）
同 3.1 三个端点（裸 JSON，无 ApiResult 包装——Feign 端按 VO 直接反序列化）。

### 3.3 业务 REST（`/contract/**`，订单域/收银/渠道同步直接消费）
| 端点 | 说明 |
|---|---|
| `POST /contract/inventory/lock?skuId&storeId&quantity&orderId&orderNo` | 锁定库存（跨批次近效期分摊，BR-16 计划释放）→ `List<LockResult>` |
| `POST /contract/inventory/deduct?orderId&orderNo` | 支付成功扣减（锁定结转已扣减） |
| `POST /contract/inventory/release?orderId&reason` | 取消/超时整单释放 |
| `GET /contract/inventory/sellable?skuId&storeId&channel` | 渠道可售量（BR-10） |
| `POST /contract/waste` | 报损/转制入账（STK_001/002） |
| `GET /contract/batches?skuId&storeId`、`GET /contract/batches/near-expiry?storeId` | 批次查询/临期扫描 |
| `POST /contract/batches/refresh-remaining-days` | 日终效期刷新（定时任务接入点） |
| `GET /contract/batches/{batchNo}/trace`、`GET /contract/batches/{batchNo}/affected-orders` | 批次追溯/召回清单 |
| `POST /contract/batches/{batchNo}/stop-sale` | 停售 |
| `POST /contract/transfers` + `/{transferNo}/approve|ship|receive|diff` | 调拨工作流 |

## 4. 数据库定义调整（相对 docs/sql/04_STK）

调整后 DDL 见本目录 `ddl-adjusted.sql`：
- **移除跨库物理外键 29 个**（t_sku/t_store/t_shelf_position/t_employee/t_approval_record 及 PUR 库三表引用）→ 逻辑外键，列与索引保留
- **保留同库外键 6 个**（inventory_lock→batch、inventory_log→batch、transfer_item→transfer_order/batch、stocktake_item→stocktake、waste_record→batch）
- 实体映射采用对象关联（`@ManyToOne TBatch batch`），与既有 STK 代码一致
- `infra/sql/fci_stk.sql`（Docker 初始化）与 `ddl-adjusted.sql` 结构一致，已验证

## 5. 分表策略声明（当前不分表）

- 当前仅分库（`fci_stk` 独立库），表原样落地；
- 预留分表声明：`t_inventory_log` 为审计与 BI 数据源（唯一无唯一键的大流水表），建议按 `create_time` 月份水平分表（`t_inventory_log_yyyyMM`），路由键 `store_id`，T+1 归档至 FIN 数据集市；`t_inventory_lock` 保留近 90 天热数据。现阶段不实现。

## 6. 已验证链路（2026-12-08）

PUR 验收 → 跨域生成批次 + 库存流水(type=1) + 库存汇总更新 → 批次查询 → 批次追溯（跨域回查 fci-pur：供应商/验收单/采购单全部命中）→ 渠道可售量 → 临期扫描，全链路 PASS。
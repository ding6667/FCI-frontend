# fci-fin 模块说明（FIN 账务与经营分析）

负责范围：支付流水与回调、退款、渠道对账、发票、SKU 成本、BI 指标与经营报表。
库：`fci_fin`（调整版 DDL 见 [docs/ddl/fci_fin.sql](ddl/fci_fin.sql)）。端口 9102，直接 Swagger：`http://localhost:9102/swagger-ui.html`。

## 1. 数据表（7 + 1 张）

设计稿 7 张：`t_payment`、`t_invoice`、`t_reconciliation`、`t_sku_cost`、`t_bi_metric`、`t_rpt_daily_sales`、`t_rpt_batch_waste`。

调整版 DDL 相对设计稿的增量：

1. **`t_reconciliation` 新增 `platform_trade_no VARCHAR(64)`、`trade_time DATETIME`**（含索引 `idx_recon_platform_trade_no`）。设计稿只有订单号，BR-27 要求"订单号＋金额＋时间窗"三要素匹配，缺平台流水号与交易时间无法精确定位，因此补列。
2. **新增 `t_refund_log`**：设计稿的 `t_refund_record` 属订单/售后域，分库后 FIN 不能跨库写入。本表只承担退款幂等键（`uk_refund_log_idempotent_key`）与动作留痕，售后明细仍以订单域为准，两边通过 `pay_no`/`refund_no` 对账。
3. 移除指向其他库（`t_order`、`t_store`、`t_counter`、`t_member`、`t_employee`、`t_approval_record`、`t_sku`、`t_batch`、`t_supplier`、`t_platform` 等）的物理外键，改为逻辑外键；设计稿中 `fk_rpt_daily_sales_metric_version`（INT→BIGINT）本身类型不兼容，导入会报错，调整版一并移除，`metric_version` 保留 INT 口径版本号。

## 2. 我需要的其他模块接口（TODO 占位）

跨模块调用统一走 **OpenFeign + `/inner/**` + 内部签名**（`FeignInnerInterceptor` 出站签名、`InnerAuthFilter` 入站校验，密钥 `fci.inner.secret`）。

### 2.1 订单域 fci-order（尚未落地，见 `remote/RemoteOrderService.java`）

| 方法 | 路径 | 入参 | 出参 | 用途 |
|---|---|---|---|---|
| GET | `/inner/order/pay-info` | `orderId` | `ApiResult<OrderPayInfoDTO>` | 发起支付前校验订单状态与应收 |
| POST | `/inner/order/paid` | `orderId, payNo, amount`（query） | `ApiResult<Void>` | 支付成功后推进订单（等回调驱动） |

`OrderPayInfoDTO{orderId,orderNo,status,receivableAmount,storeId,memberId}`。

调用点（均为 `// TODO(跨模块)`）：
- `PaymentServiceImpl.createPayment` —— 校验订单=待支付且应收一致（BR-01）；渠道预下单/调起参数为演示串；
- `PaymentServiceImpl.handleCallback` —— 成功后调 `payOrder`；
- `PaymentServiceImpl.refund` / `InvoiceServiceImpl.apply` —— 退款回执、开票金额校验。

### 2.2 员工域 fci-employee 审批中心（已存在，见 `remote/RemoteApprovalService.java`）

| 方法 | 路径 | 入参 | 出参 | 用途 |
|---|---|---|---|---|
| POST | `/approvals` | `ApprovalSubmitDTO{bizType,bizNo,amount,reason}` | `ApiResult<String>` | 成本环比涨跌 >20%（BR-14）调价审批 |

调用点：`SkuCostServiceImpl.recordCost` 的 `// TODO(员工域)`，审批通过后回填 `t_sku_cost.approval_id`。

## 3. 我为其他模块提供的接口（已实现）

实现类 `controller/InnerFinController`，契约声明 `api/RemoteFinService`。

| 方法 | 路径 | 请求 | 响应 |
|---|---|---|---|
| GET | `/inner/fin/payments/{payNo}` | `payNo` | `PaymentVO`（渠道、金额、手续费、状态、对账状态） |
| GET | `/inner/fin/sku-costs/latest` | `skuId, storeId` | `SkuCostVO`（最新成本） |
| GET | `/inner/fin/reconciliations/credit-used` | `channel` | `CreditUsedVO{channel,usedAmount,windowDays}`，BR-26 挂账额度 |
| POST | `/inner/fin/reports/daily-sales` | `DailySalesUpsertCmd` | 日销售宽表幂等 upsert（ETL 推送） |
| POST | `/inner/fin/reports/batch-waste` | `BatchWasteUpsertCmd` | 批次损耗宽表幂等 upsert（ETL 推送） |

`/inner/**` 不经过 `@PreAuthorize`，由内部签名过滤器保护。

## 4. 管理端权限码

- 支付：`fin:payment:manage`（发起/退款）、`fin:payment:view`（按订单/流水号查、实收汇总）。`POST /payments/callback` **不校验权限**（平台回调入口，靠验签 + 幂等键）。
- 发票：`fin:invoice:manage`、`fin:invoice:view`
- 对账：`fin:recon:manage`（导入/匹配/差异处置）、`fin:recon:view`（额度查询/分页）
- 成本：`fin:cost:manage`、`fin:cost:view`
- BI：`fin:bi:view`

Swagger 直连时在 Authorize 弹窗填 `X-User-Id` 与 `X-Perms`（逗号分隔）即可通过鉴权；回调接口无需填。

## 5. 错误码（沿用《91_错误码字典》）

- `PAY_001` 支付金额不符、`PAY_002` 重复回调（幂等命中按成功返回）、`PAY_003` 验签失败、`PAY_004` 可退余额不足、`PAY_005` 原流水未成功、`PAY_006` 无支付记录、`PAY_007` 渠道不可用
- `REC_001` 账单重复导入、`REC_002` 无法匹配转人工、`REC_003` 差异原因必填、`REC_004` 挂账超上限
- `INV_001` 发票入参不合法、`INV_002` 发票状态不允许该操作

实现见 `constant/FinErrors`、`constant/FinConstants`。

## 6. 关键实现口径

- 金额一律 `BigDecimal`，比较用 `compareTo`，容差 0.01（BR-01）。
- 回调先落 `callback_json` 再改业务状态，同事务；回调幂等键 `channel:platformTradeNo`。
- 退款不改原流水语义，只累加 `t_payment.refund_amount` 并转 4/5 态；幂等键落 `t_refund_log`。
- 对账匹配只认三要素（订单号＋金额±30 分钟时间窗），补账带 `idempotent_flag=1` 保证幂等；单边差异写 `pool_enter_time` 供"超 3 日转人工"。
- `creditLimitUsed` 只统计未到账（`match_status ∈ {2,5}`、`resolve_time` 为空、近 7 日），与 BI 收入口径分离。

## 7. 运行前置

- MySQL 8：执行 `docs/ddl/fci_fin.sql`（含 BI 指标种子数据）。
- Redis：`fci-security` 的 `InnerAuthFilter` 依赖 `StringRedisTemplate`，未接 Redis 无法启动。
- Nacos：单机直测可关闭 `spring.cloud.nacos.discovery.enabled`。
- JDK 17。

## 8. 遗留 TODO 清单

1. `RemoteOrderService`：支付前订单校验、支付成功推进订单、开票金额校验。
2. `RemoteApprovalService`：成本调价审批回填。
3. 渠道 SDK 验签与预下单/调起参数（当前为演示实现）。
4. 电子发票平台对接（当前维护状态机与留痕）。
5. 系统单边差异（`match_status=3`）的补建逻辑依赖订单域流水，待订单域落地后补齐。

## 9. Docker 运行（推荐）

仓库 `infra/` 已提供团队编排；CRM/FIN 通过叠加文件 `infra/docker-compose.crm-fin.yml` 接入，不改动团队基础编排：

```bash
cd fci-backend
mvn -DskipTests package          # 产出 fci-fin/target/fci-fin.jar
cd infra
docker compose -f docker-compose.yml -f docker-compose.crm-fin.yml up -d --build \
  mysql-shared redis-shared nacos-standalone nacos-init fci-crm fci-fin
```

- MySQL 宿主端口映射为 **3307**（3306 常被本机 MySQL 占用），容器间仍走 `mysql-shared:3306`；
- MySQL 数据卷首次初始化时自动追加执行 `docs/ddl/fci_fin.sql`（含 `CREATE DATABASE IF NOT EXISTS`，可重复导入）；
- 就绪检查：`curl http://localhost:9102/actuator/health`；Swagger：`http://localhost:9102/swagger-ui.html`；
- 重置数据：`docker compose -f docker-compose.yml -f docker-compose.crm-fin.yml down -v`（连同团队库一起重建）。

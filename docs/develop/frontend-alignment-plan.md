# 前端对齐后端 · 专项计划（作业台 8 域 mock→真实 + 交互优化 + 角色验证）

> 范围：`项目文件夹/fci-frontend`（Vue3 + Ant Design Vue + Pinia + Vite）
> 前置事实：后端 9 域已全部实现并推送；网关 `fci-gateway`(9999) 路由齐全：`/api/{employee|crm|fin|stk|store|pur|omp|art|oms}/** → lb://fci-{域}`，`StripPrefix=2`；vite 代理 `/api→9999`、`/auth→9999`。前端请求带 `Authorization: Bearer`，网关校验 JWT + 权限。
> 生成：2026-12-18

## 1. 现状诊断（关键结论）
- **员工域（admin/hr）已接真实后端**：`useAdminStore`/`api/sys.ts`/`api/approval.ts`/`api/auth.ts` 在 `VITE_API_MODE=api` 下走 `/api/employee`、`/auth`，含 401 刷新、权限码判定。
- **作业台业务域 100% 是本地假数据**（与后端脱节）：
  - `useAppStore` 的 `members/batches/orders/inventory` 直接 `import { MEMBERS, BATCHES, ORDERS, INVENTORY } from '@/data/mock'`；收银 `finalizeSale`/`calcTotals` 全本地算，不落后端。
  - `useOperationsStore` + `api/operations.ts` 的收货/调拨/盘点/售后/预约/证照/检查/损耗/冷链**全部 mock 实现**（`clone(...)`、本地伪造单号）。
  - 商品目录、价格、库存、订单、会员、券、支付都未与 art/stk/oms/crm/fin 对接。
- 结论：**“前端对齐”本质 = 把作业台 8 个业务域从 mock 切到真实后端 REST，并把交互按门店角色打磨**。

## 2. 前端页面 ↔ 后端模块 对接矩阵
| 前端页 | 主要数据/操作 | 后端模块（网关前缀） | 关键接口（服务对外 REST，经网关加 /api/{mod}） |
|---|---|---|---|
| PosPage 收银台 | 商品目录、扫码/称重、会员识别、用券、结算、支付、打印小票 | art+stk+store+crm+oms+fin | GET /art/skus（可售）、GET /crm/members/by-phone、POST /crm/coupons:verify、POST /store/weighings、POST /oms/orders、POST /fin/payments |
| OrdersPage 订单 | 订单列表/详情、拣货复秤、派单、签收 | oms | GET /oms/orders、/oms/orders/{no}、POST /oms/pick-tasks/{no}:reweigh、/deliveries:dispatch、/:sign |
| InventoryPage 库存 | 库存看板、补货建议、批次 | stk+pur | GET /stk/inventory、GET /stk/inventory/sellable、GET /pur/suppliers:replenish-suggest |
| ExpiryPage 临期 | 临期批次、折价、报损、转果切 | stk+art | GET /stk/batches:near-expiry、POST /art/prices/near-expiry-discount、POST /stk/waste-records、/stk/batches/{no}:stop-sale |
| MembersPage 会员 | 会员列表/详情、注册、发券、积分 | crm | GET /crm/members、POST /crm/members、GET /crm/members/{id}:asset、POST /crm/coupons:issue |
| AfterSalesPage 售后 | 售后受理、定责、赔付 | oms+fin+crm | POST /oms/after-sales、/:assess、/:compensate、POST /fin/payments/{payNo}:refund |
| PickupPage 自提/预约 | 预约、到货通知、核销 | oms/store | （预留，映射预约/自提） |
| ReceivingPage 收货 | 收货单、验收、拒收 | pur+stk | POST /pur/goods-receipts、POST /stk/batch/stock-in |
| TransferPage 调拨 | 申请、审批、出库、收货、差异 | stk | POST /stk/transfers、/:ship、/:receive、/:diff |
| StocktakePage 盘点 | 盘点单、录入、差异 | stk | GET /stk/stocktakes（预留） |
| LedgerPage 台账 | 损耗台账、冷链、证照 | stk+store | GET /stk/waste-records、/store/licenses |
| DashboardPage 看板 | 经营指标 | fin(BI)+各域 | GET /fin/reports/metrics/{code} |
| admin/*、hr/* | 员工/角色/权限/审批/HR | employee | 已接真实 |

> 说明：后端部分内部端点（/inner/**）供服务间调用，前端应只用对外 REST（@PreAuthorize 保护）。前端需按登录角色权限码显隐菜单/按钮。

## 3. 交互优化原则（按用户要求落地为验收标准）
1. **输入最小**：能带出就默认带出（登录门店、当前班次、默认渠道、最近价），必填项尽量少；扫码/称重/选择代替手输。
2. **能不手动就不手动**：列表自动加载、操作后自动刷新、金额/差额自动算、审批状态自动回填，不要求用户重复录入或刷新。
3. **一页一职能**：一个业务不拆多页（如收银=一页完成扫码→称重→会员→券→支付→小票）；一页不堆多个不相关职能（复杂功能用抽屉/弹窗/分步，不新开菜单）。
4. **提示一眼看懂**：错误用业务大白话（“该手机号已注册，请直接识别会员”），成功给下一步指引（“已提交店长审批 AP…，通过后自动生效”），危险操作二次确认，禁用/无权限说明原因。
5. **角色适配**：菜单与操作按权限码显隐；越权给明确 403 提示而非静默。

## 4. 执行分波（每波可独立验证、可回滚）
- **W1 前端 API 底座 + 只读数据接后端**：新增 `src/api/bizClient.ts`（多域统一请求，复用 token/401 刷新）+ 各域 `api/biz/{art,stk,oms,crm,store,omp,fin}.ts`；`useAppStore`/`useOperationsStore` 的**列表类数据**改为 `onMounted` 从后端加载（带 loading/空态/错误兜底，`VITE_API_MODE=mock` 仍可演示）。
- **W2 写操作接后端**：结算下单、称重、报损、折价、调拨、收货、售后、发券、盘点等 POST 对齐后端接口；金额/单号/状态以服务端返回为准。
- **W3 交互优化**：按 §3 逐页精简输入、自动带出、自动刷新、文案与二次确认。
- **W4 角色 e2e 走查**：启动全套服务，按角色矩阵逐条真实操作验证交互与提示。
- 验收：`npm run typecheck` + `npm run build` 通过；W1-W3 各页无 mock 假数据残留（mock 仅作离线兜底）；W4 各角色关键链路走通且提示正确。

## 5. 角色验证矩阵（W4 用）
| 角色（账号） | 关键操作 | 期望交互/提示 |
|---|---|---|
| 管理员 1005 | 员工/角色/权限/审批/日志 | 全菜单可见；增删改即时刷新；越权提示明确 |
| 店长 1001 | 门店看板、折价/报损/退款审批、采购下单、日结、排班 | 审批一键通过/驳回并回写；下单超额度自动提示走审批 |
| 值班经理 1003 | 收银、交接班、日结差异、收货验收 | 交接班/日结自动汇总实收分渠道；差异超阈自动提示走审批 |
| 库管 1004 | 库存、批次、临期、报损、调拨、盘点 | 临期自动列出；报损/调拨带审批状态；盘点差异自动算 |
| 收银 1010 | 收银 POS、称重、会员识别、用券、退款 | 扫码/称重即加行；会员按手机自动识别；券自动列可用 |
| 人事 1017 | 排班、考勤、请假、证照、档案 | 排班冲突即时提示；请假/证照到期预警 |
| 顾客/会员 | 线上下单、支付、售后退款、积分券 | 下单锁库存不超卖；支付成功即扣库/发分；退款到账提示清楚 |

## 6. 环境前置（W4 必需）
基础设施（Docker）：Nacos(8848,fci-dev)、MySQL(fci_retail)、Redis、RabbitMQ(5672/15672)。业务：`gateway(9999)/auth(9000)/employee(9100)/crm(9101)/fin(9102)/stk(9200)/store(9300)/pur(9301)/omp(9400)/art(9500)/oms(9600)` 本地 java -jar；前端 `npm run dev`(5173)。各服务需注册到 Nacos 供网关 lb 解析。

## 7. 风险与说明
- 前端字段与后端 DTO 存在命名/枚举差异（如金额单位、状态码），需 normalize 层适配。
- 部分后端能力仍为“降级/预留”（补偿发券 issueCoupon 已有、AI/ETL 等），前端应对“暂未开通”给明确提示而非报错。
- 交互优化属设计向工作，需结合真实数据与角色走查迭代，建议 W1→W4 逐波交付、不要一次性大改。
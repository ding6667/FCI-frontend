# 前后端全量差异审计（2026-12-19）

> 基准：`信息系统设计/2611378-5整改/2611378-5需求规格说明书.docx`（11 子系统）+ `实验/实验四产物/接口契约/93_签名级契约.md`（108 接口方法）
> 对象：前端 `项目文件夹/fci-frontend`（Vue3）↔ 后端 `项目文件夹/fci-backend`（9 业务域）

## 0. 判定口径
- 「对齐」指：前端页面动作 → 后端对外 REST（@PreAuthorize 保护）路径/方法/请求体一致，且数据真实落库。
- 区分两类差异：**A 前端未接/半接**（可纯前端修）、**B 后端降级/占位 TODO**（需后端补，或属设计降级不在代码范围）。

## 1. 前端 × 后端 逐页接入差异（A 类）

| 页面/模块 | 数据来源现状 | 应有的真实对接 | 差异级别 |
|---|---|---|---|
| 登录/员工/角色/权限/审批/HR(admin/*,hr/*) | api/sys·hr·approval·auth（真实） | — | ✅ 已对齐 |
| 列表只读(会员/商品/库存/批次/订单) | App.vue 登录后 `refreshBizData()` 调 biz/* 真实拉取，失败兜底 mock | — | ⚠️ 半(仅登录时刷一次、无二次刷新、失败静默兜底) |
| 运营写(收货/调拨/盘点/售后/预约/检查/证照/交接班) | useOperationsStore→operationsApi（withRemote 真实+fallback，路径已修） | — | ✅ 已接(失败回退 mock) |
| **PosPage 收银结算** | `finalizeSale` **纯本地**：calcTotals 本地算、不建订单、不支付、不扣减/锁定库存、不写积分 | POST /oms/orders、POST /fin/payments、POST /stk/contract/inventory/deduct、POST /crm/members/{id}/points | ❌ **未接(最严重)** |
| **商品目录(Pos/ProductGrid/WeighCard/Pickup/Receiving/Transfer)** | `PRODUCTS from @/data/mock` 本地常量 | GET /art/skus（可售） | ❌ 未接 |
| **会员发券/注册(useAppStore.issueCoupon/registerMember)** | 本地改数组，不调后端 | POST /crm/coupons/{id}/issue、POST /crm/members | ❌ 未接 |
| **订单推进/拣货复核(advanceOrder/confirmPick)** | 本地改状态 | POST /oms/deliveries/{no}/dispatch·arrive、POST /oms/pick-tasks/{no}/submit | ❌ 未接 |
| **补货(confirmReplenish)** | 本地改库存 transit | PO/pur 采购建议/下单 | ❌ 未接 |
| 临期折价/报损(applyBatchDiscount/Disposition) | 审批走真实(employee)，但折价不调 art 定价、报损不调 stk waste | POST /art/prices/near-expiry-discount、POST /stk/waste-records | ⚠️ 半(只有审批真实) |
| 台账/看板/售后列表/券(POS_COUPONS) | mock 常量/列表 | GET /stk/waste-records、GET /fin/reports/metrics/{code}、GET /crm/coupons… | ⚠️ 未接(只读) |

> 结论 A：**9 个核心写/读面未接真实后端**（POS 结算、商品目录、发券注册、订单推进、补货、折价落库、报损落库、看板、券）。

## 2. 后端降级/占位 TODO 分布（B 类，共 101 处）

| 模块 | 处数 | 典型降级点（核心） |
|---|---|---|
| fci-fin | 26 | 支付渠道预下单/验签/退款回执、电子发票平台、BI 宽表 ETL、SKU 成本涨幅审批 |
| fci-oms | 14 | 赔付发放(FIN/CRM)、售后定责批次追溯、配送运力(OMP)、拣货路径/等价替换(ART)、退款原路/退券/扣积分 |
| fci-crm | 14 | 营销预算审批、发券失败重试、注销校验未完成订单 |
| fci-art | 14 | 供应商校验(PUR)、会员价(CRM)、临期批次校验(STK)、改价审批 |
| fci-stk | 12 | 临期阈值(ART)、渠道比例(OMP)、报损审批、调拨审批额度 |
| fci-pur | 11 | 采购审批、销量因子(ART)、天气/活动(STORE) |
| fci-omp | 4 | SKU 档案(ART)、评价转工单(OMS) |
| fci-store | 3 | SKU 单价校验(ART)、离线校验 |
| fci-employee | 3 | bizId 占位（设计如此，非缺陷） |

> 结论 B：核心交易链的**跨模块副作用**（支付→扣库→积分/发券、售后→退款→退券扣分、审批→业务回写）多为占位；**外部平台对接（微信/支付宝/电子发票/快递运力）属设计降级**，无三方凭证无法在代码层真正完成。

## 3. 需求 11 子系统 × 后端模块覆盖矩阵

| 需求章 | 后端模块 | 覆盖状态 |
|---|---|---|
| 3 商品管理 | fci-art | 基本覆盖（图片/详情、部分校验 TODO） |
| 4 订单交易 | fci-oms | 基本覆盖（跨域副作用 TODO） |
| 5 会员管理 | fci-crm | 基本覆盖（注销校验订单 TODO） |
| 6 门店运营 | fci-store | 基本覆盖（部分校验 TODO） |
| 7 供应链采购 | fci-pur | 基本覆盖（审批/因子 TODO） |
| 8 营销活动 | fci-crm(marketing/coupon) | 基本覆盖（预算审批 TODO） |
| 9 库存管控 | fci-stk | 基本覆盖（阈值/比例 TODO） |
| 10 商务智能 | fci-fin(Bi) | 基本覆盖（宽表 ETL TODO） |
| 11 用户行为采集 | **无对应模块** | ❌ 缺失（需确认是否二期/设计范围外） |
| 2 系统/员工 | fci-employee | 覆盖 |

## 4. 交付路线（分波，每波可独立验收）

- **W1 前端核心写操作接真实后端（最高优先）**：POS 结算→建单+支付+扣库+积分；商品目录改用 art/skus；发券/注册接 crm；订单推进/拣货接 oms；补货接 pur/stk。验收：前端 0 处 `PRODUCTS/POS_COUPONS` 直连 mock；关键链路走真实接口。
- **W2 只读面去 mock**：看板接 fin BI、台账接 stk、售后列表接 oms、券接 crm。验收：各列表走真实且空态/错误兜底。
- **W3 后端核心交易链副作用收口**：支付→扣减、退款→退券扣积分、售后定责→批次追溯、审批→业务回写（在现有 TODO 中挑 P0）。
- **W4 校验与联调**：`npm run build` + 后端 `mvn install` 通过；逐角色 e2e（1005/1001/1003/1004/1010/1017）。
- **W5 外部平台对接**：微信/支付宝/电子发票/运力——**需三方凭证，标注设计降级，不在本轮代码交付范围**。

## 5. 明确不在代码交付范围（需你确认）
- 真实支付/开票/物流平台对接（无凭证、需资质）。
- 需求第 11 章「用户行为数据采集」后端模块（当前无实现）。
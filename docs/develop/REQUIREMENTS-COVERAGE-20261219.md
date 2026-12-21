# 需求功能点全量覆盖矩阵（2026-12-19）

> 基线：`2611378-5需求规格说明书.docx` 11 子系统共 **74 个功能点（REQ）**。
> 口径：**功能必须全部有、且真实可用**；实现可结合现实（三方对接降级、离线 mock 仅兜底）。状态为初判，按域核验后修正。
> 状态：🟢已实现可用　🟡部分/降级　🔴缺失（后端无接口或前端无入口）

## 第3章 商品管理（fci-art，8）
| REQ | 功能 | 后端承载 | 前端 | 初判 |
|---|---|---|---|---|
| PROD-001 商品档案 | /products,/skus CRUD | 无维护页(仅读) | 🟡 |
| PROD-002 分类目录 | /categories | 无维护页 | 🟡 |
| PROD-003 果品分级 | /art/grade-standards,分类效期天数 | 无 | 🟡 |
| PROD-004 散称计量 | sku 计量字段+store/weighings | POS称重需接 | 🟡 |
| PROD-005 价格体系 | /prices,/prices/calc,/price-plans | POS读价🟢 | 🟢 |
| PROD-006 上下架 | /products|/skus/{id}/on-shelf | 无 | 🟡 |
| PROD-007 加工品/组合装 | 无接口 | 无 | 🔴 |
| PROD-008 档案变更追溯 | operation-log(粗) | 无 | 🔴 |

## 第4章 订单交易（fci-oms，14）
| REQ | 功能 | 后端 | 前端 | 初判 |
|---|---|---|---|---|
| ORDER-001 浏览下单 | POST /orders | POS(接线中) | 🟡 |
| ORDER-002 在线支付 | fin /payments(降级) | POS(接线中) | 🟡 |
| ORDER-003 履约方式 | DeliveryCreateCmd | 需接 | 🟡 |
| ORDER-004 平台订单接入 | omp /platform-orders:resolve | 无 | 🟡 |
| ORDER-005 受理分派 | /orders+|deliveries dispatch | 本地 | 🟡 |
| ORDER-006 库存锁定释放 | stk /contract/inventory/lock|release | 需接 | 🟡 |
| ORDER-007 拣货称重补差 | /pick-tasks/{no}/submit | 本地confirmPick | 🟡 |
| ORDER-008 配送调度签收 | /deliveries/*(运力降级) | 本地advanceOrder | 🟡 |
| ORDER-009 自提核销 | /orders/{no}/pickup-verify | 需接 | 🟡 |
| ORDER-010 缺货替换 | PickTask 等价替换TODO | 无 | 🔴 |
| ORDER-011 退货退款回收 | /refunds,/after-sales(降级) | 售后台账mock | 🟡 |
| ORDER-012 赔付 | /compensations | 需接 | 🟡 |
| ORDER-013 客诉工单定责 | /after-sales/{id}/handle(定责TODO) | 需接 | 🟡 |
| ORDER-014 订单评价 | omp /reviews | 无 | 🟡 |

## 第5章 会员管理（fci-crm，7）
| REQ | 功能 | 后端 | 前端 | 初判 |
|---|---|---|---|---|
| MEMBER-001 注册 | POST /members | registerMember本地 | 🟡 |
| MEMBER-002 信息管理 | PUT /members/{id} | 部分 | 🟡 |
| MEMBER-003 等级成长 | /members/{id}/level,/levels | 读🟢 | 🟢 |
| MEMBER-004 积分 | /members/{id}/points | POS本地 | 🟡 |
| MEMBER-005 储值余额 | **无接口** | 无 | 🔴 |
| MEMBER-006 画像分群 | marketing tags/crowd | 无 | 🟡 |
| MEMBER-007 沉睡召回 | outreach-tasks | 无 | 🟡 |

## 第6章 门店运营（fci-store+employee，8）
| REQ | 功能 | 后端 | 前端 | 初判 |
|---|---|---|---|---|
| STORE-001 称重计价 | store /weighings | WeighCard本地 | 🟡 |
| STORE-002 收银结算 | store+oms+fin | POS(接线中) | 🟡 |
| STORE-003 店内退换 | oms /after-sales | 需接 | 🟡 |
| STORE-004 预订自提 | store /reservations | operationsApi🟢 | 🟢 |
| STORE-005 交班日结 | /settlements,/shifts | operationsApi🟢 | 🟢 |
| STORE-006 证照食安 | /store-licenses,/food-safety-ledgers | operationsApi🟢 | 🟢 |
| STORE-007 员工权限 | employee | admin🟢 | 🟢 |
| STORE-008 排班考勤薪酬 | employee hr(+薪酬三期) | hr🟢(薪酬缺) | 🟡 |

## 第7章 供应链采购（fci-pur，8）
| REQ | 功能 | 后端 | 前端 | 初判 |
|---|---|---|---|---|
| SCM-001 补货建议 | /purchase-orders/replenish-suggestions | confirmReplenish本地 | 🟡 |
| SCM-002 询价比价 | 无 | 无 | 🔴 |
| SCM-003 采购订单 | /purchase-orders | 无采购页 | 🟡 |
| SCM-004 到货预约 | 无 | 无 | 🔴 |
| SCM-005 到货验收定级 | /goods-receipts/receive | operationsApi🟢(定级TODO) | 🟡 |
| SCM-006 供应商档案评估 | /suppliers | 无 | 🟡 |
| SCM-007 退供索赔 | 无明确 | 无 | 🔴 |
| SCM-008 供应商对账 | pur+fin 部分 | 无 | 🔴 |

## 第8章 营销活动（fci-crm，7）
| REQ | 功能 | 后端 | 前端 | 初判 |
|---|---|---|---|---|
| MKT-001 券模板预算 | /coupons | 无管理页 | 🟡 |
| MKT-002 发放领取 | /coupons/{id}/issue,:usable | issueCoupon本地 | 🟡 |
| MKT-003 核销退回 | /coupons/verify,/rollback | POS用券需接 | 🟡 |
| MKT-004 促销配置(满减/秒杀/拼团) | art /promotions(仅基础) | 无 | 🟡 |
| MKT-005 渠道投放 | omp /channels | 无 | 🟡 |
| MKT-006 社群团购分佣 | 无 | 无 | 🔴 |
| MKT-007 活动复盘 | fin BI/marketing stats | 无 | 🟡 |

## 第9章 库存管控（fci-stk，9）
| REQ | 功能 | 后端 | 前端 | 初判 |
|---|---|---|---|---|
| INV-001 批次入库 | /batches | Receiving🟢 | 🟢 |
| INV-002 效期监控 | /contract/batches/near-expiry | Expiry需接 | 🟡 |
| INV-003 临期处置 | art折价+stk waste/stop-sale | 半 | 🟡 |
| INV-004 报损 | /waste-records | 本地改→需落库 | 🟡 |
| INV-005 盘点差异 | /stocktakes | operationsApi🟢 | 🟢 |
| INV-006 库存调拨 | /contract/transfers | operationsApi🟢 | 🟢 |
| INV-007 隔离召回 | /batches/{no}/stop-sale,affected-orders | 无 | 🟡 |
| INV-008 可售量 | /contract/inventory/sellable+omp | 无 | 🟡 |
| INV-009 冷链监控 | 无 | 无 | 🔴 |

## 第10章 商务智能（fci-fin，8）
| REQ | 功能 | 后端 | 前端 | 初判 |
|---|---|---|---|---|
| BI-001 多渠道对账 | /reconciliations | 无 | 🟡 |
| BI-002 成本毛利 | /sku-costs,/bi | 无 | 🟡 |
| BI-003 费用分摊 | 无明确 | 无 | 🔴 |
| BI-004 经营看板 | /bi/dashboard,/reports/metrics | Dashboard需接 | 🟡 |
| BI-005 异常下钻 | /reports/metrics/{code}:drill | 无 | 🟡 |
| BI-006 周期报表 | /bi | 无 | 🟡 |
| BI-007 开票 | /invoices(平台降级) | 无 | 🟡 |
| BI-008 预测预警 | 无 | 无 | 🔴 |

## 第11章 行为采集（无专模块，5）
| REQ | 功能 | 后端 | 前端 | 初判 |
|---|---|---|---|---|
| BEHAV-001 事件采集 | 无(可由MQ/埋点补) | 无 | 🔴 |
| BEHAV-002 事件标准化 | 无 | 无 | 🔴 |
| BEHAV-003 标签计算 | crm tags(部分) | 无 | 🟡 |
| BEHAV-004 数据供给BI | fin ETL(TODO) | 无 | 🔴 |
| BEHAV-005 合规授权 | 无 | 无 | 🔴 |

## 汇总（初判）
- 🟢 已实现可用：约 12 项
- 🟡 部分/降级（后端有接口、前端未接或副作用未闭环）：约 45 项
- 🔴 缺失（后端无接口或功能空缺）：约 17 项（PROD-007/008、MEMBER-005、ORDER-010、SCM-002/004/007/008、MKT-006、INV-009、BI-003/008、BEHAV-001/002/004/005 等）

## 分波交付计划
- **W1（进行中）**：收银主链真实落库（POS 结算/商品/会员识别/支付/扣库/积分）——覆盖 ORDER-001/002/006、STORE-001/002、MEMBER-001/004、MKT-002/003 的核心。
- **W2**：订单履约链（拣货/派单/签收/自提/退换/赔付）、会员(注册/信息/积分/发券)、库存(临期/报损/召回/可售量)前端接真实后端。
- **W3**：补 🔴 缺失后端能力（储值、缺货替换、询价、退供索赔、供应商对账、社群团购、冷链、费用分摊、预测、行为采集）+ 补前端入口。
- **W4**：BI 看板/对账/报表/开票前端接线；商品/营销/采购管理页补前端入口。
- **W5**：全量 `mvn install`+`npm run build` 通过；逐角色本机 e2e；输出交付说明。
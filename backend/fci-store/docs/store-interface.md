# STORE 门店运营与收银 — 对外接口契约文档

> 口径：本文件为 STORE 模块（`fci-store` / `fci-store-core` / `fci-store-api`）对外接口说明文档。
> 依据：`design.md` §2.4 权威设计契约 C-AUTH-DESIGN@1（revision 2，取代 §2.2 中服务名/方法签名/REST/错误码定义），以及 §2.2 C-STORE-API@1、C-STORE-MODEL@1、C-COMMON@1、C-SWAGGER@1、C-CROSS-TODO@1、C-DB-ROUTING@1。
> 源文档：`接口契约/93_签名级契约.md`、`接口契约/SettlementService.md`、`接口契约/92_REST接口一览.md`（第 31–40 条）、`接口契约/91_错误码字典.md`（STR_ 码段）。
> 定位：说明本模块**消费**的外部接口、**权威服务契约**、对外 Feign 契约、所需 DTO 字段、Feign 传递方式与签名头、**REST 动作路径与 STR_ 错误码**，并列明尚不存在的其他模块接口 TODO 占位与降级规则。
> 纪律：本文件只描述契约，不含实现细节；`docs/sql/**` 由 R12 文档任务维护，其余任务不得修改。

---

## 1. 文档边界

| 项 | 说明 |
| --- | --- |
| 本模块定位 | 门店运营与收银域：门店档案、证照台账、食安台账、收银台/班次/交接、称重计价、日结单、店内预订 |
| 对外形态 | ①REST 动作端点（见 §7，如 `/stores/{storeId}`、`/shifts:schedule`、`/weighings`、`/settlements:daily`）；②对 OMP / 其他模块暴露 Feign 契约 `fci-store-api`（`findBrief` / `findBriefs` / `findDelivery`） |
| 服务契约 | **3 个权威服务**：`StoreService`、`ShiftService`、`SettlementService`（既有 `ReservationService` 表级 CRUD 保留） |
| 契约基线 | 端口 9300，库 `fci-store`，Feign 契约模块 `fci-store-api` |
| 不在范围 | 不跨服务直连其他服务数据库；不新增网关路由；不改 `fci-common` / `fci-security` / `fci-auth` / `fci-gateway` / `fci-employee` / `fci-bom` 下任何文件 |

---

## 2. 本模块消费的外部接口清单

调用方（STORE）在运行期对外部模块的依赖，全部经 Feign / REST 声明，不直连数据库。

| 外部模块 | 方法与返回结构 | 传递方式 | 当前状态 | 降级规则 |
| --- | --- | --- | --- | --- |
| ART 商品 | `GET /inner/art/sku/{skuId}` → `SkuInfo(skuId, skuName, unitPrice, spec)` | Feign，`fci-store-api` 声明 | **未接入** | TODO 占位；价差判定跳过，保留状态 1 |
| STK 库存 | `GET /inner/stk/available?skuId=&storeId=` → `AvailableQty(skuId, storeId, availableQty, batchId)` | Feign | **未接入** | TODO 占位；`total_available` 取 0 |
| OMS 订单 | `GET /inner/oms/order/{orderId}` → `OrderBrief(orderId, orderAmount, status)` | Feign | **未接入** | TODO 占位；只存外键 ID 与本地快照值 |
| CRM 会员 | `GET /inner/crm/member/{memberId}` → `MemberBrief(memberId, nickname, phone)` | Feign | **未接入** | TODO 占位；列表只回 ID |
| SYS 员工 | `GET /inner/employee/brief?ids=` → `List<EmployeeBrief(id, empName)>` | Feign | 已有 `fci-employee-api` `RemoteEmployeeService` | 接入时直接复用，缺失则列表只回 ID |

> 上述未接入接口一律在调用点以 `// TODO 跨模块 <模块>：<方法与返回结构>` 注释占位，**禁止**创建未实现的 Feign 接口或 Spring Bean（见 §8）。

---

## 3. 权威服务契约（C-AUTH-DESIGN@1）

> 包路径：设计文档 `com.fruitretail.service.store.*` 在 fci 工程落为 `com.fci.store.service`，类名与方法签名逐字沿用。本契约取代 §2.2 C-STORE-WEB@1 中的服务名/方法签名定义；DTO 规范、分页、软删、事务继续有效。

### 3.1 StoreService

| 方法签名 | 关键语义 | 主要错误码 |
| --- | --- | --- |
| `StoreVO getStore(Long storeId)` | 按 ID 取门店档案（含配送与自提能力标记）；只读 | `STR_001` 门店不存在或已停业 |
| `List<StoreVO> listOpenStores(BigDecimal longitude, BigDecimal latitude, Integer radiusKm)` | 按坐标返回附近营业门店（`status=1` 才返回，按距离与配送能力排序） | — |
| `void updateBusinessStatus(Long storeId, Integer status, String reason, Long operatorEmpId)` | 变更营业状态；权限 `store:status:update`；联动 `ChannelSyncService` 关闭该店线上可售 | — |
| `LicenseCheckVO checkLicenses(Long storeId, LocalDate bizDate)` | 证照与食安台账齐证检查，返回缺证与到期预警清单；只读 | — |

> 保留既有 Feign 只读方法 `findBrief` / `findBriefs` / `findDelivery`（外部契约已冻结，见 §4）。

### 3.2 ShiftService

| 方法签名 | 关键语义 | 主要错误码 |
| --- | --- | --- |
| `String schedule(ShiftScheduleCmd cmd)` | 按「收银台＋日期＋班次」排定唯一负责人；写 `t_counter_shift`（`uk_counter_shift`）与 `t_cashier_shift_detail`（联合唯一）；返回排班号 | `STR_007` 收银台未排班 |
| `void handover(HandoverCmd cmd)` | 交接班登记，锁钱箱与未完结单据；前置本班日结（`t_shift_handover.status`） | `STR_004` 存在未日结班次 |
| `EmployeeVO currentCashier(Long counterId, LocalDate shiftDate, String shiftTime)` | 查某收银台某班次当班收银员；只读 | `STR_007` 收银台未排班 |
| `void changeShift(Long shiftId, Long newEmpId, String reason, Long approvalId)` | 临时换班；`t_counter_shift.status → 2-换班`，新增明细行，写审批单 | — |

### 3.3 SettlementService

| 方法签名 | 关键语义 | 主要错误码 |
| --- | --- | --- |
| `WeighingVO recordWeighing(WeighCmd cmd)` | 称重计价并留证：`net_weight = gross − tare`，`calc_amount` 按 BR-01 舍入；写 `t_weighing_record` | `STR_002` 皮重大于毛重 |
| `BigDecimal manualReweigh(Long weighId, BigDecimal netWeight, Long approvalId)` | 手工改重：只**追加**一行 `weigh_source=4`，原行不 UPDATE；缺审批必须拒绝；返回金额差额 | `STR_003` 手工改重未审批 |
| `DailySettlementVO dailySettle(Long storeId, LocalDate bizDate)` | 日结与长短款分级；按 `diff_level` 判定树生成日结单；重跑幂等覆盖 | `STR_004` 存在未日结班次 |
| `void handleDiff(Long settlementId, String reason, Long approverEmpId)` | 长款/短款差异处置：写 `diff_reason`、`checker_emp_id`、`sign_time`，推进状态 | `STR_005` 差异原因必填 |
| `boolean offlineSettleAllowed(Long storeId)` | 离线收银准入判定（离线时长 ≤ 2h 且缓存券与价格未过期）；只读 | `STR_006` 离线收银超时 |

> 既有 `ReservationService`（`t_reservation` 表级 CRUD）保留，不属本次权威服务重定义范围。

### 3.4 业务语义（逐字对齐）

- **日结 `dailySettle`**：重跑同一 `(storeId, counterId, bizDate, cashierEmpId)` **覆盖**旧记录（幂等），不报冲突；前置「当日 `t_shift_handover` 全部 `status=1`」否则 `STR_004`。
- **称重**：`net_weight = gross − tare`，皮重 > 毛重 → `STR_002`；`manualReweigh` 只**追加**一行 `weigh_source=4`，原行不 UPDATE，缺审批 → `STR_003`。

---

## 4. 本模块对外提供的 Feign 契约（C-STORE-API@1，冻结）

### 4.1 既有契约（不删不改签名）

```java
// com.fci.store.api.dto
public record StoreBrief(Long id, String storeCode, String storeName) {}
public record StoreBriefResponse(String code, String message, StoreBrief data) {}
public record StoreBriefListResponse(String code, String message, List<StoreBrief> data) {}

// com.fci.store.api.service
@FeignClient(contextId = "remoteStoreService", name = "fci-store",
             path = "/inner/store", url = "${fci.store.base-url}")
public interface RemoteStoreService {
    @GetMapping("/brief")
    StoreBriefResponse brief(@RequestParam("id") Long id);

    @GetMapping("/briefs")
    StoreBriefListResponse briefs(@RequestParam("ids") List<Long> ids);
}
```

### 4.2 新增契约（逐字）

```java
// com.fci.store.api.dto
public record StoreDelivery(Long id, String storeCode, String storeName,
                            java.math.BigDecimal longitude, java.math.BigDecimal latitude,
                            Integer supportsDelivery, String businessHours) {}
public record StoreDeliveryResponse(String code, String message, StoreDelivery data) {}

// com.fci.store.api.service.RemoteStoreService 追加
@GetMapping("/delivery")
StoreDeliveryResponse delivery(@RequestParam("storeId") Long storeId);
```

### 4.3 core 端实现契约

- `InnerStoreController`：`@GetMapping("/delivery")` → `public ApiResult<StoreDelivery> delivery(@Parameter(description="门店ID", example="1") @RequestParam("storeId") Long storeId)`；既有 `GET /brief`、`GET /briefs` 保持不变。
- 交付实现映射到冻结 Feign 方法 `findBrief` / `findBriefs` / `findDelivery`：`findDelivery(Long id)` 用 `storeRepository.findById(id)` 映射，未命中返回 `null`。

> 该端点属 `/inner/**`，由 `fci-security` 的 `InnerAuthFilter` 校验签名与 nonce；只读、无事务、幂等。

### 4.4 对外预留接口清单

| 能力 | 方法签名（冻结） | 状态 |
| --- | --- | --- |
| 门店简要查询 | `RemoteStoreService.brief(Long id)` / `briefs(List<Long> ids)` | 已实现 |
| 门店配送信息 | `RemoteStoreService.delivery(Long storeId)` → `StoreDeliveryResponse` | 本次新增 |

---

## 5. 所需 DTO 字段

### 5.1 冻结 Feign 契约 DTO

| DTO | 字段 | 类型 | 说明 |
| --- | --- | --- | --- |
| `StoreBrief` | `id` / `storeCode` / `storeName` | Long / String / String | 门店简要标识 |
| `StoreDelivery` | `id` | Long | 门店 ID |
| | `storeCode` / `storeName` | String | 门店编码 / 名称 |
| | `longitude` / `latitude` | BigDecimal | 经纬度（配送范围计算用，可为 null） |
| | `supportsDelivery` | Integer | 是否支持配送（0/1） |
| | `businessHours` | String | 营业时段（如 `07:30-22:00`） |
| `StoreDeliveryResponse` | `code` / `message` / `data` | String / String / StoreDelivery | 统一响应壳；成功 `code="0"` |

### 5.2 权威服务新增 DTO（逐字，C-AUTH-DESIGN@1）

> 字段与 DDL 列一一对应并转 camelCase，全部 `@Schema(defaultValue/example)`。

| DTO | 关键字段 | 说明 |
| --- | --- | --- |
| `StoreVO` | `id` / `storeCode` / `storeName` / `region` / `address` / `longitude` / `latitude` / `supportsDelivery` / `supportsPickup` / `businessHours` / `status` 等 | 门店档案视图，对应 `t_store` 列 |
| `LicenseCheckVO` | 缺证清单、到期预警清单 | 齐证检查结果 |
| `ShiftScheduleCmd` | `counterId` / `storeId` / `shiftDate` / `shiftTime` / `cashierEmpId` / `scheduledBy` | 排班入参 |
| `HandoverCmd` | `counterId` / `storeId` / `shiftDate` / `shiftTime` / `fromEmpId` / `toEmpId` / `handoverCash` / `ticketNoList` / `checkerEmpId` | 交接班入参 |
| `EmployeeVO` | `empId` / `empName` / `empNo` | 本地最小员工投影（实际数据源 TODO SYS） |
| `WeighCmd` | `storeId` / `counterId` / `orderId` / `skuId` / `batchId` / `grossWeight` / `tareWeight` / `unitPrice` / `scaleNo` / `operatorEmpId` | 称重计价入参 |
| `StoreStatusCmd` | `storeId` / `status` / `reason` / `operatorEmpId` | 门店营业状态变更入参 |

### 5.3 统一响应与分页（C-COMMON@1，消费方 OMP 依赖）

| 类 | 关键成员 |
| --- | --- |
| `com.fci.common.api.ApiResult<T>` | `ok(T data)` / `ok()` / `fail(String code, String message)`；JSON 字段 `code`/`message`/`data`/`traceId`，成功 `code="0"` |
| `com.fci.common.api.PageResult<T>` | `of(List<T> records, long total, long pageNum, long pageSize)` / `empty(long pageNum, long pageSize)`；字段 `records`/`total`/`pageNum`/`pageSize`/`pages`，`pageNum` 从 1 起 |
| `com.fci.common.entity.AuditEntity` | `createTime` / `updateTime` / `isDeleted`（默认 0） |
| `com.fci.common.entity.CreateOnlyEntity` | 仅 `createTime` |
| `com.fci.common.exception.BizException` / `ErrorCode` | 业务异常与错误码枚举（禁止新增枚举常量） |

---

## 6. Feign 传递方式与签名头

### 6.1 传递方式

- Feign 契约在 `fci-store-api` 声明，`@FeignClient` 的 `url` 取自配置 `fci.store.base-url`，`path` 为 `/inner/store`；调用方（OMP）经注册中心定位 `fci-store`（端口 9300）。
- 出站请求由 `fci-security` 的 `FeignInnerInterceptor` 自动附加内部签名头；业务身份头由上游网关透传（`X-User-Id` / `X-User-Name` / `X-Store-Id` / `X-Perms`）。

### 6.2 签名头（`InnerSignature` 常量，逐字）

| Header | 常量名 | 值 / 说明 |
| --- | --- | --- |
| `X-Inner-Service` | `HEADER_SERVICE` | 调用方服务名 |
| `X-Inner-Ts` | `HEADER_TS` | 时间戳（epoch 秒），窗口 ±300s |
| `X-Inner-Nonce` | `HEADER_NONCE` | 随机 UUID，Redis 去重（TTL 5 分钟） |
| `X-Inner-Sig` | `HEADER_SIG` | 签名：`Base64(HmacSHA256(service|method|path|ts|nonce, secret))` |

> 签名算法口径：`payload = service + "|" + method.toUpperCase() + "|" + path + "|" + ts + "|" + nonce`；`secret` 取 `fci.inner.secret`。校验失败统一 `403`（`COMMON_503`），由 `InnerAuthFilter` 输出 `ApiResult.fail`。

### 6.3 业务身份头

| Header | 含义 | 使用方 |
| --- | --- | --- |
| `X-User-Id` | 操作人 ID | `HeaderAuthenticationFilter` → `OperatorUser` |
| `X-User-Name` | 操作人姓名 | 同上 |
| `X-Store-Id` | 门店 ID（数据范围） | 同上 |
| `X-Perms` | 权限码集合 | 同上，供 `hasPermission` 判定 |

---

## 7. REST 动作路径、权限码与 STR_ 错误码

> 下列路径为服务内相对路径（逐字，来自 `92_REST接口一览.md` 第 31–40 条与 C-AUTH-DESIGN@1）；`/api/v1` 版本前缀与网关路由由 `fci-gateway` 决定。响应体统一 `{code, message, traceId, data}`，HTTP 状态统一 200＋业务码，鉴权失败 401/403。

### 7.1 动作路径

| # | 方法 | 路径 | 入参 DTO | 出参 | 服务方法 | 主要错误码 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | GET | `/stores/{storeId}` | — | `StoreVO` | `StoreService.getStore` | `STR_001` |
| 2 | GET | `/stores:nearby` | `lng,lat,radiusKm` | `List<StoreVO>` | `StoreService.listOpenStores` | — |
| 3 | POST | `/stores/{storeId}:status` | `StoreStatusCmd` | `Void` | `StoreService.updateBusinessStatus` | — |
| 4 | GET | `/stores/{storeId}:license-check` | `bizDate` | `LicenseCheckVO` | `StoreService.checkLicenses` | — |
| 5 | POST | `/shifts:schedule` | `ShiftScheduleCmd` | `String scheduleNo` | `ShiftService.schedule` | `STR_007` |
| 6 | POST | `/shifts:handover` | `HandoverCmd` | `Void` | `ShiftService.handover` | `STR_004` |
| 7 | GET | `/shifts:current-cashier` | `counterId,date,slot` | `EmployeeVO` | `ShiftService.currentCashier` | `STR_007` |
| 8 | POST | `/shifts/{shiftId}:change` | `newEmpId,reason,approvalId` | `Void` | `ShiftService.changeShift` | — |
| 9 | POST | `/weighings` | `WeighCmd` | `WeighingVO` | `SettlementService.recordWeighing` | `STR_002` |
| 10 | POST | `/weighings/{weighId}:manual-reweigh` | `ManualReweighCmd` | `BigDecimal` | `SettlementService.manualReweigh` | `STR_003` |
| 11 | POST | `/settlements:daily` | `storeId,bizDate` | `DailySettlementVO` | `SettlementService.dailySettle` | `STR_004` |
| 12 | POST | `/settlements/{id}:handle-diff` | `DiffHandleCmd` | `Void` | `SettlementService.handleDiff` | `STR_005` |
| 13 | GET | `/settlements:offline-allowed` | `storeId` | `Boolean` | `SettlementService.offlineSettleAllowed` | `STR_006` |

> 管理端 CRUD 路径（`/stores`、`/store-licenses`、`/food-safety-ledgers`、`/counters`、`/counter-shifts`、`/cashier-shifts`、`/shift-handovers`、`/weighing-records`、`/daily-settlements`、`/reservations`，T3 起已建）可保留在原有资源路径下，但**必须额外提供上表全部动作端点**。

### 7.2 权限码（`@PreAuthorize("hasAuthority('<code>')")`）

| 动作端点 | 权限码 |
| --- | --- |
| `/stores/{storeId}`、`/stores:nearby`、`/stores/{storeId}:license-check` | `store:store` / `store:license` |
| `/stores/{storeId}:status` | `store:status:update` |
| `/shifts:schedule`、`/shifts:current-cashier` | `store:counter-shift` |
| `/shifts/{shiftId}:change` | `store:cashier-shift` |
| `/shifts:handover` | `store:handover` |
| `/weighings`、`/weighings/{weighId}:manual-reweigh` | `store:weighing` |
| `/settlements:daily`、`/settlements/{id}:handle-diff`、`/settlements:offline-allowed` | `store:settlement` |

> 其余管理端 CRUD 权限码沿用 §2.2 C-STORE-WEB@1：`store:store`、`store:license`、`store:food-safety`、`store:counter`、`store:counter-shift`、`store:cashier-shift`、`store:handover`、`store:weighing`、`store:settlement`、`store:reservation`。

### 7.3 STR_ 错误码（逐字，取代 §2.2 的 `STORE_0xx` 定义）

| 错误码 | 含义 | 触发点 |
| --- | --- | --- |
| `STR_001` | 门店不存在或已停业 | `StoreService.getStore` 等门店校验 |
| `STR_002` | 皮重大于毛重 | `SettlementService.recordWeighing` |
| `STR_003` | 手工改重未审批 | `SettlementService.manualReweigh` |
| `STR_004` | 存在未日结班次 | `ShiftService.handover` / `SettlementService.dailySettle` 前置 |
| `STR_005` | 差异原因必填 | `SettlementService.handleDiff` |
| `STR_006` | 离线收银超时 | `SettlementService.offlineSettleAllowed` |
| `STR_007` | 收银台未排班 | `ShiftService.schedule` / `ShiftService.currentCashier` |

> 唯一键冲突、参数缺失等通用失败用 `COMMON_409` / `COMMON_400`（不改 `fci-common` 枚举）；业务校验失败一律 `throw new BizException("<CODE>", "<中文消息>")`，HTTP 200 + `ApiResult.fail`。

---

## 8. TODO 占位与降级规则（C-CROSS-TODO@1）

### 8.1 占位注释格式（写在调用点上一行）

```java
// TODO 跨模块 ART：GET /inner/art/sku/{skuId} → SkuInfo(skuId, skuName, unitPrice, spec)
// TODO 跨模块 STK：GET /inner/stk/available?skuId=&storeId= → AvailableQty(skuId, storeId, availableQty, batchId)
// TODO 跨模块 OMS：GET /inner/oms/order/{orderId} → OrderBrief(orderId, orderAmount, status)
// TODO 跨模块 CRM：GET /inner/crm/member/{memberId} → MemberBrief(memberId, nickname, phone)
// TODO 跨模块 SYS：GET /inner/employee/brief?ids= → List<EmployeeBrief(id, empName)>
```

### 8.2 降级规则（外部数据缺失时）

- ART 价格缺失 → 跳过价差判定，映射状态保留 1（待映射）。
- STK 可用量缺失 → `total_available` 取 0。
- OMS / CRM 缺失 → 只存外键 ID 与本地快照值，不校验业务存在性。
- SYS 员工缺失 → 列表只回 ID。
- 降级不抛异常、不中断主流程、不写 `null` 覆盖必填列。

---

## 9. 变更记录

| 日期 | 变更 | 关联 |
| --- | --- | --- |
| 2026-12-08 | 初版：STORE 对外 Feign 契约（`StoreDelivery` / `StoreDeliveryResponse` / `delivery`）、REST 路径与权限码、TODO 占位与降级规则 | C-STORE-API@1、C-CROSS-TODO@1、C-DB-ROUTING@1 |
| 2026-12-08 | 按 C-AUTH-DESIGN@1 修订：服务契约改为权威 3 服务（StoreService/ShiftService/SettlementService）、REST 改为动作路径、错误码改为 STR_ 码段；保留外部依赖 TODO、Feign 传递与降级规则 | C-AUTH-DESIGN@1 |
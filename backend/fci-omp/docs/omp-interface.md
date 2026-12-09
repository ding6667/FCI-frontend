# OMP 线上商城 — 对外接口契约文档

> 口径：本文件为 OMP 模块（`fci-omp` / `fci-omp-core` / `fci-omp-api`）对外接口说明文档。
> 依据：`design.md` §2.4 权威设计契约 C-AUTH-DESIGN@1（revision 2，取代 §2.2 中服务名/方法签名/REST/错误码定义），以及 §2.2 C-OMP-SCAFFOLD@1、C-OMP-API@1、C-COMMON@1、C-SWAGGER@1、C-CROSS-TODO@1、C-DB-ROUTING@1。
> 源文档：`接口契约/93_签名级契约.md`（ChannelSyncService/PlatformMappingService）、`接口契约/92_REST接口一览.md`（第 41–46 条）、`接口契约/91_错误码字典.md`（OMP_ 码段）。
> 定位：说明本模块**消费**的外部接口、**权威服务契约**、对外 Feign 契约、所需 DTO 字段、Feign 传递方式与签名头、**REST 动作路径与 OMP_ 错误码**，并列明尚不存在的其他模块接口 TODO 占位与降级规则。
> 纪律：本文件只描述契约，不含实现细节；`docs/sql/**` 由 R12 文档任务维护，其他任务不得修改。

---

## 1. 文档边界

| 项 | 说明 |
| --- | --- |
| 本模块定位 | 线上商城域：平台档案、平台商品映射、渠道可售量分配、配送范围与时效、购买评价 |
| 对外形态 | ①REST 动作端点（见 §7，如 `/channels/publish`、`/channels/locks`、`/platform-sku-mappings`、`/platform-orders:resolve`、`/delivery-areas:check`）；②对 STORE/其他模块暴露 Feign 契约 `fci-omp-api`（`sellable`）；③消费 STORE `fci-store-api` 契约 |
| 服务契约 | **2 个权威服务 + 1 辅助**：`ChannelSyncService`、`PlatformMappingService`，及 `DeliveryAreaService.checkCoverage` 辅助方法 |
| 契约基线 | 端口 9400，库 `fci_omp`，Feign 契约模块 `fci-omp-api`，实现模块 `fci-omp-core` |
| 不在范围 | 不跨服务直连数据库；本次不改 `fci-gateway`；不改 `fci-common`/`fci-security`/`fci-auth`/`fci-employee`/`fci-bom` 下任何文件 |

---

## 2. 本模块消费的外部接口清单

调用方（OMP）在运行期对外部模块的依赖，全部经 Feign / REST 声明，不直连数据库。

| 外部模块 | 方法与返回结构 | 传递方式 | 当前状态 | 降级规则 |
| --- | --- | --- | --- | --- |
| STORE 门店 | `GET /inner/store/delivery?storeId=` → `StoreDeliveryResponse`（data=`StoreDelivery`） | Feign，`fci-store-api` `RemoteStoreService.delivery(Long)` | 本次新增 | `data=null` 视为门店未配置，跳过几何校验 |
| ART 商品 | `GET /inner/art/sku/{skuId}` → `SkuInfo(skuId, skuName, unitPrice, spec)` | Feign | **未接入** | TODO 占位；价差判定跳过，保留状态 1 |
| STK 库存 | `GET /inner/stk/available?skuId=&storeId=` → `AvailableQty(...)` | Feign | **未接入** | TODO 占位；`total_available` 取 0 |
| OMS 订单 | `GET /inner/oms/order/{orderId}` → `OrderBrief(orderId, orderAmount, status)` | Feign | **未接入** | TODO 占位；只存外键 ID 与本地快照值 |
| CRM 会员 | `GET /inner/crm/member/{memberId}` → `MemberBrief(memberId, nickname, phone)` | Feign | **未接入** | TODO 占位；列表只回 ID |
| SYS 员工 | `GET /inner/employee/brief?ids=` → `List<EmployeeBrief(id, empName)>` | Feign | 已有 `fci-employee-api` `RemoteEmployeeService` | 接入时直接复用，缺失则列表只回 ID |

> 上述未接入接口一律在调用点以 `// TODO 跨模块 <模块>：<方法与返回结构>` 注释占位，**禁止**创建未实现的 Feign 接口或 Spring Bean（见 §8）。

---

## 3. 权威服务契约（C-AUTH-DESIGN@1）

> 包路径：设计文档 `com.fruitretail.service.omp.*` 在 fci 工程落为 `com.fci.omp.service`，类名与方法签名逐字沿用。本契约取代 §2.2 C-OMP-DOMAIN@1 中的服务名/方法签名定义；DTO 规范、分页、软删、事务继续有效。

### 3.1 ChannelSyncService

| 方法签名 | 关键语义 | 主要错误码 |
| --- | --- | --- |
| `void publishSellable(Long skuId, Long storeId)` | 把某 SKU 在某店的最新可售量下发各渠道；更新 `sellable_qty`、`sync_status`、`sync_time`；失败置 `sync_status=2`、`conservative_flag=1`，取 `min(计算值, 上次成功值)` 并返回错误 | `OMP_001` 渠道同步失败 |
| `void onChannelLock(String channel, Long skuId, BigDecimal qty)` | 渠道成交后回写锁定量；门店取 `OperatorContext.currentStoreId()`，为空抛 `COMMON_400`；`locked_qty` 增加 | `OMP_002` 渠道锁定超量 |
| `int retryFailedSync()` | 批量重试同步失败记录，按 `sync_time` 升序重试，成功即清 `conservative_flag`；返回重试条数 | — |

> 可售量口径：`sellable_qty = alloc_qty - locked_qty`，不得为负；锁定超量 → `OMP_002`。

### 3.2 PlatformMappingService

| 方法签名 | 关键语义 | 主要错误码 |
| --- | --- | --- |
| `Long mapSku(Long platformId, String platformSkuId, Long skuId)` | 建立或更新平台 SKU 与本地 SKU 映射；写 `t_platform_sku_mapping`（`mapping_status=1-已映射`） | `OMP_003` 本地 SKU 不存在 |
| `MappingResult resolve(Long platformId, String platformSkuId, Long storeId, BigDecimal platformPrice)` | 平台来单解析：命中只读返回；未命中置 `mapping_status=2-挂起` 并写 `hang_reason`；价差超限挂起。**禁止模糊匹配** | `OMP_004` 平台商品映射缺失；`OMP_005` 平台价差超限 |
| `List<PriceDiffVO> patrolPriceDiff(Long platformId, Long storeId)` | 平台价与本地标价一致性巡检；只读，输出价差清单，不自动改价 | — |

### 3.3 DeliveryAreaService（辅助）

| 方法签名 | 关键语义 | 主要错误码 |
| --- | --- | --- |
| `DeliveryAreaVO checkCoverage(Long storeId, String areaCode)` | 判定地址是否在配送范围内；未覆盖抛错 | `OMP_006` 超出配送范围 |

### 3.4 业务语义（逐字对齐）

- **渠道**：`sellable_qty = alloc_qty - locked_qty`，锁定超量 → `OMP_002`；同步失败置 `sync_status=2`、`conservative_flag=1`，取 `min(计算值, 上次成功值)` 并返回 `OMP_001`。
- **映射**：`resolve` 未命中 → `OMP_004` 且 `mapping_status=2` 写 `hang_reason`；价差超限 → `OMP_005`；禁止模糊匹配。

---

## 4. 本模块对外提供的 Feign 契约（C-OMP-API@1，冻结）

### 4.1 契约（逐字）

```java
// com.fci.omp.api.dto
public record ChannelSellable(Long skuId, Long storeId, String channel,
                              java.math.BigDecimal sellableQty, Integer conservativeFlag) {}
public record ChannelSellableResponse(String code, String message, ChannelSellable data) {}

// com.fci.omp.api.service
@FeignClient(contextId = "remoteOmpService", name = "fci-omp",
             path = "/inner/omp", url = "${fci.omp.base-url}")
public interface RemoteOmpService {
    @GetMapping("/sellable")
    ChannelSellableResponse sellable(@RequestParam("skuId") Long skuId,
                                     @RequestParam("storeId") Long storeId,
                                     @RequestParam("channel") String channel);
}
```

### 4.2 端点实现

- `com.fci.omp.controller.InnerOmpController`，`@RestController @RequestMapping("/inner/omp")`：
  - `@GetMapping("/sellable")` → `public ApiResult<ChannelSellable> sellable(Long skuId, Long storeId, String channel)`；
  - 查询 `t_channel_alloc`（`@SQLRestriction` 生效），未配置「SKU+门店+渠道」时返回 `ApiResult.ok(null)`。

> 该端点属 `/inner/**`，由 `fci-security` 自动装配的 `InnerAuthFilter` 保护，业务接口用 `X-User-*` 头识别操作人；只读、无事务、幂等。

### 4.3 对外预留接口清单

| 能力 | 方法签名（冻结） | 状态 |
| --- | --- | --- |
| 渠道可售量 | `RemoteOmpService.sellable(Long skuId, Long storeId, String channel)` | 本次新增 |

---

## 5. 所需 DTO 字段

### 5.1 冻结 Feign 契约 DTO

| DTO | 字段 | 类型 | 说明 |
| --- | --- | --- | --- |
| `ChannelSellable` | `skuId` / `storeId` / `channel` | Long / Long / String | 商品 SKU / 门店 / 渠道 |
| | `sellableQty` | BigDecimal | 对外可售量 |
| | `conservativeFlag` | Integer | 是否保守下发（0/1） |
| `ChannelSellableResponse` | `code` / `message` / `data` | String / String / ChannelSellable | 统一响应壳；成功 `code="0"` |

### 5.2 权威服务新增 DTO（逐字，C-AUTH-DESIGN@1）

> 字段与 DDL 列一一对应并转 camelCase，全部 `@Schema(defaultValue/example)`。

| DTO | 关键字段 | 说明 |
| --- | --- | --- |
| `MappingResult` | `localSkuId` / `mappingStatus` / `priceDiffFlag` / `hangReason` 等 | 来单解析结果（本地 SKU 与价格校验结果） |
| `PriceDiffVO` | `platformSkuId` / `skuId` / `platformPrice` / `localPrice` / `diff` 等 | 价差巡检条目 |
| `ChannelLockCmd` | `channel` / `skuId` / `qty`（`storeId` 由 `OperatorContext` 取） | 渠道锁定入参 |

### 5.3 统一响应与分页（C-COMMON@1，消费方）

| 类 | 关键成员 |
| --- | --- |
| `com.fci.common.api.ApiResult<T>` | `ok(T data)` / `ok()` / `fail(String code, String message)`；JSON 字段 `code`/`message`/`data`/`traceId`，成功 `code="0"` |
| `com.fci.common.api.PageResult<T>` | `of(List<T> records, long total, long pageNum, long pageSize)` / `empty(...)`；字段 `records`/`total`/`pageNum`/`pageSize`/`pages`，`pageNum` 从 1 起 |
| `com.fci.common.entity.AuditEntity` | `createTime` / `updateTime` / `isDeleted`（默认 0） |
| `com.fci.common.entity.CreateOnlyEntity` | 仅 `createTime` |
| `com.fci.common.exception.BizException` / `ErrorCode` | 业务异常与错误码枚举（禁止新增枚举常量） |

### 5.4 OMP 域内 DTO 规范（继续有效）

- DTO 放 `com.fci.omp.dto`，Lombok `@Data`，命名 `XxxSaveCmd` / `XxxVO` / `XxxQuery`，字段与 DDL 列一一对应并转 camelCase。
- 分页查询 `extends BaseQuery`；分页返回统一 `ApiResult<PageResult<XxxVO>>`。
- 写方法 `@Transactional(rollbackFor = Exception.class)`；软删除 `@Modifying @Query("update Xxx x set x.isDeleted = 1 where x.id = :id")`；唯一键冲突捕获 `DataIntegrityViolationException` 转对应错误码。

---

## 6. Feign 传递方式与签名头

### 6.1 传递方式

- Feign 契约在 `fci-omp-api` 声明，`@FeignClient` 的 `url` 取 `fci.omp.base-url`，`path` 为 `/inner/omp`；调用方经注册中心定位 `fci-omp`（端口 9400）。
- 出站请求由 `fci-security` 的 `FeignInnerInterceptor` 自动附加内部签名头；业务身份头由上游网关透传（`X-User-Id` / `X-User-Name` / `X-Store-Id` / `X-Perms`）。

### 6.2 签名头（`InnerSignature` 常量，逐字）

| Header | 常量名 | 值 / 说明 |
| --- | --- | --- |
| `X-Inner-Service` | `HEADER_SERVICE` | 调用方服务名 |
| `X-Inner-Ts` | `HEADER_TS` | 时间戳（epoch 秒），窗口 ±300s |
| `X-Inner-Nonce` | `HEADER_NONCE` | 随机 UUID，Redis 去重（TTL 5 分钟） |
| `X-Inner-Sig` | `HEADER_SIG` | 签名：`Base64(HmacSHA256(service|method|path|ts|nonce, secret))` |

> 签名算法：`payload = service + "|" + method.toUpperCase() + "|" + path + "|" + ts + "|" + nonce`；`secret` 取 `fci.inner.secret`。校验失败统一 `403`（`COMMON_503`），由 `InnerAuthFilter` 输出 `ApiResult.fail`。

### 6.3 业务身份头

| Header | 含义 | 使用方 |
| --- | --- | --- |
| `X-User-Id` | 操作人 ID | `HeaderAuthenticationFilter` → `OperatorUser` |
| `X-User-Name` | 操作人姓名 | 同上 |
| `X-Store-Id` | 门店 ID（数据范围） | 同上 |
| `X-Perms` | 权限码集合 | 同上，供 `hasPermission` 判定 |

---

## 7. REST 动作路径、权限码与 OMP_ 错误码

> 下列路径为服务内相对路径（逐字，来自 `92_REST接口一览.md` 第 41–46 条与 C-AUTH-DESIGN@1）；`/api/v1` 版本前缀与网关路由由 `fci-gateway` 决定。响应体统一 `{code, message, traceId, data}`，HTTP 状态统一 200＋业务码，鉴权失败 401/403。

### 7.1 动作路径

| # | 方法 | 路径 | 入参 DTO | 出参 | 服务方法 | 主要错误码 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | POST | `/channels/publish` | `skuId,storeId` | `Void` | `ChannelSyncService.publishSellable` | `OMP_001` |
| 2 | POST | `/channels/locks` | `ChannelLockCmd(channel,skuId,qty)` | `Void` | `ChannelSyncService.onChannelLock` | `OMP_002` |
| 3 | POST | `/platform-sku-mappings` | `MapSkuCmd` | `Long` | `PlatformMappingService.mapSku` | `OMP_003` |
| 4 | POST | `/platform-orders:resolve` | `PlatformOrderCmd` | `MappingResult` | `PlatformMappingService.resolve` | `OMP_004` `OMP_005` |
| 5 | GET | `/delivery-areas:check` | `storeId,areaCode`（或 `lng,lat`） | `DeliveryAreaVO` | `DeliveryAreaService.checkCoverage`（只读） | `OMP_006` |

> 管理端 CRUD 路径（`/platforms`、`/platform-sku-mappings`、`/channel-allocs`、`/delivery-areas`、`/reviews`，T3 起已建）可保留在原有资源路径下，但**必须额外提供上表全部动作端点**。

### 7.2 权限码（`@PreAuthorize("hasAuthority('<code>')")`）

| 动作端点 | 权限码 |
| --- | --- |
| `/channels/publish`、`/channels/locks` | `omp:alloc` |
| `/platform-sku-mappings`、`/platform-orders:resolve` | `omp:mapping` |
| `/delivery-areas:check` | `omp:delivery-area` |
| `/inner/omp/sellable` | 内部端点（`/inner/**` 签名校验，无业务权限码） |

> 其余管理端 CRUD 权限码沿用 §2.2 C-OMP-DOMAIN@1：`omp:platform`、`omp:mapping`、`omp:alloc`、`omp:delivery-area`、`omp:review`。

### 7.3 OMP_ 错误码（逐字，取代 §2.2 的 `OMP_00x` 定义）

| 错误码 | 含义 | 触发点 |
| --- | --- | --- |
| `OMP_001` | 渠道同步失败 | `ChannelSyncService.publishSellable` |
| `OMP_002` | 渠道锁定超量 | `ChannelSyncService.onChannelLock` |
| `OMP_003` | 本地 SKU 不存在 | `PlatformMappingService.mapSku` |
| `OMP_004` | 平台商品映射缺失 | `PlatformMappingService.resolve` |
| `OMP_005` | 平台价差超限 | `PlatformMappingService.resolve` |
| `OMP_006` | 超出配送范围 | `DeliveryAreaService.checkCoverage` / `/delivery-areas:check` |

> 唯一键冲突、参数缺失等通用失败用 `COMMON_409` / `COMMON_400`（不改 `fci-common` 枚举）；业务校验失败一律 `throw new BizException("<CODE>", "<中文消息>")`，HTTP 200 + `ApiResult.fail`。

---

## 8. TODO 占位与降级规则（C-CROSS-TODO@1）

### 8.1 占位注释（写在调用点上一行）

```java
// TODO 跨模块 ART：GET /inner/art/sku/{skuId} → SkuInfo(skuId, skuName, unitPrice, spec)
// TODO 跨模块 STK：GET /inner/stk/available?skuId=&storeId= → AvailableQty(...)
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
| 2026-12-08 | 初版：OMP 模块骨架契约（`ChannelSellable` / `ChannelSellableResponse` / `sellable`）、REST 路径与权限码、TODO 占位与降级规则 | C-OMP-SCAFFOLD@1、C-OMP-API@1、C-OMP-DOMAIN@1 |
| 2026-12-08 | 按 C-AUTH-DESIGN@1 修订：服务契约改为权威 2 服务 + 1 辅助（ChannelSyncService/PlatformMappingService/DeliveryAreaService.checkCoverage）、REST 改为动作路径、错误码改为 OMP_ 码段；保留外部依赖 TODO、Feign 传递与降级规则 | C-AUTH-DESIGN@1 |
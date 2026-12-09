# fci-crm 模块说明（CRM 会员经营与促销）

负责范围：会员档案与等级、积分记账、优惠券发放/核销/退券、标签圈选与触达任务。
库：`fci_crm`（调整版 DDL 见 [docs/ddl/fci_crm.sql](ddl/fci_crm.sql)）。端口 9101，直接 Swagger：`http://localhost:9101/swagger-ui.html`。

## 1. 数据表（9 张）

`t_member`、`t_member_level_config`、`t_points_record`、`t_coupon`、`t_member_coupon`、`t_tag`、`t_member_tag`、`t_outreach_task`、`t_outreach_receipt`。

调整版 DDL 相对实验四设计稿只做了一处分库适配：移除指向其他库（`t_store`、`t_employee`、`t_approval_record`、`t_promotion`）的物理外键，改为逻辑外键；模块内部外键（会员↔积分/券/标签/触达）保留。

## 2. 我需要的其他模块接口（TODO 占位）

所有跨模块调用统一走 **OpenFeign + `/inner/**` + 内部签名**：请求头由 `fci-security` 的 `FeignInnerInterceptor` 自动签，服务端由 `InnerAuthFilter` 校验（密钥 `fci.inner.secret`）。调用方无需手工加签名头。

### 2.1 订单域 fci-order（仓库中尚未落地，见 `remote/RemoteOrderService.java`）

| 方法 | 路径 | 入参 | 出参 | 用途 |
|---|---|---|---|---|
| GET | `/inner/order/members/{memberId}/unfinished-count` | `memberId` | `ApiResult<Long>` | 会员注销前校验未完成订单 |
| GET | `/inner/order/members/{memberId}/stat` | `memberId` | `ApiResult<MemberOrderStatDTO>` | RFM 标签计算 |

`MemberOrderStatDTO`（`remote/dto/`）：`lastOrderDays`(最近消费距今天数)、`orderCount90d`(90 天频次)、`amount90d`(90 天金额)。

调用点：
- `MemberServiceImpl.cancelMember` —— 未完成订单校验处为 `// TODO(订单域)`；
- `MarketingServiceImpl.previewCrowd/reportReceipt` —— RFM 标签（R/F/M 人群）为 `// TODO(订单域)`。

### 2.2 员工域 fci-employee 审批中心（已存在 `POST /approvals`，见 `remote/RemoteApprovalService.java`）

| 方法 | 路径 | 入参 | 出参 | 用途 |
|---|---|---|---|---|
| POST | `/approvals` | `ApprovalSubmitDTO{bizType,bizNo,amount,reason}` | `ApiResult<String>`（审批单号） | 大额积分调整 / 批量发券 / 触达预算超限审批 |

调用点：`MemberServiceImpl.changePoints`、`CouponServiceImpl.issue`、`MarketingServiceImpl.createTask` 的审批分支均为 `// TODO(员工域)`。员工域真实字段以 `ApprovalController` 的 `ApprovalSubmitCmd` 为准，接入时对齐。

## 3. 我为其他模块提供的接口（已实现）

实现类 `controller/InnerCrmController`，契约声明 `api/RemoteCrmService`（其他模块可直接复制该接口作 Feign 客户端）。

| 方法 | 路径 | 请求 | 响应 |
|---|---|---|---|
| GET | `/inner/crm/members/{id}/snapshot` | `id`（0=散客） | `MemberSnapshotVO`：等级、折扣率、积分倍率、积分余额、信用分 |
| GET | `/inner/crm/members/by-phone/snapshot` | `phone` | `MemberSnapshotVO` |
| POST | `/inner/crm/members/{id}/points` | `PointsChangeCmd{pointsChange,changeType,source,refNo,amountBase,remark}` | `PointsRecordVO`，幂等键 `source+changeType+refNo` |
| POST | `/inner/crm/coupons/verify` | `CouponVerifyCmd{couponCode,orderId,orderAmount,channel,promoApplied}` | `CouponVerifyVO{discountAmount,payableAmount,...}`，券 0→1 锁定 |
| POST | `/inner/crm/coupons/confirm` | `CouponUseCmd{couponCode,orderId}` | `MemberCouponVO`，1→2 幂等 |
| POST | `/inner/crm/coupons/rollback` | `CouponRollbackCmd{couponCode,orderId,fullRefund,reason}` | `MemberCouponVO`，部分退款返回 `MKT_009` |
| POST | `/inner/crm/outreach/receipt` | `ReceiptReportCmd{taskId,memberId,sendStatus,failReason,cost,convertOrderNo,convertAmount}` | 触达回执 upsert（发送结果/费用/转化） |

`/inner/**` 不经过 `@PreAuthorize`，由内部签名过滤器保护；网关不对外暴露该前缀。

## 4. 管理端权限码

- 会员：`member:manage`（注册/修改/注销）、`member:view`（查询/积分明细/快照/等级）、`member:points`（人工调分）
- 优惠券：`coupon:manage`、`coupon:view`、`coupon:verify`（校验/确认/回退）
- 营销：`marketing:manage`（标签/触达任务）、`marketing:view`（圈选预览/任务查询/统计）

网关透传 `X-User-Id / X-User-Name / X-Store-Id / X-Perms`，模块内 `HeaderAuthenticationFilter` 还原认证并转成 `hasAuthority`。Swagger 直连时在 Authorize 弹窗填 `X-User-Id` 与 `X-Perms`（逗号分隔）即可通过鉴权。

## 5. 错误码（沿用《91_错误码字典》）

`MBR_001` 会员不存在、`MBR_002` 手机号已注册、`MBR_003` 积分余额不足、`MBR_004` 账户资产未清退、`MBR_005` 会员已冻结或注销；`MKT_001`～`MKT_009` 按字典逐条使用（详见 `constant/CrmErrors`）。

## 6. 运行前置

- MySQL 8：先执行 `docs/ddl/fci_crm.sql`（含等级种子数据）。
- Redis：`fci-security` 的 `InnerAuthFilter` 依赖 `StringRedisTemplate`（防重放缓存），未接 Redis 时模块无法启动，本地联调需先起 Redis。
- Nacos：用于注册/配置；单机直测可在 `application.yml` 中关闭 `spring.cloud.nacos.discovery.enabled`。
- JDK 17。

## 7. 遗留 TODO 清单

1. `RemoteOrderService`（订单域未落地）：注销校验、RFM 标签。
2. `RemoteApprovalService`：积分/发券/触达预算审批，审批通过后回填 `approval_id`。
3. 触达回执的到达/点击回执由消息通道（短信/小程序订阅消息）推送，当前仅落库统计。

## 8. Docker 运行（推荐）

仓库 `infra/` 已提供团队编排；CRM/FIN 通过叠加文件 `infra/docker-compose.crm-fin.yml` 接入，不改动团队基础编排：

```bash
cd fci-backend
mvn -DskipTests package          # 产出 fci-crm/target/fci-crm.jar
cd infra
docker compose -f docker-compose.yml -f docker-compose.crm-fin.yml up -d --build \
  mysql-shared redis-shared nacos-standalone nacos-init fci-crm fci-fin
```

- MySQL 宿主端口映射为 **3307**（3306 常被本机 MySQL 占用），容器间仍走 `mysql-shared:3306`；
- MySQL 数据卷首次初始化时自动追加执行 `docs/ddl/fci_crm.sql`（含 `CREATE DATABASE IF NOT EXISTS`，可重复导入）；
- 就绪检查：`curl http://localhost:9101/actuator/health`；Swagger：`http://localhost:9101/swagger-ui.html`；
- 重置数据：`docker compose -f docker-compose.yml -f docker-compose.crm-fin.yml down -v`（连同团队库一起重建）。

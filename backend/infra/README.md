# fci-backend 基础设施（一键启动）

契约来源：`design.md` §9（数据库与种子）、§12（Docker 编排）。
项目名固定为 `fci`，以下命令均在 `fci-backend/infra` 目录执行。

## 0 前置

- Docker Desktop / Docker Engine + Compose V2（`docker compose version` ≥ 2.20，需要 `name:` 顶层字段）；
- JDK 17 + Maven（用于在宿主机产出各服务 JAR）；
- 宿主机 3306 / 6379 / 8848 / 9848 / 9000 / 9100 / 9999 / 8080 端口可用；
- 本机如装有 MySQL Windows 服务（MySQL80）会占用 3306，需先停止（管理员）：
  `net stop MySQL80`；
- 首次拉取镜像若 Docker Hub 直连超时，可用国内加速源（本机已验证可用）：
  ```bash
  docker pull docker.1ms.run/library/mysql:8.0          && docker tag docker.1ms.run/library/mysql:8.0 mysql:8.0
  docker pull docker.1ms.run/library/redis:7-alpine     && docker tag docker.1ms.run/library/redis:7-alpine redis:7-alpine
  docker pull docker.1ms.run/nacos/nacos-server:v2.3.2  && docker tag docker.1ms.run/nacos/nacos-server:v2.3.2 nacos/nacos-server:v2.3.2
  docker pull docker.1ms.run/curlimages/curl:8.6.0      && docker tag docker.1ms.run/curlimages/curl:8.6.0 curlimages/curl:8.6.0
  ```

## 1 目录

```
infra/
├── docker-compose.yml     # nacos + mysql + redis + fci-employee/auth/gateway
├── Dockerfile             # 三个服务共用，ARG JAR_FILE 指定产物
├── sql/fci_employee.sql   # 8 张 t_* 表 + 种子（门店3/角色5/权限19/员工5）
├── keys/                  # 首次启动由 fci-auth 生成 jwt-private.pem / jwt-public.pem（不提交）
└── README.md
```

## 2 构建 JAR

在项目根 `fci-backend` 执行，产物文件名需与 `docker-compose.yml` 的 `build.args.JAR_FILE` 一致：

```bash
cd 项目文件夹/fci-backend
mvn -DskipTests package
```

期望产物：

```
fci-employee/target/fci-employee.jar
fci-auth/target/fci-auth.jar
fci-gateway/target/fci-gateway.jar
```

## 3 启动编排

```bash
cd infra
docker compose up -d --build
docker compose ps
```

首次启动顺序（由 `depends_on` + healthcheck 保证）：

1. `mysql`（`mysqladmin ping` 健康后）→ `fci-employee`；
2. `redis`、`nacos` 启动；
3. `fci-employee` healthy（`GET /actuator/health`）→ `fci-auth`；
4. `fci-auth` healthy → `fci-gateway`（共享 `./keys` 只读挂载，读取 auth 生成的公钥）。

等待全部 `healthy`（首次拉镜像 + MySQL 初始化约 1～3 分钟）：

```bash
docker compose ps --format 'table {{.Name}}\t{{.Status}}'
```

## 4 验证

### 4.1 登录

```bash
curl -s -X POST http://localhost:9999/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"1001","password":"123456"}'
```

期望返回包含 `accessToken`、`refreshToken`、`expiresIn`、`user`（陈店长，storeId=1）与 `permissions` 数组。
种子账号：`1001/manager`（陈店长）、`1002/cashier`、`1003/duty`、`1004/warehouse`、`1005/admin`，口令均为 `123456`。

### 4.2 带 Bearer 访问员工域

```bash
TOKEN=$(curl -s -X POST http://localhost:9999/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"1001","password":"123456"}' \
  | sed -E 's/.*"accessToken":"([^"]+)".*/\1/')

curl -s http://localhost:9999/api/employee/auth/me -H "Authorization: Bearer $TOKEN"
```

期望返回当前登录人（陈店长）与所属门店。

### 4.3 越权校验（1002 无 `employee:add`）

```bash
CASHIER=$(curl -s -X POST http://localhost:9999/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"1002","password":"123456"}' \
  | sed -E 's/.*"accessToken":"([^"]+)".*/\1/')

curl -s -o /dev/null -w '%{http_code}\n' -X POST http://localhost:9999/api/employee/employees \
  -H "Authorization: Bearer $CASHIER" -H 'Content-Type: application/json' \
  -d '{"empNo":"1006","empName":"新员工","phone":"13800000006","loginName":"newbie","storeId":1}'
```

期望 HTTP `403`，响应体 `code` 为 `EMP_403`。

### 4.4 未认证与刷新

```bash
# 无令牌访问受保护路径 → 401 / AUTH_004
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:9999/api/employee/auth/me

# 刷新令牌
curl -s -X POST http://localhost:9999/auth/refresh \
  -H 'Content-Type: application/json' -d '{"refreshToken":"<上一步的 refreshToken>"}'
```

### 4.5 组件健康

```bash
curl -s http://localhost:8848/nacos/v1/console/health/readiness   # nacos
docker exec mysql-shared mysqladmin ping -uroot -p123456 --silent     # mysql → mysqld is alive
docker exec redis-shared redis-cli -a 123456 ping                    # redis → PONG
curl -s http://localhost:9100/actuator/health                      # fci-employee
curl -s http://localhost:9000/actuator/health                      # fci-auth
curl -s http://localhost:9999/actuator/health                      # fci-gateway
```

## 5 常用运维

```bash
docker compose logs -f fci-employee        # 跟踪单个服务日志
docker compose restart fci-gateway         # 重启（JWT 密钥已落盘，无需重新生成）
docker compose down                        # 停止并保留数据卷
docker compose down -v                     # 停止并删除数据卷（下次启动会重新执行 sql/）
rm -rf keys                                # 轮换 JWT 密钥（auth 重启后重新生成）
```

说明：

- `infra/keys/` 首次由 `fci-auth` 生成 RSA 密钥对，`fci-gateway` 以只读方式共享同一目录；如需 gateway 先起，其公钥读取带 30s 惰性重试。
- `sql/fci_employee.sql` 只在 MySQL 数据卷为空时执行一次；改种子后需 `docker compose down -v` 重建。
- 存量库补拟真演示数据与权限树分组（6 个业务域 + 27 个权限点、18 名员工、18 条审批、45 条日志、排班/考勤/请假/证照）：
  `docker exec -i mysql-shared mysql -uroot -p123456 fci_employee < sql/V3_0_demo_data.sql`。
  `fci_employee.sql` 已内置同样的权限分组结构，新建库无需再跑 V3。
- 内部调用密钥 `FCI_INNER_SECRET` 可用环境变量覆盖（默认 `fci-inner-secret-please-change`，生产必须修改）：
  `FCI_INNER_SECRET=xxxx docker compose up -d`。
- 数据库账号固定 `root/123456`（compose 内部网络使用 `mysql:3306`）。
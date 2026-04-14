# 海水网箱养殖数字化平台

本仓库基于当前目录中的原始需求，已经整理成可直接运行和演示的单仓项目，包含：

- `docs/`：扩展后的产品需求、架构与实施建议
- `backend/`：Spring Boot 后端骨架
- `web/`：Vue + Vite 管理端
- `miniprogram/`：微信小程序巡检端

## 当前落地范围

已完成：

- 需求扩展与分期规划
- 后端 Spring Boot API、统一响应与参数校验
- 演示账号登录、Bearer Token 鉴权与登录态校验
- `demo` / `sqlite` 双运行模式
- 告警、任务、网箱状态的真实回写接口
- 设备资产台账与保养工单流转
- 销售订单追溯与经营分析指标
- 品种档案查询与批次/网箱覆盖关联展示
- 水质记录查询、提交与网箱实时指标联动
- Vue 管理端看板、筛选、确认执行与最近操作回执
- 微信小程序巡检、水质提交、告警、任务流转与本地操作回执
- 巡检上报、本地暂存与后端联调约定

## 目录结构

```text
mariculture/
├─ docs/
├─ backend/
├─ web/
└─ miniprogram/
```

## 技术选型

- 后端：Spring Boot 4、Java 21、JDBC、Caffeine、Flyway、SQLite、Swagger/OpenAPI
- 前端：Vue 3、Vite 8
- 小程序：原生微信小程序

## 启动说明

### 1. 后端

安装 Maven 后可执行：

```powershell
cd backend
mvn spring-boot:run
```

默认使用 `sqlite` 配置，数据写入 `backend/data/mariculture.db`。若要切换为内存演示数据：

```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```

测试：

```powershell
cd backend
mvn test
```

打包：

```powershell
cd backend
mvn package -DskipTests
```

生成的 jar 位于 `backend/target/`，不会把 `backend/data/mariculture.db` 一起打进去。SQLite 数据库仍然作为运行时外部文件保留在 `data/` 目录，需要单独备份或迁移。

### 2. 前端

PowerShell 中请使用 `npm.cmd`：

```powershell
cd web
npm.cmd install
npm.cmd run dev
```

生产构建会输出到 `backend/src/main/resources/static/admin/`。

构建：

```powershell
cd web
npm.cmd run build
```

### 3. 微信小程序

使用微信开发者工具打开 `miniprogram/` 目录即可。

## API 示例

- `POST /api/auth/login`
- `GET /api/auth/me`
- `GET /api/dashboard/summary`
- `GET /api/species`
- `GET /api/cages`
- `GET /api/alerts`
- `GET /api/tasks/mobile`
- `GET /api/batches`
- `GET /api/feeding-plans`
- `GET /api/water-quality-records`
- `GET /api/devices`
- `GET /api/maintenance-orders`
- `GET /api/sales/orders`
- `GET /api/analytics/overview`
- `PATCH /api/alerts/{alertCode}/status`
- `PATCH /api/tasks/mobile/{taskCode}/status`
- `PATCH /api/cages/{cageCode}/state`
- `PATCH /api/feeding-plans/{planCode}/status`
- `PATCH /api/maintenance-orders/{orderCode}/status`
- `PATCH /api/sales/orders/{orderCode}/status`
- `POST /api/inspections`
- `POST /api/water-quality-records`

## 启动后访问

后端默认端口是 `8080`。管理端构建产物已经输出到 `backend/src/main/resources/static/admin/`，因此启动后端后可直接访问：

- 管理端首页：`http://localhost:8080/`
- 管理端固定入口：`http://localhost:8080/admin/`
- Swagger UI：`http://localhost:8080/swagger-ui.html`
- 健康检查：`http://localhost:8080/actuator/health`

管理端进入后会先显示登录页，当前内置演示账号：

- `admin / Admin@123`
- `dispatcher / Dispatch@123`
- `inspector / Inspect@123`

默认启动时，访问地址不变，业务数据会写入本地 SQLite 文件 `backend/data/mariculture.db`。

## 说明

- `sqlite` 模式现在是默认启动方式，会把状态修改和巡检数据写入本地数据库；`demo` 模式适合纯前后端联调与界面演示。
- Maven 打包时已显式排除 `.db` / `.sqlite` 文件，避免数据库误入发布包。
- 管理端静态资源默认挂载到 `/admin/`，访问 `/` 和 `/admin` 都会自动重定向。
- 管理端已补充设备资产台账和保养工单联动，工单推进后会同步刷新设备状态。
- 管理端已补充销售追溯台账和经营分析面板，支持订单履约状态回写并联动签收率、追溯覆盖率等指标。
- 管理端销售面板支持直接导出经营分析与销售追溯 CSV 报表。
- 管理端新增了水质录入面板，提交后会刷新最近水质记录，并同步更新网箱当前溶氧与 pH。
- 管理端新增了品种档案与覆盖面板，可直接查看学名、适养区间、常见病害，以及当前批次/网箱覆盖情况。
- 小程序巡检页已补充 pH、盐度、水质提交与独立待同步队列。
- 如需下一步，我可以继续补数据库访问层、登录鉴权、设备接入与报表模块。

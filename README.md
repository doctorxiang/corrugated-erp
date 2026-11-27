# 瓦楞纸 ERP

面向瓦楞纸箱厂的 ERP 系统，覆盖原纸采购、瓦楞纸板生产、纸箱出库到应收应付的主干链路。

技术栈：Vue 3 + Element Plus / Spring Boot 3 (Java 17) / MySQL 8 / Redis 7 / RabbitMQ 3。

## 功能

- **登录鉴权**：JWT + Redis 存 token，密码 BCrypt 存储
- **基础资料**：客户与供应商、原纸品类、产品规格、计价规则
- **销售**：规格报价、销售订单及明细、状态流转
- **采购**：采购订单、入库
- **生产**：排产预览与生成、排程任务、状态流转
- **库存**：原纸卷台账、入库、领用与余卷回转、库存流水、余料利用率
- **财务**：应收、应付、收付款核销、账龄分析、费用管理、财务概览
- **工作台**：产量、库存、余料等指标看板

## 行业实现

### 规格计价 `PricingEngine`

报价口径统一在这里算，销售和生产成本共用一套规则。

```
平方米克重 = 面纸 + 里纸 + 芯纸 × 楞型系数 × 瓦楞层数
原纸成本   = Σ(各层克重 × 对应吨价) / 1e6
含损耗成本 = 原纸成本 / (1 - 损耗率)
报价       = (含损耗成本 + 加工费 + 印刷费) × (1 + 毛利率)
```

支持平方米价、吨价、单个价三种口径互换，报价明细会一并返回，前端可以逐项展示成本的来路。

### 排产优化 `SchedulingEngine`

换单是这个行业排产最费钱的地方——每换一次楞型、纸质或幅宽都要停机调机。做法是给每个任务算一个规格指纹（楞型|层数|幅宽），按指纹聚类，簇内按交期和数量排序，簇间用最近邻贪心连接，让相邻单子的切换代价尽量小。

结果里会同时带上原始顺序的换单次数和损耗，方便直接看优化前后的差距。

### 原纸卷与余料 `RollInventoryEngine`

原纸按卷管理，每卷有卷号、幅宽、克重、长度。换单和修边留下的余卷不追踪就只能当废料，所以做了三件事：

- 领纸时按幅宽匹配度和剩余长度推荐可复用的余卷
- 生产结束后把剩余长度回填成余卷，重新进可用库存
- 统计余料在总余量里的占比

### 财务与业务联动

销售订单创建后生成应收，采购订单入库完成后生成应付，同一订单不会重复生成。收付款按单核销，超出未结余额会被拦下，结清后状态自动置为 `paid`。

### 异步事件

销售订单创建和排程生成会往 RabbitMQ 发领域事件，由 `EventConsumer` 统一消费，后续接通知、看板刷新、预警都从这里扩展。

## 目录结构

```
corrugated-erp/
├── docker-compose.yml      # MySQL + Redis + RabbitMQ
├── .env.example
├── sql/
│   ├── init.sql            # 建表与种子数据，容器首次启动自动执行
│   └── V2__finance.sql     # 财务模块升级脚本，旧库用
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/java/com/corrugated/erp/
│       ├── common/         # 统一响应、异常处理
│       ├── config/         # Redis / RabbitMQ / CORS / MyBatis-Plus
│       ├── security/       # JWT、拦截器、用户上下文
│       ├── engine/         # 计价、排产、余料
│       └── modules/        # auth base sales purchase production stock finance
└── frontend/
    ├── Dockerfile
    ├── nginx.conf
    └── src/                # api router store layout views
```

## 运行

### 本地开发

中间件用 Docker 起：

```bash
cp .env.example .env        # 需要改密码的话在这里改
docker compose up -d
```

MySQL 在 `3306`，Redis 在 `6379`，RabbitMQ 在 `5672`，管理页面 `15672`。

后端（JDK 17 + Maven）：

```bash
cd backend
mvn spring-boot:run
```

服务跑在 `http://localhost:8080/api`，接口统一带 `/api` 前缀。

前端（Node 18+）：

```bash
cd frontend
npm install
npm run dev
```

访问 `http://localhost:5173`，默认账号 `admin` / `admin123`。

### 全部用 Docker

```bash
docker build -t corrugated-erp-backend ./backend
docker build -t corrugated-erp-frontend ./frontend
```

容器内访问宿主机的中间件要改 `host.docker.internal`，`application.yml` 里的地址都支持用环境变量覆盖，启动时传进去即可。

### 已经在用的库

`init.sql` 里已经带了财务表，全新部署直接 `docker compose up -d` 就行。如果是之前初始化过的库，补跑一次升级脚本：

```bash
mysql -u erp -p corrugated_erp < sql/V2__finance.sql
```

## 接口

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/auth/login` | 登录 |
| GET/POST/PUT/DELETE | `/api/base/partners` | 客户、供应商 |
| GET/POST/PUT/DELETE | `/api/base/papers` | 原纸 |
| GET/POST/PUT/DELETE | `/api/base/products` | 产品 |
| POST | `/api/sales/quote` | 计价 |
| GET/POST | `/api/sales/orders` | 销售订单 |
| GET/POST | `/api/purchase/orders` | 采购订单 |
| POST | `/api/production/preview` | 排产预览 |
| POST | `/api/production/plans` | 生成排程 |
| POST | `/api/stock/recommend` | 余卷推荐 |
| POST | `/api/stock/return-remnant` | 余卷回转 |
| GET | `/api/stock/utilization` | 余料利用率 |
| GET | `/api/dashboard/stats` | 工作台统计 |
| GET | `/api/finance/ar` | 应收列表 |
| POST | `/api/finance/ar/receive` | 收款核销 |
| GET | `/api/finance/ap` | 应付列表 |
| POST | `/api/finance/ap/pay` | 付款核销 |
| GET | `/api/finance/payments` | 收付款流水 |
| GET | `/api/finance/aging` | 账龄分析 |
| GET | `/api/finance/summary` | 财务概览 |
| GET/POST | `/api/finance/expenses` | 费用 |
| PUT | `/api/finance/expenses/{id}/approve` | 费用审批 |

除 `login` 和 `health` 外，其余接口都要在请求头带 `Authorization: Bearer <token>`。

## 其他

- ORM 用 MyBatis-Plus，Lambda 查询，分页插件
- 订单创建和排程生成加了 `@Transactional`
- token 存在 Redis，24 小时过期
- 排产是聚类加贪心的启发式算法，单量小的时候效果比较明显；单量特别大或者约束特别多的话，后面可以考虑换成遗传算法或者接 APS

还没做的部分：复式记账凭证与总账、发票、预算、人事薪资、质量检验完整流程、设备联机采集（MES）。

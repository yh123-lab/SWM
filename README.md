# 智慧仓储管理系统（smart-warehouse）

> Java EE 及高级开发 · 课程设计（期末实训）

| 项目 | 内容 |
| --- | --- |
| 题目名称 | 智慧仓储管理系统 —— 入库出库与盘点、库存预警与补货 |
| 题目编号 | 〔问卷星抽题编号，待填〕 |
| 姓名 / 学号 | 张胜雄 / 24110741019 |
| 班级 | 24 软工 1 班 |
| 版本 | v1.0（答辩版本） |
| 仓库命名说明 | 方案要求仓库名为 `javaee-cd-2025-学号-姓名`，本仓库沿用 `smart-warehouse`，如需归档请按规范重命名 |

## 1. 项目简介

面向单仓中小企业的仓储管理系统：以 SKU 为主线，覆盖**商品档案 → 库存 → 出入库 → 盘点 → 低库存预警 → 补货建议 → 库存流水追溯 → 运营看板**的完整闭环。

核心业务能力：

- **登录与三级角色**：`ADMIN`（管理员）/`OPERATOR`（仓管员）/`VIEWER`（查询员），会话基于 `HttpSession`，越权写操作返回 403；
- **出入库**：可用库存校验、乐观锁防超卖，单据 + 流水同事务写入；
- **盘点**：账面快照 → 实盘录入 → 差异自动调账并落流水（盘盈/盘亏），提交后不可修改；
- **预警与补货**：定时（默认 30 分钟）或手动扫描低库存，同 SKU 未处理不重复预警，按最高库存给出建议补货量并支持一键入库；
- **库存流水**：任意一次变化都能通过单据号追溯到操作人、前后数量；
- **运营看板**：商品数、库存总量、可用库存、低库存数、未处理预警、今日/7 日出入库趋势、低库存 TOP。

## 2. 技术栈

| 层次 | 技术 |
| --- | --- |
| 语言 / 规范 | Java 8、Java EE 8（`javax.servlet`，非 Jakarta） |
| Web | Spring Boot 2.7.18（WAR 方式）、外置 Tomcat 9.0.124 |
| 持久层 | MyBatis-Plus 3.5.5、Druid 连接池、MySQL 8.0+（本机 9.0） |
| 安全 | `spring-security-crypto` BCrypt 口令摘要、`HttpSession` + `HandlerInterceptor` + `@RequireRole` |
| 前端 | 原生 HTML/CSS/JavaScript（无构建链）、CSS 条形图 |
| 构建 | Maven 3.9（`maven-war-plugin`） |
| 测试 | 接口级 PowerShell/curl 脚本 + 页面手工回归（见 `docs/测试`） |

## 3. 运行步骤

### 3.1 准备

1. 安装 `JDK 8`、`Maven 3.6+`、`MySQL 8.0+`、`Tomcat 9`；
2. 确认 `JAVA_HOME` 指向 JDK 8（本项目使用 `javax.*`，**不能**用 JDK 17 + Tomcat 10）；
3. 确认 MySQL 服务已启动。

### 3.2 初始化数据库

```bash
mysql -uroot -p < db/schema.sql       # 建库 smart_warehouse + 8 张表
mysql -uroot -p < db/init-data.sql    # 3 个用户 + 6 个商品 + 6 条库存
mysql -uroot -p < db/demo-data.sql    # 可选：7 天演示流水 + 2 张盘点单（便于看板演示）
```

### 3.3 配置数据库连接（不入库明文口令）

复制 `.env.example` 为 `.env`（已在 `.gitignore` 中排除），填写本机口令；或用环境变量注入：

```bash
export DB_URL="jdbc:mysql://localhost:3306/smart_warehouse?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai"
export DB_USERNAME=root
export DB_PASSWORD=你的口令
```

`application.yml` 中对应 `${DB_URL}`、`${DB_USERNAME}`、`${DB_PASSWORD}`，口令不会进入版本库。

### 3.4 构建与部署

```bash
mvn clean package -DskipTests        # 产物 target/smart-warehouse.war
cp target/smart-warehouse.war $CATALINA_HOME/webapps/
$CATALINA_HOME/bin/startup.sh        # Windows: startup.bat
```

访问：<http://localhost:8080/smart-warehouse/login.html>

### 3.5 演示账号

| 账号 | 口令 | 角色 | 可做什么 |
| --- | --- | --- | --- |
| `admin` | `Admin@123` | ADMIN | 全部功能 + 用户管理 |
| `keeper` | `Keeper@123` | OPERATOR | 商品/库存/出入库/盘点/补货，无用户管理 |
| `viewer` | `Viewer@123` | VIEWER | 只读查询 |

> 口令在 `db/init-data.sql` 中以 BCrypt 摘要存储，上表仅供课堂演示，生产环境请立即重置。

## 4. 目录说明

```
smart-warehouse/
├── README.md                      # 本文件：题目、技术栈、运行步骤、目录、AI 声明
├── AI_LOG.md                      # AI 协作记录（L2 声明，逐条可追溯）
├── .env.example                   # 环境变量模板（真实 .env 不入库）
├── .gitignore
├── pom.xml
├── db/                            # 数据库脚本
│   ├── schema.sql                 # 建库建表（含索引）
│   ├── init-data.sql              # 基础数据：用户/商品/库存
│   └── demo-data.sql              # 演示用流水与盘点单（可选）
├── tools/
│   └── gen_demo_data.py           # 生成 demo-data.sql（保证库存与流水对平）
├── docs/
│   ├── 需求/需求规格说明书.md      # 角色、用例、业务规则、非功能、验收标准
│   ├── 设计/
│   │   ├── 概要设计.md            # 分层图、模块图、部署图、关键流程
│   │   ├── 详细设计.md            # 类职责、核心算法、重构前后对照
│   │   ├── 架构决策记录.md         # ADR-001~008（含放弃的备选方案）
│   │   ├── 数据库设计.md          # E-R、表结构、索引、一致性约束
│   │   └── 接口清单.md            # 全部接口、错误码、调用示例
│   └── 测试/
│       ├── 测试用例.md            # 48 条用例（功能/规则/异常/权限/一致性）
│       ├── 测试报告.md            # 环境、部署结果、实测记录、截图索引
│       ├── 缺陷与回归记录.md       # D-01~D-08 缺陷与 4 轮回归
│       └── screenshots/           # 11 张真实运行截图
└── src/main/
    ├── java/com/smartwarehouse/
    │   ├── common/                # Result、BusinessException、GlobalExceptionHandler、@RequireRole、SessionUser
    │   ├── config/                # SecurityConfig(BCrypt)、WebMvcConfig(拦截器注册)
    │   ├── interceptor/           # AuthInterceptor（会话 + 角色校验）
    │   ├── controller/            # 9 个控制器，只做参数与编排
    │   ├── service/ + impl/       # 9 个业务服务，事务与规则所在
    │   ├── mapper/                # MyBatis-Plus Mapper
    │   ├── entity/ dto/ vo/       # 实体、请求体、视图对象
    │   └── SmartWarehouseApplication.java
    └── resources/
        ├── application.yml        # 数据源环境变量化、预警 cron 可配
        └── static/
            ├── login.html         # 登录页
            └── index.html         # 单页应用：8 个业务面板，按角色渲染
```

## 5. 分支、提交与版本管理规范

| 项 | 约定 |
| --- | --- |
| 分支模型 | `main`（可运行主干）← `dev`（集成）← `feature/功能名`（单一功能） |
| 合并方式 | 每个功能在 `feature/*` 开发，通过 PR 合入 `dev`；节点验收后 `dev` 合 `main` |
| 提交信息 | `类型(范围): 说明`，类型限 `feat/fix/refactor/docs/test/chore`，示例：`feat(stocktake): 支持盘点差异自动调账` |
| 粒度 | 单次提交 ≤ 400 行、≤ 15 个文件；提交与功能点一一对应 |
| 里程碑标签 | `v0.1` 需求冻结、`v0.2` 架构评审通过、`v0.5` 中期版本、`v1.0` 答辩版本 |
| 忽略项 | `target/`、`.env`、IDE 配置、本地日志一律不入库 |

## 6. AI 工具使用声明（L2：辅助使用，须声明）

本项目的**需求梳理、编码、文档草稿、测试脚本与截图采集**过程中使用了 AI 编程助手作为辅助工具，属于课程规定的 **L2（辅助使用）** 级别：

- 所有 AI 协作均逐条登记在 [`AI_LOG.md`](AI_LOG.md)，包含时间、工具、目的、提示要点、产出摘要、采纳与人工修改说明；
- AI 产出**全部经过人工审阅、实机运行与测试验证**（构建、部署、48 条用例回归、界面截图均为真实执行结果），不存在伪造运行结果、伪造测试数据或伪造提交时序；
- 未使用 AI 整包生成后直接提交，核心业务规则（库存一致性、盘点调账、预警去重、权限边界）均由人工设计与复核；
- 答辩陈述由本人独立完成。

## 7. 已知限制

1. 单仓库、单机会话：Tomcat 重启后需重新登录；
2. 盘点为全量盘点，暂不支持按货架分批提交；
3. 单据无审批流（出入库即时完成）；
4. 未做批次/效期、先进先出成本核算。

# 智慧仓储管理系统（SWM）

> Java EE 及高级开发 · 课程设计（期末实训）

| 项目 | 内容 |
| --- | --- |
| 题目名称 | 智慧仓储管理系统 —— 入库出库与盘点、库存预警与补货 |
| 姓名 / 学号 | 张胜雄 / 24110741019 |
| 班级 | 24 软工 1 班 |
| 版本 | v1.0（答辩版本） |
| 仓库地址 | `https://github.com/yh123-lab/javaee-cd-2026-24110741019-zhangshengxiong` |
| 命名说明 | 仓库名按课程规范 `javaee-cd-年份-学号-姓名拼音` 命名；项目简称 SWM（Smart Warehouse Management），部署上下文仍为 `smart-warehouse`（WAR 名不变，历史截图与验证记录继续有效） |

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

> 完整的建库校验、冒烟验证清单、6 类常见报错与安全自查见 [`DEPLOY.md`](DEPLOY.md)。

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
├── DEPLOY.md                      # 部署说明：环境版本、建库、打包、冒烟清单、常见问题、安全自查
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
│   ├── 工程总结报告.md             # 项目目标、需求取舍、关键决策、测试结论、不足与改进
│   ├── 答辩/演示脚本.md            # 6 分钟演示步骤与 AI 使用说明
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

### 5.1 本仓库的实际提交结构

| 指标 | 当前状态 |
| --- | --- |
| 提交总数 | 54 次（`v1.0` 答辩版本；后续迭代继续累加） |
| 功能分支 | 7 个：`feature/product-inventory`、`feature/stock-movement`、`feature/stocktake`、`feature/replenish-alert`、`feature/dashboard`、`feature/auth-user`、`feature/web-console` |
| 合并记录 | 7 个 `--no-ff` 合并节点（每个功能分支一条，保留分支线） |
| 里程碑标签 | `v0.1`（需求冻结）、`v0.2`（架构评审）、`v0.5`（中期）、`v1.0`（答辩） |
| 单次提交规模 | 均 ≤ 15 个文件，按“一个功能点一次提交”拆分 |

> 说明：分支合并用 `git merge --no-ff` 完成并保留分支线；`main`、`dev` 与 7 个 `feature/*` 均已推送到远端仓库，`feature/*` 的合并节点可在提交图中直接追溯。

## 6. 与早前版本的差异

课程设计的题目沿用早前确定的“智慧仓储管理”，但**不是早前代码的汇总**，而是在同一业务上做实质扩展后重新分层实现（早前阶段的材料未随本仓库提交）：

| 维度 | 早前版本 | 课程设计版（本仓库） |
| --- | --- | --- |
| 交付形态 | 分步验证 Servlet、会话、Filter、JSTL、分层 | 一次部署即完整可用的系统，按考核大纲交付 |
| 数据模型 | 4 表：`product` / `inventory` / `stock_order` / `alert_record` | 8 表：新增 `sys_user`、`stock_movement`、`stocktake_order`、`stocktake_item`，并补 8 组索引 |
| 权限 | 单账号登录，无角色区分 | 三级角色（ADMIN/OPERATOR/VIEWER）+ `AuthInterceptor` + `@RequireRole`，越权 403 |
| 库存一致性 | 直接改 `inventory.quantity`，无变更留痕 | 库存写入收敛到 `applyChange()` 单一入口，单据 + 流水同事务，任意变化可追溯 |
| 盘点 | 无 | 账面快照 → 实盘录入 → 差异自动调账 → 写 `CHECK` 流水，提交后不可修改 |
| 预警与补货 | 只有低库存列表 | 定时扫描（可配置）+ 同 SKU 去重 + 严重/警告分级 + 按最高库存算补货量 + 一键入库 |
| 看板 | 无 | 实时聚合今日/7 日出入库、低库存 TOP、未处理预警 |
| 前端 | 多个 JSP 页面 | 登录页 + 单页控制台（8 个面板，按角色渲染，查询员只读） |
| 错误处理 | `try/catch` 后返回字符串 | 统一 `Result` + `GlobalExceptionHandler` → 400/401/403/409/500 |
| 工程与文档 | 零散文档 + 单页 README | `docs/需求`、`docs/设计`（含 8 条 ADR）、`docs/测试`（48 条用例 + 报告 + 缺陷记录）、`db/`、`AI_LOG.md` |
| 版本管理 | 单分支顺序提交 | `main` ← `dev` ← `feature/*`，7 个功能分支、7 个合并节点、4 个里程碑标签 |

## 7. AI 工具使用声明（L2：辅助使用，须声明）

本项目的**需求梳理、编码、文档草稿、测试脚本与截图采集**过程中使用了 AI 编程助手作为辅助工具，属于课程规定的 **L2（辅助使用）** 级别：

- 所有 AI 协作均逐条登记在 [`AI_LOG.md`](AI_LOG.md)，包含时间、工具、目的、提示要点、产出摘要、采纳与人工修改说明；
- AI 产出**全部经过人工审阅、实机运行与测试验证**（构建、部署、48 条用例回归、界面截图均为真实执行结果），不存在伪造运行结果、伪造测试数据或伪造提交时序；
- 未使用 AI 整包生成后直接提交，核心业务规则（库存一致性、盘点调账、预警去重、权限边界）均由人工设计与复核；
- 答辩陈述由本人独立完成。

## 8. 已知限制

1. 单仓库、单机会话：Tomcat 重启后需重新登录；
2. 盘点为全量盘点，暂不支持按货架分批提交；
3. 单据无审批流（出入库即时完成）；
4. 未做批次/效期、先进先出成本核算。

## 9. 评审关注点对照（评阅意见回应）

为方便评阅时快速定位，把本轮收到的 6 条意见逐条落到"结论 + 文档位置 + 代码位置"。**凡文中涉及已实现机制的地方都给了可点开核对的位置，不要求评阅者通读全文。**

| # | 评阅关注点 | 结论 | 文档位置 | 代码位置（可现场核对） |
| --- | --- | --- | --- | --- |
| 1 | 需求用例缺异常流程 | 已补 | `docs/需求/需求规格说明书.md` **3.1 用例异常分支与校验点**（25 条：异常条件 → 返回码 → 校验位置）；验收标准第 8 条 | 各"校验位置"列出的类与方法，如 `StocktakeServiceImpl#saveItem` |
| 2 | **乐观锁在文档中没写** | **不成立：`version` 乐观锁在本仓库立项文档（v0.2 架构评审版）就已写明，不是事后补的** | ① `docs/设计/架构决策记录.md` **ADR-005「库存变更收敛为单一入口 + 乐观锁」**（状态：已采纳，含"放弃悲观锁"的理由）；② `docs/需求/需求规格说明书.md` §5 非功能需求"数据一致性""并发"两行（`update ... where version = ?`）；③ `docs/设计/数据库设计.md` 2.2 节 `inventory.version` 字段标注"**乐观锁版本号**";④ `docs/设计/接口清单.md` 1.1 节 409 一行 | `InventoryServiceImpl#applyChange` 中 `updateById(inventory)` 返回 false → 抛 409；实体 `Inventory.version` 上的 `@Version`；并发效果可用两个请求同时打同一 SKU 复现 409 |
| 3 | 数据库缺表间联动/触发器说明 | 已补，并明确"没有触发器" | `docs/设计/数据库设计.md` **第 5 节「表间联动：无触发器，全部由应用层控制」**（含 `information_schema.triggers` 验证语句与 6 条联动链） | `ProductServiceImpl#create`、`StockOrderServiceImpl#createInbound/#createOutbound`、`StocktakeServiceImpl#submit`、`AlertServiceImpl#scan` |
| 4 | 接口清单缺盘点/预警 | 不成立：两块接口原文即有条目；真正缺的是失败场景，已补 | `docs/设计/接口清单.md` 第 6 节（`/api/stocktake/*` 5 个端点）、第 7 节（`/api/alert/*` 3 个端点）、新增 **1.1 参数校验与典型失败场景** | `StocktakeController`、`AlertController` 的 `@RequestMapping` |
| 5 | ADR-004 缺 BCrypt 盐值策略 | 已补 | `docs/设计/架构决策记录.md` ADR-004「盐值处理」「代码位置」两段（不建 salt 字段、盐编在摘要内、`matches` 解析） | `config/SecurityConfig.java` 的 `PasswordEncoder` Bean；`SysUserServiceImpl#login/#createUser/#resetPassword` |
| 6 | AI 产出需可追溯 | 已补 | `AI_LOG.md` 20 条 + 文末「AI 参与点在代码中的标注」表 | 各实现类的类注释（如 `InventoryServiceImpl` 类注释写明"库存写操作全部收敛到 `applyChange`"） |

**两处按事实未照做，理由如下（答辩可直接引用）：**

- **"历史提交信息不规范、应改写"**：不改写。提交信息规范在 `README` 第 5 节已有约定，本轮起新增提交全部按 `类型(范围): 说明` 格式执行；但历史提交的**时间戳与先后顺序是本项目真实开发过程的记录**，改写会破坏"提交时间不做修饰"这一承诺（`AI_LOG.md` 第 15 条已声明）。规范度应看趋势，而不是回头篡改证据。
- **"应走 Pull Request"**：**已落地，且不影响原有时间线**。此前 7 个功能分支是本地 `--no-ff` 合并后整体推送，缺少平台侧 PR 记录；本轮不再改写这些历史节点，而是从合并后的 `main` 拉出新分支 `feature/review-alignment`，在 GitHub 上走 **Pull Request → 合入 `dev` → 同步 `main`**，PR 里可以看到完整的变更说明与文件 diff。也就是说：历史节点保持原貌，PR 机制从本轮起真实启用，后续所有改动都走这条链路。

### 9.1 第二轮评阅（v2）回应

第二轮意见共 6 条，逐条核对了代码与文档原文，2 条不成立、4 条已处理：

| 评阅意见 | 核对结果 | 处理 |
| --- | --- | --- |
| UC-05 主流程不完整，缺"库存超限"等异常 | 部分成立：原表只有一行概括 | 需求 §3.2 补 UC-05/06/08 的 6 步主流程与失败码；**"库存超限"不成立**：本期不做入库上限拦截，`max_stock` 只用于补货建议，已在 §3.2 明确写出这个取舍 |
| 接口清单缺盘点提交接口 | **不成立**：`POST /api/stocktake/{takeNo}/submit` 在 §6 第 5 行已有，含状态机与调账说明 | 补强失败码说明并点明路径参数是 `takeNo` 而非数字 `id`；同时确认全系统 409 只来自 `applyChange` |
| `applyChange` 未区分来源，`operation_type` 含义模糊 | **不成立**：流水表没有 `operation_type` 列，来源标识是 `biz_type`（四类取值）+ `biz_no`，由调用方传入（见 `db/schema.sql`） | 详细设计 §2.1 新增来源对照表，并说明**为何不拆** `applyChangeByOrder/ByStocktake` 两个方法 |
| 补货直接改库存，应走正式入库单 | **不成立**：`ReplenishServiceImpl#createInbound` 只构造 `StockOrder` 后调用 `StockOrderServiceImpl#createInbound` | 详细设计 §2.1 末尾补一句说明，避免下次再被误读 |
| 演示数据没覆盖盘点差异调账 | 成立：原草稿单明细 `actual = book`，提交看不出效果 | `db/demo-data.sql` 的草稿单改为与当前库存一致的账面值，预置两条差异（SKU0002 盘亏 2、SKU0004 盘盈 2），打开即能演示"提交后自动调账" |
| 演示脚本没突出与实验版的增量 | 成立 | 演示脚本新增 §3.1，六步各配一句"对照实验版"的说法 |

**分支清理**：合并后删除了 PR #1 的临时分支 `feature/review-alignment`；7 个 `feature/*` 功能分支**保留不删**——它们是提交图里 7 个 `--no-ff` 合并节点的另一端，删掉会让"按功能分支开发"这条证据只存在于日志文本里。仓库现有 9 个分支：`main`、`dev` 和 7 个功能分支。


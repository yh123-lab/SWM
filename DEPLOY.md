# 部署说明

面向「换一台机器能否跑起来」编写。全部命令在 Windows 10/11 + PowerShell 7 下实测通过，Linux/macOS 的差异处单独标注。

## 1. 环境要求

| 组件 | 版本要求 | 本项目验证版本 | 说明 |
| --- | --- | --- | --- |
| JDK | 8 | `jdk1.8.0_131` | 编译目标 1.8，**不要用 JDK 11/17 构建**；本机若 `JAVA_HOME` 指向 17，构建前需临时切到 JDK 8 |
| Maven | 3.6+ | 3.9.14 | 离线可加 `-o` |
| MySQL | 8.0+ | 9.0 | 字符集 `utf8mb4` |
| Tomcat | 9.0.x | 9.0.124 | 必须是 9.x（`javax.servlet`），Tomcat 10+ 改用 `jakarta.*`，本项目不兼容 |
| 浏览器 | Chrome / Edge 近两年版本 | Edge | 前端为原生 HTML/CSS/JS，无需 Node |

## 2. 建库与初始化

在仓库根目录执行，三条脚本按顺序：

```powershell
mysql -u root -p < db/schema.sql       # 建库 smart_warehouse、8 张表、索引
mysql -u root -p smart_warehouse < db/init-data.sql    # 3 个账号 + 商品 + 库存
mysql -u root -p smart_warehouse < db/demo-data.sql    # 可选：流水、盘点单、预警演示数据
```

校验：

```powershell
mysql -u root -p -e "use smart_warehouse; select count(*) from product; select count(*) from stock_movement;"
```

`demo-data.sql` 由 `tools/gen_demo_data.py` 生成，库存数量与流水严格对平；如自行改动演示数据，请改生成脚本后重新生成，不要手改 SQL。

## 3. 配置数据源（口令不入库）

配置项全部走环境变量，`application.yml` 中为 `${DB_URL}`、`${DB_USERNAME}`、`${DB_PASSWORD}`：

```powershell
$env:DB_URL      = "jdbc:mysql://localhost:3306/smart_warehouse?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "你的口令"
```

也可以复制 `.env.example` 为 `.env` 填写后由启动脚本加载（`.env` 已在 `.gitignore` 中排除）。

## 4. 构建

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk1.8.0_131"   # 关键：显式指向 JDK 8
mvn clean package -DskipTests
```

产物：`target/smart-warehouse.war`，约 22.5 MB（实测 22,512,500 字节）。

## 5. 部署到 Tomcat

```powershell
Copy-Item target\smart-warehouse.war "D:\apache-tomcat-9.0.124\webapps\"
& "D:\apache-tomcat-9.0.124\bin\startup.bat"
```

Linux/macOS 对应 `cp` + `$CATALINA_HOME/bin/startup.sh`。首次启动实测约 3 秒；访问上下文名由 WAR 文件名决定，即 `/smart-warehouse`。

停止：`shutdown.bat`；重部署前建议先停 Tomcat，删除 `webapps\smart-warehouse` 解压目录，避免旧静态资源残留。

## 6. 访问与冒烟验证

入口：<http://localhost:8080/smart-warehouse/login.html>

| 账号 | 口令 | 角色 |
| --- | --- | --- |
| `admin` | `Admin@123` | ADMIN，全部功能 + 用户管理 |
| `keeper` | `Keeper@123` | OPERATOR，无用户管理 |
| `viewer` | `Viewer@123` | VIEWER，只读 |

上线前按这张表走一遍，五项全过即可认为部署成功：

| 序号 | 操作 | 预期结果 |
| --- | --- | --- |
| 1 | 错误口令登录 | 页面提示「用户名或密码错误」，接口返回 HTTP 401 |
| 2 | `admin` 登录 | 进入运营看板，显示商品数、库存总量、7 日趋势 |
| 3 | 出库数量填 999 | 提示「可用库存不足：可用 8，本次出库 999」，HTTP 400，库存不变 |
| 4 | 新建盘点单并录入差异后提交 | 库存按实盘数调整，生成一条 `CHECK` 类型流水 |
| 5 | 用 `viewer` 登录后点任意「新增/办理」 | 提示「无权执行该操作，当前角色：VIEWER」，HTTP 403 |

## 7. 常见问题

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| 启动报 `ClassNotFoundException: javax.servlet.*` | 用了 Tomcat 10+ | 换回 Tomcat 9.0.x |
| 编译报 `invalid target release: 8` 或产物跑不起来 | `JAVA_HOME` 指向 JDK 11/17 | 构建前显式 `JAVA_HOME` 指向 JDK 8 |
| 启动日志 `Access denied for user ''@'localhost'` | 未设置 `DB_PASSWORD` | 按第 3 节注入环境变量后重启 |
| 端口占用 `Address already in use: bind` | 8080 已被占用 | 关掉占用进程，或改 `server.port` |
| 中文乱码 | 连接串缺字符集参数 | 确认 URL 带 `characterEncoding=utf8`，库为 `utf8mb4` |
| 登录后写操作全 403 | 用 `viewer` 账号登录 | 换 `admin` / `keeper`；或用退出后再登录（会话 30 分钟） |

## 8. 安全自查

| 项 | 措施 | 落点 |
| --- | --- | --- |
| 口令存储 | BCrypt 摘要入库，不存明文 | `SecurityConfig`、`sys_user.password` |
| 口令配置 | 数据源口令走环境变量，`.env` 不入库 | `application.yml`、`.gitignore` |
| 越权 | 会话 + 拦截器 + `@RequireRole`，写接口按角色拦截 | `AuthInterceptor` |
| SQL 注入 | 全部走 MyBatis-Plus 参数绑定，无字符串拼接 SQL | `mapper/` |
| 异常暴露 | 统一 `Result` 返回，不向前端抛堆栈 | `GlobalExceptionHandler` |
| 演示账号 | 仅用于课堂演示，生产环境须立即改口令 | `db/init-data.sql` 注释 |

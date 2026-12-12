# 在线购物网站

网络应用架构及其开发课程项目，使用 Servlet + JSP + JDBC 实现。项目重点是 MVC 分工、表单请求处理、数据库 CRUD、订单事务和网站部署。

| 提交信息 | 内容 |
|---|---|
| 学号 | 202330711001 |
| 姓名 | 周家泰 |
| GitHub | [ZhouJiataizjt/Shopping](https://github.com/ZhouJiataizjt/Shopping) |
| 在线演示 | [商城首页](http://8.148.216.205/) |
| 登录入口 | [登录页面](http://8.148.216.205/login) |
| 管理入口 | [管理后台](http://8.148.216.205/admin)，需管理员权限 |
| 验收账号 | 在课程报告中提供，不在公开仓库保存账号口令 |

## 功能

| 顾客端 | 管理端 |
|---|---|
| 注册、登录、注销 | 管理员身份与权限检查 |
| 商品浏览、名称查询、分类筛选、详情 | 商品新增、查询、编辑、下架 |
| 购物车添加、修改数量、移除 | 顾客新增、查询、修改、停用；浏览及购买记录 |
| 填写收货信息、下单、模拟付款 | 订单查询、填写物流单号、发货 |
| 取消待付款订单、确认收货、订单历史 | 销售概览、销售日报 |
| 查看订单及物流状态 | SMTP 配置、发货通知队列、失败重试 |

商品下架和顾客停用采用逻辑删除，历史订单保留。订单保存商品名称、价格快照；结算重新检查库存和价格，使用事务避免部分写入，并防止重复下单和超卖。

**付款为明确标识的模拟支付，未接入真实资金交易。** 邮件具备真实 SMTP 发送实现；截至 2026-11-23，服务器已启用 QQ 邮箱 SMTP。自动化验收使用本机 SMTP 接收器验证传输及中文内容，真实收件箱投递效果未在本次回归中验证。

## 技术与环境

发货邮件包含订单详情链接。顾客未登录时先登录，再自动返回原订单；订单归属检查仍由服务器执行。收到商品后在订单页点击“确认收货”，访问邮件链接不会改变订单状态。邮件链接默认使用 `http://8.148.216.205`，部署到其他地址或子路径时通过 JVM 参数 `-Dshop.publicBaseUrl=https://example.com/shop` 配置公开访问地址。

- JDK 21、Maven 3.9、Tomcat 9、MySQL 8.4、Nginx。
- Servlet 4.0 / JSP 2.3，使用 `javax.servlet`，不能直接部署到使用 `jakarta.servlet` 的 Tomcat 10/11。
- JDBC + PreparedStatement；JSTL / EL；BCrypt 密码哈希；Session 登录状态与 CSRF 表单校验。
- CSS、少量 JavaScript 和本地实拍商品照片，无前端构建步骤。

## 源码结构

```text
src/main/java/edu/course/shop/
├─ model/       JavaBean，保存用户、商品、购物车和订单数据
├─ dao/         JDBC 连接使用、参数化 SQL 和结果映射
├─ service/     订单事务、库存和邮件队列
├─ servlet/     接收参数、调用业务、组织页面跳转
├─ filter/      编码、登录状态、管理员权限与 CSRF 检查
└─ util/        数据库连接、输入校验、页面辅助方法

src/main/webapp/
├─ assets/      CSS、JavaScript、商品实拍照片
├─ META-INF/    Session Cookie 配置
└─ WEB-INF/
   ├─ views/    顾客 JSP、后台 JSP、公共页头和页脚
   └─ web.xml   Session 和 JSP 编码配置

database/       建表 SQL 和演示商品
deploy/         部署脚本、数据库及 SMTP 配置模板
tests/          功能集成测试、页面编码测试
tools/          初始化密码哈希工具
docs/           部署说明、功能验收记录、AI 使用说明、最新测试结果
```

请求流程：浏览器 → Servlet → DAO / Service → JavaBean → JSP。Nginx 提供公网入口并转发至本机 Tomcat；MySQL 仅监听服务器本机。

## 构建与部署

```bash
mvn -B -ntp package
```

生成 `target/shop.war`。首次运行需要先建表、创建初始管理员，并配置外部数据库文件，详见 [部署说明](docs/部署说明.md)。在既有课程服务器执行：

```bash
cd /srv/projects/在线购物网站
bash deploy/deploy.sh
```

该脚本面向当前 Linux/systemd 服务器，会备份旧 WAR、替换 Tomcat ROOT 应用并重启服务，期间网站短暂不可用；不会重新初始化业务数据库。

## 验证与说明

- [功能验收记录](docs/功能验收记录.md)：47 项隔离功能检查、14 个页面编码检查通过。
- [部署说明](docs/部署说明.md)：环境、数据库、外部配置、构建部署及测试条件。
- [AI 使用情况说明](docs/AI使用情况说明.md)：辅助范围及需本人复核的内容。

完整流程测试会创建并清理测试数据，需要 MySQL 管理权限和本地测试账号配置，只能在 SMTP 关闭且无真实操作的测试环境运行。不要直接在已启用真实发信的线上环境执行。Maven 打包成功仅代表编译和打包完成，不代替 HTTP 功能验收。

## 已知限制及提交材料

- 当前网站使用 HTTP，未配置域名或 HTTPS。
- 未付款订单占用库存，取消后归还；尚无超时自动取消。
- 数据按课程演示规模处理，未完成大规模负载或跨浏览器视觉验收。
- 邮件队列是简化单实例实现，极端故障可能重复发送通知。
- 正式报告需按课程模板补充数据库设计、部署与功能截图、测试账号及 AI 使用说明；保持网站在报告提交后三个月内可供校园网访问。

## 顾客浏览与购买记录

已登录顾客成功打开商品详情时新增一条浏览记录（重复访问分别记录），游客、管理员及无效商品访问不记录。后台“浏览记录”支持按顾客姓名/用户名、商品名称和起止日期筛选，每页20条。商品和顾客停用后保留历史记录。

后台“顾客管理 → 查看记录”显示基本资料、浏览历史、购买历史、付款时间及消费汇总；订单链接可查看商品明细。消费汇总仅统计 PAID、SHIPPED、COMPLETED，排除待付款和取消订单。浏览与购买记录分别分页，只有管理员可以访问。

已有数据库升级时先执行 `database/migrations/001-browse-logs.sql`，再部署新 WAR。首次初始化使用 `database/schema.sql`，现在包含七张业务表。升级只新增浏览日志表，不补造历史浏览数据。


## 作者

周家泰　202330711001

## 主要代码文件说明

| 文件 | 作用 |
|---|---|
| `model/User.java`、`Product.java` | 保存用户资料、角色和商品数据 |
| `model/CartItem.java`、`Order.java`、`OrderItem.java` | 保存购物车、订单及购买时的商品快照 |
| `util/DBUtil.java` | 读取外部数据库配置并创建 JDBC 连接 |
| `util/Input.java`、`Web.java` | 参数校验、Session 读取、页面转发和重定向 |
| `filter/SecurityFilter.java` | 编码、登录身份、管理员权限和 CSRF 校验 |
| `servlet/AuthServlet.java` | 注册、登录、注销 |
| `servlet/CatalogServlet.java` | 商品列表和详情，记录顾客浏览 |
| `servlet/CartServlet.java` | 购物车查询、数量修改和移除 |
| `servlet/OrderServlet.java` | 结算、个人订单列表、订单详情和状态操作 |
| `servlet/AdminProductServlet.java`、`AdminCustomerServlet.java` | 后台商品及顾客维护 |
| `servlet/AdminOrderServlet.java`、`AdminDashboardServlet.java` | 后台发货、统计和邮件配置 |
| `servlet/CustomerActivityServlet.java` | 管理端浏览与购买记录、顾客个人浏览记录及分页 |
| `dao/UserDao.java`、`ProductDao.java`、`CartDao.java` | 用户、商品、购物车的参数化 SQL |
| `dao/OrderDao.java` | 查询订单和商品明细，列表展示商品名称、数量及订单编号 |
| `dao/CustomerActivityDao.java`、`ReportDao.java` | 浏览记录、消费汇总、销售统计及邮件任务查询 |
| `service/OrderService.java` | 下单事务、库存校验、取消、模拟付款、发货和收货 |
| `service/MailService.java` | 定时读取邮件队列，通过 SMTP 发送发货通知 |
| `WEB-INF/views/orders.jsp`、`browse-history.jsp` | 顾客订单列表、个人浏览记录页面 |
| `WEB-INF/views/` 其他 JSP | 登录注册、商品、购物车、结算及后台页面 |
| `assets/style.css`、`app.js`、`photos/` | 页面布局、确认交互和商品实拍照片 |
| `database/schema.sql`、`database/migrations/` | 初始化表结构及已有数据库的增量更新 |
| `deploy/deploy.sh` | Maven 构建、WAR 备份和 Tomcat 部署 |
| `tests/` | 功能、访问权限和页面测试脚本 |

Java 文件相对于 `src/main/java/edu/course/shop/`，页面和静态资源相对于 `src/main/webapp/`。顾客登录后可从导航进入“浏览记录”，按商品名称或日期查询本人记录。

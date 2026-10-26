# 在线购物网站

基于 Servlet + JSP + JDBC 的课程项目。以清晰、可解释的代码为目标，不使用 Spring Boot、Vue 或 MyBatis 隐藏基础请求流程。

- 商城：[http://8.148.216.205/](http://8.148.216.205/)
- 登录：[/login](http://8.148.216.205/login)
- 后台：[/admin](http://8.148.216.205/admin)，需管理员登录
- 管理员和体验顾客的初始密码：本地 `.local/访问账号.txt`（不进入 Git）
- 学号、姓名：**待本人填写后再提交课程作业**

## 功能

| 顾客端 | 管理后台 |
|---|---|
| 注册、登录、退出 | 管理员权限验证 |
| 商品浏览、名称搜索、分类筛选、详情 | 商品新增、编辑、下架 |
| 购物车添加、改数量、移除 | 顾客新增、查询、编辑、停用 |
| 收货信息、订单创建 | 订单查询、物流单号、发货 |
| 明确标注的模拟支付 | 销售概览、按付款日期统计日报 |
| 取消未支付订单、确认收货、历史详情 | SMTP 设置、邮件状态和失败重试 |

商品下架、顾客停用采用逻辑删除，历史订单仍然可查。分类固定为学习文具、数码配件、生活好物。商品使用项目自带的原创 SVG 插图，可在后台选择。

**付款为课程演示的模拟支付，没有接入真实支付平台。** 是否满足最终评分要求以任课老师要求为准。

**邮件功能已实现且用本机 SMTP 接收器验证，但目前没有真实邮箱配置。** 默认关闭发送，发货邮件保留为待发送；在后台填写真实 SMTP 地址、端口、用户名、发件邮箱、授权码并启用后自动处理。

## 环境

JDK 21、Maven 3.9、Tomcat 9、MySQL 8.4、Nginx。

Servlet 采用 `javax.servlet`，不能把本项目直接放进使用 `jakarta.servlet` 的 Tomcat 10/11。

## 目录与职责

```text
src/main/java/edu/course/shop/
├─ model/       JavaBean，只保存数据
├─ dao/         JDBC 和 SQL
├─ service/     订单事务、邮件队列
├─ servlet/     读参数、调用业务、页面跳转
├─ filter/      编码、登录权限、CSRF
└─ util/        连接、校验和页面辅助

src/main/webapp/
├─ assets/      CSS、少量 JavaScript、SVG 插图
├─ META-INF/    Session Cookie 配置
└─ WEB-INF/
   ├─ views/    顾客页面、后台页面、公共页头页脚
   └─ web.xml   Session 与 JSP 编码配置

database/       建表和演示商品 SQL
deploy/         部署脚本与配置模板
tests/          服务器端集成验收
tools/          密码哈希辅助工具
docs/           阅读指南、部署和验收说明
```

建议先阅读 [代码阅读与记忆路线](docs/代码阅读与记忆路线.md)，再读 [部署与同步说明](docs/部署与同步说明.md)。

## 服务器构建与部署

SSH 登录后执行：

```bash
cd /srv/projects/在线购物网站
mvn -B -ntp package
bash deploy/deploy.sh
```

部署脚本会先构建，再替换 Tomcat ROOT 应用并重启 Tomcat。构建失败不会动线上应用；上一版 WAR 保留在 `/var/cache/course-env/shop-previous.war`。替换应用期间会短暂不可访问。

外部数据库配置：`/etc/course-shop/database.properties`。SMTP 配置：`/var/lib/course-shop/mail.properties`。真实密码不放入源码。

完整初始化步骤见部署说明；当前服务器已经初始化，不要重复导入演示数据。

## 测试

```bash
python3 tests/integration.py
```

测试使用 e2e_ 前缀账户和商品，结束后精确清理。它需要服务器本地 MySQL 管理权限及 `.local/access.json`。只有在 SMTP 处于关闭状态、无人同时修改后台配置的开发验收时运行，以免影响真实邮件。

结果记录：[test-results.json](docs/test-results.json)。其中 SMTP 验证仅连接本机测试接收器，不向任何真实邮箱发信。

## 当前范围

已完成网站代码、部署和功能验收。正式实验报告、学号姓名、GitHub/Gitee 仓库发布、真实邮箱配置和真实支付接入不在当前已完成项中。没有配置域名或 HTTPS，当前是 HTTP 演示入口。

请保留服务器至报告提交后三个月，并按课程要求验证校园网访问。

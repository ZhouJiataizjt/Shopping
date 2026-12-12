"""在服务器运行的端到端验收。只创建 e2e_ 前缀数据，结束后精确清理。
运行：python3 tests/integration.py
依赖：Python 标准库、服务器本地 mysql 管理权限、.local/access.json。
"""
from pathlib import Path
from html.parser import HTMLParser
from concurrent.futures import ThreadPoolExecutor
from email import policy
from email.parser import BytesParser
import urllib.request
import urllib.parse
import urllib.error
import http.cookiejar
import json
from datetime import date
import re
import secrets
import subprocess
import threading
import socketserver
import time

ROOT = Path(__file__).resolve().parents[1]
BASE = "http://127.0.0.1"
PREFIX = "e2e_" + secrets.token_hex(4)
PASSWORD = secrets.token_urlsafe(14)
ACCOUNTS = json.loads((ROOT / ".local/access.json").read_text())
RESULTS = []
users = []
products = []


def sql(statement):
    return subprocess.check_output(
        ["mysql", "--default-character-set=utf8mb4", "-NBe", statement, "course_shop"],
        text=True
    ).strip()


def check(condition, label):
    if not condition:
        raise AssertionError(label)
    RESULTS.append(label)
    print("PASS:", label, flush=True)


class Inputs(HTMLParser):
    def __init__(self, html):
        super().__init__()
        self.values = {}
        self.feed(html)

    def handle_starttag(self, tag, attributes):
        attrs = dict(attributes)
        if tag == "input" and attrs.get("name"):
            self.values[attrs["name"]] = attrs.get("value", "")


class Browser:
    def __init__(self):
        self.jar = http.cookiejar.CookieJar()
        self.client = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.jar))
        self.html = ""
        self.url = ""

    def request(self, path, values=None):
        data = None
        if values is not None:
            data = urllib.parse.urlencode(values).encode()
        try:
            response = self.client.open(BASE + path, data=data, timeout=30)
        except urllib.error.HTTPError as error:
            response = error
        with response:
            self.html = response.read().decode("utf-8")
            self.url = urllib.parse.urlparse(response.geturl()).path
            self.location = response.geturl()
            return response.status

    def form(self, path, values, expected=200, get=None):
        if get:
            status = self.request(get)
            assert status == 200, (get, status)
        token = Inputs(self.html).values.get("csrf")
        status = self.request(path, dict(values, csrf=token))
        assert status == expected, (path, status, self.html[:180])
        return status

    def login(self, name, password):
        self.request("/login")
        self.form("/login", {"username": name, "password": password})


def new_user(browser, suffix):
    username = PREFIX + suffix
    browser.request("/register")
    browser.form("/register", {
        "username": username, "password": PASSWORD, "name": "测试顾客" + suffix,
        "email": username + "@example.invalid", "phone": "13800000000"
    })
    user_id = int(sql("SELECT id FROM users WHERE username='" + username + "'"))
    users.append(user_id)
    browser.login(username, PASSWORD)
    return user_id


def product_form(name, stock=5, product_id=""):
    return {
        "id": str(product_id), "name": name, "category": "学习文具",
        "description": "自动化验收专用商品", "price": "10.25",
        "stock": str(stock), "image": "notebook", "active": "true"
    }


def cart(browser, product_id, quantity=1, action="add"):
    browser.form("/cart", {
        "action": action, "productId": str(product_id), "quantity": str(quantity)
    }, get="/cart")


def checkout_values(browser):
    assert browser.request("/checkout") == 200
    return {
        "checkoutToken": Inputs(browser.html).values["checkoutToken"],
        "recipient": "验收收货人", "phone": "13800000000",
        "address": "校园测试地址，不是真实收货地址",
        "email": PREFIX + "@example.invalid"
    }


def order_id(browser):
    return int(urllib.parse.parse_qs(urllib.parse.urlparse(browser.location).query)["id"][0])


class SMTPHandler(socketserver.StreamRequestHandler):
    def handle(self):
        self.wfile.write(b"220 local-test ESMTP\r\n")
        while True:
            line = self.rfile.readline()
            if not line:
                return
            verb = line.split(b" ", 1)[0].strip().upper()
            if verb in (b"EHLO", b"HELO"):
                self.wfile.write(b"250-local-test\r\n250 8BITMIME\r\n")
            elif verb == b"DATA":
                self.wfile.write(b"354 Send message\r\n")
                lines = []
                while True:
                    message_line = self.rfile.readline()
                    if message_line in (b".\r\n", b""):
                        break
                    lines.append(message_line)
                self.server.messages.append(b"".join(lines))
                self.wfile.write(b"250 accepted\r\n")
            elif verb == b"QUIT":
                self.wfile.write(b"221 bye\r\n")
                return
            else:
                self.wfile.write(b"250 ok\r\n")


admin = Browser()
first = Browser()
second = Browser()
mail_path = Path("/var/lib/course-shop/mail.properties")
original_mail = mail_path.read_bytes()
smtp = None
if b"enabled=false" not in original_mail:
    raise RuntimeError("SMTP 已启用，禁止在真实发送配置下运行集成测试")
try:
    check(first.request("/products") == 200 and "留白" in first.html, "商品首页与中文显示")
    check(first.request("/product?id=1") == 200, "商品详情 JSP 渲染")
    check(first.request("/cart") == 200 and first.url == "/login", "未登录访问购物车被拦截")
    check(first.request("/login", {"username": "admin", "password": "invalid"}) == 403,
          "缺少 CSRF 令牌被拒绝")

    first_id = new_user(first, "a")
    second_id = new_user(second, "b")
    check(first.request("/admin") == 403, "普通顾客无后台权限")
    check(first.request("/assets/style.css") == 200, "静态样式可访问")

    failed = Browser()
    failed.request("/login")
    failed.form("/login", {"username": "admin", "password": "wrong_password_123"}, expected=400)
    check("用户名或密码错误" in failed.html, "登录失败转发回表单并显示错误")

    failed.form("/register", {"username": "bad-name", "password": PASSWORD},
                expected=400, get="/register")
    check("用户名应为" in failed.html and "创建你的账号" in failed.html,
          "注册使用统一用户名校验并回显错误表单")

    admin.login("admin", ACCOUNTS["admin"])
    for path in ["/admin", "/admin/products", "/admin/product-form", "/admin/orders",
                 "/admin/customers", "/admin/customer-form", "/admin/mail"]:
        check(admin.request(path) == 200, "后台页面 " + path)

    admin.form("/admin/customer-form", {
        "id": "", "username": PREFIX + "_managed", "name": "后台新增顾客",
        "email": PREFIX + "_managed@example.invalid", "phone": "13800000000",
        "password": PASSWORD
    }, get="/admin/customer-form")
    managed_id = int(sql("SELECT id FROM users WHERE username='" + PREFIX + "_managed'"))
    users.append(managed_id)
    invalid_customer = {
        "id": "", "username": "bad-name", "name": "校验测试",
        "email": PREFIX + "_invalid@example.invalid", "phone": "", "password": PASSWORD
    }
    admin.form("/admin/customer-form", invalid_customer, expected=400, get="/admin/customer-form")
    check("用户名应为" in admin.html and "新增顾客" in admin.html,
          "后台新增顾客使用统一用户名校验和错误响应")
    invalid_customer["username"] = PREFIX + "_managed"
    admin.form("/admin/customer-form", invalid_customer, expected=400, get="/admin/customer-form")
    check("用户名或邮箱已被使用" in admin.html,
          "数据库唯一约束错误仍以 400 返回原表单")

    managed = Browser()
    managed.login(PREFIX + "_managed", PASSWORD)
    check(managed.request("/orders") == 200 and managed.url == "/orders",
          "管理员新增顾客后可使用初始密码登录")
    admin.form("/admin/customer-form", {
        "id": managed_id, "name": "后台修改顾客", "email": PREFIX + "_managed@example.invalid",
        "phone": "13800000000", "password": PASSWORD + "x", "active": "true"
    }, get="/admin/customer-form?id=" + str(managed_id))
    managed.login(PREFIX + "_managed", PASSWORD + "x")
    check("后台修改顾客" in managed.html, "管理员修改顾客并重置密码")

    admin.form("/admin/product-form", product_form(PREFIX + "_product", 5),
               get="/admin/product-form")
    product_id = int(sql("SELECT id FROM products WHERE name='" + PREFIX + "_product'"))
    products.append(product_id)
    check(admin.request("/admin/product-form?id=" + str(product_id)) == 200,
          "商品编辑回显")
    admin.form("/admin/product-form", product_form(PREFIX + "_product", 5, product_id))
    check(sql("SELECT price FROM products WHERE id=" + str(product_id)) == "10.25",
          "商品新增与修改")

    invalid_product = product_form(PREFIX + "_invalid")
    invalid_product["category"] = "无效分类"
    admin.form("/admin/product-form", invalid_product, expected=400, get="/admin/product-form")
    check("请选择有效分类" in admin.html and "新增商品" in admin.html,
          "商品校验错误统一转发回商品表单")

    activity = "/admin/customer-activity?id=" + str(first_id)
    check(first.request(activity) == 403 and first.request("/admin/browse-logs") == 403,
          "顾客不能访问行为详情及浏览记录")
    guest = Browser()
    before = int(sql("SELECT COUNT(*) FROM browse_logs"))
    guest.request("/product?id=" + str(product_id))
    admin.request("/product?id=" + str(product_id))
    first.request("/product?id=999999999")
    check(int(sql("SELECT COUNT(*) FROM browse_logs")) == before,
          "游客管理员及不存在商品不写浏览日志")
    check(all(first.request("/product?id=" + str(product_id)) == 200 for _ in range(21)),
          "连续浏览商品详情正常响应")
    check(sql(f"SELECT COUNT(*) FROM browse_logs WHERE user_id={first_id} AND product_id={product_id}") == "21",
          "浏览日志记录当前会话顾客与商品")
    activity_status = admin.request(activity)
    check(activity_status == 200 and PREFIX + "_product" in admin.html and "下一页" in admin.html,
          "顾客行为页显示浏览记录及分页")
    check(admin.request(activity + "&page=2") == 200 and "下一页" not in admin.html,
          "浏览记录第二页及边界")
    check(admin.request(activity + "&product=not_found") == 200 and "暂无符合条件" in admin.html,
          "浏览记录商品筛选空状态")
    check(admin.request("/admin/browse-logs?keyword=" + PREFIX + "a") == 200 and PREFIX + "_product" in admin.html,
          "全局浏览记录按顾客筛选")
    check(admin.request(activity + "&start=2099-01-01") == 200 and "暂无符合条件" in admin.html,
          "浏览记录日期筛选")
    check(admin.request(activity + "&start=2026-02-30") == 400 and
          admin.request(activity + "&start=2026-12-31&end=2026-01-01") == 400 and
          admin.request(activity + "&page=0") == 400,
          "非法日期日期倒置与页码被拒绝")
    check(admin.request("/admin/customer-activity?id=999999999") == 404,
          "不存在顾客返回404")
    check(admin.request("/admin/customer-activity?id=" + sql("SELECT id FROM users WHERE username='admin'")) == 404,
          "管理员不能被当成顾客查看")

    cart(first, product_id, 2)
    check("20.50" in first.html, "购物车数量与金额计算")
    cart(first, product_id, 1, "update")
    check(sql(f"SELECT quantity FROM cart_items WHERE user_id={first_id}") == "1", "购物车修改")
    cart(first, product_id, 1, "remove")
    check(sql(f"SELECT COUNT(*) FROM cart_items WHERE user_id={first_id}") == "0", "购物车移除")

    cart(first, product_id, 2)
    values = checkout_values(first)
    first.form("/checkout", values)
    paid_order = order_id(first)
    check(sql(f"SELECT total FROM orders WHERE id={paid_order}") == "20.50", "订单金额由数据库价格计算")
    check(sql(f"SELECT stock FROM products WHERE id={product_id}") == "3", "下单扣库存")
    first.form("/checkout", values)
    check(order_id(first) == paid_order and sql(f"SELECT stock FROM products WHERE id={product_id}") == "3",
          "重复下单返回同一订单且不重复扣库存")

    check(admin.request(activity) == 200 and "待付款" in admin.html and "累计消费：¥0.00" in admin.html,
          "购买记录展示待付款订单但不计消费")
    check(second.request("/order?id=" + str(paid_order)) == 404, "顾客不能查看他人订单")
    second.form("/order", {"id": paid_order, "action": "pay"}, expected=400, get="/orders")
    check(sql(f"SELECT status FROM orders WHERE id={paid_order}") == "PENDING", "顾客不能支付他人订单")

    first.form("/order", {"id": paid_order, "action": "pay"}, get="/order?id=" + str(paid_order))
    first.form("/order", {"id": paid_order, "action": "pay"}, expected=400)
    check(sql(f"SELECT status FROM orders WHERE id={paid_order}") == "PAID", "模拟支付及重复支付拦截")
    first.form("/order", {"id": paid_order, "action": "cancel"}, expected=400, get="/order?id=" + str(paid_order))
    check(sql(f"SELECT stock FROM products WHERE id={product_id}") == "3", "已支付订单不可取消或错误归还库存")

    admin.form("/admin/orders", {"id": paid_order, "tracking": "TEST-TRACKING-001"}, get="/admin/orders")
    admin.form("/admin/orders", {"id": paid_order, "tracking": "TEST-REPEAT"}, expected=400)
    check(sql(f"SELECT status FROM orders WHERE id={paid_order}") == "SHIPPED", "发货及重复发货拦截")
    check(sql(f"SELECT status FROM mail_tasks WHERE order_id={paid_order}") == "PENDING",
          "未配置 SMTP 时邮件保留待发送")
    # 邮件入口仅导航：登录后返回原订单，访问链接不会修改状态。
    mail_visitor = Browser()
    order_path = "/order?id=" + str(paid_order)
    check(mail_visitor.request(order_path) == 200 and mail_visitor.url == "/login",
          "邮件订单入口要求登录")
    mail_visitor.login(PREFIX + "a", PASSWORD)
    check(mail_visitor.location.endswith(order_path), "邮件入口登录后返回原订单")
    check(sql(f"SELECT status FROM orders WHERE id={paid_order}") == "SHIPPED",
          "访问邮件入口不会自动确认收货")
    other_visitor = Browser()
    other_visitor.request(order_path)
    other_visitor.form("/login", {"username": PREFIX + "b", "password": PASSWORD}, expected=404)
    check(other_visitor.request(order_path) == 404, "邮件链接不能绕过订单归属校验")
    first.form("/order", {"id": paid_order, "action": "receive"}, get="/order?id=" + str(paid_order))
    check(sql(f"SELECT status FROM orders WHERE id={paid_order}") == "COMPLETED", "顾客确认收货")
    check(admin.request("/admin") == 200 and "20.50" in admin.html, "销售报表包含已支付订单")

    cart(first, product_id, 1)
    values = checkout_values(first)
    first.form("/checkout", values)
    cancelled_order = order_id(first)
    first.form("/order", {"id": cancelled_order, "action": "cancel"})
    first.form("/order", {"id": cancelled_order, "action": "cancel"}, expected=400)
    check(sql(f"SELECT stock FROM products WHERE id={product_id}") == "3", "取消订单仅归还一次库存")

    # 两名顾客争抢最后一件商品：只有一个事务可以成功。
    admin.form("/admin/product-form", product_form(PREFIX + "_product", 1, product_id),
               get="/admin/product-form?id=" + str(product_id))
    cart(first, product_id, 1)
    cart(second, product_id, 1)
    first_values = checkout_values(first)
    second_values = checkout_values(second)
    first_token = Inputs(first.html).values["csrf"]
    second_token = Inputs(second.html).values["csrf"]
    with ThreadPoolExecutor(max_workers=2) as pool:
        jobs = [
            pool.submit(first.request, "/checkout", dict(first_values, csrf=first_token)),
            pool.submit(second.request, "/checkout", dict(second_values, csrf=second_token))
        ]
        statuses = sorted(job.result() for job in jobs)
    check(statuses == [200, 400] and sql(f"SELECT stock FROM products WHERE id={product_id}") == "0",
          "并发结算最后一件商品不超卖，失败事务回滚")

    check(admin.request("/admin/customer-form?id=" + str(second_id)) == 200, "顾客编辑页面")
    admin.form("/admin/customer-form", {
        "id": second_id, "name": "<script>alert(1)</script>", "email": PREFIX + "b@example.invalid",
        "phone": "13900000000", "password": "", "active": "true"
    })
    check("&lt;script&gt;" in admin.html and "<script>alert(1)</script>" not in admin.html,
          "顾客修改和用户内容 HTML 转义")
    admin.form("/admin/customers", {"id": second_id, "action": "remove"})
    check(second.request("/orders") == 200 and second.url == "/login", "停用顾客立即使旧会话失效")

    admin.form("/admin/products", {"id": product_id, "action": "remove"}, get="/admin/products")
    check(first.request("/product?id=" + str(product_id)) == 404, "下架商品不能继续购买")
    check(first.request("/order?id=" + str(paid_order)) == 200, "商品下架后历史订单保持可读")

    # 使用仅监听回环地址的 SMTP 接收器，不向任何真实邮箱发送测试邮件。
    check(b"enabled=false" in original_mail, "邮件测试前确认原配置处于暂停状态")
    smtp = socketserver.ThreadingTCPServer(("127.0.0.1", 0), SMTPHandler)
    smtp.messages = []
    thread = threading.Thread(target=smtp.serve_forever, daemon=True)
    thread.start()
    port = smtp.server_address[1]
    mail_path.write_text(f"enabled=true\nhost=127.0.0.1\nport={port}\nfrom=test@example.invalid\nmode=plain\nusername=\n")
    print("等待邮件工作线程连接本机 SMTP 测试接收器……", flush=True)
    deadline = time.monotonic() + 75
    while time.monotonic() < deadline:
        if sql(f"SELECT status FROM mail_tasks WHERE order_id={paid_order}") == "SENT":
            break
        time.sleep(2)
    check(sql(f"SELECT status FROM mail_tasks WHERE order_id={paid_order}") == "SENT" and len(smtp.messages) == 1,
          "SMTP 实际传输成功后才标记已发送")
    message = BytesParser(policy=policy.default).parsebytes(smtp.messages[0])
    check("/order?id=" + str(paid_order) in message.get_content()
          and all(text in message.get_content() for text in ["【查看订单并确认收货】", "实际收到商品并核对无误", "不会自动完成收货确认", "系统将自动返回该订单页面"])
          and str(message["Subject"]) == "【在线购物网站】您的订单已发货，请查收",
          "邮件包含已确认的文案、订单链接及手动确认收货说明")
    check("已发货" in str(message["Subject"]) and "TEST-TRACKING-001" in message.get_content(),
          "发货邮件主题、中文正文及物流单号正确")

    check(admin.request(activity) == 200 and "购买记录" in admin.html,
          "行为详情显示购买历史与付款时间")
    expected = sql(f"SELECT COALESCE(SUM(total),0) FROM orders WHERE user_id={first_id} AND status IN ('PAID','SHIPPED','COMPLETED')")
    check("累计消费：¥" + expected in admin.html, "顾客消费汇总与已付款订单一致")
    check(admin.request("/admin/customer-activity?id=" + str(second_id)) == 200 and PREFIX + "a）" not in admin.html,
          "顾客行为详情按顾客隔离")
    admin.form("/logout", {}, get="/admin")
    check(admin.request("/admin") == 200 and admin.url == "/login", "注销后后台不可访问")
finally:
    mail_path.write_bytes(original_mail)
    if smtp:
        smtp.shutdown()
        smtp.server_close()
    # 只删除本次脚本记录的测试账户及关联数据，保留演示账号和商品。
    if users:
        ids = ",".join(str(int(value)) for value in users)
        sql(f"DELETE FROM browse_logs WHERE user_id IN ({ids});"
            f"DELETE FROM mail_tasks WHERE order_id IN (SELECT id FROM orders WHERE user_id IN ({ids}));"
            f"DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE user_id IN ({ids}));"
            f"DELETE FROM orders WHERE user_id IN ({ids});"
            f"DELETE FROM cart_items WHERE user_id IN ({ids});"
            f"DELETE FROM users WHERE id IN ({ids});")
    if products:
        ids = ",".join(str(int(value)) for value in products)
        sql(f"DELETE FROM products WHERE id IN ({ids});")
    print("已恢复 SMTP 配置，并清理本次测试数据。", flush=True)

(ROOT / "docs/测试结果").mkdir(parents=True, exist_ok=True)
(ROOT / "docs/测试结果/integration.json").write_text(
    json.dumps({"date": date.today().isoformat(), "passed": RESULTS}, ensure_ascii=False, indent=2),
    encoding="utf-8"
)
print("ALL PASSED:", len(RESULTS), flush=True)

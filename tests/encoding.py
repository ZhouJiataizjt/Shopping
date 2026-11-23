"""编码回归：同时检查 HTTP 响应头、JSP 静态中文和数据库中文。
在服务器运行：python3 tests/encoding.py
"""
from pathlib import Path
import urllib.request
import urllib.parse
import http.cookiejar
import json
from datetime import date
from html.parser import HTMLParser

root = Path(__file__).resolve().parents[1]
accounts = json.loads((root / ".local/access.json").read_text())
client = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
base = "http://127.0.0.1"
results = []


class Inputs(HTMLParser):
    def __init__(self, html):
        super().__init__()
        self.token = ""
        self.feed(html)

    def handle_starttag(self, tag, attributes):
        attrs = dict(attributes)
        if tag == "input" and attrs.get("name") == "csrf":
            self.token = attrs["value"]


def get(path, phrases):
    with client.open(base + path, timeout=20) as response:
        assert response.headers.get_content_charset().lower() == "utf-8"
        html = response.read().decode("utf-8")
    for phrase in phrases:
        assert phrase in html, (path, phrase)
    assert "让校园生活更简单" in html
    results.append(path)
    print("PASS UTF-8:", path)
    return html


get("/products", ["学习有灵感", "生活有好物", "探索全部商品", "留白"])
get("/product?id=1", ["购买数量", "加入购物车"])
get("/register", ["创建你的账号", "联系电话"])
html = get("/login", ["欢迎登录", "用户名", "密码"])
data = urllib.parse.urlencode({
    "csrf": Inputs(html).token,
    "username": "admin",
    "password": accounts["admin"]
}).encode()
with client.open(base + "/login", data=data, timeout=20) as response:
    assert "店铺管理" in response.read().decode("utf-8")

for path, phrases in [
    ("/admin", ["店铺概览", "累计销售额", "销售日报"]),
    ("/admin/products", ["商品管理", "新增商品", "价格"]),
    ("/admin/product-form", ["商品名称", "商品描述"]),
    ("/admin/orders", ["订单管理", "收货人"]),
    ("/admin/customers", ["顾客管理", "姓名"]),
    ("/admin/customer-form", ["新增顾客", "初始密码"]),
    ("/admin/mail", ["邮件通知", "SMTP 设置"]),
    ("/cart", ["购物车"]),
    ("/checkout", ["确认订单"]),
    ("/orders", ["我的订单"])
]:
    get(path, phrases)

(root / "docs/测试结果").mkdir(parents=True, exist_ok=True)
(root / "docs/测试结果/encoding.json").write_text(
    json.dumps({"date": date.today().isoformat(), "passed_pages": results,
                "checks": "UTF-8 header + literal JSP text + shared footer + database Chinese"},
               ensure_ascii=False, indent=2), encoding="utf-8")
print("Encoding regression passed:", len(results))

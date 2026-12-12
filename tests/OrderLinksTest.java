import edu.course.shop.util.OrderLinks;

/** 独立运行的邮件链接边界检查，不依赖数据库或 SMTP。 */
public class OrderLinksTest {
    public static void main(String[] args) {
        check("/order?id=42".equals(OrderLinks.detailPath("42")));
        for (String id : new String[]{null, "", "0", "-1", "01", "9223372036854775808",
                "https://example.com", "42&action=receive", "42\r\nLocation: https://example.com"}) {
            check(OrderLinks.detailPath(id) == null);
        }
        String original = System.getProperty("shop.publicBaseUrl");
        try {
            System.clearProperty("shop.publicBaseUrl");
            check("http://8.148.216.205/order?id=42".equals(OrderLinks.publicUrl(42)));
            System.setProperty("shop.publicBaseUrl", "https://example.com/shop/");
            check("https://example.com/shop/order?id=42".equals(OrderLinks.publicUrl(42)));
            for (String base : new String[]{"//example.com", "javascript:alert(1)",
                    "https://user:pass@example.com", "https://example.com?x=1", "https://example.com/#x"}) {
                System.setProperty("shop.publicBaseUrl", base);
                boolean rejected = false;
                try { OrderLinks.publicUrl(42); }
                catch (IllegalArgumentException e) { rejected = true; }
                check(rejected);
            }
        } finally {
            if (original == null) System.clearProperty("shop.publicBaseUrl");
            else System.setProperty("shop.publicBaseUrl", original);
        }
        System.out.println("OrderLinks: all boundary checks passed");
    }

    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("邮件链接校验失败");
    }
}

// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.util;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import javax.servlet.http.HttpServletRequest;

/** 表单校验统一写在这里；Servlet 只负责调用。 */
public final class Input {
    private Input() {
    }

    public static String text(HttpServletRequest request, String name, int max) {
        String value = request.getParameter(name);
        value = value == null ? "" : value.trim();
        if (value.length() > max) {
            throw new IllegalArgumentException("输入内容过长：" + name);
        }
        return value;
    }

    public static String required(HttpServletRequest request, String name, int max) {
        String value = text(request, name, max);
        if (value.isEmpty()) {
            throw new IllegalArgumentException("请填写完整信息：" + name);
        }
        return value;
    }

    public static long id(HttpServletRequest request, String name) {
        try {
            long value = Long.parseLong(required(request, name, 20));
            if (value > 0) {
                return value;
            }
        } catch (NumberFormatException ignored) {
            // 下面统一给出便于理解的错误信息。
        }
        throw new IllegalArgumentException("编号不合法");
    }

    public static int number(HttpServletRequest request, String name, int min, int max) {
        try {
            int value = Integer.parseInt(required(request, name, 10));
            if (value >= min && value <= max) {
                return value;
            }
        } catch (NumberFormatException ignored) {
        }
        throw new IllegalArgumentException("数量必须在 " + min + " 到 " + max + " 之间");
    }

    /** 登录、注册和后台新增使用相同的用户名规则。 */
    public static String username(HttpServletRequest request) {
        String username = required(request, "username", 30);
        if (!username.matches("[a-zA-Z0-9_]{3,30}")) {
            throw new IllegalArgumentException("用户名应为 3～30 位字母、数字或下划线");
        }
        return username;
    }

    public static String email(HttpServletRequest request) {
        String email = required(request, "email", 100).toLowerCase();
        if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new IllegalArgumentException("请输入有效邮箱");
        }
        return email;
    }

    public static String password(HttpServletRequest request, boolean required) {
        String password = request.getParameter("password");
        password = password == null ? "" : password;
        if (!required && password.isEmpty()) {
            return "";
        }
        // BCrypt 最多处理 72 字节，不能只检查字符数。
        if (password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("密码至少 8 个字符，且不超过 72 个 UTF-8 字节");
        }
        return password;
    }

    public static BigDecimal price(HttpServletRequest request) {
        try {
            BigDecimal value = new BigDecimal(required(request, "price", 12));
            if (value.signum() > 0 && value.compareTo(new BigDecimal("999999.99")) <= 0
                    && value.scale() <= 2) {
                return value.setScale(2);
            }
        } catch (NumberFormatException ignored) {
        }
        throw new IllegalArgumentException("价格应大于 0，最多保留两位小数");
    }
}

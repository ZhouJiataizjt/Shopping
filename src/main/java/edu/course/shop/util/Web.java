// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.util;

import edu.course.shop.model.User;
import java.io.IOException;
import java.util.UUID;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public final class Web {
    private Web() {
    }

    /** Session 保存登录身份；request 只保存当前请求的页面数据。 */
    public static User user(HttpServletRequest request) {
        return (User) request.getSession().getAttribute("user");
    }

    /** 等价于 RequestDispatcher.forward：保留 request，地址栏不变。 */
    public static void view(HttpServletRequest request, HttpServletResponse response, String name)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/" + name + ".jsp").forward(request, response);
    }

    /** 等价于 sendRedirect：浏览器重新请求，request 数据不会保留。 */
    public static void redirect(HttpServletRequest request, HttpServletResponse response, String path)
            throws IOException {
        response.sendRedirect(request.getContextPath() + path);
    }

    /** 错误响应：设状态码 → 存提示 → 转发回指定 JSP。 */
    public static void error(HttpServletRequest request, HttpServletResponse response,
                             int status, String view, String message)
            throws ServletException, IOException {
        response.setStatus(status);
        request.setAttribute("error", message);
        // 转发保留本次 request，JSP 可以显示错误并回显已填字段。
        view(request, response, view);
    }

    /** 一次性提示先存 Session；重定向后的 GET 读取并删除。 */
    public static void flash(HttpServletRequest request, String text) {
        request.getSession().setAttribute("flash", text);
    }

    /** 生成随机令牌，分别用于表单校验或结算去重。 */
    public static String token() {
        return UUID.randomUUID().toString();
    }
}

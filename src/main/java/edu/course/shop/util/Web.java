// AI 辅助初始实现（Codex）；请结合 docs/代码阅读与记忆路线.md 理解和复核。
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

    public static User user(HttpServletRequest request) {
        return (User) request.getSession().getAttribute("user");
    }

    public static void view(HttpServletRequest request, HttpServletResponse response, String name)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/" + name + ".jsp").forward(request, response);
    }

    public static void redirect(HttpServletRequest request, HttpServletResponse response, String path)
            throws IOException {
        response.sendRedirect(request.getContextPath() + path);
    }

    public static void flash(HttpServletRequest request, String text) {
        request.getSession().setAttribute("flash", text);
    }

    public static String token() {
        return UUID.randomUUID().toString();
    }
}

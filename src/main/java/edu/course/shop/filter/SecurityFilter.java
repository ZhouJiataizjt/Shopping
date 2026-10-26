// AI 辅助初始实现（Codex）；请结合 docs/代码阅读与记忆路线.md 理解和复核。
package edu.course.shop.filter;

import edu.course.shop.dao.UserDao;
import edu.course.shop.model.User;
import edu.course.shop.util.Web;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Set;
import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.*;

/** 请求进入业务之前：编码、登录、角色和 CSRF 检查。 */
@WebFilter("/*")
public class SecurityFilter implements Filter {
    private static final Set<String> PRIVATE_PATHS = Set.of("/cart", "/checkout", "/orders", "/order");

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("X-Frame-Options", "DENY");
        resp.setHeader("Referrer-Policy", "same-origin");
        resp.setHeader("Content-Security-Policy",
                "default-src 'self'; img-src 'self' data:; style-src 'self'; script-src 'self'; "
                        + "form-action 'self'; frame-ancestors 'none'; base-uri 'self'");
        String path = req.getServletPath();
        if (path.startsWith("/assets/")) {
            chain.doFilter(req, resp);
            return;
        }
        resp.setHeader("Cache-Control", "no-store");
        req.setAttribute("path", path);
        HttpSession session = req.getSession();
        if (session.getAttribute("csrf") == null) {
            session.setAttribute("csrf", Web.token());
        }

        try {
            // 每次请求核实用户仍处于启用状态，停用后旧 Session 也立即失效。
            User user = (User) session.getAttribute("user");
            if (user != null) {
                user = new UserDao().findById(user.getId());
                if (user == null || !user.isActive()) {
                    session.removeAttribute("user");
                    user = null;
                } else {
                    user.setPasswordHash(null);
                    session.setAttribute("user", user);
                }
            }
            boolean adminPath = path.equals("/admin") || path.startsWith("/admin/");
            if ((adminPath || PRIVATE_PATHS.contains(path)) && user == null) {
                Web.flash(req, "请先登录后继续");
                Web.redirect(req, resp, "/login");
                return;
            }
            if (adminPath && !"ADMIN".equals(user.getRole())) {
                resp.setStatus(403);
                req.setAttribute("error", "此页面仅管理员可访问");
                Web.view(req, resp, "error");
                return;
            }
            if ("POST".equals(req.getMethod())
                    && !session.getAttribute("csrf").equals(req.getParameter("csrf"))) {
                resp.setStatus(403);
                req.setAttribute("error", "页面已过期，请刷新页面后重新提交");
                Web.view(req, resp, "error");
                return;
            }
            if ("GET".equals(req.getMethod())) {
                req.setAttribute("flash", session.getAttribute("flash"));
                session.removeAttribute("flash");
            }
            chain.doFilter(req, resp);
        } catch (IllegalArgumentException e) {
            resp.setStatus(400);
            req.setAttribute("error", e.getMessage());
            Web.view(req, resp, "error");
        } catch (Exception e) {
            req.getServletContext().log("请求处理失败：" + path, e);
            if (!resp.isCommitted()) {
                resp.setStatus(500);
                req.setAttribute("error", "服务暂时无法处理该请求，请稍后重试");
                Web.view(req, resp, "error");
            }
        }
    }
}

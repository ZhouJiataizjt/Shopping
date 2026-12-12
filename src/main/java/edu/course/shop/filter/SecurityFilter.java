// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.filter;

import edu.course.shop.dao.UserDao;
import edu.course.shop.model.User;
import edu.course.shop.util.Web;
import edu.course.shop.util.OrderLinks;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Set;
import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.*;

/** 请求进入业务之前：编码、登录、角色和 CSRF 检查。 */
@WebFilter("/*")
public class SecurityFilter implements Filter {
    private static final Set<String> PRIVATE_PATHS = Set.of("/cart", "/checkout", "/orders", "/order", "/browse-history");

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        // 1. 读取参数前统一编码；响应头限制不安全的页面行为。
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
        // 2. Session 保存身份和令牌；静态资源无需创建会话。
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
            // 3. 先检查是否登录，再检查管理员角色。
            boolean adminPath = path.equals("/admin") || path.startsWith("/admin/");
            if ((adminPath || PRIVATE_PATHS.contains(path)) && user == null) {
                // 邮件进入订单页时记住目标；仅保留服务器生成的订单详情路径。
                if ("GET".equals(req.getMethod()) && "/order".equals(path)) {
                    String target = OrderLinks.detailPath(req.getParameter("id"));
                    if (target != null) session.setAttribute("loginOrderTarget", target);
                }
                Web.flash(req, "请先登录后继续");
                Web.redirect(req, resp, "/login");
                return;
            }
            if (adminPath && !"ADMIN".equals(user.getRole())) {
                Web.error(req, resp, 403, "error", "此页面仅管理员可访问");
                return;
            }
            // 4. 写操作必须携带当前会话的 CSRF 令牌。
            if ("POST".equals(req.getMethod())
                    && !session.getAttribute("csrf").equals(req.getParameter("csrf"))) {
                Web.error(req, resp, 403, "error", "页面已过期，请刷新页面后重新提交");
                return;
            }
            if ("GET".equals(req.getMethod())) {
                req.setAttribute("flash", session.getAttribute("flash"));
                session.removeAttribute("flash");
            }
            // 5. 检查通过后才交给目标 Servlet；异常统一显示错误页。
            chain.doFilter(req, resp);
        } catch (IllegalArgumentException e) {
            Web.error(req, resp, 400, "error", e.getMessage());
        } catch (Exception e) {
            req.getServletContext().log("请求处理失败：" + path, e);
            if (!resp.isCommitted()) {
                Web.error(req, resp, 500, "error", "服务暂时无法处理该请求，请稍后重试");
            }
        }
    }
}

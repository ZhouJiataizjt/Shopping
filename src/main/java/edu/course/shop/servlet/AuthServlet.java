// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.servlet;

import edu.course.shop.dao.UserDao;
import edu.course.shop.model.User;
import edu.course.shop.util.*;
import java.io.IOException;
import java.sql.SQLException;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import org.mindrot.jbcrypt.BCrypt;

/** 登录主线：取参数 → 查用户 → 验密码 → 存 Session → 重定向。 */
@WebServlet({"/login", "/register", "/logout"})
public class AuthServlet extends HttpServlet {
    private final UserDao userDao = new UserDao();

    /** GET 只打开页面；注销必须通过 POST 提交。 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if ("/logout".equals(req.getServletPath())) {
            resp.sendError(405);
            return;
        }
        String view = "/register".equals(req.getServletPath()) ? "register" : "login";
        Web.view(req, resp, view);
    }

    /** POST 按地址分发操作；校验错误统一转发回原表单。 */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if ("/logout".equals(req.getServletPath())) {
            logout(req, resp);
            return;
        }
        boolean registering = "/register".equals(req.getServletPath());
        String view = registering ? "register" : "login";
        try {
            // 1. 登录和注册共用用户名、密码的基本校验。
            String username = Input.required(req, "username", 30);
            if (!username.matches("[a-zA-Z0-9_]{3,30}")) {
                throw new IllegalArgumentException("用户名应为 3～30 位字母、数字或下划线");
            }
            String password = Input.password(req, true);
            if (registering) {
                register(req, resp, username, password);
            } else {
                login(req, resp, username, password);
            }
        } catch (IllegalArgumentException e) {
            showError(req, resp, view, e.getMessage());
        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState())) {
                showError(req, resp, view, "用户名或邮箱已被使用");
            } else {
                throw new ServletException(e);
            }
        }
    }

    /** 注册：表单装入 Bean → DAO 保存 → 跳转登录页。 */
    private void register(HttpServletRequest req, HttpServletResponse resp,
                          String username, String password) throws SQLException, IOException {
        User user = new User();
        user.setUsername(username);
        user.setName(Input.required(req, "name", 50));
        user.setEmail(Input.email(req));
        user.setPhone(Input.text(req, "phone", 30));
        userDao.create(user, password);
        Web.flash(req, "注册成功，请登录");
        Web.redirect(req, resp, "/login");
    }

    private void login(HttpServletRequest req, HttpServletResponse resp,
                       String username, String password) throws SQLException, IOException {
        checkLoginAttempts(req);
        // 2. 查询用户并校验密码。
        User user = userDao.findByUsername(username);
        if (user == null || !user.isActive() || !BCrypt.checkpw(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("用户名或密码错误，或账户已停用");
        }
        // 3. 保存登录状态；刷新会话编号，防止会话固定攻击。
        req.changeSessionId();
        user.setPasswordHash(null);
        req.getSession().setAttribute("user", user);
        req.getSession().setAttribute("csrf", Web.token());
        req.getSession().removeAttribute("loginCount");
        req.getSession().removeAttribute("loginStart");
        // 4. 登录成功后重定向，浏览器发起新的 GET 请求。
        Web.flash(req, "欢迎回来，" + user.getName());
        Web.redirect(req, resp, "ADMIN".equals(user.getRole()) ? "/admin" : "/products");
    }

    /** 扩展保护：同一会话每分钟最多尝试十次，不属于登录的核心四步。 */
    private void checkLoginAttempts(HttpServletRequest req) {
        Long start = (Long) req.getSession().getAttribute("loginStart");
        Integer count = (Integer) req.getSession().getAttribute("loginCount");
        long now = System.currentTimeMillis();
        if (start == null || now - start > 60_000) {
            start = now;
            count = 0;
        }
        if (count >= 10) {
            throw new IllegalArgumentException("尝试过于频繁，请一分钟后重试");
        }
        req.getSession().setAttribute("loginStart", start);
        req.getSession().setAttribute("loginCount", count + 1);
    }

    private void logout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.getSession().invalidate();
        Web.redirect(req, resp, "/products");
    }

    private void showError(HttpServletRequest req, HttpServletResponse resp, String view, String error)
            throws ServletException, IOException {
        req.setAttribute("error", error);
        resp.setStatus(400);
        // 转发保留本次 request，JSP 可以显示错误并回显已填字段。
        Web.view(req, resp, view);
    }
}

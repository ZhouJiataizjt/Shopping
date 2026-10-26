// AI 辅助初始实现（Codex）；请结合 docs/代码阅读与记忆路线.md 理解和复核。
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

@WebServlet({"/login", "/register", "/logout"})
public class AuthServlet extends HttpServlet {
    private final UserDao userDao = new UserDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if ("/logout".equals(req.getServletPath())) {
            resp.sendError(405);
            return;
        }
        Web.view(req, resp, "/register".equals(req.getServletPath()) ? "register" : "login");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if ("/logout".equals(req.getServletPath())) {
            req.getSession().invalidate();
            Web.redirect(req, resp, "/products");
            return;
        }
        boolean register = "/register".equals(req.getServletPath());
        try {
            String username = Input.required(req, "username", 30);
            if (!username.matches("[a-zA-Z0-9_]{3,30}")) {
                throw new IllegalArgumentException("用户名应为 3～30 位字母、数字或下划线");
            }
            String password = Input.password(req, true);
            if (register) {
                User user = new User();
                user.setUsername(username);
                user.setName(Input.required(req, "name", 50));
                user.setEmail(Input.email(req));
                user.setPhone(Input.text(req, "phone", 30));
                userDao.create(user, password);
                Web.flash(req, "注册成功，请登录");
                Web.redirect(req, resp, "/login");
                return;
            }

            // 登录失败限速：同一会话每分钟最多尝试 10 次。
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
            User user = userDao.findByUsername(username);
            if (user == null || !user.isActive() || !BCrypt.checkpw(password, user.getPasswordHash())) {
                throw new IllegalArgumentException("用户名或密码错误，或账户已停用");
            }
            req.changeSessionId();
            user.setPasswordHash(null);
            req.getSession().setAttribute("user", user);
            req.getSession().setAttribute("csrf", Web.token());
            req.getSession().removeAttribute("loginCount");
            req.getSession().removeAttribute("loginStart");
            Web.flash(req, "欢迎回来，" + user.getName());
            Web.redirect(req, resp, "ADMIN".equals(user.getRole()) ? "/admin" : "/products");
        } catch (IllegalArgumentException e) {
            req.setAttribute("error", e.getMessage());
            resp.setStatus(400);
            Web.view(req, resp, register ? "register" : "login");
        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState())) {
                req.setAttribute("error", "用户名或邮箱已被使用");
                resp.setStatus(400);
                Web.view(req, resp, register ? "register" : "login");
            } else {
                throw new ServletException(e);
            }
        }
    }
}

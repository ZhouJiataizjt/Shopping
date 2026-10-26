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

@WebServlet({"/admin/customers", "/admin/customer-form"})
public class AdminCustomerServlet extends HttpServlet {
    private final UserDao dao = new UserDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            if ("/admin/customer-form".equals(req.getServletPath())) {
                User customer = new User();
                customer.setActive(true);
                if (!Input.text(req, "id", 20).isEmpty()) {
                    customer = dao.findById(Input.id(req, "id"));
                    if (customer == null || !"CUSTOMER".equals(customer.getRole())) {
                        throw new IllegalArgumentException("顾客不存在");
                    }
                }
                req.setAttribute("customer", customer);
                Web.view(req, resp, "admin/customer-form");
            } else {
                req.setAttribute("customers", dao.customers(Input.text(req, "keyword", 80)));
                Web.view(req, resp, "admin/customers");
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            if ("remove".equals(req.getParameter("action"))) {
                dao.deactivate(Input.id(req, "id"));
                Web.flash(req, "顾客已停用，订单记录保留");
            } else {
                boolean create = Input.text(req, "id", 20).isEmpty();
                User customer = new User();
                customer.setName(Input.required(req, "name", 50));
                customer.setEmail(Input.email(req));
                customer.setPhone(Input.text(req, "phone", 30));
                customer.setActive("true".equals(req.getParameter("active")));
                String password = Input.password(req, create);
                if (create) {
                    String username = Input.required(req, "username", 30);
                    if (!username.matches("[a-zA-Z0-9_]{3,30}")) {
                        throw new IllegalArgumentException("用户名应为 3～30 位字母、数字或下划线");
                    }
                    customer.setUsername(username);
                    dao.create(customer, password);
                } else {
                    customer.setId(Input.id(req, "id"));
                    dao.update(customer, password);
                }
                Web.flash(req, "顾客信息已保存");
            }
            Web.redirect(req, resp, "/admin/customers");
        } catch (IllegalArgumentException e) {
            showError(req, resp, e.getMessage());
        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState())) {
                showError(req, resp, "用户名或邮箱已被使用");
            } else {
                throw new ServletException(e);
            }
        }
    }

    private void showError(HttpServletRequest req, HttpServletResponse resp, String error)
            throws ServletException, IOException {
        req.setAttribute("error", error);
        resp.setStatus(400);
        Web.view(req, resp, "admin/customer-form");
    }
}

// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.servlet;

import edu.course.shop.dao.OrderDao;
import edu.course.shop.service.OrderService;
import edu.course.shop.util.*;
import java.io.IOException;
import java.sql.SQLException;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

/** 订单管理：查询订单、提交发货；权限由过滤器和业务类共同核验。 */
@WebServlet("/admin/orders")
public class AdminOrderServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            req.setAttribute("orders", new OrderDao().list(null, Input.text(req, "status", 20)));
            Web.view(req, resp, "admin/orders");
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            new OrderService().changeStatus(Input.id(req, "id"), Web.user(req).getId(),
                    true, "ship", Input.required(req, "tracking", 80));
            Web.flash(req, "发货成功，确认邮件已进入发送队列");
            Web.redirect(req, resp, "/admin/orders");
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
}

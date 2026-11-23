// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.servlet;

import edu.course.shop.dao.*;
import edu.course.shop.model.*;
import edu.course.shop.service.OrderService;
import edu.course.shop.util.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

/** 订单控制器：展示页面、校验参数、调用业务类；事务由 OrderService 管理。 */
@WebServlet({"/checkout", "/orders", "/order"})
public class OrderServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            if ("/checkout".equals(req.getServletPath())) {
                prepareCheckout(req);
                Web.view(req, resp, "checkout");
            } else if ("/orders".equals(req.getServletPath())) {
                req.setAttribute("orders", new OrderDao().list(Web.user(req).getId(), Input.text(req, "status", 20)));
                Web.view(req, resp, "orders");
            } else {
                Order order = new OrderDao().findById(Input.id(req, "id"));
                User user = Web.user(req);
                if (order == null || (order.getUserId() != user.getId() && !"ADMIN".equals(user.getRole()))) {
                    resp.setStatus(404);
                    req.setAttribute("error", "订单不存在");
                    Web.view(req, resp, "error");
                    return;
                }
                req.setAttribute("order", order);
                Web.view(req, resp, "order");
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private void prepareCheckout(HttpServletRequest req) throws SQLException {
        List<CartItem> items = new CartDao().list(Web.user(req).getId());
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : items) {
            total = total.add(item.getSubtotal());
        }
        // GET 生成令牌；校验失败转发时复用，避免刷新丢失用户输入。
        if (req.getSession().getAttribute("checkoutToken") == null) {
            req.getSession().setAttribute("checkoutToken", Web.token());
        }
        req.setAttribute("items", items);
        req.setAttribute("total", total);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            if ("/checkout".equals(req.getServletPath())) {
                String token = Input.required(req, "checkoutToken", 64);
                if (!token.equals(req.getSession().getAttribute("checkoutToken"))) {
                    throw new IllegalArgumentException("结算页面已过期，请重新打开购物车");
                }
                long id = new OrderService().checkout(Web.user(req).getId(), token,
                        Input.required(req, "recipient", 50), Input.required(req, "phone", 30),
                        Input.required(req, "address", 200), Input.email(req));
                // 令牌保留到下一次购物车变更，双击相同提交可返回原订单。
                Web.flash(req, "订单已创建，请完成模拟支付");
                Web.redirect(req, resp, "/order?id=" + id);
            } else if ("/order".equals(req.getServletPath())) {
                long id = Input.id(req, "id");
                new OrderService().changeStatus(id, Web.user(req).getId(), false,
                        Input.required(req, "action", 20), null);
                Web.flash(req, "订单状态已更新");
                Web.redirect(req, resp, "/order?id=" + id);
            } else {
                resp.sendError(405);
            }
        } catch (IllegalArgumentException e) {
            if ("/checkout".equals(req.getServletPath())) {
                req.setAttribute("error", e.getMessage());
                resp.setStatus(400);
                try {
                    prepareCheckout(req);
                } catch (SQLException sql) {
                    throw new ServletException(sql);
                }
                Web.view(req, resp, "checkout");
            } else {
                throw e;
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
}

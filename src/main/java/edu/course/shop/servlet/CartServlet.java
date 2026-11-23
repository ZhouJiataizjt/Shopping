// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.servlet;

import edu.course.shop.dao.CartDao;
import edu.course.shop.model.CartItem;
import edu.course.shop.util.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

/** 购物车：GET 查明细并合计，POST 按 action 增加、修改或移除。 */
@WebServlet("/cart")
public class CartServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            List<CartItem> items = new CartDao().list(Web.user(req).getId());
            BigDecimal total = BigDecimal.ZERO;
            for (CartItem item : items) {
                total = total.add(item.getSubtotal());
            }
            req.setAttribute("items", items);
            req.setAttribute("total", total);
            Web.view(req, resp, "cart");
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String action = Input.required(req, "action", 20);
        if (!Set.of("add", "update", "remove").contains(action)) {
            throw new IllegalArgumentException("未知购物车操作");
        }
        int quantity = "remove".equals(action) ? 0 : Input.number(req, "quantity", 1, 99);
        try {
            new CartDao().change(Web.user(req).getId(), Input.id(req, "productId"), quantity, action);
            req.getSession().removeAttribute("checkoutToken");
            Web.flash(req, "remove".equals(action) ? "商品已移出购物车" : "购物车已更新");
            Web.redirect(req, resp, "/cart");
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
}

// AI 辅助初始实现（Codex）；请结合 docs/代码阅读与记忆路线.md 理解和复核。
package edu.course.shop.servlet;

import edu.course.shop.dao.ProductDao;
import edu.course.shop.model.Product;
import edu.course.shop.util.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Set;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

@WebServlet({"/admin/products", "/admin/product-form"})
public class AdminProductServlet extends HttpServlet {
    private final ProductDao dao = new ProductDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            if ("/admin/product-form".equals(req.getServletPath())) {
                Product p = new Product();
                p.setActive(true);
                p.setImage("notebook");
                if (!Input.text(req, "id", 20).isEmpty()) {
                    p = dao.find(Input.id(req, "id"));
                    if (p == null) {
                        throw new IllegalArgumentException("商品不存在");
                    }
                }
                req.setAttribute("product", p);
                Web.view(req, resp, "admin/product-form");
            } else {
                req.setAttribute("products", dao.list(Input.text(req, "keyword", 80), "", true));
                Web.view(req, resp, "admin/products");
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
                dao.remove(Input.id(req, "id"));
                Web.flash(req, "商品已下架，历史订单保留");
            } else {
                Product p = new Product();
                if (!Input.text(req, "id", 20).isEmpty()) {
                    p.setId(Input.id(req, "id"));
                }
                p.setName(Input.required(req, "name", 80));
                p.setCategory(Input.required(req, "category", 30));
                if (!Set.of("学习文具", "数码配件", "生活好物").contains(p.getCategory())) {
                    throw new IllegalArgumentException("请选择有效分类");
                }
                p.setDescription(Input.required(req, "description", 1000));
                p.setPrice(Input.price(req));
                p.setStock(Input.number(req, "stock", 0, 100000));
                p.setImage(Input.required(req, "image", 30));
                if (!Set.of("notebook", "pen", "headphones", "keyboard", "bottle", "bag", "lamp", "book")
                        .contains(p.getImage())) {
                    throw new IllegalArgumentException("请选择有效商品插图");
                }
                p.setActive("true".equals(req.getParameter("active")));
                dao.save(p);
                Web.flash(req, "商品已保存");
            }
            Web.redirect(req, resp, "/admin/products");
        } catch (IllegalArgumentException e) {
            req.setAttribute("error", e.getMessage());
            resp.setStatus(400);
            Web.view(req, resp, "admin/product-form");
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
}

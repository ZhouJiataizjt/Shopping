// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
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

/** 管理页面：GET 展示数据，POST 保存修改，成功后重定向回列表。 */
@WebServlet({"/admin/products", "/admin/product-form"})
public class AdminProductServlet extends HttpServlet {
    private final ProductDao dao = new ProductDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            if ("/admin/product-form".equals(req.getServletPath())) {
                showForm(req, resp);
            } else {
                showList(req, resp);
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
                saveProduct(req);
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

    /** 查询列表：读取条件 → DAO 查询 → request 存数据 → forward。 */
    private void showList(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, ServletException, IOException {
        req.setAttribute("products", dao.list(Input.text(req, "keyword", 80), "", true));
        Web.view(req, resp, "admin/products");
    }

    /** 无 id 为新增，有 id 为编辑；两种情况共用一个 JSP 表单。 */
    private void showForm(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, ServletException, IOException {
        Product product = new Product();
        product.setActive(true);
        product.setImage("notebook");
        if (!Input.text(req, "id", 20).isEmpty()) {
            product = dao.findById(Input.id(req, "id"));
            if (product == null) {
                throw new IllegalArgumentException("商品不存在");
            }
        }
        req.setAttribute("product", product);
        Web.view(req, resp, "admin/product-form");
    }

    /** 保存：校验参数 → 组装 Bean → 根据 id 新增或修改。 */
    private void saveProduct(HttpServletRequest req) throws SQLException {
        Product product = new Product();
        if (!Input.text(req, "id", 20).isEmpty()) {
            product.setId(Input.id(req, "id"));
        }
        product.setName(Input.required(req, "name", 80));
        product.setCategory(Input.required(req, "category", 30));
        if (!Set.of("学习文具", "数码配件", "生活好物").contains(product.getCategory())) {
            throw new IllegalArgumentException("请选择有效分类");
        }
        product.setDescription(Input.required(req, "description", 1000));
        product.setPrice(Input.price(req));
        product.setStock(Input.number(req, "stock", 0, 100000));
        product.setImage(Input.required(req, "image", 30));
        if (!Set.of("notebook", "pen", "headphones", "keyboard", "bottle", "bag", "lamp", "book")
                .contains(product.getImage())) {
            throw new IllegalArgumentException("请选择有效商品插图");
        }
        product.setActive("true".equals(req.getParameter("active")));
        dao.save(product);
    }

}

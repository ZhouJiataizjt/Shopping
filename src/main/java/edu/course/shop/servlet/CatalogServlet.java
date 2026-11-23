// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.servlet;

import edu.course.shop.dao.ProductDao;
import edu.course.shop.model.Product;
import edu.course.shop.util.*;
import java.io.IOException;
import java.sql.SQLException;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

/** 商品查询：接收查询条件，DAO 返回 Bean，JSP 展示结果。 */
@WebServlet({"", "/products", "/product"})
public class CatalogServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        ProductDao dao = new ProductDao();
        try {
            if ("/product".equals(req.getServletPath())) {
                Product product = dao.findById(Input.id(req, "id"));
                if (product == null || !product.isActive()) {
                    resp.setStatus(404);
                    req.setAttribute("error", "商品不存在或已下架");
                    Web.view(req, resp, "error");
                    return;
                }
                req.setAttribute("product", product);
                Web.view(req, resp, "product");
                return;
            }
            String keyword = Input.text(req, "keyword", 80);
            String category = Input.text(req, "category", 30);
            req.setAttribute("products", dao.list(keyword, category, false));
            req.setAttribute("keyword", keyword);
            req.setAttribute("category", category);
            Web.view(req, resp, "catalog");
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
}

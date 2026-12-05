// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.servlet;

import edu.course.shop.dao.ProductDao;
import edu.course.shop.dao.CustomerActivityDao;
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
                    Web.error(req, resp, 404, "error", "商品不存在或已下架");
                    return;
                }
                req.setAttribute("product", product);
                // 只记录已登录顾客成功打开的商品详情，身份取自会话。
                if (Web.user(req) != null && "CUSTOMER".equals(Web.user(req).getRole())) {
                    new CustomerActivityDao().record(Web.user(req).getId(), product.getId());
                }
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

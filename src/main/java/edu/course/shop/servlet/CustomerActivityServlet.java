package edu.course.shop.servlet;

import edu.course.shop.dao.*;
import edu.course.shop.model.User;
import edu.course.shop.util.*;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

/** 管理入口验证管理员权限；个人入口只查询当前 Session 用户的记录。 */
@WebServlet({"/admin/browse-logs", "/admin/customer-activity", "/browse-history"})
public class CustomerActivityServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            // 全局浏览页不指定顾客；个人行为页加载资料、购买历史和消费汇总。
            boolean personal = "/browse-history".equals(req.getServletPath());
            // 顾客入口忽略表单里的 id 或 userId，始终限定当前登录用户。
            Long userId = personal ? Web.user(req).getId() : null;
            CustomerActivityDao dao = new CustomerActivityDao();
            if ("/admin/customer-activity".equals(req.getServletPath())) {
                userId = Input.id(req, "id");
                User customer = new UserDao().findById(userId);
                // 管理员账号不能作为顾客查看；停用顾客仍可查询其历史记录。
                if (customer == null || !"CUSTOMER".equals(customer.getRole())) {
                    Web.error(req, resp, 404, "error", "顾客不存在");
                    return;
                }
                // 页面不需要密码哈希，交给 JSP 前先移除。
                customer.setPasswordHash(null);
                req.setAttribute("customer", customer);
                req.setAttribute("summary", dao.summary(userId));
                // 购买历史使用 orderPage，浏览历史使用 page，两个列表独立翻页。
                int orderPage = page(req, "orderPage");
                req.setAttribute("orderPage", orderPage);
                paginate(req, "purchases", dao.purchases(userId, orderPage));
            }
            // 日期先解析再比较，拒绝无效日期与倒置区间，避免把错误参数送入 SQL。
            String start = date(req, "start"), end = date(req, "end");
            if (!start.isEmpty() && !end.isEmpty() && start.compareTo(end) > 0) {
                throw new IllegalArgumentException("开始日期不能晚于结束日期");
            }
            int page = page(req, "page");
            req.setAttribute("page", page);
            paginate(req, "logs", dao.browse(userId, personal ? "" : Input.text(req, "keyword", 80),
                    Input.text(req, "product", 80), start, end, page));
            Web.view(req, resp, personal ? "browse-history" : "admin/customer-activity");
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    /** 未传页码时从第一页开始；限制范围，避免负偏移和整数溢出。 */
    private int page(HttpServletRequest req, String name) {
        return Input.text(req, name, 10).isEmpty() ? 1 : Input.number(req, name, 1, 1000000);
    }

    private String date(HttpServletRequest req, String name) {
        String value = Input.text(req, name, 10);
        if (value.isEmpty()) return value;
        try {
            return LocalDate.parse(value).toString();
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("日期格式应为 yyyy-MM-dd");
        }
    }

    /** DAO 最多返回21条；页面只接收前20条，额外一条用于显示“下一页”。 */
    private void paginate(HttpServletRequest req, String name, List<Map<String, Object>> rows) {
        req.setAttribute(name + "Next", rows.size() > 20);
        req.setAttribute(name, rows.subList(0, Math.min(20, rows.size())));
    }
}

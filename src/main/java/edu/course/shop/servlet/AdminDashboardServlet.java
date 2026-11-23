// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.servlet;

import edu.course.shop.dao.ReportDao;
import edu.course.shop.service.MailService;
import edu.course.shop.util.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

/** 后台概览与邮件设置：统计查询交给 DAO，发信交给 MailService。 */
@WebServlet({"/admin", "/admin/", "/admin/mail"})
public class AdminDashboardServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            ReportDao dao = new ReportDao();
            if ("/admin/mail".equals(req.getServletPath())) {
                Properties config = MailService.settings();
                Map<String, String> safe = new HashMap<>();
                for (String key : List.of("host", "port", "username", "from", "mode", "enabled")) {
                    safe.put(key, config.getProperty(key, ""));
                }
                req.setAttribute("smtp", safe);
                req.setAttribute("smtpReady", MailService.configured(config));
                req.setAttribute("hasPassword", !config.getProperty("password", "").isEmpty());
                req.setAttribute("tasks", dao.mailTasks());
                Web.view(req, resp, "admin/mail");
            } else {
                req.setAttribute("summary", dao.summary());
                req.setAttribute("sales", dao.sales());
                Web.view(req, resp, "admin/dashboard");
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (!"/admin/mail".equals(req.getServletPath())) {
            resp.sendError(405);
            return;
        }
        try {
            if ("retry".equals(req.getParameter("action"))) {
                new ReportDao().retryMail(Input.id(req, "id"));
                Web.flash(req, "已重新加入发送队列");
            } else {
                Properties config = MailService.settings();
                boolean enabled = "true".equals(req.getParameter("enabled"));
                if (enabled) {
                    String host = Input.required(req, "host", 200);
                    if (!host.matches("[A-Za-z0-9.-]+")) {
                        throw new IllegalArgumentException("SMTP 地址只填写主机名，不填写协议或路径");
                    }
                    config.setProperty("host", host);
                    config.setProperty("port", String.valueOf(Input.number(req, "port", 1, 65535)));
                    config.setProperty("from", Input.email(req));
                    config.setProperty("username", Input.required(req, "username", 100));
                    String mode = Input.required(req, "mode", 20);
                    if (!Set.of("ssl", "starttls").contains(mode)) {
                        throw new IllegalArgumentException("请选择 TLS 加密方式");
                    }
                    config.setProperty("mode", mode);
                    String password = req.getParameter("password");
                    if (password != null && !password.isEmpty()) {
                        if (password.length() > 300) {
                            throw new IllegalArgumentException("授权码过长");
                        }
                        config.setProperty("password", password);
                    }
                    if (config.getProperty("password", "").isEmpty()) {
                        throw new IllegalArgumentException("请填写 SMTP 授权码");
                    }
                }
                config.setProperty("enabled", String.valueOf(enabled));
                MailService.save(config);
                Web.flash(req, enabled ? "配置已保存，队列将在一分钟内尝试发送" : "邮件发送已暂停");
            }
            Web.redirect(req, resp, "/admin/mail");
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
}

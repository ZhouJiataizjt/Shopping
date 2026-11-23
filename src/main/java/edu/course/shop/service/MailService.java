// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.service;

import edu.course.shop.util.DBUtil;
import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.Properties;
import java.util.concurrent.*;
import javax.mail.*;
import javax.mail.internet.*;
import javax.servlet.*;
import javax.servlet.annotation.WebListener;

/**
 * 发货邮件使用数据库队列。未配置 SMTP 时保持 PENDING，不假装发送成功。
 * 单线程每分钟处理一批；最多尝试 3 次，后台可以手动重试。
 */
@WebListener
public class MailService implements ServletContextListener {
    private static final Path CONFIG = Path.of("/var/lib/course-shop/mail.properties");
    private ScheduledExecutorService executor;

    /** 读取服务器外部配置；授权码不进入源码。 */
    public static synchronized Properties settings() throws IOException {
        Properties props = new Properties();
        if (Files.exists(CONFIG)) {
            try (InputStream in = Files.newInputStream(CONFIG)) {
                props.load(in);
            }
        }
        return props;
    }

    /** 先写临时文件再原子替换，避免读到半份配置。 */
    public static synchronized void save(Properties props) throws IOException {
        Path temp = CONFIG.resolveSibling("mail.properties.tmp");
        try (OutputStream out = Files.newOutputStream(temp)) {
            props.store(out, "SMTP settings; never commit this file");
        }
        Files.move(temp, CONFIG, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    public static boolean configured(Properties props) {
        return !props.getProperty("host", "").isBlank()
                && !props.getProperty("from", "").isBlank()
                && "true".equals(props.getProperty("enabled"));
    }

    /** 应用启动时创建唯一工作线程，定时处理邮件队列。 */
    @Override
    public void contextInitialized(ServletContextEvent event) {
        executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "shop-mail-worker");
            thread.setDaemon(true);
            return thread;
        });
        executor.scheduleWithFixedDelay(() -> {
            try {
                sendPending();
            } catch (Exception e) {
                event.getServletContext().log("邮件队列处理失败", e);
            }
        }, 15, 60, TimeUnit.SECONDS);
    }

    /** 应用停止时结束线程，避免重新部署后遗留旧任务。 */
    @Override
    public void contextDestroyed(ServletContextEvent event) {
        executor.shutdownNow();
        try {
            executor.awaitTermination(20, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** 取待发任务 → SMTP 发送 → 记录结果；失败最多自动尝试三次。 */
    public static synchronized void sendPending() throws Exception {
        Properties config = settings();
        if (!configured(config)) {
            return;
        }
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT * FROM mail_tasks WHERE status IN ('PENDING','FAILED') AND attempts<3 ORDER BY id LIMIT 10");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                long id = rs.getLong("id");
                try {
                    send(config, rs.getString("recipient"), rs.getString("subject"), rs.getString("body"));
                    update(id, "SENT", "");
                } catch (MessagingException e) {
                    // 不把 SMTP 凭据或原始服务商响应写到页面。
                    update(id, "FAILED", "SMTP 发送失败，请检查服务器地址、端口、授权码及 TLS 设置");
                }
            }
        }
    }

    private static void send(Properties config, String recipient, String subject, String body)
            throws MessagingException {
        Properties props = new Properties();
        props.setProperty("mail.smtp.host", config.getProperty("host"));
        props.setProperty("mail.smtp.port", config.getProperty("port", "587"));
        props.setProperty("mail.smtp.connectiontimeout", "5000");
        props.setProperty("mail.smtp.timeout", "5000");
        props.setProperty("mail.smtp.writetimeout", "5000");
        String mode = config.getProperty("mode", "starttls");
        props.setProperty("mail.smtp.starttls.enable", String.valueOf("starttls".equals(mode)));
        props.setProperty("mail.smtp.starttls.required", String.valueOf("starttls".equals(mode)));
        props.setProperty("mail.smtp.ssl.enable", String.valueOf("ssl".equals(mode)));
        props.setProperty("mail.smtp.ssl.checkserveridentity", "true");
        String username = config.getProperty("username", "");
        props.setProperty("mail.smtp.auth", String.valueOf(!username.isBlank()));
        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, config.getProperty("password", ""));
            }
        });
        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(config.getProperty("from")));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipient));
        message.setSubject(subject, "UTF-8");
        message.setText(body, "UTF-8");
        Transport.send(message);
    }

    private static void update(long id, String status, String error) throws SQLException {
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE mail_tasks SET status=?,last_error=?,attempts=attempts+1,"
                             + "sent_at=IF(?='SENT',CURRENT_TIMESTAMP,NULL) WHERE id=?")) {
            ps.setString(1, status);
            ps.setString(2, error);
            ps.setString(3, status);
            ps.setLong(4, id);
            ps.executeUpdate();
        }
    }
}

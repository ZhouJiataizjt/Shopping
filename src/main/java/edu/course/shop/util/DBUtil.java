// AI 辅助初始实现（Codex）；请结合 docs/代码阅读与记忆路线.md 理解和复核。
package edu.course.shop.util;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** 数据库连接信息在服务器外部文件中，源码里不保存密码。 */
public final class DBUtil {
    private static final Properties CONFIG = new Properties();

    static {
        try (InputStream in = Files.newInputStream(Path.of("/etc/course-shop/database.properties"))) {
            CONFIG.load(in);
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private DBUtil() {
    }

    public static Connection getConn() throws SQLException {
        return DriverManager.getConnection(
                CONFIG.getProperty("url"),
                CONFIG.getProperty("user"),
                CONFIG.getProperty("password"));
    }

    /** 同一顾客的购物车与结算串行处理，防止双击或并发请求重复扣库存。 */
    public static void lockUser(Connection conn, long userId) throws SQLException {
        try (var statement = conn.prepareStatement("SELECT id FROM users WHERE id = ? FOR UPDATE")) {
            statement.setLong(1, userId);
            try (var result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("用户不存在");
                }
            }
        }
    }
}

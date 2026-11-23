// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.util;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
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

    /** 每次返回一个连接，调用者用 try-with-resources 自动关闭。 */
    public static Connection getConn() throws SQLException {
        return DriverManager.getConnection(
                CONFIG.getProperty("url"),
                CONFIG.getProperty("user"),
                CONFIG.getProperty("password"));
    }

    /** 同一顾客的购物车与结算串行处理，防止双击或并发请求重复扣库存。 */
    public static void lockUser(Connection conn, long userId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM users WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("用户不存在");
                }
            }
        }
    }
}

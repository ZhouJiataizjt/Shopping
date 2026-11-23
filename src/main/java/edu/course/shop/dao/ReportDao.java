// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.dao;

import edu.course.shop.util.DBUtil;
import java.sql.*;
import java.util.*;

/** 统计口径：PAID、SHIPPED、COMPLETED 计入销售额，未支付和取消不计。 */
public class ReportDao {
    public Map<String, Object> summary() throws SQLException {
        Map<String, Object> result = new LinkedHashMap<>();
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM products WHERE active=true) products,"
                + "(SELECT COUNT(*) FROM users WHERE role='CUSTOMER' AND active=true) customers,"
                + "(SELECT COUNT(*) FROM orders WHERE status='PAID') waiting,"
                + "(SELECT COALESCE(SUM(total),0) FROM orders WHERE status IN ('PAID','SHIPPED','COMPLETED')) revenue";
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            result.put("products", rs.getLong("products"));
            result.put("customers", rs.getLong("customers"));
            result.put("waiting", rs.getLong("waiting"));
            result.put("revenue", rs.getBigDecimal("revenue"));
        }
        return result;
    }

    public List<Map<String, Object>> sales() throws SQLException {
        String sql = "SELECT DATE(paid_at) day,COUNT(*) orders,SUM(total) revenue FROM orders "
                + "WHERE status IN ('PAID','SHIPPED','COMPLETED') GROUP BY DATE(paid_at) ORDER BY day DESC LIMIT 30";
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("day", rs.getString("day"));
                row.put("orders", rs.getLong("orders"));
                row.put("revenue", rs.getBigDecimal("revenue"));
                rows.add(row);
            }
        }
        return rows;
    }

    public List<Map<String, Object>> mailTasks() throws SQLException {
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM mail_tasks ORDER BY id DESC LIMIT 100");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", rs.getLong("id"));
                row.put("orderId", rs.getLong("order_id"));
                row.put("recipient", rs.getString("recipient"));
                row.put("status", rs.getString("status"));
                row.put("attempts", rs.getInt("attempts"));
                row.put("error", rs.getString("last_error"));
                rows.add(row);
            }
        }
        return rows;
    }

    public void retryMail(long id) throws SQLException {
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE mail_tasks SET status='PENDING',attempts=0,last_error='' WHERE id=? AND status='FAILED'")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}

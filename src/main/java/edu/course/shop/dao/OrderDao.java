// AI 辅助初始实现（Codex）；请结合 docs/代码阅读与记忆路线.md 理解和复核。
package edu.course.shop.dao;

import edu.course.shop.model.Order;
import edu.course.shop.model.OrderItem;
import edu.course.shop.util.DBUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class OrderDao {
    public static Order read(ResultSet rs) throws SQLException {
        Order order = new Order();
        order.setId(rs.getLong("id"));
        order.setOrderNo(rs.getString("order_no"));
        order.setUserId(rs.getLong("user_id"));
        order.setTotal(rs.getBigDecimal("total"));
        order.setStatus(rs.getString("status"));
        order.setRecipient(rs.getString("recipient"));
        order.setPhone(rs.getString("phone"));
        order.setAddress(rs.getString("address"));
        order.setEmail(rs.getString("email"));
        order.setTrackingNo(rs.getString("tracking_no"));
        order.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime().toString().replace('T', ' '));
        return order;
    }

    public List<Order> list(Long userId, String status) throws SQLException {
        String sql = "SELECT * FROM orders WHERE (? IS NULL OR user_id=?) AND (?='' OR status=?) ORDER BY id DESC";
        List<Order> orders = new ArrayList<>();
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, userId);
            ps.setObject(2, userId);
            ps.setString(3, status);
            ps.setString(4, status);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    orders.add(read(rs));
                }
            }
        }
        return orders;
    }

    public Order find(long id) throws SQLException {
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM orders WHERE id=?")) {
            ps.setLong(1, id);
            Order order;
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                order = read(rs);
            }
            order.setItems(items(conn, id));
            return order;
        }
    }

    public List<OrderItem> items(Connection conn, long orderId) throws SQLException {
        List<OrderItem> result = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM order_items WHERE order_id=? ORDER BY product_id")) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderItem item = new OrderItem();
                    item.setProductId(rs.getLong("product_id"));
                    item.setProductName(rs.getString("product_name"));
                    item.setPrice(rs.getBigDecimal("price"));
                    item.setQuantity(rs.getInt("quantity"));
                    result.add(item);
                }
            }
        }
        return result;
    }
}

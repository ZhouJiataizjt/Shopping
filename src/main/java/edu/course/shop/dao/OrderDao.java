// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.dao;

import edu.course.shop.model.Order;
import edu.course.shop.model.OrderItem;
import edu.course.shop.util.DBUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

public class OrderDao {
    /** ResultSet 当前行 → JavaBean，不移动游标。 */
    public static Order mapRow(ResultSet rs) throws SQLException {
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

    /** userId 为空表示管理员查询全部订单，否则仅查询当前用户。 */
    public List<Order> list(Long userId, String status) throws SQLException {
        String sql = "SELECT o.*,i.product_id,i.product_name,i.price,i.quantity "
                + "FROM orders o LEFT JOIN order_items i ON i.order_id=o.id "
                + "WHERE (? IS NULL OR o.user_id=?) AND (?='' OR o.status=?) "
                + "ORDER BY o.id DESC,i.product_id";
        // 一笔订单会对应多行明细，按订单主键合并，保留查询顺序。
        Map<Long, Order> orders = new LinkedHashMap<>();
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, userId);
            ps.setObject(2, userId);
            ps.setString(3, status);
            ps.setString(4, status);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long id = rs.getLong("id");
                    Order order = orders.get(id);
                    if (order == null) {
                        order = mapRow(rs);
                        order.setItems(new ArrayList<>());
                        orders.put(id, order);
                    }
                    if (rs.getObject("product_id") != null) {
                        order.getItems().add(mapItem(rs));
                    }
                }
            }
        }
        return new ArrayList<>(orders.values());
    }

    /** 先查订单主表，再用同一连接读取订单明细。 */
    public Order findById(long id) throws SQLException {
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM orders WHERE id=?")) {
            ps.setLong(1, id);
            Order order;
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                order = mapRow(rs);
            }
            order.setItems(items(conn, id));
            return order;
        }
    }

    /** 读取下单时的名称、价格快照，不使用当前商品价格。 */
    public List<OrderItem> items(Connection conn, long orderId) throws SQLException {
        List<OrderItem> result = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM order_items WHERE order_id=? ORDER BY product_id")) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapItem(rs));
                }
            }
        }
        return result;
    }
    /** 列表和详情共用下单时的商品快照映射。 */
    private OrderItem mapItem(ResultSet rs) throws SQLException {
        OrderItem item = new OrderItem();
        item.setProductId(rs.getLong("product_id"));
        item.setProductName(rs.getString("product_name"));
        item.setPrice(rs.getBigDecimal("price"));
        item.setQuantity(rs.getInt("quantity"));
        return item;
    }
}

// AI 辅助初始实现（Codex）；请结合 docs/代码阅读与记忆路线.md 理解和复核。
package edu.course.shop.service;

import edu.course.shop.dao.CartDao;
import edu.course.shop.dao.OrderDao;
import edu.course.shop.dao.ProductDao;
import edu.course.shop.model.*;
import edu.course.shop.util.DBUtil;
import java.math.BigDecimal;
import java.sql.*;
import java.util.List;
import java.util.UUID;

/**
 * 订单业务集中在这里。
 * 下单：锁定 → 校验 → 扣库存 → 写订单及明细 → 清购物车 → 提交。
 * 任一步失败都会 rollback，避免出现库存变了而订单没生成的情况。
 */
public class OrderService {
    public long checkout(long userId, String token, String recipient, String phone,
                         String address, String email) throws SQLException {
        try (Connection conn = DBUtil.getConn()) {
            conn.setAutoCommit(false);
            try {
                DBUtil.lockUser(conn, userId);
                // 同一结算令牌重复提交时，返回原订单，不重复扣库存。
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT id FROM orders WHERE user_id=? AND request_token=?")) {
                    ps.setLong(1, userId);
                    ps.setString(2, token);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            long existingId = rs.getLong(1);
                            conn.commit();
                            return existingId;
                        }
                    }
                }
                List<CartItem> cart = new CartDao().list(conn, userId);
                if (cart.isEmpty()) {
                    throw new IllegalArgumentException("购物车为空");
                }
                BigDecimal total = BigDecimal.ZERO;
                // 按商品编号顺序加锁；金额全部由数据库中的价格计算。
                for (CartItem item : cart) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT * FROM products WHERE id=? FOR UPDATE")) {
                        ps.setLong(1, item.getProduct().getId());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new IllegalArgumentException("商品不存在");
                            }
                            Product product = ProductDao.read(rs);
                            if (!product.isActive() || product.getStock() < item.getQuantity()) {
                                throw new IllegalArgumentException(product.getName() + " 已下架或库存不足");
                            }
                            item.setProduct(product);
                        }
                    }
                    total = total.add(item.getSubtotal());
                }

                long orderId;
                String sql = "INSERT INTO orders(order_no,user_id,request_token,total,recipient,phone,address,email) "
                        + "VALUES(?,?,?,?,?,?,?,?)";
                try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, "SO" + UUID.randomUUID().toString().replace("-", "").substring(0, 20));
                    ps.setLong(2, userId);
                    ps.setString(3, token);
                    ps.setBigDecimal(4, total);
                    ps.setString(5, recipient);
                    ps.setString(6, phone);
                    ps.setString(7, address);
                    ps.setString(8, email);
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        orderId = rs.getLong(1);
                    }
                }
                for (CartItem item : cart) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO order_items(order_id,product_id,product_name,price,quantity) VALUES(?,?,?,?,?)")) {
                        ps.setLong(1, orderId);
                        ps.setLong(2, item.getProduct().getId());
                        ps.setString(3, item.getProduct().getName());
                        ps.setBigDecimal(4, item.getProduct().getPrice());
                        ps.setInt(5, item.getQuantity());
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE products SET stock=stock-? WHERE id=? AND stock>=?")) {
                        ps.setInt(1, item.getQuantity());
                        ps.setLong(2, item.getProduct().getId());
                        ps.setInt(3, item.getQuantity());
                        if (ps.executeUpdate() != 1) {
                            throw new IllegalArgumentException("库存不足，请重新结算");
                        }
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM cart_items WHERE user_id=?")) {
                    ps.setLong(1, userId);
                    ps.executeUpdate();
                }
                conn.commit();
                return orderId;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void changeStatus(long orderId, long actorId, boolean admin, String action, String tracking)
            throws SQLException {
        try (Connection conn = DBUtil.getConn()) {
            conn.setAutoCommit(false);
            try {
                Order order;
                try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM orders WHERE id=? FOR UPDATE")) {
                    ps.setLong(1, orderId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("订单不存在");
                        }
                        order = OrderDao.read(rs);
                    }
                }
                if (!admin && order.getUserId() != actorId) {
                    throw new IllegalArgumentException("无权操作此订单");
                }

                String target;
                switch (action) {
                    case "pay":
                        require(!admin && "PENDING".equals(order.getStatus()), "只有待付款订单可以模拟支付");
                        target = "PAID";
                        break;
                    case "cancel":
                        require(!admin && "PENDING".equals(order.getStatus()), "只能取消待付款订单");
                        target = "CANCELLED";
                        // 已支付订单不走此入口，防止伪造退款或重复归还库存。
                        for (OrderItem item : new OrderDao().items(conn, orderId)) {
                            try (PreparedStatement ps = conn.prepareStatement(
                                    "UPDATE products SET stock=stock+? WHERE id=?")) {
                                ps.setInt(1, item.getQuantity());
                                ps.setLong(2, item.getProductId());
                                ps.executeUpdate();
                            }
                        }
                        break;
                    case "ship":
                        require(admin && "PAID".equals(order.getStatus()), "只有已支付订单可以发货");
                        require(tracking != null && !tracking.isBlank(), "请填写物流单号");
                        target = "SHIPPED";
                        break;
                    case "receive":
                        require(!admin && "SHIPPED".equals(order.getStatus()), "只有已发货订单可以确认收货");
                        target = "COMPLETED";
                        break;
                    default:
                        throw new IllegalArgumentException("未知订单操作");
                }

                String sql = "UPDATE orders SET status=?,tracking_no=?,"
                        + "paid_at=IF(?='PAID',CURRENT_TIMESTAMP,paid_at),"
                        + "shipped_at=IF(?='SHIPPED',CURRENT_TIMESTAMP,shipped_at) WHERE id=?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, target);
                    ps.setString(2, "ship".equals(action) ? tracking : order.getTrackingNo());
                    ps.setString(3, target);
                    ps.setString(4, target);
                    ps.setLong(5, orderId);
                    ps.executeUpdate();
                }
                if ("ship".equals(action)) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO mail_tasks(order_id,recipient,subject,body) VALUES(?,?,?,?)")) {
                        ps.setLong(1, orderId);
                        ps.setString(2, order.getEmail());
                        ps.setString(3, "在线购物网站：您的订单已发货");
                        ps.setString(4, order.getRecipient() + "，您好！\n订单 " + order.getOrderNo()
                                + " 已发货。\n物流单号：" + tracking + "\n请登录网站查看订单状态。");
                        ps.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    private void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}

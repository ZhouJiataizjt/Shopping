// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.service;

import edu.course.shop.dao.CartDao;
import edu.course.shop.dao.OrderDao;
import edu.course.shop.dao.ProductDao;
import edu.course.shop.model.*;
import edu.course.shop.util.DBUtil;
import edu.course.shop.util.OrderLinks;
import java.math.BigDecimal;
import java.sql.*;
import java.util.List;
import java.util.UUID;

/**
 * 订单业务集中在这里。
 * 下单：锁定 → 校验 → 写订单 → 写明细并扣库存 → 清购物车 → 提交。
 * 任一步失败都会 rollback，避免出现库存变了而订单没生成的情况。
 */
public class OrderService {
    public long checkout(long userId, String token, String recipient, String phone,
                         String address, String email) throws SQLException {
        try (Connection conn = DBUtil.getConn()) {
            conn.setAutoCommit(false);
            try {
                DBUtil.lockUser(conn, userId);
                // 1. 相同用户、相同令牌复用原订单，防止重复扣库存。
                Long existingId = findExistingOrder(conn, userId, token);
                if (existingId != null) {
                    conn.commit();
                    return existingId;
                }
                List<CartItem> cart = new CartDao().list(conn, userId);
                if (cart.isEmpty()) {
                    throw new IllegalArgumentException("购物车为空");
                }
                // 2. 锁商品并重新计算金额，不能相信浏览器传来的价格。
                BigDecimal total = lockProductsAndCalculateTotal(conn, cart);

                // 3. 写主表拿到主键，再写明细、扣库存、清购物车。
                long orderId = createOrder(conn, userId, token, total, recipient, phone, address, email);
                saveItemsAndDeductStock(conn, orderId, cart);
                clearCart(conn, userId);

                // 4. 所有步骤共用 conn，全部成功才提交。
                conn.commit();
                return orderId;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /** 查询同一顾客、同一结算令牌的已有订单，重复提交时直接复用。
     * 下单流程的辅助方法均沿用调用方连接，事务由 checkout 统一提交或回滚。
     */
    private Long findExistingOrder(Connection conn, long userId, String token) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT id FROM orders WHERE user_id=? AND request_token=?")) {
            ps.setLong(1, userId);
            ps.setString(2, token);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        }
        return null;
    }

    private BigDecimal lockProductsAndCalculateTotal(Connection conn, List<CartItem> cart)
            throws SQLException {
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
                    Product product = ProductDao.mapRow(rs);
                    if (!product.isActive() || product.getStock() < item.getQuantity()) {
                        throw new IllegalArgumentException(product.getName() + " 已下架或库存不足");
                    }
                    item.setProduct(product);
                }
            }
            total = total.add(item.getSubtotal());
        }

        return total;
    }

    private long createOrder(Connection conn, long userId, String token, BigDecimal total,
                             String recipient, String phone, String address, String email)
            throws SQLException {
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
        return orderId;
    }

    /** 保存商品名称、价格快照；之后商品改价也不影响历史订单。 */
    private void saveItemsAndDeductStock(Connection conn, long orderId, List<CartItem> cart)
            throws SQLException {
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
    }

    private void clearCart(Connection conn, long userId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM cart_items WHERE user_id=?")) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        }
    }

    /** 锁订单 → 验证身份和原状态 → 执行操作 → 更新状态 → 提交。 */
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
                        order = OrderDao.mapRow(rs);
                    }
                }
                if (!admin && order.getUserId() != actorId) {
                    throw new IllegalArgumentException("无权操作此订单");
                }

                String target;
                // 每种操作只允许从指定状态出发，重复提交不会再次生效。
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
                // 发货和加入邮件队列属于同一事务，真正发信由后台线程完成。
                if ("ship".equals(action)) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO mail_tasks(order_id,recipient,subject,body) VALUES(?,?,?,?)")) {
                        ps.setLong(1, orderId);
                        ps.setString(2, order.getEmail());
                        ps.setString(3, "【在线购物网站】您的订单已发货，请查收");
                        ps.setString(4, "尊敬的" + order.getRecipient() + "，您好！"
                                + "\n\n您的订单已发货，请留意物流信息并及时查收。"
                                + "\n\n订单编号：" + order.getOrderNo()
                                + "\n物流单号：" + tracking
                                + "\n\n收到商品后，请点击以下链接进入订单页面，点击“确认收货”按钮完成收货确认："
                                + "\n\n【查看订单并确认收货】\n" + OrderLinks.publicUrl(orderId)
                                + "\n\n如尚未登录，请先使用购买该订单的账号登录，系统将自动返回该订单页面。"
                                + "\n\n请在实际收到商品并核对无误后确认收货。点击邮件链接仅打开订单页面，不会自动完成收货确认。"
                                + "\n\n感谢您的购买！\n在线购物网站");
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

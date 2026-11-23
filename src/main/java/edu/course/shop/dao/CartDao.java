// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.dao;

import edu.course.shop.model.CartItem;
import edu.course.shop.util.DBUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CartDao {
    /** 独立查询自行开关连接；事务内查询使用下面的重载方法。 */
    public List<CartItem> list(long userId) throws SQLException {
        try (Connection conn = DBUtil.getConn()) {
            return list(conn, userId);
        }
    }

    /** 沿用调用者的连接；按商品 id 排序，使加锁顺序一致。 */
    public List<CartItem> list(Connection conn, long userId) throws SQLException {
        List<CartItem> result = new ArrayList<>();
        String sql = "SELECT p.*,c.quantity FROM cart_items c JOIN products p ON p.id=c.product_id "
                + "WHERE c.user_id=? ORDER BY p.id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CartItem item = new CartItem();
                    item.setProduct(ProductDao.mapRow(rs));
                    item.setQuantity(rs.getInt("quantity"));
                    result.add(item);
                }
            }
        }
        return result;
    }

    /** 修改购物车：锁用户 → 校验商品和数量 → 保存 → 提交。 */
    public void change(long userId, long productId, int quantity, String action) throws SQLException {
        try (Connection conn = DBUtil.getConn()) {
            conn.setAutoCommit(false);
            try {
                DBUtil.lockUser(conn, userId);
                if ("remove".equals(action)) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "DELETE FROM cart_items WHERE user_id=? AND product_id=?")) {
                        ps.setLong(1, userId);
                        ps.setLong(2, productId);
                        ps.executeUpdate();
                    }
                } else {
                    int oldQuantity = 0;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT quantity FROM cart_items WHERE user_id=? AND product_id=?")) {
                        ps.setLong(1, userId);
                        ps.setLong(2, productId);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                oldQuantity = rs.getInt(1);
                            }
                        }
                    }
                    int wanted = "add".equals(action) ? oldQuantity + quantity : quantity;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT stock,active FROM products WHERE id=? FOR UPDATE")) {
                        ps.setLong(1, productId);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next() || !rs.getBoolean("active")) {
                                throw new IllegalArgumentException("商品不存在或已下架");
                            }
                            if (wanted > rs.getInt("stock") || wanted < 1 || wanted > 99) {
                                throw new IllegalArgumentException("库存不足，或购物数量超过 99");
                            }
                        }
                    }
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO cart_items(user_id,product_id,quantity) VALUES(?,?,?) "
                                    + "ON DUPLICATE KEY UPDATE quantity=?")) {
                        ps.setLong(1, userId);
                        ps.setLong(2, productId);
                        ps.setInt(3, wanted);
                        ps.setInt(4, wanted);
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
}

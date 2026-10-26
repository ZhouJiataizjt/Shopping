// AI 辅助初始实现（Codex）；请结合 docs/代码阅读与记忆路线.md 理解和复核。
package edu.course.shop.dao;

import edu.course.shop.model.CartItem;
import edu.course.shop.util.DBUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CartDao {
    public List<CartItem> list(long userId) throws SQLException {
        try (Connection conn = DBUtil.getConn()) {
            return list(conn, userId);
        }
    }

    public List<CartItem> list(Connection conn, long userId) throws SQLException {
        List<CartItem> result = new ArrayList<>();
        String sql = "SELECT p.*,c.quantity FROM cart_items c JOIN products p ON p.id=c.product_id "
                + "WHERE c.user_id=? ORDER BY p.id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CartItem item = new CartItem();
                    item.setProduct(ProductDao.read(rs));
                    item.setQuantity(rs.getInt("quantity"));
                    result.add(item);
                }
            }
        }
        return result;
    }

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

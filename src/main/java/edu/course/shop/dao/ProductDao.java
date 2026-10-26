// AI 辅助初始实现（Codex）；请结合 docs/代码阅读与记忆路线.md 理解和复核。
package edu.course.shop.dao;

import edu.course.shop.model.Product;
import edu.course.shop.util.DBUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ProductDao {
    public static Product read(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setId(rs.getLong("id"));
        p.setName(rs.getString("name"));
        p.setCategory(rs.getString("category"));
        p.setDescription(rs.getString("description"));
        p.setPrice(rs.getBigDecimal("price"));
        p.setStock(rs.getInt("stock"));
        p.setImage(rs.getString("image"));
        p.setActive(rs.getBoolean("active"));
        return p;
    }

    public List<Product> list(String keyword, String category, boolean admin) throws SQLException {
        String sql = "SELECT * FROM products WHERE name LIKE ? AND (?='' OR category=?)"
                + (admin ? "" : " AND active=true") + " ORDER BY id DESC";
        List<Product> result = new ArrayList<>();
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword + "%");
            ps.setString(2, category);
            ps.setString(3, category);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(read(rs));
                }
            }
        }
        return result;
    }

    public Product find(long id) throws SQLException {
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM products WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        }
    }

    public void save(Product p) throws SQLException {
        boolean create = p.getId() == 0;
        String sql = create
                ? "INSERT INTO products(name,category,description,price,stock,image,active) VALUES(?,?,?,?,?,?,?)"
                : "UPDATE products SET name=?,category=?,description=?,price=?,stock=?,image=?,active=? WHERE id=?";
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getCategory());
            ps.setString(3, p.getDescription());
            ps.setBigDecimal(4, p.getPrice());
            ps.setInt(5, p.getStock());
            ps.setString(6, p.getImage());
            ps.setBoolean(7, p.isActive());
            if (!create) {
                ps.setLong(8, p.getId());
            }
            if (ps.executeUpdate() != 1) {
                throw new IllegalArgumentException("商品不存在");
            }
        }
    }

    public void remove(long id) throws SQLException {
        // 下架代替物理删除，订单明细仍保留历史信息。
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement("UPDATE products SET active=false WHERE id=?")) {
            ps.setLong(1, id);
            if (ps.executeUpdate() != 1) {
                throw new IllegalArgumentException("商品不存在");
            }
        }
    }
}

// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.dao;

import edu.course.shop.model.Product;
import edu.course.shop.util.DBUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ProductDao {
    /** ResultSet 当前行 → JavaBean，不移动游标。 */
    public static Product mapRow(ResultSet rs) throws SQLException {
        Product product = new Product();
        product.setId(rs.getLong("id"));
        product.setName(rs.getString("name"));
        product.setCategory(rs.getString("category"));
        product.setDescription(rs.getString("description"));
        product.setPrice(rs.getBigDecimal("price"));
        product.setStock(rs.getInt("stock"));
        product.setImage(rs.getString("image"));
        product.setActive(rs.getBoolean("active"));
        return product;
    }

    /** 管理员可查下架商品；顾客只看在售商品。 */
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
                    result.add(mapRow(rs));
                }
            }
        }
        return result;
    }

    public Product findById(long id) throws SQLException {
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM products WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        }
    }

    /** id 为 0 执行 INSERT，否则执行 UPDATE；字段绑定顺序相同。 */
    public void save(Product product) throws SQLException {
        boolean create = product.getId() == 0;
        String sql = create
                ? "INSERT INTO products(name,category,description,price,stock,image,active) VALUES(?,?,?,?,?,?,?)"
                : "UPDATE products SET name=?,category=?,description=?,price=?,stock=?,image=?,active=? WHERE id=?";
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, product.getName());
            ps.setString(2, product.getCategory());
            ps.setString(3, product.getDescription());
            ps.setBigDecimal(4, product.getPrice());
            ps.setInt(5, product.getStock());
            ps.setString(6, product.getImage());
            ps.setBoolean(7, product.isActive());
            if (!create) {
                ps.setLong(8, product.getId());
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

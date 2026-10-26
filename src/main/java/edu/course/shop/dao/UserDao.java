// AI 辅助初始实现（Codex）；请结合 docs/代码阅读与记忆路线.md 理解和复核。
package edu.course.shop.dao;

import edu.course.shop.model.User;
import edu.course.shop.util.DBUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import org.mindrot.jbcrypt.BCrypt;

/** DAO 的固定顺序：连接 → 参数化 SQL → 执行 → 结果转 Bean。 */
public class UserDao {
    private User read(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setName(rs.getString("name"));
        user.setEmail(rs.getString("email"));
        user.setPhone(rs.getString("phone"));
        user.setRole(rs.getString("role"));
        user.setActive(rs.getBoolean("active"));
        return user;
    }

    public User findByUsername(String username) throws SQLException {
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        }
    }

    public User findById(long id) throws SQLException {
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        }
    }

    public List<User> customers(String keyword) throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE role = 'CUSTOMER' "
                + "AND (name LIKE ? OR username LIKE ? OR email LIKE ?) ORDER BY id DESC";
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int index = 1; index <= 3; index++) {
                ps.setString(index, "%" + keyword + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(read(rs));
                }
            }
        }
        return users;
    }

    public void create(User user, String password) throws SQLException {
        String sql = "INSERT INTO users(username,password_hash,name,email,phone,role) VALUES(?,?,?,?,?,'CUSTOMER')";
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, BCrypt.hashpw(password, BCrypt.gensalt(10)));
            ps.setString(3, user.getName());
            ps.setString(4, user.getEmail());
            ps.setString(5, user.getPhone());
            ps.executeUpdate();
        }
    }

    public void update(User user, String password) throws SQLException {
        // 空密码表示保留原密码；角色始终不允许由表单改变。
        String sql = "UPDATE users SET name=?, email=?, phone=?, active=?"
                + (password.isEmpty() ? "" : ", password_hash=?")
                + " WHERE id=? AND role='CUSTOMER'";
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPhone());
            ps.setBoolean(4, user.isActive());
            int index = 5;
            if (!password.isEmpty()) {
                ps.setString(index++, BCrypt.hashpw(password, BCrypt.gensalt(10)));
            }
            ps.setLong(index, user.getId());
            if (ps.executeUpdate() != 1) {
                throw new IllegalArgumentException("顾客不存在");
            }
        }
    }

    public void deactivate(long id) throws SQLException {
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE users SET active=false WHERE id=? AND role='CUSTOMER'")) {
            ps.setLong(1, id);
            if (ps.executeUpdate() != 1) {
                throw new IllegalArgumentException("顾客不存在");
            }
        }
    }
}

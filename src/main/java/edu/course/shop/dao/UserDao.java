// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.dao;

import edu.course.shop.model.User;
import edu.course.shop.util.DBUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import org.mindrot.jbcrypt.BCrypt;

/** DAO 的固定顺序：连接 → 参数化 SQL → 执行 → 结果转 Bean。 */
public class UserDao {
    /** ResultSet 当前行 → JavaBean；由调用者负责 rs.next()。 */
    private User mapRow(ResultSet rs) throws SQLException {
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

    /** 登录查询：按唯一用户名找一人，找不到返回 null。 */
    public User findByUsername(String username) throws SQLException {
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        }
    }

    /** 按主键查询：用于编辑回显和核实登录状态。 */
    public User findById(long id) throws SQLException {
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        }
    }

    /** 列表查询：LIKE 模糊匹配；while 逐行装入集合。 */
    public List<User> findCustomers(String keyword) throws SQLException {
        // 1. 准备结果集合与参数化 SQL，查询值不拼进 SQL。
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE role = 'CUSTOMER' "
                + "AND (name LIKE ? OR username LIKE ? OR email LIKE ?) ORDER BY id DESC";
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            // 2. 三个问号依次对应姓名、用户名、邮箱。
            for (int index = 1; index <= 3; index++) {
                ps.setString(index, "%" + keyword + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    // 3. 一行转成一个 Bean，最后把集合交给 Servlet。
                    users.add(mapRow(rs));
                }
            }
        }
        return users;
    }

    /** 新增：普通用户角色由服务器固定，密码只保存 BCrypt 哈希。 */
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

    /** 修改：占位符序号与 SQL 字段顺序一一对应。 */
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

    /** 逻辑删除：只停用顾客，保留历史订单，不影响管理员。 */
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

package edu.course.shop.dao;

import edu.course.shop.util.DBUtil;
import java.sql.*;
import java.util.*;

/** 浏览记录独立保存，购买记录直接读取订单，不重复存储交易数据。 */
public class CustomerActivityDao {
    /** 调用方已确认顾客身份与商品有效性；每次详情访问各记一条，时间由数据库生成。 */
    public void record(long userId, long productId) throws SQLException {
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO browse_logs(user_id,product_id) VALUES(?,?)")) {
            ps.setLong(1, userId);
            ps.setLong(2, productId);
            ps.executeUpdate();
        }
    }

    /** 多取一条判断下一页，避免无界读取；结束日期包含当天。 */
    public List<Map<String, Object>> browse(Long userId, String customer, String product,
                                           String start, String end, int page) throws SQLException {
        // userId 为空用于全局查询，非空时限定单个顾客；空关键词表示不限制。
        // 结束日期采用“次日零点之前”，覆盖当天所有时刻；时间相同时按 id 稳定排序。
        String sql = "SELECT b.id,u.username,u.name,p.id product_id,p.active product_active,p.name product_name,b.viewed_at "
                + "FROM browse_logs b JOIN users u ON u.id=b.user_id JOIN products p ON p.id=b.product_id "
                + "WHERE (? IS NULL OR b.user_id=?) AND (u.username LIKE ? OR u.name LIKE ?) "
                + "AND p.name LIKE ? AND (?='' OR b.viewed_at>=?) "
                + "AND (?='' OR b.viewed_at<DATE_ADD(?,INTERVAL 1 DAY)) "
                + "ORDER BY b.viewed_at DESC,b.id DESC LIMIT 21 OFFSET ?";
        try (Connection conn = DBUtil.getConn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, userId); ps.setObject(2, userId);
            ps.setString(3, "%" + customer + "%"); ps.setString(4, "%" + customer + "%");
            ps.setString(5, "%" + product + "%");
            ps.setString(6, start); ps.setString(7, start.isEmpty() ? null : start);
            ps.setString(8, end); ps.setString(9, end.isEmpty() ? null : end);
            // 每页显示20条，第21条仅用于判断是否还有下一页。
            ps.setInt(10, (page - 1) * 20);
            return rows(ps);
        }
    }

    /** 读取该顾客全部状态的订单历史；商品快照明细通过订单详情页查看。 */
    public List<Map<String, Object>> purchases(long userId, int page) throws SQLException {
        try (Connection conn = DBUtil.getConn(); PreparedStatement ps = conn.prepareStatement(
                "SELECT id,order_no,total,status,created_at,paid_at FROM orders WHERE user_id=? "
                        + "ORDER BY id DESC LIMIT 21 OFFSET ?")) {
            ps.setLong(1, userId); ps.setInt(2, (page - 1) * 20);
            return rows(ps);
        }
    }

    /** 消费只计算已付款、已发货和已完成订单；无消费时用 COALESCE 返回零。 */
    public Map<String, Object> summary(long userId) throws SQLException {
        try (Connection conn = DBUtil.getConn(); PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) paid_orders,COALESCE(SUM(total),0) spending FROM orders "
                        + "WHERE user_id=? AND status IN ('PAID','SHIPPED','COMPLETED')")) {
            ps.setLong(1, userId);
            return rows(ps).get(0);
        }
    }

    /** SQL 列名或别名作为 Map 键，供 JSP EL 读取，例如 summary.spending。 */
    private List<Map<String, Object>> rows(PreparedStatement ps) throws SQLException {
        List<Map<String, Object>> result = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            ResultSetMetaData meta = rs.getMetaData();
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    row.put(meta.getColumnLabel(i), rs.getObject(i));
                }
                result.add(row);
            }
        }
        return result;
    }
}

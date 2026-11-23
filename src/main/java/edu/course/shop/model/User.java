// AI 辅助初始实现（Codex）；辅助范围见 docs/AI使用情况说明.md；核心逻辑需本人理解和复核。
package edu.course.shop.model;

/** User 数据对象：只保存数据，不执行 SQL，也不处理页面跳转。 */
public class User {
    private long id;
    private String username;
    // 保存哈希，不保存明文；登录成功后不把哈希留在 Session 中。
    private String passwordHash;
    private String name;
    private String email;
    private String phone;
    // ADMIN 为管理员，CUSTOMER 为顾客，角色不能由普通表单指定。
    private String role;
    // 停用代替删除，历史订单继续保留。
    private boolean active;

    // 标准 getter/setter 供 Servlet 和 JSP EL 读写，例如 ${customer.name}。
    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}

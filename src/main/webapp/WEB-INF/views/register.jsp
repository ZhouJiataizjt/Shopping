<%@ page pageEncoding="UTF-8" %>
<%-- POST /register；字段名必须对应 Servlet 中 getParameter 读取的名字。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="panel form-panel">
    <span class="eyebrow">JOIN THE STORE</span>
    <h1>创建你的账号</h1>
    <p class="muted">填写基本信息，开始发现校园好物。</p>
    <form action="${ctx}/register" method="post" class="stack-form">
        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
        <div class="form-grid">
            <label>用户名
                <input name="username" required minlength="3" maxlength="30" pattern="[a-zA-Z0-9_]{3,30}" value="<c:out value='${param.username}'/>">
                <small>3～30 位字母、数字或下划线</small>
            </label>
            <label>姓名
                <input name="name" required maxlength="50" value="<c:out value='${param.name}'/>">
            </label>
            <label>邮箱
                <input name="email" type="email" required maxlength="100" value="<c:out value='${param.email}'/>">
            </label>
            <label>联系电话
                <input name="phone" maxlength="30" value="<c:out value='${param.phone}'/>">
            </label>
        </div>
        <label>密码
            <input name="password" type="password" required minlength="8" autocomplete="new-password">
            <small>至少 8 个字符，不超过 72 个 UTF-8 字节</small>
        </label>
        <button class="button" type="submit">注册账号</button>
    </form>
    <p class="form-note">已有账号？<a href="${ctx}/login">去登录 →</a>
    </p>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

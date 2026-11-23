<%@ page pageEncoding="UTF-8" %>
<%-- POST /login；登录成功写 Session 并重定向，失败转发回本页显示错误。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="auth-layout">
    <div class="auth-story">
        <span class="eyebrow">WELCOME BACK</span>
        <h1>你的下一件好物，<br>在这里等你。</h1>
        <p>登录后即可收藏到购物车、提交订单，并随时查看发货进度。</p>
        <img src="${ctx}/assets/bag.svg" alt="校园帆布袋插图">
    </div>
    <div class="panel auth-panel">
        <h2>欢迎登录</h2>
        <p class="muted">顾客与管理员使用同一个登录入口。</p>
        <form action="${ctx}/login" method="post" class="stack-form">
            <input type="hidden" name="csrf" value="${sessionScope.csrf}">
            <label>用户名
                <input name="username" required maxlength="30" autocomplete="username" value="<c:out value='${param.username}'/>">
            </label>
            <label>密码
                <input name="password" type="password" required autocomplete="current-password">
            </label>
            <button class="button wide" type="submit">登录</button>
        </form>
        <p class="form-note">还没有账号？<a href="${ctx}/register">创建新账号 →</a>
        </p>
    </div>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

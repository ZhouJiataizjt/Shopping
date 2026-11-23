<%@ page pageEncoding="UTF-8" %>
<%-- 无 id 新增，有 id 修改；POST 校验失败读取 param 回显，首次编辑读取 customer。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/admin-nav.jspf" %>
<c:set var="editing" value="${not empty param.id}" />
<c:set var="posted" value="${pageContext.request.method == 'POST'}" />
<section class="panel form-panel">
    <h2>${editing ? '编辑顾客' : '新增顾客'}</h2>
    <form action="${ctx}/admin/customer-form" method="post" class="stack-form">
        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
        <input type="hidden" name="id" value="<c:out value='${param.id}'/>">
        <c:if test="${!editing}">
            <label>用户名
                <input name="username" required pattern="[a-zA-Z0-9_]{3,30}" maxlength="30" value="<c:out value='${param.username}'/>">
                <small>3～30 位字母、数字或下划线</small>
            </label>
        </c:if>
        <label>姓名
            <input name="name" required maxlength="50" value="<c:out value='${posted ? param.name : customer.name}'/>">
        </label>
        <label>邮箱
            <input name="email" type="email" required maxlength="100" value="<c:out value='${posted ? param.email : customer.email}'/>">
        </label>
        <label>联系电话
            <input name="phone" maxlength="30" value="<c:out value='${posted ? param.phone : customer.phone}'/>">
        </label>
        <label>${editing ? '重置密码（不修改请留空）' : '初始密码'}
            <input name="password" type="password" minlength="8" autocomplete="new-password" ${editing ? '' : 'required'}>
        </label>
        <c:if test="${editing}">
            <label class="checkbox-label">
                <input type="checkbox" name="active" value="true" ${(posted ? param.active == 'true' : customer.active) ? 'checked' : ''}>启用账户</label>
        </c:if>
        <div class="action-row">
            <button class="button" type="submit">保存顾客</button>
            <a class="button secondary" href="${ctx}/admin/customers">返回列表</a>
        </div>
    </form>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

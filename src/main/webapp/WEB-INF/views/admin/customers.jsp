<%@ page pageEncoding="UTF-8" %>
<%-- GET 查询关键词；customers 来自 request，forEach 将每个 User 展示为一行。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/admin-nav.jspf" %>
<div class="section-heading">
    <div>
        <h2>顾客管理</h2>

    </div>
    <a class="button small" href="${ctx}/admin/customer-form"> 新增顾客</a>
</div>
<form class="filter-row" action="${ctx}/admin/customers" method="get">
    <label>姓名 / 用户名 / 邮箱
        <input name="keyword" maxlength="80" value="<c:out value='${param.keyword}'/>">
    </label>
    <button class="button secondary small" type="submit">查询</button>
</form>
<div class="panel table-scroll">
    <table>
        <thead>
            <tr>
                <th>用户名</th>
                <th>姓名</th>
                <th>邮箱 / 电话</th>
                <th>状态</th>
                <th>操作</th>
            </tr>
        </thead>
        <tbody>
            <c:forEach items="${customers}" var="u">
                <tr>
                    <td>
                        <c:out value="${u.username}" />
                    </td>
                    <td>
                        <c:out value="${u.name}" />
                    </td>
                    <td>
                        <c:out value="${u.email}" />
                        <small class="table-small">
                            <c:out value="${u.phone}" />
                        </small>
                    </td>
                    <td>
                        <span class="badge ${u.active ? 'good' : ''}">${u.active ? '正常' : '已停用'}</span>
                    </td>
                    <td>
                        <div class="action-row">
                            <a href="${ctx}/admin/customer-activity?id=${u.id}">查看记录</a>
                            <a href="${ctx}/admin/customer-form?id=${u.id}">编辑</a>
                            <c:if test="${u.active}">
                                <form action="${ctx}/admin/customers" method="post" data-confirm="确认停用该顾客账户？">
                                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                                    <input type="hidden" name="id" value="${u.id}">
                                    <input type="hidden" name="action" value="remove">
                                    <button class="text-button danger-text" type="submit">停用</button>
                                </form>
                            </c:if>
                        </div>
                    </td>
                </tr>
            </c:forEach>
        </tbody>
    </table>
    <c:if test="${empty customers}">
        <p class="muted">暂无匹配顾客。</p>
    </c:if>
</div>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

<%@ page pageEncoding="UTF-8" %>
<%-- 授权码不回显到 HTML；页面只显示是否已设置，失败任务可手动重试。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/admin-nav.jspf" %>
<div class="section-heading">
    <div>
        <h2>邮件通知</h2>
        <p class="muted">发货时生成确认邮件，每分钟检查发送队列；失败最多自动尝试三次。</p>
    </div>
    <span class="badge ${smtpReady ? 'good' : ''}">${smtpReady ? '发送已启用' : '尚未启用'}</span>
</div>
<c:if test="${!smtpReady}">
    <div class="notice">尚未配置可用 SMTP，发货邮件会保留为“待发送”。保存并启用有效配置后自动补发。</div>
</c:if>
<section class="panel">
    <h3>SMTP 设置</h3>
    <form action="${ctx}/admin/mail" method="post" class="stack-form">
        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
        <input type="hidden" name="action" value="settings">
        <div class="form-grid">
            <label>SMTP 服务器
                <input name="host" maxlength="200" placeholder="例如 smtp.example.com" value="<c:out value='${smtp.host}'/>">
            </label>
            <label>端口
                <input name="port" type="number" min="1" max="65535" value="<c:out value='${empty smtp.port ? "587" : smtp.port}'/>">
            </label>
            <label>登录用户名
                <input name="username" maxlength="100" value="<c:out value='${smtp.username}'/>">
            </label>
            <label>发件邮箱
                <input name="email" type="email" maxlength="100" value="<c:out value='${smtp.from}'/>">
            </label>
            <label>授权码
                <input name="password" type="password" autocomplete="new-password">
                <small>${hasPassword ? '已保存授权码，留空保持原值' : '请使用邮箱服务商提供的 SMTP 授权码'}</small>
            </label>
            <label>加密方式<select name="mode">
                    <option value="starttls" ${smtp.mode == 'starttls' ? 'selected' : ''}>STARTTLS（通常 587）</option>
                    <option value="ssl" ${smtp.mode == 'ssl' ? 'selected' : ''}>SSL/TLS（通常 465）</option>
                </select>
            </label>
        </div>
        <label class="checkbox-label">
            <input type="checkbox" name="enabled" value="true" ${smtpReady ? 'checked' : ''}>启用自动发送</label>
        <button class="button" type="submit">保存设置</button>
    </form>
</section>
<section class="panel">
    <h3>最近 100 条发送记录</h3>
    <div class="table-scroll">
        <table>
            <thead>
                <tr>
                    <th>订单</th>
                    <th>收件邮箱</th>
                    <th>状态</th>
                    <th>尝试次数</th>
                    <th>说明 / 操作</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach items="${tasks}" var="t">
                    <tr>
                        <td>
                            <a href="${ctx}/order?id=${t.orderId}">#${t.orderId}</a>
                        </td>
                        <td>
                            <c:out value="${t.recipient}" />
                        </td>
                        <td>
                            <span class="badge ${t.status == 'SENT' ? 'good' : ''}">${t.status == 'SENT' ? '已发送' : t.status == 'FAILED' ? '发送失败' : '待发送'}</span>
                        </td>
                        <td>${t.attempts}</td>
                        <td>
                            <small>
                                <c:out value="${t.error}" />
                            </small>
                            <c:if test="${t.status == 'FAILED'}">
                                <form action="${ctx}/admin/mail" method="post">
                                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                                    <input type="hidden" name="action" value="retry">
                                    <input type="hidden" name="id" value="${t.id}">
                                    <button class="text-button" type="submit">重新尝试</button>
                                </form>
                            </c:if>
                        </td>
                    </tr>
                </c:forEach>
            </tbody>
        </table>
    </div>
    <c:if test="${empty tasks}">
        <p class="muted">暂无发货邮件任务。</p>
    </c:if>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

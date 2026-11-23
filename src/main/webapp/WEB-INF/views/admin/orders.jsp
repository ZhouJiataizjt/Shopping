<%@ page pageEncoding="UTF-8" %>
<%-- 订单列表支持状态筛选；发货表单交给服务器验证并写入邮件队列。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/admin-nav.jspf" %>
<div class="section-heading">
    <h2>订单管理</h2>
    <span class="muted">已付款订单可以填写物流单号并发货</span>
</div>
<form class="filter-row" method="get" action="${ctx}/admin/orders">
    <label>订单状态<select name="status">
            <option value="">全部订单</option>
            <option value="PENDING" ${param.status == 'PENDING' ? 'selected' : ''}>待付款</option>
            <option value="PAID" ${param.status == 'PAID' ? 'selected' : ''}>待发货</option>
            <option value="SHIPPED" ${param.status == 'SHIPPED' ? 'selected' : ''}>待收货</option>
            <option value="COMPLETED" ${param.status == 'COMPLETED' ? 'selected' : ''}>已完成</option>
            <option value="CANCELLED" ${param.status == 'CANCELLED' ? 'selected' : ''}>已取消</option>
        </select>
    </label>
    <button class="button secondary small" type="submit">筛选</button>
</form>
<div class="panel table-scroll">
    <table>
        <thead>
            <tr>
                <th>订单编号 / 时间</th>
                <th>收货人</th>
                <th>金额</th>
                <th>状态</th>
                <th>操作</th>
            </tr>
        </thead>
        <tbody>
            <c:forEach items="${orders}" var="o">
                <tr>
                    <td>
                        <a href="${ctx}/order?id=${o.id}">
                            <c:out value="${o.orderNo}" />
                        </a>
                        <small class="table-small">${o.createdAt}</small>
                    </td>
                    <td>
                        <c:out value="${o.recipient}" />
                    </td>
                    <td>¥<fmt:formatNumber value="${o.total}" pattern="0.00" />
                    </td>
                    <td>
                        <span class="badge status-${o.status}">${o.statusLabel}</span>
                    </td>
                    <td>
                        <c:choose>
                            <c:when test="${o.status == 'PAID'}">
                                <form action="${ctx}/admin/orders" method="post" class="shipping-form">
                                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                                    <input type="hidden" name="id" value="${o.id}">
                                    <label class="sr-only" for="tracking-${o.id}">物流单号</label>
                                    <input id="tracking-${o.id}" name="tracking" placeholder="填写物流单号" required maxlength="80">
                                    <button class="button small" type="submit">发货</button>
                                </form>
                            </c:when>
                            <c:otherwise>
                                <a href="${ctx}/order?id=${o.id}">查看详情</a>
                            </c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>
        </tbody>
    </table>
    <c:if test="${empty orders}">
        <p class="muted">暂无符合条件的订单。</p>
    </c:if>
</div>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

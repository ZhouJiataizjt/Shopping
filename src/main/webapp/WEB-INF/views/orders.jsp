<%@ page pageEncoding="UTF-8" %>
<%-- orders 为当前用户的订单集合，订单状态转换由服务器限制。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<div class="page-heading">
    <div>
        <h1>我的订单</h1>
    </div>
    <a href="${ctx}/products">继续购物</a>
</div>
<form class="filter-row" method="get" action="${ctx}/orders">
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
<c:forEach items="${orders}" var="o">
    <article class="panel order-card">
        <div class="order-card-main">
            <div class="order-card-heading">
                <span class="badge status-${o.status}">${o.statusLabel}</span>
                <span class="order-number">订单编号：<c:out value="${o.orderNo}" /></span>
            </div>
            <%-- 商品名称读取订单快照，改名或下架后仍显示购买时的内容。 --%>
            <ul class="order-products">
                <c:forEach items="${o.items}" var="item">
                    <li><span><c:out value="${item.productName}" /></span><span class="order-quantity">× ${item.quantity}</span></li>
                </c:forEach>
            </ul>
            <p class="muted">${o.createdAt} · 收货人：<c:out value="${o.recipient}" />
            </p>
        </div>
        <div class="order-card-action">
            <strong class="price">¥<fmt:formatNumber value="${o.total}" pattern="0.00" />
            </strong>
            <a class="button secondary small" href="${ctx}/order?id=${o.id}">查看订单</a>
        </div>
    </article>
</c:forEach>
<c:if test="${empty orders}">
    <div class="empty-state">
        <h2>暂无符合条件的订单</h2>
        <p>挑选喜欢的商品，开启你的第一笔订单。</p>
        <a class="button" href="${ctx}/products">去逛逛</a>
    </div>
</c:if>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

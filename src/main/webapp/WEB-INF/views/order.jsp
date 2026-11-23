<%@ page pageEncoding="UTF-8" %>
<%-- 显示订单快照；按钮只是入口，服务器还会校验身份与订单状态。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<div class="page-heading">
    <div>
        <span class="eyebrow">ORDER DETAILS</span>
        <h1>订单详情</h1>
    </div>
    <a href="${ctx}/orders">我的订单 →</a>
</div>
<section class="panel order-status">
    <span class="badge status-${order.status}">${order.statusLabel}</span>
    <h2>
        <c:out value="${order.orderNo}" />
    </h2>
    <p class="muted">创建时间：${order.createdAt}</p>
    <c:if test="${order.status == 'PENDING'}">
        <p>订单已预留库存。请完成模拟支付，或取消订单释放库存。</p>
    </c:if>
    <c:if test="${order.status == 'PAID'}">
        <p>模拟支付成功，等待管理员发货。</p>
    </c:if>
    <c:if test="${order.status == 'SHIPPED' || order.status == 'COMPLETED'}">
        <p>物流单号：<strong>
                <c:out value="${order.trackingNo}" />
            </strong>
        </p>
    </c:if>
    <c:if test="${sessionScope.user.id == order.userId}">
        <div class="action-row">
            <c:if test="${order.status == 'PENDING'}">
                <form action="${ctx}/order" method="post">
                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                    <input type="hidden" name="id" value="${order.id}">
                    <input type="hidden" name="action" value="pay">
                    <button class="button" type="submit">模拟支付 ¥<fmt:formatNumber value="${order.total}" pattern="0.00" />
                    </button>
                </form>
                <form action="${ctx}/order" method="post" data-confirm="确认取消此订单并释放库存？">
                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                    <input type="hidden" name="id" value="${order.id}">
                    <input type="hidden" name="action" value="cancel">
                    <button class="button secondary" type="submit">取消订单</button>
                </form>
            </c:if>
            <c:if test="${order.status == 'SHIPPED'}">
                <form action="${ctx}/order" method="post">
                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                    <input type="hidden" name="id" value="${order.id}">
                    <input type="hidden" name="action" value="receive">
                    <button class="button" type="submit">确认收货</button>
                </form>
            </c:if>
        </div>
    </c:if>
</section>
<div class="cart-layout">
    <section class="panel">
        <h2>商品明细</h2>
        <div class="table-scroll">
            <table>
                <thead>
                    <tr>
                        <th>商品</th>
                        <th>成交单价</th>
                        <th>数量</th>
                        <th>小计</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach items="${order.items}" var="item">
                        <tr>
                            <td>
                                <c:out value="${item.productName}" />
                            </td>
                            <td>¥<fmt:formatNumber value="${item.price}" pattern="0.00" />
                            </td>
                            <td>${item.quantity}</td>
                            <td>¥<fmt:formatNumber value="${item.subtotal}" pattern="0.00" />
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>
        <div class="summary-total">
            <span>订单金额</span>
            <strong>¥<fmt:formatNumber value="${order.total}" pattern="0.00" />
            </strong>
        </div>
    </section>
    <aside class="panel summary-panel">
        <h2>收货信息</h2>
        <p>
            <strong>
                <c:out value="${order.recipient}" />
            </strong> · <c:out value="${order.phone}" />
        </p>
        <p>
            <c:out value="${order.address}" />
        </p>
        <p class="muted">
            <c:out value="${order.email}" />
        </p>
        <p class="fine-print">商品名称和价格以创建订单时的记录为准。</p>
    </aside>
</div>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

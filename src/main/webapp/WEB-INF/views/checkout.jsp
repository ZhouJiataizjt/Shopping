<%@ page pageEncoding="UTF-8" %>
<%-- csrf 防伪造表单，checkoutToken 防同一次结算重复生成订单，二者用途不同。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<div class="page-heading">
    <div>
        <span class="eyebrow">CHECKOUT</span>
        <h1>确认订单</h1>
    </div>
    <a href="${ctx}/cart">返回购物车</a>
</div>
<c:choose>
    <c:when test="${empty items}">
        <div class="empty-state">
            <h2>没有待结算商品</h2>
            <a class="button" href="${ctx}/orders">查看已有订单</a>
        </div>
    </c:when>
    <c:otherwise>
        <div class="cart-layout">
            <section class="panel">
                <h2>收货信息</h2>
                <form action="${ctx}/checkout" method="post" class="stack-form">
                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                    <input type="hidden" name="checkoutToken" value="${sessionScope.checkoutToken}">
                    <div class="form-grid">
                        <label>收货人
                            <input name="recipient" required maxlength="50" value="<c:out value='${pageContext.request.method == "POST" ? param.recipient : sessionScope.user.name}'/>">
                        </label>
                        <label>联系电话
                            <input name="phone" required maxlength="30" value="<c:out value='${pageContext.request.method == "POST" ? param.phone : sessionScope.user.phone}'/>">
                        </label>
                    </div>
                    <label>收货地址<textarea name="address" required maxlength="200" rows="3">
                        <c:out value="${param.address}" />
                    </textarea>
                    </label>
                    <label>接收发货通知的邮箱
                        <input name="email" type="email" required maxlength="100" value="<c:out value='${pageContext.request.method == "POST" ? param.email : sessionScope.user.email}'/>">
                    </label>
                    <div class="notice">创建订单后进入模拟支付页面，不会产生真实扣款。</div>
                    <button class="button" type="submit">提交订单 →</button>
                </form>
            </section>
            <aside class="panel summary-panel">
                <h2>商品清单</h2>
                <c:forEach items="${items}" var="item">
                    <div class="summary-line">
                        <span>
                            <c:out value="${item.product.name}" /> × ${item.quantity}</span>
                        <strong>¥<fmt:formatNumber value="${item.subtotal}" pattern="0.00" />
                        </strong>
                    </div>
                </c:forEach>
                <div class="summary-total">
                    <span>合计</span>
                    <strong>¥<fmt:formatNumber value="${total}" pattern="0.00" />
                    </strong>
                </div>
            </aside>
        </div>
    </c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

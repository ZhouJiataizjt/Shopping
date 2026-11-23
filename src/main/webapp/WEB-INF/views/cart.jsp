<%@ page pageEncoding="UTF-8" %>
<%-- 页面总额仅供预览；真正下单时服务器重新校验价格与库存。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<div class="page-heading">
    <div>
        <span class="eyebrow">YOUR SELECTION</span>
        <h1>购物车</h1>
    </div>
    <a href="${ctx}/products" class="text-link">继续逛逛 →</a>
</div>
<c:choose>
    <c:when test="${empty items}">
        <div class="empty-state">
            <img src="${ctx}/assets/bag.svg" alt="">
            <h2>购物车还是空的</h2>
            <p>把喜欢的商品放进来，开启新一天。</p>
            <a class="button" href="${ctx}/products">去发现好物</a>
        </div>
    </c:when>
    <c:otherwise>
        <div class="cart-layout">
            <div class="panel">
                <c:forEach items="${items}" var="item">
                    <div class="cart-row">
                        <img class="cart-thumb image-${item.product.image}" src="${ctx}/assets/${item.product.image}.svg" alt="">
                        <div class="cart-description">
                            <a href="${ctx}/product?id=${item.product.id}">
                                <c:out value="${item.product.name}" />
                            </a>
                            <p class="muted">¥<fmt:formatNumber value="${item.product.price}" pattern="0.00" /> / 件</p>
                            <c:if test="${!item.product.active}">
                                <span class="badge danger">商品已下架</span>
                            </c:if>
                        </div>
                        <form action="${ctx}/cart" method="post" class="quantity-form">
                            <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                            <input type="hidden" name="productId" value="${item.product.id}">
                            <input type="hidden" name="action" value="update">
                            <label class="sr-only" for="quantity-${item.product.id}">商品数量</label>
                            <input id="quantity-${item.product.id}" name="quantity" type="number" min="1" max="99" value="${item.quantity}" required>
                            <button class="text-button" type="submit">更新</button>
                        </form>
                        <strong>¥<fmt:formatNumber value="${item.subtotal}" pattern="0.00" />
                        </strong>
                        <form action="${ctx}/cart" method="post">
                            <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                            <input type="hidden" name="productId" value="${item.product.id}">
                            <input type="hidden" name="action" value="remove">
                            <button class="text-button danger-text" type="submit">移除</button>
                        </form>
                    </div>
                </c:forEach>
            </div>
            <aside class="panel summary-panel">
                <h2>订单预览</h2>
                <div class="summary-line">
                    <span>商品种类</span>
                    <span>${items.size()} 种</span>
                </div>
                <div class="summary-line">
                    <span>运费</span>
                    <span>¥0.00</span>
                </div>
                <div class="summary-total">
                    <span>合计</span>
                    <strong>¥<fmt:formatNumber value="${total}" pattern="0.00" />
                    </strong>
                </div>
                <a class="button wide" href="${ctx}/checkout">去结算 →</a>
                <p class="fine-print">最终金额与库存将在提交订单时重新核实。</p>
            </aside>
        </div>
    </c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

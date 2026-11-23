<%@ page pageEncoding="UTF-8" %>
<%-- 商品详情由 product Bean 提供；加入购物车只提交商品编号和数量。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<div class="breadcrumb">
    <a href="${ctx}/products">全部商品</a>
    <span>/</span>
    <c:out value="${product.category}" />
</div>
<section class="product-detail">
    <div class="detail-image image-${product.image}">
        <img src="${ctx}/assets/${product.image}.svg" alt="<c:out value='${product.name}'/>">
    </div>
    <div class="detail-copy">
        <span class="eyebrow">
            <c:out value="${product.category}" />
        </span>
        <h1>
            <c:out value="${product.name}" />
        </h1>
        <p class="detail-description">
            <c:out value="${product.description}" />
        </p>
        <div class="price large">
            <small>¥</small>
            <fmt:formatNumber value="${product.price}" pattern="0.00" />
        </div>
        <p class="muted">当前库存 ${product.stock} 件 · 下单后可在订单中查看进度</p>
        <form action="${ctx}/cart" method="post" class="buy-form">
            <input type="hidden" name="csrf" value="${sessionScope.csrf}">
            <input type="hidden" name="action" value="add">
            <input type="hidden" name="productId" value="${product.id}">
            <label>购买数量
                <input type="number" name="quantity" min="1" max="99" value="1" required>
            </label>
            <button class="button" type="submit" ${product.stock == 0 ? 'disabled' : ''}>${product.stock == 0 ? '暂时售罄' : '加入购物车'}</button>
        </form>
        <p class="fine-print">本网站为课程演示项目，付款使用模拟支付。</p>
    </div>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

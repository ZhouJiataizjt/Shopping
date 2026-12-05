<%@ page pageEncoding="UTF-8" %>
<%-- GET 提交查询条件；products 由 Servlet 放入 request，c:out 转义显示文本。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section id="collection">
    <div class="section-heading">
        <div>
            <h2>全部商品</h2>
        </div>
        <span class="muted">
            <c:out value="${products.size()}" /> 件商品</span>
    </div>
    <form class="search-bar" action="${ctx}/products" method="get">
        <label class="search-field">
            <span>搜索商品</span>
            <input name="keyword" placeholder="输入商品名称"
            maxlength="80" value="<c:out value='${keyword}'/>">
        </label>
        <label>
            <span>商品分类</span>
            <select name="category">
                <option value="">全部分类</option>
                <option value="学习文具" ${category == '学习文具' ? 'selected' : ''}>学习文具</option>
                <option value="数码配件" ${category == '数码配件' ? 'selected' : ''}>数码配件</option>
                <option value="生活好物" ${category == '生活好物' ? 'selected' : ''}>生活好物</option>
            </select>
        </label>
        <button class="button" type="submit">搜索</button>
        <a class="text-link" href="${ctx}/products">重置</a>
    </form>
    <div class="product-grid">
        <c:forEach items="${products}" var="p">
            <article class="product-card">
                <a class="product-image image-${p.image}" href="${ctx}/product?id=${p.id}">
                    <img src="${ctx}/assets/photos/${p.image}.jpg" alt="<c:out value='${p.name}'/>" loading="lazy"> </a>
                <div class="product-info">
                    <a class="product-name" href="${ctx}/product?id=${p.id}">
                        <c:out value="${p.name}" /> </a>
                    <div class="product-bottom">
                        <span class="price">
                            <small>¥</small>
                            <fmt:formatNumber value="${p.price}" pattern="0.00" />
                        </span>
                    </div>
                    <span class="stock">${p.stock > 0 ? '库存 ' : '已售罄 '}${p.stock}</span>
                </div>
            </article>
        </c:forEach>
    </div>
    <c:if test="${empty products}">
        <div class="empty-state">
            <h3>没有找到相关商品</h3>
            <p>请调整搜索条件。</p>
            <a class="button secondary" href="${ctx}/products">查看全部商品</a>
        </div>
    </c:if>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

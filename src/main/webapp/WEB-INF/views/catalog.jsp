<%@ page pageEncoding="UTF-8" %>
<%-- 视图只显示 Servlet 传入的数据；所有写操作通过带 CSRF 的 POST 表单提交。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="hero">
    <div class="hero-copy">
        <span class="eyebrow light">FOR YOUR EVERYDAY</span>
        <h1>学习有灵感，<br>生活有好物。</h1>
        <p>从一支顺手的笔，到陪伴每晚的台灯。<br>为校园日常，选一点刚刚好的喜欢。</p>
        <a class="button mint" href="#collection">探索全部商品 <span>↗</span>
        </a>
    </div>
    <div class="hero-art" aria-hidden="true">
        <span class="hero-orbit">
        </span>
        <img class="hero-notebook" src="${ctx}/assets/notebook.svg" alt="">
        <img class="hero-headphones" src="${ctx}/assets/headphones.svg" alt="">
        <span class="hero-label">GOOD THINGS<br>START HERE.</span>
    </div>
</section>
<div class="benefit-strip">
    <span>
        <b>01</b> 精选校园日常</span>
        <span>
            <b>02</b> 订单全程可查</span>
            <span>
                <b>03</b> 发货邮件提醒</span>
            </div>
            <section id="collection">
                <div class="section-heading">
                    <div>
                        <span class="eyebrow">THE COLLECTION</span>
                        <h2>发现你的日常好物</h2>
                    </div>
                    <span class="muted">
                        <c:out value="${products.size()}" /> 件商品</span>
                        </div>
                        <form class="search-bar" action="${ctx}/products" method="get">
                            <label class="search-field">
                                <span>搜索商品</span>
                                <input name="keyword" placeholder="试试「笔记本」或「台灯」"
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
                            <button class="button" type="submit">查找好物</button>
                            <a class="text-link" href="${ctx}/products">重置</a>
                        </form>
                        <div class="product-grid">
                            <c:forEach items="${products}" var="p">
                                <article class="product-card">
                                    <a class="product-image image-${p.image}" href="${ctx}/product?id=${p.id}">
                                        <img src="${ctx}/assets/${p.image}.svg" alt="<c:out value='${p.name}'/>" loading="lazy">
                                        <span class="image-badge">
                                            <c:out value="${p.category}" />
                                        </span>
                                    </a>
                                    <div class="product-info">
                                        <a class="product-name" href="${ctx}/product?id=${p.id}">
                                            <c:out value="${p.name}" />
                                        </a>
                                        <p class="product-description">
                                            <c:out value="${p.description}" />
                                        </p>
                                        <div class="product-bottom">
                                            <span class="price">
                                                <small>¥</small>
                                                <fmt:formatNumber value="${p.price}" pattern="0.00" />
                                            </span>
                                            <a class="round-button" href="${ctx}/product?id=${p.id}" aria-label="查看商品详情">↗</a>
                                        </div>
                                        <span class="stock">${p.stock > 0 ? '现货供应' : '暂时售罄'} · 库存 ${p.stock}</span>
                                    </div>
                                </article>
                            </c:forEach>
                        </div>
                        <c:if test="${empty products}">
                            <div class="empty-state">
                                <h3>暂时没有找到这件好物</h3>
                                <p>换个关键词，或查看全部分类。</p>
                                <a class="button secondary" href="${ctx}/products">查看全部商品</a>
                            </div>
                        </c:if>
                    </section>
                    <%@ include file="/WEB-INF/views/common/footer.jspf" %>

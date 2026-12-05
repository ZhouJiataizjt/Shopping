<%@ page pageEncoding="UTF-8" %>
<%-- products 由 Servlet 查询后放入 request；下架用 POST，保留历史订单。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/admin-nav.jspf" %>
<div class="section-heading">
    <h2>商品管理</h2>
    <a class="button small" href="${ctx}/admin/product-form"> 新增商品</a>
</div>
<form class="filter-row" action="${ctx}/admin/products" method="get">
    <label>商品名称
        <input name="keyword" maxlength="80" value="<c:out value='${param.keyword}'/>" placeholder="输入名称查询">
    </label>
    <button class="button secondary small" type="submit">查询</button>
</form>
<div class="panel table-scroll">
    <table>
        <thead>
            <tr>
                <th>商品</th>
                <th>分类</th>
                <th>价格</th>
                <th>库存</th>
                <th>状态</th>
                <th>操作</th>
            </tr>
        </thead>
        <tbody>
            <c:forEach items="${products}" var="p">
                <tr>
                    <td>
                        <div class="table-product">
                            <img src="${ctx}/assets/photos/${p.image}.jpg" alt="">
                            <div>
                                <strong>
                                    <c:out value="${p.name}" />
                                </strong>
                                <small>#${p.id}</small>
                            </div>
                        </div>
                    </td>
                    <td>
                        <c:out value="${p.category}" />
                    </td>
                    <td>¥<fmt:formatNumber value="${p.price}" pattern="0.00" />
                    </td>
                    <td>${p.stock}</td>
                    <td>
                        <span class="badge ${p.active ? 'good' : ''}">${p.active ? '在售' : '已下架'}</span>
                    </td>
                    <td>
                        <div class="action-row">
                            <a href="${ctx}/admin/product-form?id=${p.id}">编辑</a>
                            <c:if test="${p.active}">
                                <form action="${ctx}/admin/products" method="post" data-confirm="确认下架商品？历史订单不会删除。">
                                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                                    <input type="hidden" name="id" value="${p.id}">
                                    <input type="hidden" name="action" value="remove">
                                    <button class="text-button danger-text" type="submit">下架</button>
                                </form>
                            </c:if>
                        </div>
                    </td>
                </tr>
            </c:forEach>
        </tbody>
    </table>
    <c:if test="${empty products}">
        <p class="muted">暂无匹配商品。</p>
    </c:if>
</div>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

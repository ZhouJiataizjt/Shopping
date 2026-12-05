<%@ page pageEncoding="UTF-8" %>
<%-- 个人记录由 Session 身份限定；筛选和翻页不接受其他用户编号。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<div class="page-heading"><h1>我的浏览记录</h1><a href="${ctx}/products">继续购物</a></div>
<form class="filter-row history-filter" action="${ctx}/browse-history" method="get">
    <label>商品名称<input name="product" maxlength="80" value="<c:out value='${param.product}'/>" /></label>
    <label>开始日期<input type="date" name="start" value="<c:out value='${param.start}'/>" /></label>
    <label>结束日期<input type="date" name="end" value="<c:out value='${param.end}'/>" /></label>
    <button class="button secondary small" type="submit">筛选</button>
</form>
<div class="panel table-scroll">
    <table>
        <thead><tr><th>商品</th><th>浏览时间</th></tr></thead>
        <tbody>
            <c:forEach items="${logs}" var="log">
                <tr><td>
                    <c:choose>
                        <c:when test="${log.product_active}"><a href="${ctx}/product?id=${log.product_id}"><c:out value="${log.product_name}" /></a></c:when>
                        <c:otherwise><c:out value="${log.product_name}" />（已下架）</c:otherwise>
                    </c:choose>
                </td><td><c:out value="${log.viewed_at}" /></td></tr>
            </c:forEach>
        </tbody>
    </table>
    <c:if test="${empty logs}"><p class="muted">暂无浏览记录</p></c:if>
</div>
<nav class="action-row history-pagination" aria-label="浏览记录分页">
    <c:if test="${page > 1}">
        <c:url var="previous" value="/browse-history"><c:param name="page" value="${page-1}"/><c:param name="product" value="${param.product}"/><c:param name="start" value="${param.start}"/><c:param name="end" value="${param.end}"/></c:url>
        <a href="<c:out value='${previous}'/>">上一页</a>
    </c:if>
    <span>第 ${page} 页</span>
    <c:if test="${logsNext}">
        <c:url var="next" value="/browse-history"><c:param name="page" value="${page+1}"/><c:param name="product" value="${param.product}"/><c:param name="start" value="${param.start}"/><c:param name="end" value="${param.end}"/></c:url>
        <a href="<c:out value='${next}'/>">下一页</a>
    </c:if>
</nav>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

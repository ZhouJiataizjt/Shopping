<%@ page pageEncoding="UTF-8" %>
<%-- CustomerActivityServlet 提供 customer、summary、logs 和 purchases；全局浏览页不设置 customer。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/admin-nav.jspf" %>
<div class="section-heading">
    <h2>${empty customer ? '顾客浏览记录' : '顾客行为记录'}</h2>
    <a href="${ctx}/admin/customers">返回顾客管理</a>
</div>
<c:if test="${not empty customer}">
    <div class="panel">
        <h3><c:out value="${customer.name}" />（<c:out value="${customer.username}" />）</h3>
        <p>账号状态：${customer.active ? '正常' : '已停用'}</p>
        <p>已付款订单：${summary.paid_orders} 笔；累计消费：¥<fmt:formatNumber value="${summary.spending}" pattern="0.00" /></p>
        <p class="muted">仅统计待发货、待收货和已完成订单，未付款和已取消订单不计入消费。</p>
    </div>
</c:if>
<h3>浏览记录</h3>

<%-- 个人页提交隐藏 id 固定顾客；重新筛选不带页码，从第一页展示结果。 --%>
<form class="filter-row" method="get" action="${ctx}${path}">
    <c:if test="${not empty customer}"><input type="hidden" name="id" value="${customer.id}"></c:if>
    <c:if test="${empty customer}">
        <label>顾客姓名 / 用户名<input name="keyword" maxlength="80" value="<c:out value='${param.keyword}'/>" /></label>
    </c:if>
    <label>商品名称<input name="product" maxlength="80" value="<c:out value='${param.product}'/>" /></label>
    <label>开始日期<input type="date" name="start" value="<c:out value='${param.start}'/>" /></label>
    <label>结束日期<input type="date" name="end" value="<c:out value='${param.end}'/>" /></label>
    <button class="button secondary small" type="submit">筛选浏览记录</button>
</form>
<div class="panel table-scroll">
    <table>
        <caption class="sr-only">顾客浏览记录，每页最多20条</caption>
        <thead><tr><th scope="col">顾客</th><th scope="col">商品</th><th scope="col">浏览时间</th></tr></thead>
        <tbody><c:forEach items="${logs}" var="log">
            <tr><td><c:out value="${log.name}" />（<c:out value="${log.username}" />）</td>
                <td><c:out value="${log.product_name}" /></td><td><c:out value="${log.viewed_at}" /></td></tr>
        </c:forEach></tbody>
    </table>
    <c:if test="${empty logs}"><p class="muted">暂无符合条件的浏览记录。</p></c:if>
</div>
<%-- 翻页保留筛选条件及购买列表页码；c:url 编码参数，c:out 转义链接属性。 --%>
<nav class="action-row" aria-label="浏览记录分页">
    <c:if test="${page > 1}">
        <c:url var="previous" value="${path}"><c:param name="id" value="${customer.id}"/><c:param name="page" value="${page-1}"/><c:param name="orderPage" value="${orderPage}"/><c:param name="keyword" value="${param.keyword}"/><c:param name="product" value="${param.product}"/><c:param name="start" value="${param.start}"/><c:param name="end" value="${param.end}"/></c:url>
        <a href="<c:out value='${previous}'/>">上一页</a>
    </c:if>
    <span>第 ${page} 页，每页20条</span>
    <c:if test="${logsNext}">
        <c:url var="next" value="${path}"><c:param name="id" value="${customer.id}"/><c:param name="page" value="${page+1}"/><c:param name="orderPage" value="${orderPage}"/><c:param name="keyword" value="${param.keyword}"/><c:param name="product" value="${param.product}"/><c:param name="start" value="${param.start}"/><c:param name="end" value="${param.end}"/></c:url>
        <a href="<c:out value='${next}'/>">下一页</a>
    </c:if>
</nav>
<c:if test="${not empty customer}">
    <%-- 订单历史包含待付款和已取消记录；上方消费汇总由 DAO 单独按已付款状态统计。 --%>
    <h3>购买记录</h3>
    <div class="panel table-scroll">
        <table>
            <caption class="sr-only">顾客订单历史，每页最多20条</caption>
            <thead><tr><th scope="col">订单号</th><th scope="col">金额</th><th scope="col">状态</th><th scope="col">下单时间</th><th scope="col">付款时间</th></tr></thead>
            <tbody><c:forEach items="${purchases}" var="o">
                <tr><td><a href="${ctx}/order?id=${o.id}"><c:out value="${o.order_no}" /></a></td>
                    <td>¥<fmt:formatNumber value="${o.total}" pattern="0.00" /></td>
                    <td><c:choose>
                        <c:when test="${o.status == 'PENDING'}">待付款</c:when><c:when test="${o.status == 'PAID'}">待发货</c:when>
                        <c:when test="${o.status == 'SHIPPED'}">待收货</c:when><c:when test="${o.status == 'COMPLETED'}">已完成</c:when>
                        <c:when test="${o.status == 'CANCELLED'}">已取消</c:when>
                    </c:choose></td>
                    <td><c:out value="${o.created_at}" /></td><td><c:out value="${o.paid_at}" default="未付款" /></td></tr>
            </c:forEach></tbody>
        </table>
        <c:if test="${empty purchases}"><p class="muted">该顾客暂无订单。</p></c:if>
    </div>
    <nav class="action-row" aria-label="购买记录分页">
        <c:if test="${orderPage > 1}">
            <c:url var="orderPrevious" value="${path}"><c:param name="id" value="${customer.id}"/><c:param name="orderPage" value="${orderPage-1}"/><c:param name="page" value="${page}"/><c:param name="product" value="${param.product}"/><c:param name="start" value="${param.start}"/><c:param name="end" value="${param.end}"/></c:url>
            <a href="<c:out value='${orderPrevious}'/>">上一页</a>
        </c:if>
        <span>第 ${orderPage} 页，每页20条</span>
        <c:if test="${purchasesNext}">
            <c:url var="orderNext" value="${path}"><c:param name="id" value="${customer.id}"/><c:param name="orderPage" value="${orderPage+1}"/><c:param name="page" value="${page}"/><c:param name="product" value="${param.product}"/><c:param name="start" value="${param.start}"/><c:param name="end" value="${param.end}"/></c:url>
            <a href="<c:out value='${orderNext}'/>">下一页</a>
        </c:if>
    </nav>
</c:if>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

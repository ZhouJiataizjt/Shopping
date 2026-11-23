<%@ page pageEncoding="UTF-8" %>
<%-- summary 和 sales 是 DAO 的统计结果，JSP 只循环展示。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/admin-nav.jspf" %>
<div class="section-heading">
    <div>
        <h2>店铺概览</h2>
        <p class="muted">关注商品、顾客与每一笔订单。</p>
    </div>
</div>
<div class="metrics">
    <article class="metric">
        <span>累计销售额</span>
        <strong>¥<fmt:formatNumber value="${summary.revenue}" pattern="0.00" />
        </strong>
        <small>已支付、已发货、已完成订单</small>
    </article>
    <article class="metric">
        <span>待发货订单</span>
        <strong>${summary.waiting}</strong>
        <a href="${ctx}/admin/orders?status=PAID">去处理 →</a>
    </article>
    <article class="metric">
        <span>在售商品</span>
        <strong>${summary.products}</strong>
        <a href="${ctx}/admin/products">管理商品 →</a>
    </article>
    <article class="metric">
        <span>有效顾客</span>
        <strong>${summary.customers}</strong>
        <a href="${ctx}/admin/customers">管理顾客 →</a>
    </article>
</div>
<section class="panel">
    <div class="section-heading">
        <div>
            <h2>销售日报</h2>
            <p class="muted">按付款日期统计最近 30 个有成交的日期；不包含未付款和已取消订单。</p>
        </div>
        <span class="badge">模拟交易数据</span>
    </div>
    <div class="table-scroll">
        <table>
            <thead>
                <tr>
                    <th>付款日期</th>
                    <th>订单数</th>
                    <th>销售额</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach items="${sales}" var="row">
                    <tr>
                        <td>${row.day}</td>
                        <td>${row.orders}</td>
                        <td>¥<fmt:formatNumber value="${row.revenue}" pattern="0.00" />
                        </td>
                    </tr>
                </c:forEach>
            </tbody>
        </table>
    </div>
    <c:if test="${empty sales}">
        <div class="empty-state compact">
            <h3>暂无成交记录</h3>
            <p>顾客完成模拟支付后，这里会自动显示统计。</p>
        </div>
    </c:if>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

<%@ page pageEncoding="UTF-8" %>
<%-- 视图只显示 Servlet 传入的数据；所有写操作通过带 CSRF 的 POST 表单提交。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="empty-state">
    <span class="eyebrow">PLEASE CHECK</span>
    <h1>这一步暂时未能完成</h1>
    <p>请检查页面上方的提示，再重新操作。</p>
    <div class="action-row center">
        <button class="button secondary" type="button" data-back>返回上一页</button>
        <a class="button" href="${ctx}/products">回到商城</a>
    </div>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

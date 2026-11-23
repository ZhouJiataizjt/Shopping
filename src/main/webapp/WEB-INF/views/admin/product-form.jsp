<%@ page pageEncoding="UTF-8" %>
<%-- 新增和修改共用表单；隐藏 id 决定 INSERT 或 UPDATE。 --%>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/admin-nav.jspf" %>
<c:set var="editing" value="${not empty param.id || product.id > 0}" />
<c:set var="posted" value="${pageContext.request.method == 'POST'}" />
<c:set var="selectedCategory" value="${posted ? param.category : product.category}" />
<c:set var="selectedImage" value="${posted ? param.image : product.image}" />
<section class="panel form-panel">
    <h2>${editing ? '编辑商品' : '新增商品'}</h2>
    <form action="${ctx}/admin/product-form" method="post" class="stack-form">
        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
        <input type="hidden" name="id" value="<c:out value='${editing ? param.id : ""}'/>">
        <label>商品名称
            <input name="name" required maxlength="80" value="<c:out value='${posted ? param.name : product.name}'/>">
        </label>
        <div class="form-grid">
            <label>分类
                <select name="category" required>
                    <option value="学习文具" ${selectedCategory == '学习文具' ? 'selected' : ''}>学习文具</option>
                    <option value="数码配件" ${selectedCategory == '数码配件' ? 'selected' : ''}>数码配件</option>
                    <option value="生活好物" ${selectedCategory == '生活好物' ? 'selected' : ''}>生活好物</option>
                </select>
            </label>
            <label>商品插图
                <select name="image">
                    <option value="notebook" ${selectedImage == 'notebook' ? 'selected' : ''}>笔记本</option>
                    <option value="pen" ${selectedImage == 'pen' ? 'selected' : ''}>笔</option>
                    <option value="headphones" ${selectedImage == 'headphones' ? 'selected' : ''}>耳机</option>
                    <option value="keyboard" ${selectedImage == 'keyboard' ? 'selected' : ''}>键盘</option>
                    <option value="bottle" ${selectedImage == 'bottle' ? 'selected' : ''}>水杯</option>
                    <option value="bag" ${selectedImage == 'bag' ? 'selected' : ''}>帆布袋</option>
                    <option value="lamp" ${selectedImage == 'lamp' ? 'selected' : ''}>台灯</option>
                    <option value="book" ${selectedImage == 'book' ? 'selected' : ''}>图书</option>
                </select>
            </label>
        </div>
        <div class="form-grid">
            <label>价格 / 元
                <input name="price" type="number" step="0.01" min="0.01" max="999999.99" required value="<c:out value='${posted ? param.price : product.price}'/>">
            </label>
            <label>可售库存
                <input name="stock" type="number" min="0" max="100000" required value="<c:out value='${posted ? param.stock : product.stock}'/>">
            </label>
        </div>
        <label>商品描述
            <textarea name="description" required maxlength="1000" rows="4"><c:out value="${posted ? param.description : product.description}" /></textarea>
        </label>
        <label class="checkbox-label">
            <input type="checkbox" name="active" value="true" ${(posted ? param.active == 'true' : product.active) ? 'checked' : ''}>上架销售</label>
        <div class="action-row">
            <button class="button" type="submit">保存商品</button>
            <a class="button secondary" href="${ctx}/admin/products">返回列表</a>
        </div>
    </form>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

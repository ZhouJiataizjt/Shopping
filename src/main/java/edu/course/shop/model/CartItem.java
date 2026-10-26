// AI 辅助初始实现（Codex）；请结合 docs/代码阅读与记忆路线.md 理解和复核。
package edu.course.shop.model;

/** CartItem 数据对象：只保存数据，不执行 SQL，也不处理页面跳转。 */
public class CartItem {
    private Product product;
    private int quantity;

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public java.math.BigDecimal getSubtotal() {
        return product.getPrice().multiply(java.math.BigDecimal.valueOf(quantity));
    }
}

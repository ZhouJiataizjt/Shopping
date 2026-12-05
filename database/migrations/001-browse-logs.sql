-- 已有数据库执行本文件；只新增表，不重建或删除原有业务数据。
-- 只保存顾客与商品的关联和访问时间；停用顾客或下架商品不会删除日志。
CREATE TABLE IF NOT EXISTS browse_logs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    viewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (product_id) REFERENCES products(id),
    -- 支持按顾客或商品编号查询时间序列；实际页面的商品名称筛选仍通过关联查询完成。
    INDEX idx_browse_user_time (user_id, viewed_at, id),
    INDEX idx_browse_product_time (product_id, viewed_at, id),
    -- 支持全局按浏览时间倒序读取；id 用于同一时间内的稳定排序。
    INDEX idx_browse_time (viewed_at, id)
) CHARACTER SET utf8mb4;

package edu.course.shop.util;

import java.net.URI;

/** 邮件只打开订单页面；确认收货仍需登录后提交带 CSRF 令牌的表单。 */
public final class OrderLinks {
    private OrderLinks() { }

    /** 只允许有效订单编号，避免把外部地址用作登录后的跳转目标。 */
    public static String detailPath(String id) {
        if (id == null || !id.matches("[1-9][0-9]{0,18}")) return null;
        try {
            return "/order?id=" + Long.parseLong(id);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String publicUrl(long id) {
        String path = detailPath(Long.toString(id));
        if (path == null) throw new IllegalArgumentException("订单编号无效");
        // 使用受信任的部署配置，不使用请求中的 Host 或转发头生成邮件地址。
        String base = System.getProperty("shop.publicBaseUrl", "http://8.148.216.205");
        URI uri = URI.create(base);
        if (!("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                || uri.getHost() == null || uri.getRawUserInfo() != null
                || uri.getRawQuery() != null || uri.getRawFragment() != null) {
            throw new IllegalArgumentException("网站公开地址配置无效");
        }
        return base.replaceAll("/+$", "") + path;
    }
}

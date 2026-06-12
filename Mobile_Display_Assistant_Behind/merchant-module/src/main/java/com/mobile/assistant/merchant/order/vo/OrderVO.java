package com.mobile.assistant.merchant.order.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderVO {

    /**
     * 订单ID
     */
    private Long id;

    /**
     * 订单编号
     */
    private String orderNo;

    /**
     * 订单状态
     */
    private String status;

    /**
     * 状态文本
     */
    private String statusText;

    /**
     * 商品名称
     */
    private String goodsName;

    /**
     * 商品配置
     */
    private String config;

    /**
     * 商品单价
     */
    private String price;

    /**
     * 订单总价
     */
    private String total;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 获取状态文本
     */
    public static String getStatusText(Integer status) {
        if (status == null) return "未知";
        return switch (status) {
            case 1 -> "待付款";
            case 2 -> "买家已付款";
            case 3 -> "已发货";
            case 4 -> "已完成";
            case 5 -> "已取消";
            default -> "未知";
        };
    }
}

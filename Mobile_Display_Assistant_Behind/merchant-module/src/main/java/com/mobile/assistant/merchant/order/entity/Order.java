package com.mobile.assistant.merchant.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单实体类
 */
@Data
@TableName("orders")
public class Order {

    /**
     * 订单ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 订单编号
     */
    private String orderNo;

    /**
     * 买家ID
     */
    private Long buyerId;

    /**
     * 商家ID
     */
    private Long sellerId;

    /**
     * 商品ID
     */
    private Long merchantPhoneId;

    /**
     * 商品名称
     */
    private String goodsName;

    /**
     * 商品配置
     */
    private String goodsConfig;

    /**
     * 商品单价
     */
    private BigDecimal price;

    /**
     * 订单总金额
     */
    private BigDecimal totalAmount;

    /**
     * 订单状态：1=待付款(UNPAID) 2=待发货(UNSHIPPED) 3=已发货 4=已完成(COMPLETED) 5=已取消
     */
    private Integer status;

    /**
     * 快递公司
     */
    private String expressCompany;

    /**
     * 快递单号
     */
    private String expressNo;

    /**
     * 发货时间
     */
    private LocalDateTime shippedAt;

    /**
     * 完成时间
     */
    private LocalDateTime completedAt;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

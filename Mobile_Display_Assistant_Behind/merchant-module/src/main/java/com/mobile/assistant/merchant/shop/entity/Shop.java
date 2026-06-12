package com.mobile.assistant.merchant.shop.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 店铺实体类
 */
@Data
@TableName("shops")
public class Shop {

    /**
     * 店铺ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 商家用户ID
     */
    private Long userId;

    /**
     * 店铺名称
     */
    private String shopName;

    /**
     * 店铺Logo URL
     */
    private String logo;

    /**
     * 联系人姓名
     */
    private String contactName;

    /**
     * 联系电话
     */
    private String phone;

    /**
     * 营业执照图片URL
     */
    private String licenseImage;

    /**
     * 店铺简介
     */
    private String description;

    /**
     * 营业开始时间
     */
    private String openTime;

    /**
     * 营业结束时间
     */
    private String closeTime;

    /**
     * 店铺地址
     */
    private String address;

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

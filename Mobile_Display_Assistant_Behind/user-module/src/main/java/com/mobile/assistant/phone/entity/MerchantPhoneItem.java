package com.mobile.assistant.phone.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 通用商家货源(Offer) — 用户模块引用
 */
@Data
@TableName("merchant_offer")
public class MerchantPhoneItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long spuId;

    private Long sellerId;

    private String skuSpecs;

    private BigDecimal price;

    private BigDecimal originalPrice;

    private Integer stock;

    private Integer conditionLevel;

    private String conditionDesc;

    private String dynamicAttributes;

    private String images;

    private String tags;

    private String contactPhone;

    private String contactWechat;

    private String description;

    private Integer views;

    private Integer collections;

    private LocalDateTime publishTime;

    private Integer status;

    private String rejectReason;

    private Long reviewedBy;

    private LocalDateTime reviewedAt;

    private Integer submitCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer isDeleted;
}

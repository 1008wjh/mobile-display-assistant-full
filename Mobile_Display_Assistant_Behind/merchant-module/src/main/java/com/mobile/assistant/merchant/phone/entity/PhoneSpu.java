package com.mobile.assistant.merchant.phone.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 通用标准品(SPU) — 品牌+型号的标准化定义，支持全品类
 */
@Data
@TableName("product_spu")
public class PhoneSpu {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联 category.id */
    private Long categoryId;

    /** 品牌，如 Apple、华为、Canon */
    private String brand;

    /** 型号，如 iPhone 15 Pro Max、EOS R6 Mark II */
    private String model;

    /** 官方指导价（划线价） */
    private BigDecimal officialPrice;

    /** 官方/标准展示图(JSON数组) */
    private String officialImages;

    /** 品类特有基础参数(JSON)，如电脑的CPU/显卡/屏幕尺寸 */
    private String dynamicAttributes;

    /** 状态：1=启用 0=停用 */
    private Integer status;

    /** 来源：platform=平台维护 merchant=商家提交 */
    private String source;

    /** 认证状态：0=待认证 1=已认证 2=驳回 */
    private Integer verificationStatus;

    /** 商家提交人ID(source='merchant'时记录) */
    private Long createdBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

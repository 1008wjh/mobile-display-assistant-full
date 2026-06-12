package com.mobile.assistant.merchant.phone.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 通用商家货源(Offer) — 每个商家的实售记录，支持全品类
 */
@Data
@TableName("merchant_offer")
public class MerchantPhoneItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联 product_spu.id */
    private Long spuId;

    /** 商家用户ID */
    private Long sellerId;

    /** SKU规格维度(JSON)，如 {"color":"黑色","ram":"8GB","rom":"256GB"} */
    private String skuSpecs;

    /** 商家实际售价 */
    private BigDecimal price;

    /** 新机/原价参考 */
    private BigDecimal originalPrice;

    /** 库存数量 */
    private Integer stock;

    /** 成色等级：1=全新 2=充新 3=靓 4=小花 5=大花 */
    private Integer conditionLevel;

    /** 成色补充描述 */
    private String conditionDesc;

    /** 品类特有商品属性(JSON) */
    private String dynamicAttributes;

    /** 商品描述 */
    private String description;

    /** 实拍图片URL数组(JSON) */
    private String images;

    /** 标签(JSON) */
    private String tags;

    /** 联系电话 */
    private String contactPhone;

    /** 微信号 */
    private String contactWechat;

    /** 浏览次数 */
    private Integer views;

    /** 收藏次数 */
    private Integer collections;

    /** 发布时间 */
    private LocalDateTime publishTime;

    /** 状态：1=上架 2=下架 3=已售 4=待审核 5=驳回 6=管理员下架 */
    private Integer status;

    /** 驳回原因 */
    private String rejectReason;

    /** 审核管理员ID */
    private Long reviewedBy;

    /** 审核时间 */
    private LocalDateTime reviewedAt;

    /** 提交审核次数 */
    private Integer submitCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer isDeleted;
}

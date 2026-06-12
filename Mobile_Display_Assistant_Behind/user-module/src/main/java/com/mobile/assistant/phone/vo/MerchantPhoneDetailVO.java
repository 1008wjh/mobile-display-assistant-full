package com.mobile.assistant.phone.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 商家商品详情VO（通用，支持全品类）
 */
@Data
@Builder
public class MerchantPhoneDetailVO {
    private Long id;
    private Long spuId;
    private String phoneName;
    private Long merchantId;
    private String merchantName;
    private String merchantAvatar;
    private Double price;
    private Double originalPrice;
    private String condition;
    private Integer conditionLevel;
    private String conditionDesc;
    private List<String> images;
    private String skuSpecs;
    private String dynamicAttributes;
    private Integer stock;
    private String description;
    private Boolean favorited;
    private Integer views;
    private Integer collections;
    private Integer favoriteCount;
    /** 所属类目ID */
    private Long categoryId;
    /** 所属类目名称 */
    private String categoryName;
}

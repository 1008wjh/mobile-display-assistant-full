package com.mobile.assistant.phone.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * SPU 详情 VO（含商家报价列表）
 */
@Data
public class SpuDetailVO {

    private Long id;
    private String brand;
    private String model;
    private String name;
    private String imageUrl;
    private Long categoryId;
    private String categoryName;
    private List<OfferVO> offers;
    private List<MerchantOfferGroupVO> merchantGroups;

    @Data
    public static class MerchantOfferGroupVO {
        private Long sellerId;
        private String merchantName;
        private String merchantAvatar;
        private BigDecimal startingPrice;
        private Integer offerCount;
        private String coverImage;
        private List<OfferVO> offers;
    }

    @Data
    public static class OfferVO {
        private Long id;
        private Long sellerId;
        private BigDecimal price;
        private String skuSpecs;
        private String dynamicAttributes;
        private String images;
        private String publishTime;
        private Integer views;
        private Integer conditionLevel;
        private String conditionText;
        private String merchantName;
        private String merchantAvatar;
    }
}

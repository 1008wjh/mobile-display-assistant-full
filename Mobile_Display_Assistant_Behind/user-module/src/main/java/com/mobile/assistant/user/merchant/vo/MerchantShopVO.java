package com.mobile.assistant.user.merchant.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class MerchantShopVO {
    private Long merchantId;
    private String shopName;
    private String merchantName;
    private String merchantAvatar;
    private String logo;
    private String contactName;
    private String phone;
    private String businessHours;
    private String address;
    private String bio;
    private Long goodsCount;
    private Integer page;
    private Integer pageSize;
    private Long total;
    private Boolean hasMore;
    private List<GoodsItem> goods;

    @Data
    @Builder
    public static class GoodsItem {
        private Long id;
        private Long spuId;
        private String name;
        private BigDecimal price;
        private String image;
        private Integer stock;
        private Integer views;
        private Integer collections;
        private Integer conditionLevel;
        private Integer offerCount;
        private Long categoryId;
        private String categoryName;
    }
}

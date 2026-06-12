package com.mobile.assistant.phone.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 商品详情VO（通用，支持全品类）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhoneDetailVO {

    private Long id;

    private String name;

    private String brand;

    private BigDecimal price;

    private List<String> images;

    private Map<String, String> specs;

    private List<String> tags;

    private String summary;

    private List<String> pros;

    private List<String> cons;

    private List<MerchantInfo> merchants;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MerchantInfo {
        private Long merchantId;
        private String merchantName;
        private String avatar;
        private BigDecimal price;
        private String condition;
        private String images;
        private String skuSpecs;
        private String dynamicAttributes;
        private Integer stock;
        private String description;
    }
}

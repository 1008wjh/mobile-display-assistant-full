package com.mobile.assistant.phone.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 首页类目分区 VO
 */
@Data
public class HomeZoneVO {

    private Long categoryId;
    private String categoryName;
    private String categoryIcon;
    private List<SpuCardVO> items;

    @Data
    public static class SpuCardVO {
        private Long id;
        private String brand;
        private String model;
        private String name;
        private String imageUrl;
        private BigDecimal startingPrice;
    }
}

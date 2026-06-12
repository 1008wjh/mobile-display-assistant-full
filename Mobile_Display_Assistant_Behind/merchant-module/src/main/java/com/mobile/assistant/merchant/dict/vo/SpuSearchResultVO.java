package com.mobile.assistant.merchant.dict.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * SPU 搜索结果 VO
 */
@Data
public class SpuSearchResultVO {

    private Long id;
    private String brand;
    private String model;
    private String name;
    private Long categoryId;
    private String categoryName;
    private BigDecimal officialPrice;
    private String officialImages;
    private String source;
    private Integer verificationStatus;
}

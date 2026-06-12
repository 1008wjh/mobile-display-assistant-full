package com.mobile.assistant.phone.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 手机简要信息VO（列表展示用）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhoneSimpleVO {

    private Long id;

    private Long spuId;

    private String name;

    private String brand;

    private BigDecimal price;

    private String image;

    private List<String> tags;

    private Integer views;

    private Integer collections;

    private Integer stock;

    private String merchantName;

    private Integer offerCount;

    private Integer sellerCount;

    private Long categoryId;

    private String categoryName;
}

package com.mobile.assistant.merchant.dashboard.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 热销机型排行VO（通用，支持全品类）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HotRankingVO {

    /**
     * 商品ID
     */
    private Long id;

    /**
     * 机型名称
     */
    private String modelName;

    /**
     * 品牌
     */
    private String brand;

    /**
     * SKU规格（JSON）
     */
    private String skuSpecs;

    /**
     * 销量
     */
    private Integer sales;

    /**
     * 售价
     */
    private java.math.BigDecimal price;

    /**
     * 成色等级
     */
    private Integer conditionLevel;
}

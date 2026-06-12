package com.mobile.assistant.merchant.phone.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 手机简单信息VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhoneSimpleVO {

    /**
     * 手机ID
     */
    private Long id;

    /**
     * 手机名称
     */
    private String name;

    /**
     * 品牌
     */
    private String brand;

    /**
     * 建议零售价
     */
    private BigDecimal msrp;

    /**
     * 主图
     */
    private String image;
}

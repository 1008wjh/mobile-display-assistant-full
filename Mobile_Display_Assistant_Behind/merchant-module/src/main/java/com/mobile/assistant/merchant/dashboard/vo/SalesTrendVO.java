package com.mobile.assistant.merchant.dashboard.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 销量趋势数据VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SalesTrendVO {

    /**
     * 时间标签
     */
    private String label;

    /**
     * 销量数值
     */
    private Integer value;
}

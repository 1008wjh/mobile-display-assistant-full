package com.mobile.assistant.merchant.phone.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 聚合详情VO — 联合 Offer + SPU 两层数据
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhoneItemDetailVO {

    // ========== Offer 层（商家货源） ==========

    private Long itemId;
    private Long sellerId;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer stock;
    private Integer conditionLevel;
    private String conditionText;
    private String conditionDesc;
    private String dynamicAttributes;
    private String skuSpecs;
    private String description;
    private String images;
    private String tags;
    private Integer views;
    private Integer collections;
    private Integer status;
    private String statusText;
    private String rejectReason;
    private Integer submitCount;
    private LocalDateTime createdAt;

    // ========== SPU 层（标准品） ==========

    private Long spuId;
    private String brand;
    private String model;
    private Long categoryId;
    private String categoryName;

    public static String getStatusText(Integer status) {
        if (status == null) return "未知";
        return switch (status) {
            case 1 -> "出售中";
            case 2 -> "已下架";
            case 3 -> "已售出";
            case 4 -> "待审核";
            case 5 -> "已驳回";
            case 6 -> "管理员下架";
            default -> "未知";
        };
    }

    public static String getConditionText(Integer level) {
        if (level == null) return "";
        return switch (level) {
            case 1 -> "全新";
            case 2 -> "充新";
            case 3 -> "靓";
            case 4 -> "小花";
            case 5 -> "大花";
            default -> "";
        };
    }
}

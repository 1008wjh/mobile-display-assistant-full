package com.mobile.assistant.merchant.application.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 商家入驻申请状态VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationStatusVO {

    /**
     * 申请ID
     */
    private Long id;

    /**
     * 店铺名称
     */
    private String shopName;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 店铺简介
     */
    private String description;

    /**
     * 审核状态: 1=待审核, 2=已通过, 3=已拒绝
     */
    private Integer status;

    /**
     * 状态文本
     */
    private String statusText;

    /**
     * 拒绝原因
     */
    private String rejectReason;

    /**
     * 申请时间
     */
    private LocalDateTime createdAt;

    /**
     * 根据状态码获取状态文本
     */
    public static String getStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 1 -> "待审核";
            case 2 -> "已通过";
            case 3 -> "已拒绝";
            default -> "未知";
        };
    }
}

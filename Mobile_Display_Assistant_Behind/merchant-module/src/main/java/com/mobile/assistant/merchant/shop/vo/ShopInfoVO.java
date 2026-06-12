package com.mobile.assistant.merchant.shop.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 店铺信息VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShopInfoVO {

    /**
     * 店铺Logo URL
     */
    private String logo;

    /**
     * 店铺名称
     */
    private String shopName;

    /**
     * 联系人姓名
     */
    private String contactName;

    /**
     * 联系电话
     */
    private String phone;

    /**
     * 营业执照图片URL
     */
    private String licenseImage;

    /**
     * 店铺简介
     */
    private String description;

    /**
     * 营业开始时间
     */
    private String openTime;

    /**
     * 营业结束时间
     */
    private String closeTime;

    /**
     * 店铺地址
     */
    private String address;

    /**
     * 是否有待审核的修改
     */
    private Boolean hasPendingUpdate;

    /**
     * 最近一次审核状态：1=待审核 2=已通过 3=已拒绝
     */
    private Integer latestAuditStatus;

    /**
     * 最近一次拒绝原因
     */
    private String latestRejectReason;
}

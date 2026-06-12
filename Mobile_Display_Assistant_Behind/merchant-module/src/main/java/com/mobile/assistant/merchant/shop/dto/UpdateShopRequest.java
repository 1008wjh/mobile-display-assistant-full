package com.mobile.assistant.merchant.shop.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 更新店铺信息请求DTO
 */
@Data
public class UpdateShopRequest {

    /**
     * 店铺Logo URL
     */
    private String logo;

    /**
     * 店铺名称
     */
    @NotBlank(message = "店铺名称不能为空")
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
}

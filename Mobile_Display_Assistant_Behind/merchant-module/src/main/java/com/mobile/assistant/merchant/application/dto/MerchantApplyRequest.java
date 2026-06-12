package com.mobile.assistant.merchant.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 商家入驻申请请求DTO
 */
@Data
public class MerchantApplyRequest {

    /**
     * 店铺名称
     */
    @NotBlank(message = "店铺名称不能为空")
    @Size(min = 2, max = 50, message = "店铺名称长度需要在2-50个字符之间")
    private String shopName;

    /**
     * 联系电话
     */
    @NotBlank(message = "联系电话不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String contactPhone;

    /**
     * 营业执照图片URL
     */
    private String licenseImage;

    /**
     * 店铺简介
     */
    @Size(max = 500, message = "店铺简介不能超过500个字符")
    private String description;
}

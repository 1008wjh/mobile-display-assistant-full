package com.mobile.assistant.merchant.user.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 商家设置更新DTO
 */
@Data
public class MerchantSettingsDTO {

    /** 默认联系电话 */
    @Size(max = 20, message = "联系电话不能超过20个字符")
    private String defaultContactPhone;

    /** 实拍图自动加水印 */
    private Boolean isWatermarkOn;

    /** 新消息通知 */
    private Boolean isNotificationOn;
}

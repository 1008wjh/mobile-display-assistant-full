package com.mobile.assistant.user.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 手机操作请求DTO（收藏/历史）
 */
@Data
public class PhoneActionRequest {

    @NotNull(message = "手机ID不能为空")
    private Long phoneId;
}

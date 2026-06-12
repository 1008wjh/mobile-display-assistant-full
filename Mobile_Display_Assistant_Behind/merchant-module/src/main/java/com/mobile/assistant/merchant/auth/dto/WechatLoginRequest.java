package com.mobile.assistant.merchant.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class WechatLoginRequest {

    @NotBlank(message = "code不能为空")
    private String code;

    private String nickname;

    private String avatar;

    private String phoneCode;
}

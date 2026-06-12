package com.mobile.assistant.user.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class PhoneLoginRequest {

    @NotBlank(message = "phone is required")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "invalid phone")
    private String phone;

    @NotBlank(message = "code is required")
    @Pattern(regexp = "^\\d{6}$", message = "invalid sms code")
    private String code;
}

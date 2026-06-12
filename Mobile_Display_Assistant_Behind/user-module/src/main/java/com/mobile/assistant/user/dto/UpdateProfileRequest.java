package com.mobile.assistant.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 更新用户信息请求DTO
 */
@Data
public class UpdateProfileRequest {

    @NotBlank(message = "昵称不能为空")
    private String nickname;

    private String avatar;

    private String phone;

    private String bio;
}

package com.mobile.assistant.admin.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PunishRequest {
    @NotBlank(message = "处罚原因不能为空")
    @Size(max = 500, message = "处罚原因最多500字")
    private String reason;
}

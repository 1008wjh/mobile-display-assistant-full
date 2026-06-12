package com.mobile.assistant.user.cart.dto;

import lombok.Data;
import jakarta.validation.constraints.Min;

@Data
public class UpdateCartRequest {
    @Min(value = 1, message = "数量最小为1")
    private Integer quantity;
}

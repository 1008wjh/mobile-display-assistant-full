package com.mobile.assistant.user.cart.dto;

import lombok.Data;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Data
public class AddCartRequest {
    @NotNull(message = "商品ID不能为空")
    private Long listingId;
    
    @Min(value = 1, message = "数量最小为1")
    private Integer quantity = 1;
}

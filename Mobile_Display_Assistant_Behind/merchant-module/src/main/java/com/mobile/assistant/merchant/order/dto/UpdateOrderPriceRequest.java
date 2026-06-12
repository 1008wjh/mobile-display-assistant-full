package com.mobile.assistant.merchant.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 修改订单价格请求DTO
 */
@Data
public class UpdateOrderPriceRequest {

    /**
     * 新的订单价格
     */
    @NotNull(message = "价格不能为空")
    @Positive(message = "价格必须大于0")
    private BigDecimal price;
}

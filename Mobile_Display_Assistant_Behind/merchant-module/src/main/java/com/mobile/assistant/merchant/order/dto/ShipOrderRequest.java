package com.mobile.assistant.merchant.order.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 订单发货请求DTO
 */
@Data
public class ShipOrderRequest {

    /**
     * 快递公司
     */
    @NotBlank(message = "快递公司不能为空")
    private String expressCompany;

    /**
     * 快递单号
     */
    @NotBlank(message = "快递单号不能为空")
    private String expressNo;
}

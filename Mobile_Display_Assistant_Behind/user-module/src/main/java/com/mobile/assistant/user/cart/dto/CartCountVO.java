package com.mobile.assistant.user.cart.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class CartCountVO {
    private Integer totalCount;
    private Integer selectedCount;
    private BigDecimal totalPrice;
}

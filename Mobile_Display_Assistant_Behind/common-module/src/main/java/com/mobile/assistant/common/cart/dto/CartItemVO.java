package com.mobile.assistant.common.cart.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class CartItemVO {
    private Long id;
    private Long listingId;
    private Integer quantity;
    private Boolean selected;
    private ListingVO listing;
    private BigDecimal subtotal;
}

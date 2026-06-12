package com.mobile.assistant.common.cart.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class ListingVO {
    private Long id;
    private BigDecimal price;
    private String images;
    private String contactPhone;
    private String conditionDesc;
    private PhoneVO phone;
}

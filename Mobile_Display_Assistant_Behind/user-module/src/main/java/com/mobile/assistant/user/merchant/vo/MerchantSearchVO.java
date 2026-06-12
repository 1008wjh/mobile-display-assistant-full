package com.mobile.assistant.user.merchant.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MerchantSearchVO {
    private Long merchantId;
    private String merchantName;
    private String merchantAvatar;
    private String bio;
}

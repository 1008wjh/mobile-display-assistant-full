package com.mobile.assistant.merchant.phone.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 批量发布同一 SPU 下多个规格报价。
 */
@Data
public class BatchPublishItemRequest {

    @NotEmpty(message = "至少需要一个规格报价")
    @Size(max = 50, message = "单次最多发布50个规格")
    @Valid
    private List<PublishItemRequest> items;
}

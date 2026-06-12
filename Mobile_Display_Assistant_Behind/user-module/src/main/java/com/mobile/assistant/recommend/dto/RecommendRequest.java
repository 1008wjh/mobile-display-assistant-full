package com.mobile.assistant.recommend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * 智能推荐请求DTO
 */
@Data
public class RecommendRequest {

    @NotNull(message = "答案不能为空")
    private Map<String, String> answers;
}

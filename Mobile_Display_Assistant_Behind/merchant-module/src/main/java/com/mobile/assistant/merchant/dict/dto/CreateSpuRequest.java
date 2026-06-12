package com.mobile.assistant.merchant.dict.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 商家提交标准机型请求。
 */
@Data
public class CreateSpuRequest {

    @NotNull(message = "商品类目不能为空")
    private Long categoryId;

    @NotBlank(message = "品牌不能为空")
    @Size(max = 50, message = "品牌不能超过50个字符")
    private String brand;

    @NotBlank(message = "型号不能为空")
    @Size(max = 100, message = "型号不能超过100个字符")
    private String model;

    @NotNull(message = "官方指导价不能为空")
    @DecimalMin(value = "0.01", message = "官方指导价必须大于0")
    private BigDecimal officialPrice;

    @NotEmpty(message = "官方图片不能为空")
    @Size(max = 6, message = "官方图片最多6张")
    private List<String> officialImages;

    private Map<String, Object> dynamicAttributes;
}

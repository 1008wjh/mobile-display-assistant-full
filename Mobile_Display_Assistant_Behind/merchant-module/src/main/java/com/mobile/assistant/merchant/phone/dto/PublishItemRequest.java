package com.mobile.assistant.merchant.phone.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 发布/编辑货源请求DTO（通用架构：SPU → Offer）
 */
@Data
public class PublishItemRequest {

    /**
     * SPU ID — 可选，若未传则通过 brand+model 自动匹配或创建
     */
    private Long spuId;

    /**
     * 商品类目ID — 可选，若未传则从SPU继承
     */
    private Long categoryId;

    /**
     * 品牌（spuId 为空时必传）
     */
    private String brand;

    /**
     * 型号（spuId 为空时必传）
     */
    private String model;

    /**
     * SKU规格维度（key-value形式），如 {"color":"黑色","ram":"8GB","rom":"256GB","network_type":"5G"}
     */
    private Map<String, String> skuSpecs;

    /**
     * 成色等级：1=全新 2=充新 3=靓 4=小花 5=大花
     */
    @NotNull(message = "成色等级不能为空")
    @Min(value = 1, message = "成色等级不合法")
    @Max(value = 5, message = "成色等级不合法")
    private Integer conditionLevel;

    /**
     * 成色补充描述
     */
    private String conditionDesc;

    /**
     * 售价（元）
     */
    @NotNull(message = "售价不能为空")
    @DecimalMin(value = "0.01", message = "售价必须大于0")
    private BigDecimal price;

    /**
     * 新机参考价（元）
     */
    @NotNull(message = "官方指导价不能为空")
    @DecimalMin(value = "0.01", message = "官方指导价必须大于0")
    private BigDecimal originalPrice;

    /**
     * 库存数量
     */
    private Integer stock;

    /**
     * 商品描述
     */
    @Size(max = 500, message = "商品描述不能超过500个字符")
    private String description;

    /**
     * 实拍图片URL列表（最多6张）
     */
    @NotEmpty(message = "至少需要上传一张商品图片")
    @Size(max = 6, message = "商品图片最多6张")
    private List<String> images;

    /**
     * 品类特有动态属性（key-value形式）
     */
    private Map<String, Object> dynamicAttributes;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 微信号
     */
    private String contactWechat;
}

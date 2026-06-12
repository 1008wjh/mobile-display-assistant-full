package com.mobile.assistant.merchant.dict.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商家端：重新提交被驳回的 SPU。可选择更新官方价格、图片或属性。
 * 品牌/型号/类目不允许修改（受 uk_category_brand_model 唯一约束）。
 */
@Data
public class ResubmitSpuRequest {

    @Size(max = 100, message = "备注长度不能超过100字")
    private String remark;

    /** 更新后的官方价格（可选） */
    private BigDecimal officialPrice;

    /** 更新后的官方/标准展示图（可选） */
    private List<String> officialImages;

    /** 更新后的品类特有属性（可选） */
    private Object dynamicAttributes;
}

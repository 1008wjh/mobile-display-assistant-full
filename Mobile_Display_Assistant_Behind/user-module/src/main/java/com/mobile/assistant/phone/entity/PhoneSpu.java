package com.mobile.assistant.phone.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 通用标准品(SPU) — 品牌+型号的标准化定义
 */
@Data
@TableName("product_spu")
public class PhoneSpu {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long categoryId;

    private String brand;

    private String model;

    private BigDecimal officialPrice;

    private String officialImages;

    private String dynamicAttributes;

    private Integer status;

    private String source;

    private Integer verificationStatus;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

package com.mobile.assistant.merchant.phone.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商品类目表 — 手机、平板、笔记本电脑、相机等
 */
@Data
@TableName("category")
public class Category {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 类目名称 */
    private String name;

    /** 类目图标URL */
    private String icon;

    /** 排序权重 */
    private Integer sortOrder;

    /** 状态：1=启用 0=停用 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

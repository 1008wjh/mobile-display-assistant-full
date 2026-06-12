package com.mobile.assistant.merchant.phone.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 类目属性配置表 — 定义每个类目需要哪些动态属性
 */
@Data
@TableName("category_attribute")
public class CategoryAttribute {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联 category.id */
    private Long categoryId;

    /** 属性标识(英文key) */
    private String attrKey;

    /** 属性显示名称 */
    private String attrName;

    /** 输入类型: text / number / picker */
    private String inputType;

    /** picker类型的可选值JSON数组，如 ["8GB","12GB"] */
    private String options;

    /** 1=SKU维度属性(参与SKU匹配) 0=Item补充属性 */
    private Integer isSkuAttr;

    /** 是否必填 */
    private Integer isRequired;

    /** 表单渲染排序 */
    private Integer sortOrder;

    /** 单位后缀(如 "%"、"mAh") */
    private String unit;

    /** 输入提示文本 */
    private String placeholder;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}

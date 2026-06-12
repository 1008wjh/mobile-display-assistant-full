package com.mobile.assistant.phone.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

/**
 * 商品类目
 */
@Data
@TableName("category")
public class Category {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String icon;

    private Integer sortOrder;

    private Integer status;
}

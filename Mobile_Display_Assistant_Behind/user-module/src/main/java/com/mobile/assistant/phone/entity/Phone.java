package com.mobile.assistant.phone.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 手机型号实体类
 */
@Data
@TableName("phones")
public class Phone {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String brand;

    private BigDecimal msrp;

    private String images;

    private String specScreen;

    private String specProcessor;

    private String specCamera;

    private String specBattery;

    private String tags;

    private String summary;

    private String pros;

    private String cons;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}

package com.mobile.assistant.merchant.phone.entity;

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

    /**
     * 手机ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 手机名称
     */
    private String name;

    /**
     * 品牌
     */
    private String brand;

    /**
     * 建议零售价
     */
    private BigDecimal msrp;

    /**
     * 手机图片列表（JSON格式）
     */
    private String images;

    /**
     * 屏幕规格
     */
    private String specScreen;

    /**
     * 处理器规格
     */
    private String specProcessor;

    /**
     * 摄像头规格
     */
    private String specCamera;

    /**
     * 电池规格
     */
    private String specBattery;

    /**
     * 标签列表（JSON格式）
     */
    private String tags;

    /**
     * 简介
     */
    private String summary;

    /**
     * 优点列表（JSON格式）
     */
    private String pros;

    /**
     * 缺点列表（JSON格式）
     */
    private String cons;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}

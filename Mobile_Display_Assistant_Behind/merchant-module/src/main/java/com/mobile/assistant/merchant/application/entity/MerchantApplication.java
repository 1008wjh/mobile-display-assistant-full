package com.mobile.assistant.merchant.application.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商家入驻申请/信息修改申请实体类
 */
@Data
@TableName("merchant_applications")
public class MerchantApplication {

    /**
     * 申请ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 申请人用户ID
     */
    private Long userId;

    /**
     * 申请类型：initial=入驻申请 info_update=信息修改
     */
    private String type;

    /**
     * 店铺名称
     */
    private String shopName;

    /**
     * 联系人姓名
     */
    private String contactName;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 店铺Logo
     */
    private String logo;

    /**
     * 营业执照图片URL
     */
    private String licenseImage;

    /**
     * 店铺简介
     */
    private String description;

    /**
     * 营业开始时间
     */
    private String openTime;

    /**
     * 营业结束时间
     */
    private String closeTime;

    /**
     * 店铺地址
     */
    private String address;

    /**
     * 审核状态: 1=待审核, 2=已通过, 3=已拒绝
     */
    private Integer status;

    /**
     * 拒绝原因
     */
    private String rejectReason;

    /**
     * 审核管理员ID
     */
    private Long reviewedBy;

    /**
     * 审核时间
     */
    private LocalDateTime reviewedAt;

    /**
     * 申请时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}

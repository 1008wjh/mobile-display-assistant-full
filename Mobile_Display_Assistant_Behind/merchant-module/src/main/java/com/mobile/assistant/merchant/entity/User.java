package com.mobile.assistant.merchant.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体类
 */
@Data
@TableName("users")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String openid;

    private String unionid;

    private String nickname;

    private String avatar;

    private String phone;

    private String bio;

    /** 用户角色: user(普通买家), merchant(商家) */
    private String role;

    /** 用户状态: 1=正常, 0=禁用 */
    private Integer status;

    private String disableReason;

    /** 密码（BCrypt 加密） */
    private String password;

    /** 默认联系电话（发布货源时自动填充） */
    private String defaultContactPhone;

    /** 实拍图自动加水印：0=关闭 1=开启 */
    private Integer isWatermarkEnabled;

    /** 新消息通知：0=关闭 1=开启 */
    private Integer isNotificationEnabled;

    /** 逻辑删除：0=正常 1=已删除 */
    @TableLogic
    private Integer isDeleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

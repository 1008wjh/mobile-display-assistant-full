package com.mobile.assistant.common.auth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_login_identities")
public class UserLoginIdentity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String identityType;

    private String appid;

    private String identifier;

    private Integer verified;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private LocalDateTime lastLoginAt;
}

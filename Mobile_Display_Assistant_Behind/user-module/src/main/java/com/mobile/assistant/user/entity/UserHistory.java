package com.mobile.assistant.user.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户浏览历史实体类
 */
@Data
@TableName("user_history")
public class UserHistory {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long phoneId;

    private LocalDateTime viewedAt;
}

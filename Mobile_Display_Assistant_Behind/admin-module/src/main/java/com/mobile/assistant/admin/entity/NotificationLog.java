package com.mobile.assistant.admin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("notification_logs")
public class NotificationLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String eventType;
    private String receiverType;
    private Long receiverId;
    private String title;
    private String content;
    private String channel;
    private Integer status;
    private LocalDateTime createdAt;
}

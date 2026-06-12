package com.mobile.assistant.merchant.conversation.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 聊天消息实体类
 */
@Data
@TableName("chat_messages")
public class ChatMessage {

    /**
     * 消息ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 会话ID
     */
    private Long conversationId;

    /**
     * 发送者用户ID
     */
    private Long senderId;

    /**
     * 发送者类型: 1=客户 2=商家
     */
    private Integer senderType;

    /**
     * 消息内容
     */
    private String content;

    /**
     * 消息类型: 1=文本 2=图片
     */
    private Integer msgType;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    private Boolean revoked = false;

    public Boolean getRevoked() { return revoked; }
    public void setRevoked(Boolean revoked) { this.revoked = revoked; }
}

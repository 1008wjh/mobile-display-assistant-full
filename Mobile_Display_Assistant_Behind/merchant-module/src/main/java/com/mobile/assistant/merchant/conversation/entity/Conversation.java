package com.mobile.assistant.merchant.conversation.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话实体类
 */
@Data
@TableName("conversations")
public class Conversation {

    /**
     * 会话ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 商家用户ID
     */
    private Long merchantId;

    /**
     * 客户用户ID
     */
    private Long userId;

    /**
     * 最后一条消息内容
     */
    private String lastMsgContent;

    /**
     * 最后消息时间
     */
    private LocalDateTime lastMsgTime;

    /**
     * 商家未读数
     */
    private Integer merchantUnread;

    /**
     * 客户未读数
     */
    private Integer userUnread;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

package com.mobile.assistant.common.im.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("im_chat_message")
public class ImChatMessage {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long conversationId;
    private Long senderId;
    private Integer senderType;
    private Long receiverId;
    private Integer receiverType;
    private Integer msgType;
    private String content;
    private String msgKey;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

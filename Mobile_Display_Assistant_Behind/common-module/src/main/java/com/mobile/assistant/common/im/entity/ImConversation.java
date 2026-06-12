package com.mobile.assistant.common.im.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("im_conversation")
public class ImConversation {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long userId;
    private Long merchantId;
    private String lastMsgContent;
    private LocalDateTime lastMsgTime;
    private Integer lastMsgType;
    private Integer userUnreadCount;
    private Integer merchantUnreadCount;
    private Integer status;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

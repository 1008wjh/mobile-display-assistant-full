package com.mobile.assistant.common.im.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("im_sensitive_word")
public class ImSensitiveWord {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private String word;
    private Integer level;
    private String replacement;
    private Integer status;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

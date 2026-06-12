package com.mobile.assistant.admin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("punishment_records")
public class PunishmentRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String targetType;
    private Long targetId;
    private Integer punishmentLevel;
    private String reason;
    private Long operatorId;
    private Long relatedPhoneId;
    private LocalDateTime createdAt;
}

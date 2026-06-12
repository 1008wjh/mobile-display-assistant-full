package com.mobile.assistant.merchant.conversation.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 聊天消息VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageVO {

    /**
     * 消息ID
     */
    private Long id;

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
     * 发送时间
     */
    private LocalDateTime createdAt;

    /**
     * 格式化的时间显示
     */
    private String timeFormatted;

    private Boolean revoked;
}

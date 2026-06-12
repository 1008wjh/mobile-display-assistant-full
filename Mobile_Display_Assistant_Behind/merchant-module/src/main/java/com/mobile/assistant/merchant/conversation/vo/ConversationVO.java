package com.mobile.assistant.merchant.conversation.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 会话VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationVO {

    /**
     * 会话ID
     */
    private Long id;

    private Long userId;

    /**
     * 客户昵称
     */
    private String userName;

    /**
     * 客户头像URL
     */
    private String userAvatar;

    /**
     * 最后一条消息内容
     */
    private String lastMsgContent;

    /**
     * 最后消息时间
     */
    private LocalDateTime lastMsgTime;

    /**
     * 格式化的时间显示
     */
    private String timeFormatted;

    /**
     * 未读消息数
     */
    private Integer unreadCount;
}

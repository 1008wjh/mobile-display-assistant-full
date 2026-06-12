package com.mobile.assistant.user.conversation.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserConversationVO {

    private Long id;

    private Long merchantId;

    private String merchantName;

    private String merchantAvatar;

    private String shopName;

    private String shopLogo;

    private String lastMsgContent;

    private LocalDateTime lastMsgTime;

    private String timeFormatted;

    private Integer unreadCount;
}

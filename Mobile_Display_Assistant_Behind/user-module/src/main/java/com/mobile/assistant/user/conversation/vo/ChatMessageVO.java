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
public class ChatMessageVO {

    private Long id;

    private Long senderId;

    private Integer senderType;

    private Boolean isSelf;

    private String content;

    private Integer msgType;

    private LocalDateTime createdAt;

    private String timeFormatted;

    private Boolean revoked;
}

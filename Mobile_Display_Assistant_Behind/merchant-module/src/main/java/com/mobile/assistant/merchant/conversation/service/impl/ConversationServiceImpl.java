package com.mobile.assistant.merchant.conversation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.im.service.ImSensitiveWordService;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.ResultCode;
import com.mobile.assistant.merchant.conversation.dto.SendMessageRequest;
import com.mobile.assistant.merchant.conversation.entity.ChatMessage;
import com.mobile.assistant.merchant.conversation.entity.Conversation;
import com.mobile.assistant.merchant.conversation.mapper.ChatMessageMapper;
import com.mobile.assistant.merchant.conversation.mapper.ConversationMapper;
import com.mobile.assistant.merchant.conversation.service.ConversationService;
import com.mobile.assistant.merchant.conversation.vo.ChatMessageVO;
import com.mobile.assistant.merchant.conversation.vo.ConversationVO;
import com.mobile.assistant.merchant.entity.User;
import com.mobile.assistant.merchant.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 消息会话服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConversationServiceImpl implements ConversationService {

    private final ConversationMapper conversationMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final UserMapper userMapper;
    private final ImSensitiveWordService sensitiveWordService;

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    @Override
    public PageResponse<ConversationVO> getConversationList(Long merchantId, Integer page, Integer limit) {
        if (page == null || page < 1) page = 1;
        if (limit == null || limit < 1) limit = 20;

        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getMerchantId, merchantId)
                .orderByDesc(Conversation::getLastMsgTime);

        Page<Conversation> convPage = new Page<>(page, limit);
        Page<Conversation> result = conversationMapper.selectPage(convPage, wrapper);

        List<Long> userIds = result.getRecords().stream()
                .map(Conversation::getUserId)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, User> userMap = java.util.Collections.emptyMap();
        if (!userIds.isEmpty()) {
            userMap = userMapper.selectBatchIds(userIds).stream()
                    .collect(Collectors.toMap(User::getId, u -> u));
        }

        List<ConversationVO> voList = new ArrayList<>();
        for (Conversation conv : result.getRecords()) {
            User user = userMap.get(conv.getUserId());
            String userName = "未知用户";
            String userAvatar = "";
            
            if (user != null) {
                userName = user.getNickname() != null ? user.getNickname() : "未知用户";
                userAvatar = user.getAvatar() != null ? user.getAvatar() : "";
            }
            
            voList.add(ConversationVO.builder()
                    .id(conv.getId())
                    .userId(conv.getUserId())
                    .userName(userName)
                    .userAvatar(userAvatar)
                    .lastMsgContent(conv.getLastMsgContent())
                    .lastMsgTime(conv.getLastMsgTime())
                    .timeFormatted(formatTime(conv.getLastMsgTime()))
                    .unreadCount(conv.getMerchantUnread())
                    .build());
        }

        return PageResponse.of(result.getTotal(), voList);
    }

    @Override
    public List<ChatMessageVO> getChatMessages(Long merchantId, Long conversationId, Long after, Long before, Integer limit) {
        if (limit == null || limit < 1) limit = 50;
        if (limit > 100) limit = 100;

        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null || !conversation.getMerchantId().equals(merchantId)) {
            throw new BusinessException(ResultCode.CONVERSATION_NOT_FOUND);
        }

        LambdaQueryWrapper<ChatMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ChatMessage::getConversationId, conversationId);
        if (after != null && after > 0) {
            wrapper.gt(ChatMessage::getId, after);
            wrapper.orderByAsc(ChatMessage::getId);
        } else {
            if (before != null && before > 0) {
                wrapper.lt(ChatMessage::getId, before);
            }
            wrapper.orderByDesc(ChatMessage::getId);
        }
        wrapper.last("LIMIT " + limit);

        List<ChatMessage> messages = chatMessageMapper.selectList(wrapper);
        if (after == null || after <= 0) {
            Collections.reverse(messages);
        }

        if (!messages.isEmpty() && conversation.getMerchantUnread() > 0) {
            conversation.setMerchantUnread(0);
            conversationMapper.updateById(conversation);
        }

        List<ChatMessageVO> voList = new ArrayList<>();
        for (ChatMessage msg : messages) {
            voList.add(ChatMessageVO.builder()
                    .id(msg.getId())
                    .senderId(msg.getSenderId())
                    .senderType(msg.getSenderType())
                    .content(msg.getContent())
                    .msgType(msg.getMsgType())
                    .createdAt(msg.getCreatedAt())
                    .timeFormatted(formatTime(msg.getCreatedAt()))
                    .revoked(Boolean.TRUE.equals(msg.getRevoked()))
                    .build());
        }

        return voList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long sendMessage(Long merchantId, Long conversationId, SendMessageRequest request) {
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null || !conversation.getMerchantId().equals(merchantId)) {
            throw new BusinessException(ResultCode.CONVERSATION_NOT_FOUND);
        }

        String content = sensitiveWordService.detectAndReplace(request.getContent());

        ChatMessage message = new ChatMessage();
        message.setConversationId(conversationId);
        message.setSenderId(merchantId);
        message.setSenderType(2);
        message.setContent(content);
        message.setMsgType(request.getMsgType() != null ? request.getMsgType() : 1);
        message.setCreatedAt(LocalDateTime.now());
        chatMessageMapper.insert(message);

        conversation.setLastMsgContent(content);
        conversation.setLastMsgTime(LocalDateTime.now());
        conversation.setUserUnread(conversation.getUserUnread() + 1);
        conversation.setUpdatedAt(LocalDateTime.now());
        conversationMapper.updateById(conversation);

        log.info("商家发送消息成功: conversationId={}, messageId={}", conversationId, message.getId());
        return message.getId();
    }

    private String formatTime(LocalDateTime dateTime) {
        if (dateTime == null) return "";
        return dateTime.format(TIME_FORMATTER);
    }
}

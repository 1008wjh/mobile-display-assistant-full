package com.mobile.assistant.merchant.conversation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.gson.Gson;
import com.mobile.assistant.common.im.dto.BeforeSendMsgResponse;
import com.mobile.assistant.common.im.dto.CallbackRequest;
import com.mobile.assistant.common.im.service.ImCallbackService;
import com.mobile.assistant.common.im.service.ImSensitiveWordService;
import com.mobile.assistant.merchant.conversation.entity.ChatMessage;
import com.mobile.assistant.merchant.conversation.entity.Conversation;
import com.mobile.assistant.merchant.conversation.mapper.ChatMessageMapper;
import com.mobile.assistant.merchant.conversation.mapper.ConversationMapper;
import com.mobile.assistant.merchant.entity.User;
import com.mobile.assistant.merchant.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImCallbackServiceImpl implements ImCallbackService {

    private final ConversationMapper conversationMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final UserMapper userMapper;
    private final ImSensitiveWordService sensitiveWordService;

    private static final ConcurrentHashMap<String, Boolean> PROCESSED_MSGS = new ConcurrentHashMap<>();
    private static final Gson gson = new Gson();

    @Override
    public BeforeSendMsgResponse processBeforeSendMsg(CallbackRequest request) {
        log.info("[事前回调] 开始处理: from={}, to={}", request.getFrom_Account(), request.getTo_Account());
        
        BeforeSendMsgResponse response = BeforeSendMsgResponse.success();
        
        try {
            if (request.getMsgBody() == null || request.getMsgBody().isEmpty()) {
                return response;
            }

            for (Map<String, Object> msgItem : request.getMsgBody()) {
                String msgType = (String) msgItem.get("MsgType");
                
                if ("TIMTextElem".equals(msgType)) {
                    Map<String, Object> msgContent = (Map<String, Object>) msgItem.get("MsgContent");
                    if (msgContent != null && msgContent.get("Text") != null) {
                        String text = (String) msgContent.get("Text");
                        String filteredText = filterSensitiveWords(text);
                        
                        if (!text.equals(filteredText)) {
                            msgContent.put("Text", filteredText);
                            log.info("[事前回调] 违禁词已替换: 原文本={}, 过滤后={}", text, filteredText);
                        }
                    }
                }
            }

            return response;
            
        } catch (Exception e) {
            log.error("[事前回调] 处理异常", e);
            return response;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean processAfterSendMsg(CallbackRequest request) {
        log.info("[事后回调] 开始处理: from={}, to={}, msgKey={}", 
                request.getFrom_Account(), request.getTo_Account(), request.getMsgKey());

        try {
            String msgKey = request.getMsgKey();
            if (PROCESSED_MSGS.containsKey(msgKey)) {
                log.info("[事后回调] 消息已处理过，跳过: {}", msgKey);
                return true;
            }

            String fromAccount = request.getFrom_Account();
            String toAccount = request.getTo_Account();
            List<Map<String, Object>> msgBody = request.getMsgBody();
            long msgTime = request.getMsgTime();

            String content = parseMessageContent(msgBody);
            Long senderId = parseUserId(fromAccount);
            Long receiverId = parseUserId(toAccount);

            saveMessage(senderId, receiverId, content, msgTime);

            PROCESSED_MSGS.put(msgKey, true);
            cleanExpiredMessages();

            log.info("[事后回调] 消息处理成功: from={}, to={}, content={}", fromAccount, toAccount, content);
            return true;

        } catch (Exception e) {
            log.error("[事后回调] 处理失败", e);
            return false;
        }
    }

    private String parseMessageContent(List<Map<String, Object>> msgBody) {
        for (Map<String, Object> elem : msgBody) {
            String msgType = (String) elem.get("MsgType");
            if ("TIMTextElem".equals(msgType)) {
                Map<String, Object> msgContent = (Map<String, Object>) elem.get("MsgContent");
                if (msgContent != null && msgContent.get("Text") != null) {
                    return (String) msgContent.get("Text");
                }
            } else if ("TIMImageElem".equals(msgType)) {
                return "[图片]";
            }
        }
        return "[未知消息]";
    }

    private Long parseUserId(String account) {
        if (account.startsWith("merchant_")) {
            return Long.parseLong(account.substring(9));
        } else if (account.startsWith("user_")) {
            return Long.parseLong(account.substring(5));
        }
        return Long.parseLong(account);
    }

    @Transactional(rollbackFor = Exception.class)
    protected void saveMessage(Long senderId, Long receiverId, String content, long msgTime) {
        LambdaQueryWrapper<Conversation> convWrapper = new LambdaQueryWrapper<>();
        convWrapper.eq(Conversation::getUserId, senderId)
                .eq(Conversation::getMerchantId, receiverId)
                .or()
                .eq(Conversation::getUserId, receiverId)
                .eq(Conversation::getMerchantId, senderId);

        Conversation conversation = conversationMapper.selectOne(convWrapper);

        if (conversation == null) {
            User merchantUser = userMapper.selectById(receiverId);
            User customerUser = userMapper.selectById(senderId);

            if (merchantUser == null || customerUser == null) {
                log.warn("[事后回调] 用户不存在，跳过: senderId={}, receiverId={}", senderId, receiverId);
                return;
            }

            conversation = new Conversation();
            if ("merchant".equals(merchantUser.getRole())) {
                conversation.setMerchantId(receiverId);
                conversation.setUserId(senderId);
                conversation.setMerchantUnread(0);
                conversation.setUserUnread(1);
            } else {
                conversation.setMerchantId(senderId);
                conversation.setUserId(receiverId);
                conversation.setMerchantUnread(1);
                conversation.setUserUnread(0);
            }
            conversationMapper.insert(conversation);
        } else {
            boolean senderIsMerchant = isMerchantUser(senderId);
            if (senderIsMerchant) {
                conversation.setMerchantUnread(0);
                conversation.setUserUnread(conversation.getUserUnread() + 1);
            } else {
                conversation.setUserUnread(0);
                conversation.setMerchantUnread(conversation.getMerchantUnread() + 1);
            }
        }

        conversation.setLastMsgContent(content.length() > 100 ? content.substring(0, 100) : content);
        conversation.setLastMsgTime(LocalDateTime.ofInstant(Instant.ofEpochSecond(msgTime), ZoneId.systemDefault()));
        conversationMapper.updateById(conversation);

        ChatMessage message = new ChatMessage();
        message.setConversationId(conversation.getId());
        message.setSenderId(senderId);
        message.setSenderType(isMerchantUser(senderId) ? 2 : 1);
        message.setContent(content);
        message.setMsgType(1);
        message.setCreatedAt(LocalDateTime.ofInstant(Instant.ofEpochSecond(msgTime), ZoneId.systemDefault()));
        chatMessageMapper.insert(message);

        log.info("[事后回调] 消息已保存: conversationId={}, messageId={}", conversation.getId(), message.getId());
    }

    private boolean isMerchantUser(Long userId) {
        User user = userMapper.selectById(userId);
        return user != null && "merchant".equals(user.getRole());
    }

    private String filterSensitiveWords(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return sensitiveWordService.detectAndReplace(text);
    }

    private void cleanExpiredMessages() {
        if (PROCESSED_MSGS.size() > 10000) {
            PROCESSED_MSGS.clear();
        }
    }
}

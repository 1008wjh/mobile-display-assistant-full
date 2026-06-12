package com.mobile.assistant.common.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mobile.assistant.common.im.dto.BeforeSendMsgResponse;
import com.mobile.assistant.common.im.dto.CallbackRequest;
import com.mobile.assistant.common.im.entity.ImChatMessage;
import com.mobile.assistant.common.im.entity.ImConversation;
import com.mobile.assistant.common.im.enums.MsgTypeEnum;
import com.mobile.assistant.common.im.enums.SenderTypeEnum;
import com.mobile.assistant.common.im.mapper.ImChatMessageMapper;
import com.mobile.assistant.common.im.mapper.ImConversationMapper;
import com.mobile.assistant.common.im.service.ImCallbackService;
import com.mobile.assistant.common.im.service.ImSensitiveWordService;
import com.mobile.assistant.common.im.util.AccountUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImWebhookCallbackServiceImpl implements ImCallbackService {

    private final ImSensitiveWordService sensitiveWordService;
    private final ImChatMessageMapper chatMessageMapper;
    private final ImConversationMapper conversationMapper;

    private final Gson gson = new Gson();

    /**
     * 消息去重缓存: msgKey -> true
     */
    private final ConcurrentHashMap<String, Boolean> processedMessages = new ConcurrentHashMap<>();

    @Override
    public BeforeSendMsgResponse processBeforeSendMsg(CallbackRequest request) {
        log.info("[事前回调] 收到消息: from={}, to={}, msgKey={}",
            request.getFrom_Account(), request.getTo_Account(), request.getMsgKey());

        try {
            String textContent = extractTextContent(request.getMsgBody());

            if (textContent == null || textContent.isEmpty()) {
                return BeforeSendMsgResponse.success();
            }

            String filteredContent = sensitiveWordService.detectAndReplace(textContent);

            if (filteredContent.equals(textContent)) {
                log.info("[事前回调] 消息无敏感词，允许发送");
                return BeforeSendMsgResponse.success();
            }

            log.info("[事前回调] 检测到敏感词，已替换: {} -> {}", textContent, filteredContent);

            BeforeSendMsgResponse response = BeforeSendMsgResponse.success();

            List<BeforeSendMsgResponse.MsgContent> msgContents = new ArrayList<>();
            for (Map<String, Object> msgItem : request.getMsgBody()) {
                String msgType = (String) msgItem.get("MsgType");
                BeforeSendMsgResponse.MsgContent msgContent = new BeforeSendMsgResponse.MsgContent();
                msgContent.setMsgType(msgType);

                if ("TIMTextElem".equals(msgType)) {
                    Map<String, Object> msgContentObj = (Map<String, Object>) msgItem.get("MsgContent");
                    BeforeSendMsgResponse.MsgContent.MsgText msgText = new BeforeSendMsgResponse.MsgContent.MsgText();
                    msgText.setText(filteredContent);
                    msgContent.setMsgContent(msgText);
                } else {
                    Map<String, Object> msgContentObj = (Map<String, Object>) msgItem.get("MsgContent");
                    BeforeSendMsgResponse.MsgContent.MsgText msgText = new BeforeSendMsgResponse.MsgContent.MsgText();
                    msgText.setText(msgContentObj != null ? String.valueOf(msgContentObj.get("Text")) : "");
                    msgContent.setMsgContent(msgText);
                }
                msgContents.add(msgContent);
            }

            response.setMsgBody(msgContents);
            return response;

        } catch (Exception e) {
            log.error("[事前回调] 处理失败", e);
            return BeforeSendMsgResponse.success();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean processAfterSendMsg(CallbackRequest request) {
        log.info("[事后回调] 收到消息: from={}, to={}, msgKey={}",
            request.getFrom_Account(), request.getTo_Account(), request.getMsgKey());

        try {
            if (processedMessages.containsKey(request.getMsgKey())) {
                log.info("[事后回调] 消息已处理过，跳过: msgKey={}", request.getMsgKey());
                return true;
            }

            Long senderId = AccountUtils.extractUserId(request.getFrom_Account());
            Long receiverId = AccountUtils.extractUserId(request.getTo_Account());

            if (senderId == null || receiverId == null) {
                log.warn("[事后回调] 无法解析用户ID: from={}, to={}",
                    request.getFrom_Account(), request.getTo_Account());
                return false;
            }

            String content = extractTextContent(request.getMsgBody());
            Integer msgType = extractMsgType(request.getMsgBody());

            Long conversationId = getOrCreateConversation(senderId, receiverId);
            saveChatMessage(conversationId, senderId, receiverId, msgType, content, request.getMsgKey(), request.getMsgTime());

            updateConversationLastMsg(conversationId, content, msgType, request.getMsgTime());

            processedMessages.put(request.getMsgKey(), true);
            cleanExpiredMessages();

            log.info("[事后回调] 消息保存成功: sender={}, receiver={}, content={}",
                senderId, receiverId, content);
            return true;

        } catch (Exception e) {
            log.error("[事后回调] 处理失败", e);
            return false;
        }
    }

    private String extractTextContent(List<Map<String, Object>> msgBody) {
        if (msgBody == null || msgBody.isEmpty()) {
            return "";
        }

        for (Map<String, Object> msgItem : msgBody) {
            String msgType = (String) msgItem.get("MsgType");
            if ("TIMTextElem".equals(msgType)) {
                Map<String, Object> msgContent = (Map<String, Object>) msgItem.get("MsgContent");
                if (msgContent != null) {
                    return (String) msgContent.get("Text");
                }
            }
        }
        return "";
    }

    private Integer extractMsgType(List<Map<String, Object>> msgBody) {
        if (msgBody == null || msgBody.isEmpty()) {
            return MsgTypeEnum.TEXT.getCode();
        }

        Map<String, Object> firstMsg = msgBody.get(0);
        String msgType = (String) firstMsg.get("MsgType");

        MsgTypeEnum msgTypeEnum = MsgTypeEnum.fromType(msgType);
        return msgTypeEnum.getCode();
    }

    private Long getOrCreateConversation(Long userId, Long merchantId) {
        LambdaQueryWrapper<ImConversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ImConversation::getUserId, userId)
               .eq(ImConversation::getMerchantId, merchantId);

        ImConversation conversation = conversationMapper.selectOne(wrapper);

        if (conversation == null) {
            wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ImConversation::getUserId, merchantId)
                   .eq(ImConversation::getMerchantId, userId);
            conversation = conversationMapper.selectOne(wrapper);
        }

        if (conversation == null) {
            conversation = new ImConversation();
            conversation.setUserId(userId);
            conversation.setMerchantId(merchantId);
            conversation.setUserUnreadCount(0);
            conversation.setMerchantUnreadCount(0);
            conversation.setStatus(1);
            conversation.setCreatedAt(LocalDateTime.now());
            conversation.setUpdatedAt(LocalDateTime.now());
            conversationMapper.insert(conversation);
            log.info("[事后回调] 创建新会话: id={}, user={}, merchant={}",
                conversation.getId(), userId, merchantId);
        }

        return conversation.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    protected void saveChatMessage(Long conversationId, Long senderId, Long receiverId,
                                   Integer msgType, String content, String msgKey, Long msgTime) {
        ImChatMessage message = new ImChatMessage();
        message.setConversationId(conversationId);
        message.setSenderId(senderId);
        message.setSenderType(determineSenderType(senderId));
        message.setReceiverId(receiverId);
        message.setReceiverType(determineSenderType(receiverId));
        message.setMsgType(msgType);
        message.setContent(content);
        message.setMsgKey(msgKey);

        if (msgTime != null) {
            message.setCreatedAt(LocalDateTime.ofInstant(
                Instant.ofEpochSecond(msgTime), ZoneId.systemDefault()));
        } else {
            message.setCreatedAt(LocalDateTime.now());
        }
        message.setUpdatedAt(LocalDateTime.now());

        chatMessageMapper.insert(message);
        log.info("[事后回调] 消息已保存: id={}", message.getId());
    }

    private Integer determineSenderType(Long userId) {
        return userId % 2 == 0 ? SenderTypeEnum.USER.getCode() : SenderTypeEnum.MERCHANT.getCode();
    }

    private void updateConversationLastMsg(Long conversationId, String content, Integer msgType, Long msgTime) {
        ImConversation conversation = conversationMapper.selectById(conversationId);
        if (conversation != null) {
            if (content != null && content.length() > 200) {
                content = content.substring(0, 200);
            }
            conversation.setLastMsgContent(content);
            if (msgTime != null) {
                conversation.setLastMsgTime(LocalDateTime.ofInstant(
                    Instant.ofEpochSecond(msgTime), ZoneId.systemDefault()));
            }
            conversation.setLastMsgType(msgType);
            conversation.setUpdatedAt(LocalDateTime.now());
            conversationMapper.updateById(conversation);
        }
    }

    private void cleanExpiredMessages() {
        if (processedMessages.size() > 10000) {
            processedMessages.clear();
            log.info("[事后回调] 消息去重缓存已清理");
        }
    }
}

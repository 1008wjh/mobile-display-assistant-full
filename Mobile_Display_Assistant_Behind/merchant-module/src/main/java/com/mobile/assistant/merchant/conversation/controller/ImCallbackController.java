package com.mobile.assistant.merchant.conversation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mobile.assistant.merchant.conversation.entity.ChatMessage;
import com.mobile.assistant.merchant.conversation.entity.Conversation;
import com.mobile.assistant.merchant.conversation.mapper.ChatMessageMapper;
import com.mobile.assistant.merchant.conversation.mapper.ConversationMapper;
import com.mobile.assistant.merchant.entity.User;
import com.mobile.assistant.merchant.mapper.UserMapper;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class ImCallbackController {

    private final ConversationMapper conversationMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final UserMapper userMapper;

    private static final ConcurrentHashMap<String, Boolean> PROCESSED_MSGS = new ConcurrentHashMap<>();

    @PostMapping("/im/callback")
    public String handleCallback(@RequestBody String body) {
        log.info("[IM Callback] 收到回调请求: {}", body);

        try {
            Gson gson = new Gson();
            JsonObject json = gson.fromJson(body, JsonObject.class);

            String callbackCommand = json.get("CallbackCommand").getAsString();
            if (!"C2C.CallbackAfterSendMsg".equals(callbackCommand)) {
                log.info("[IM Callback] 忽略非C2C消息回调: {}", callbackCommand);
                return "OK";
            }

            String fromAccount = json.get("From_Account").getAsString();
            String toAccount = json.get("To_Account").getAsString();
            JsonArray msgBody = json.get("MsgBody").getAsJsonArray();
            long msgTime = json.get("MsgTime").getAsLong();
            String msgKey = json.get("MsgKey").getAsString();

            if (PROCESSED_MSGS.containsKey(msgKey)) {
                log.info("[IM Callback] 消息已处理过，跳过: {}", msgKey);
                return "OK";
            }

            String content = parseMessageContent(msgBody);

            Long senderId = parseUserId(fromAccount);
            Long receiverId = parseUserId(toAccount);

            saveMessage(senderId, receiverId, content, msgTime);

            PROCESSED_MSGS.put(msgKey, true);
            cleanExpiredMessages();

            log.info("[IM Callback] 消息处理成功: from={}, to={}, content={}", fromAccount, toAccount, content);
            return "OK";

        } catch (Exception e) {
            log.error("[IM Callback] 处理回调失败", e);
            return "FAIL";
        }
    }

    private String parseMessageContent(JsonArray msgBody) {
        for (int i = 0; i < msgBody.size(); i++) {
            JsonObject elem = msgBody.get(i).getAsJsonObject();
            String msgType = elem.get("MsgType").getAsString();
            if ("TIMTextElem".equals(msgType)) {
                return elem.getAsJsonObject("MsgContent").get("Text").getAsString();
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
                log.warn("[IM Callback] 用户不存在，跳过: senderId={}, receiverId={}", senderId, receiverId);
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

        log.info("[IM Callback] 消息已保存: conversationId={}, messageId={}", conversation.getId(), message.getId());
    }

    private boolean isMerchantUser(Long userId) {
        User user = userMapper.selectById(userId);
        return user != null && "merchant".equals(user.getRole());
    }

    private void cleanExpiredMessages() {
        if (PROCESSED_MSGS.size() > 10000) {
            PROCESSED_MSGS.clear();
        }
    }
}

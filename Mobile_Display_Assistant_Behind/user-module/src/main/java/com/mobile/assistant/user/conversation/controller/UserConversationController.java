package com.mobile.assistant.user.conversation.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mobile.assistant.common.conversation.entity.ChatMessage;
import com.mobile.assistant.common.conversation.entity.Conversation;
import com.mobile.assistant.common.conversation.mapper.ChatMessageMapper;
import com.mobile.assistant.common.conversation.mapper.ConversationMapper;
import com.mobile.assistant.common.im.service.ImSensitiveWordService;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.common.tencent.TencentImService;
import com.mobile.assistant.common.util.UserContext;
import com.mobile.assistant.user.entity.User;
import com.mobile.assistant.user.mapper.UserMapper;
import com.mobile.assistant.user.mapper.ShopLogoMapper;
import com.mobile.assistant.user.conversation.vo.UserConversationVO;
import com.mobile.assistant.user.conversation.vo.ChatMessageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/v1/user/conversations")
@RequiredArgsConstructor
public class UserConversationController {

    private final ConversationMapper conversationMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final UserMapper userMapper;
    private final ShopLogoMapper shopLogoMapper;
    private final TencentImService tencentImService;
    private final ImSensitiveWordService sensitiveWordService;

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    @GetMapping
    public Result<PageResponse<UserConversationVO>> getConversationList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer limit) {
        Long userId = UserContext.getUserId();

        if (page == null || page < 1) page = 1;
        if (limit == null || limit < 1) limit = 20;

        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getUserId, userId)
                .orderByDesc(Conversation::getLastMsgTime);

        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Conversation> convPage =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, limit);
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Conversation> result =
                conversationMapper.selectPage(convPage, wrapper);

        List<Long> merchantIds = result.getRecords().stream()
                .map(Conversation::getMerchantId)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, User> merchantMap = userMapper.selectBatchIds(merchantIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        // 批量查询店铺信息（logo和店名）
        Map<Long, ShopLogoMapper.ShopLogo> shopMap = Collections.emptyMap();
        if (!merchantIds.isEmpty()) {
            shopMap = shopLogoMapper.selectLogosByUserIds(merchantIds).stream()
                    .collect(Collectors.toMap(ShopLogoMapper.ShopLogo::getUserId, s -> s, (a, b) -> a));
        }

        List<UserConversationVO> voList = new ArrayList<>();
        for (Conversation conv : result.getRecords()) {
            User merchant = merchantMap.get(conv.getMerchantId());
            ShopLogoMapper.ShopLogo shop = shopMap.get(conv.getMerchantId());

            // 优先使用店铺logo，其次使用用户头像
            String merchantAvatar = "";
            if (shop != null && shop.getLogo() != null && !shop.getLogo().isBlank()) {
                merchantAvatar = shop.getLogo();
            } else if (merchant != null && merchant.getAvatar() != null && !merchant.getAvatar().isBlank()) {
                merchantAvatar = merchant.getAvatar();
            }

            // 优先使用店铺名称，其次使用用户昵称
            String merchantName = "商家";
            if (shop != null && shop.getShopName() != null && !shop.getShopName().isBlank()) {
                merchantName = shop.getShopName();
            } else if (merchant != null && merchant.getNickname() != null && !merchant.getNickname().isBlank()) {
                merchantName = merchant.getNickname();
            }

            voList.add(UserConversationVO.builder()
                    .id(conv.getId())
                    .merchantId(conv.getMerchantId())
                    .merchantName(merchantName)
                    .merchantAvatar(merchantAvatar)
                    .shopName(shop != null ? shop.getShopName() : "")
                    .shopLogo(shop != null ? shop.getLogo() : "")
                    .lastMsgContent(conv.getLastMsgContent())
                    .lastMsgTime(conv.getLastMsgTime())
                    .timeFormatted(formatTime(conv.getLastMsgTime()))
                    .unreadCount(conv.getUserUnread())
                    .build());
        }

        return Result.success(PageResponse.of(result.getTotal(), voList), "查询成功");
    }

    @GetMapping("/{id}/messages")
    public Result<List<ChatMessageVO>> getChatMessages(
            @PathVariable Long id,
            @RequestParam(required = false) Long after,
            @RequestParam(required = false) Long before,
            @RequestParam(defaultValue = "50") Integer limit) {
        Long userId = UserContext.getUserId();

        if (limit == null || limit < 1) limit = 50;
        if (limit > 100) limit = 100;

        Conversation conversation = conversationMapper.selectById(id);
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            return Result.error(404, "会话不存在");
        }

        LambdaQueryWrapper<ChatMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ChatMessage::getConversationId, id);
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

        if (!messages.isEmpty() && conversation.getUserUnread() > 0) {
            conversation.setUserUnread(0);
            conversationMapper.updateById(conversation);
        }

        List<ChatMessageVO> voList = new ArrayList<>();
        for (ChatMessage msg : messages) {
            voList.add(ChatMessageVO.builder()
                    .id(msg.getId())
                    .senderId(msg.getSenderId())
                    .senderType(msg.getSenderType())
                    .isSelf(msg.getSenderId().equals(userId))
                    .content(msg.getContent())
                    .msgType(msg.getMsgType())
                    .createdAt(msg.getCreatedAt())
                    .timeFormatted(formatTime(msg.getCreatedAt()))
                    .revoked(Boolean.TRUE.equals(msg.getRevoked()))
                    .build());
        }

        return Result.success(voList, "查询成功");
    }

    @PostMapping("/{id}/messages")
    public Result<Map<String, Object>> sendMessage(
            @PathVariable Long id,
            @RequestBody Map<String, Object> request) {
        Long userId = UserContext.getUserId();
        Object contentValue = request.get("content");
        String content = contentValue == null ? "" : String.valueOf(contentValue);
        String filteredContent = sensitiveWordService.detectAndReplace(content);
        Integer msgType = parseMsgType(request.get("msgType"));

        Conversation conversation = conversationMapper.selectById(id);
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            return Result.error(404, "会话不存在");
        }

        ChatMessage message = new ChatMessage();
        message.setConversationId(id);
        message.setSenderId(userId);
        message.setSenderType(1);
        message.setContent(filteredContent);
        message.setMsgType(msgType);
        message.setCreatedAt(java.time.LocalDateTime.now());
        chatMessageMapper.insert(message);

        conversation.setLastMsgContent(filteredContent.length() > 100 ? filteredContent.substring(0, 100) : filteredContent);
        conversation.setLastMsgTime(message.getCreatedAt());
        conversation.setUserUnread(0);
        conversation.setMerchantUnread(conversation.getMerchantUnread() + 1);
        conversationMapper.updateById(conversation);

        Map<String, Object> result = new java.util.HashMap<>();
        result.put("id", message.getId());
        result.put("createdAt", message.getCreatedAt());
        result.put("sdkAppId", tencentImService.getSdkAppIdStr());
        result.put("toAccount", "merchant_" + conversation.getMerchantId());

        return Result.success(result, "发送成功");
    }

    @GetMapping("/im-config")
    public Result<Map<String, String>> getImConfig() {
        Long userId = UserContext.getUserId();
        String imUserId = "user_" + userId;
        String userSig = tencentImService.genUserSig(imUserId);

        Map<String, String> config = new java.util.HashMap<>();
        config.put("sdkAppId", tencentImService.getSdkAppIdStr());
        config.put("userId", imUserId);
        config.put("userSig", userSig);

        return Result.success(config, "获取成功");
    }

    @PostMapping("/start-with-merchant")
    public Result<Map<String, Object>> startConversationWithMerchant(@RequestBody Map<String, Long> request) {
        Long userId = UserContext.getUserId();
        Long merchantId = request.get("merchantId");

        if (merchantId == null) {
            return Result.error(400, "商家ID不能为空");
        }

        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getUserId, userId)
                .eq(Conversation::getMerchantId, merchantId);

        Conversation conversation = conversationMapper.selectOne(wrapper);

        if (conversation == null) {
            User merchant = userMapper.selectById(merchantId);
            if (merchant == null) {
                return Result.error(404, "商家不存在");
            }

            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            conversation = new Conversation();
            conversation.setUserId(userId);
            conversation.setMerchantId(merchantId);
            conversation.setUserUnread(1);
            conversation.setMerchantUnread(0);
            conversation.setLastMsgContent("欢迎来到我们店");
            conversation.setLastMsgTime(now);
            conversation.setCreatedAt(now);
            conversation.setUpdatedAt(now);
            conversationMapper.insert(conversation);

            ChatMessage welcomeMessage = new ChatMessage();
            welcomeMessage.setConversationId(conversation.getId());
            welcomeMessage.setSenderId(merchantId);
            welcomeMessage.setSenderType(2);
            welcomeMessage.setContent("欢迎来到我们店");
            welcomeMessage.setMsgType(1);
            welcomeMessage.setCreatedAt(now);
            chatMessageMapper.insert(welcomeMessage);
        }

        User merchant = userMapper.selectById(merchantId);

        // 查询店铺信息（logo和店名）
        String merchantAvatar = "";
        String merchantName = "商家";
        List<ShopLogoMapper.ShopLogo> shopLogos = shopLogoMapper.selectLogosByUserIds(List.of(merchantId));
        if (!shopLogos.isEmpty()) {
            ShopLogoMapper.ShopLogo shop = shopLogos.get(0);
            if (shop.getLogo() != null && !shop.getLogo().isBlank()) {
                merchantAvatar = shop.getLogo();
            }
            if (shop.getShopName() != null && !shop.getShopName().isBlank()) {
                merchantName = shop.getShopName();
            }
        }
        // fallback到用户头像和昵称
        if (merchantAvatar.isBlank() && merchant != null && merchant.getAvatar() != null && !merchant.getAvatar().isBlank()) {
            merchantAvatar = merchant.getAvatar();
        }
        if (merchantName.equals("商家") && merchant != null && merchant.getNickname() != null && !merchant.getNickname().isBlank()) {
            merchantName = merchant.getNickname();
        }

        Map<String, Object> result = new java.util.HashMap<>();
        result.put("conversationId", conversation.getId());
        result.put("merchantId", merchantId);
        result.put("merchantName", merchantName);
        result.put("merchantAvatar", merchantAvatar);
        result.put("shopName", merchantName);
        result.put("shopLogo", merchantAvatar);
        result.put("sdkAppId", tencentImService.getSdkAppIdStr());
        result.put("toAccount", "merchant_" + merchantId);

        return Result.success(result, "成功");
    }

    private String formatTime(java.time.LocalDateTime time) {
        if (time == null) return "";
        return time.format(TIME_FORMATTER);
    }

    private Integer parseMsgType(Object value) {
        if (value == null) return 1;
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    @DeleteMapping("/{conversationId}/messages/{messageId}/revoke")
    public Result<?> revokeMessage(
            @PathVariable Long conversationId,
            @PathVariable Long messageId) {
        
        Long userId = UserContext.getUserId();
        
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            return Result.error(400, "会话不存在或无权操作");
        }
        
        ChatMessage message = chatMessageMapper.selectById(messageId);
        if (message == null || !message.getConversationId().equals(conversationId) || !message.getSenderId().equals(userId)) {
            return Result.error(400, "消息不存在或无权撤回");
        }
        
        long diff = System.currentTimeMillis() - message.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
        if (diff > 2 * 60 * 1000) {
            return Result.error(400, "消息已超过2分钟，无法撤回");
        }
        
        message.setContent("[已撤回的消息]");
        message.setRevoked(true);
        chatMessageMapper.updateById(message);

        ChatMessage latestMessage = chatMessageMapper.selectOne(
                new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getConversationId, conversationId)
                        .orderByDesc(ChatMessage::getId)
                        .last("LIMIT 1"));
        if (latestMessage != null && latestMessage.getId().equals(messageId)) {
            conversation.setLastMsgContent("[已撤回的消息]");
            conversationMapper.updateById(conversation);
        }
        
        return Result.success();
    }
}

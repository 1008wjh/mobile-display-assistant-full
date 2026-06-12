package com.mobile.assistant.merchant.conversation.controller;

import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.common.tencent.TencentImService;
import com.mobile.assistant.common.util.UserContext;
import com.mobile.assistant.merchant.conversation.dto.SendMessageRequest;
import com.mobile.assistant.merchant.conversation.entity.ChatMessage;
import com.mobile.assistant.merchant.conversation.entity.Conversation;
import com.mobile.assistant.merchant.conversation.mapper.ChatMessageMapper;
import com.mobile.assistant.merchant.conversation.service.ConversationService;
import com.mobile.assistant.merchant.conversation.vo.ChatMessageVO;
import com.mobile.assistant.merchant.conversation.vo.ConversationVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 消息会话控制器
 */
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class ConversationController {

    private final ConversationService conversationService;
    private final TencentImService tencentImService;
    private final ChatMessageMapper chatMessageMapper;
    private final com.mobile.assistant.merchant.conversation.mapper.ConversationMapper conversationMapper;

    /**
     * 获取会话列表
     */
    @GetMapping("/conversations")
    public Result<PageResponse<ConversationVO>> getConversationList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer limit) {
        Long merchantId = UserContext.getUserId();
        PageResponse<ConversationVO> response = conversationService.getConversationList(merchantId, page, limit);
        return Result.success(response, "查询成功");
    }

    /**
     * 获取聊天记录
     */
    @GetMapping("/conversations/{id}/messages")
    public Result<List<ChatMessageVO>> getChatMessages(
            @PathVariable Long id,
            @RequestParam(required = false) Long after,
            @RequestParam(required = false) Long before,
            @RequestParam(defaultValue = "50") Integer limit) {
        Long merchantId = UserContext.getUserId();
        List<ChatMessageVO> messages = conversationService.getChatMessages(merchantId, id, after, before, limit);
        return Result.success(messages, "查询成功");
    }

    /**
     * 发送消息
     */
    @PostMapping("/merchant/conversations/{id}/messages")
    public Result<Map<String, Object>> sendMessage(
            @PathVariable Long id,
            @Valid @RequestBody SendMessageRequest request) {
        Long merchantId = UserContext.getUserId();
        Conversation conversation = conversationMapper.selectById(id);
        if (conversation != null) {
            tencentImService.ensureAccountImported("merchant_" + merchantId);
            tencentImService.ensureAccountImported("user_" + conversation.getUserId());
        }
        Long messageId = conversationService.sendMessage(merchantId, id, request);

        ChatMessage message = chatMessageMapper.selectById(messageId);
        Map<String, Object> result = new HashMap<>();
        result.put("id", messageId);
        result.put("userId", conversation.getUserId());
        result.put("toAccount", "user_" + conversation.getUserId());
        if (message != null) {
            result.put("createdAt", message.getCreatedAt());
        }
        return Result.success(result, "发送成功");
    }

    /**
     * 获取腾讯云IM配置（商家端）
     */
    @GetMapping("/merchant/im-config")
    public Result<Map<String, String>> getImConfig() {
        Long merchantId = UserContext.getUserId();
        String imUserId = "merchant_" + merchantId;
        tencentImService.ensureAccountImported(imUserId);
        String userSig = tencentImService.genUserSig(imUserId);

        Map<String, String> config = new HashMap<>();
        config.put("sdkAppId", tencentImService.getSdkAppIdStr());
        config.put("userId", imUserId);
        config.put("userSig", userSig);

        return Result.success(config, "获取成功");
    }

    @DeleteMapping({"/merchant/conversations/{conversationId}/messages/{messageId}/revoke", "/{conversationId}/messages/{messageId}/revoke"})
    public Result<?> revokeMessage(
            @PathVariable Long conversationId,
            @PathVariable Long messageId) {
        
        Long merchantId = UserContext.getUserId();
        
        if (merchantId == null) {
            return Result.error(401, "未登录");
        }
        
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null || !conversation.getMerchantId().equals(merchantId)) {
            return Result.error(400, "会话不存在或无权操作");
        }
        
        ChatMessage message = chatMessageMapper.selectById(messageId);
        if (message == null || !message.getConversationId().equals(conversationId) || !message.getSenderId().equals(merchantId)) {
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
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ChatMessage>()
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

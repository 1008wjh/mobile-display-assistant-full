package com.mobile.assistant.merchant.conversation.service;

import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.merchant.conversation.dto.SendMessageRequest;
import com.mobile.assistant.merchant.conversation.vo.ChatMessageVO;
import com.mobile.assistant.merchant.conversation.vo.ConversationVO;

import java.util.List;

/**
 * 消息会话服务接口
 */
public interface ConversationService {

    /**
     * 获取会话列表
     *
     * @param merchantId 商家用户ID
     * @param page 页码
     * @param limit 每页数量
     * @return 会话列表
     */
    PageResponse<ConversationVO> getConversationList(Long merchantId, Integer page, Integer limit);

    /**
     * 获取聊天记录
     *
     * @param merchantId 商家用户ID
     * @param conversationId 会话ID
     * @param after 增量拉取：只返回 id > after 的消息
     * @param limit 每次拉取数量
     * @return 聊天记录列表
     */
    List<ChatMessageVO> getChatMessages(Long merchantId, Long conversationId, Long after, Long before, Integer limit);

    /**
     * 发送消息
     *
     * @param merchantId 商家用户ID
     * @param conversationId 会话ID
     * @param request 发送消息请求
     * @return 消息ID
     */
    Long sendMessage(Long merchantId, Long conversationId, SendMessageRequest request);
}

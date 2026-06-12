package com.mobile.assistant.user.config;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 智能客服配置类
 *
 * 【核心】将 ChatMemory 注册为全局单例 Bean，确保：
 * 1. 所有 WebSocket 会话共享同一个 ChatMemory 实例
 * 2. 每个 sessionId（conversationId）拥有独立的对话历史
 * 3. 滑动窗口策略自动管理历史长度（只保留最近 N 条消息）
 */
@Configuration
public class AiChatConfig {

    /**
     * ChatMemory 全局单例 Bean
     *
     * 使用 MessageWindowChatMemory 实现：
     * - 每个 conversationId 维护独立的消息列表
     * - 超过 maxMessages 的旧消息自动移除
     * - 底层使用 InMemoryChatMemoryRepository（内存存储，重启清空）
     */
    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(10)
                .build();
    }
}

package com.mobile.assistant.user.config;

import com.mobile.assistant.user.websocket.AiChatWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket 端点注册配置
 * 将 AI 智能客服的 WebSocket Handler 注册到 /v1/ai/chat 路径
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final AiChatWebSocketHandler aiChatHandler;

    public WebSocketConfig(AiChatWebSocketHandler aiChatHandler) {
        this.aiChatHandler = aiChatHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(aiChatHandler, "/v1/ai/chat")
                .setAllowedOriginPatterns("*");
    }
}

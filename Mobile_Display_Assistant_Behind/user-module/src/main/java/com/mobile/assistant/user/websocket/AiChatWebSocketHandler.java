package com.mobile.assistant.user.websocket;

import com.mobile.assistant.user.ai.AiChatService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/**
 * AI 智能客服 WebSocket Handler
 * 薄封装层，将生命周期事件委托给 AiChatService 处理
 */
@Slf4j
@Component
public class AiChatWebSocketHandler extends TextWebSocketHandler {

    private final AiChatService aiChatService;

    public AiChatWebSocketHandler(AiChatService aiChatService) {
        this.aiChatService = aiChatService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        aiChatService.onOpen(session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        aiChatService.onMessage(session, message.getPayload());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        aiChatService.onClose(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        aiChatService.onError(session, exception);
    }
}

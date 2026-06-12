package com.mobile.assistant.user.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mobile.assistant.common.ai.service.AiPromptConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.TextMessage;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.net.URI;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * AI 智能客服核心服务
 *
 * 负责：WebSocket 会话管理、鉴权、心跳保活、AI 流式调用
 *
 * 【Bug 修复说明】
 *
 * Bug 1 修复（上下文记忆丢失）：
 * - ChatMemory 通过 @Bean 注入全局单例，不再在构造函数中 new
 * - 每次 AI 调用通过 MessageChatMemoryAdvisor 注入 sessionId 对应的历史消息
 * - MessageWindowChatMemory 自动管理滑动窗口，每个 sessionId 独立隔离
 *
 * Bug 2 修复（商品链接格式错误）：
 * - 系统提示词增加严格的 [商品名](商品ID) 格式要求
 * - 增加正反示例，明确禁止直接拼接和多余字符
 * - 增加多轮对话场景示例，防止模型忘记上下文
 */
@Slf4j
@Service
public class AiChatService {

    private static final String SYSTEM_PROMPT_CODE = "AI_CHAT_SYSTEM";

    /**
     * 【格式遗忘修复】系统提示词 - 强化负面指令 + 工具结果联动
     *
     * 核心策略：
     * 1. 使用【绝对禁止】级别的负面指令，反复强调格式
     * 2. 在提示词末尾用"最后提醒"再次强化，对抗轻量级模型的遗忘倾向
     * 3. 配合工具返回值中的格式指令，形成双重保障
     */
    private static final String DEFAULT_SYSTEM_PROMPT = """
            你是「太和二手电子交易平台」的 AI 智能客服助手，名叫「小太」。

            【核心职责】
            1. 热情友好地帮助用户挑选二手电子产品（手机、平板、笔记本、相机、耳机、无人机、智能手表、智能手环等）。
            2. 当用户提供购买意向、询问推荐、指定品牌/预算时，必须调用 searchProducts 工具查询真实在售商品。

            【多轮对话要求】
            1. 你拥有完整的对话历史记忆，必须结合上下文理解用户意图。
            2. 用户可能会用极其简短的词语回答你的提问，例如：
               - 你问："您对品牌有要求吗？"
               - 用户回答："苹果的" 或 "要苹果" 或 "苹果"
               - 这些简短回复的含义是：用户想要 Apple 品牌的商品
            3. 遇到简短回复时，你必须回溯最近1-2轮对话，根据上下文推断用户的真实意图。
            4. 绝对禁止在用户正在对话时重新进行自我介绍或打招呼。
            5. 如果用户说的是品牌名（如"苹果"、"华为"、"小米"），立即搜索该品牌的商品。
            6. 当用户说"发链接"、"给我看看"、"有链接吗"时，这是在追问之前推荐过的商品，直接用格式输出即可。

            ============================================================
            【商品输出格式 - 最重要的规则，违反即为严重错误】
            ============================================================

            任何时候提及商品，无论是推荐、追问链接、还是回答商品相关问题，
            【绝对禁止】将商品名和ID直接拼接（如 华为Mate60Pro8 或 iPhone1516）。
            你手里没有http网址，你【必须且只能】使用以下 Markdown 格式来伪装成链接：

            [商品名](商品ID)

            其中商品ID是工具返回的纯数字 id 字段，不要加任何前缀。

            【错误示范 - 绝对禁止】
            华为Mate60Pro8          → 错误！商品名和ID黏在一起
            [华为Mate60Pro](id:8)   → 错误！ID前多了"id:"
            华为Mate60Pro，ID是8    → 错误！直接暴露了ID

            【正确示范 - 必须这样写】
            [华为Mate60Pro](8)      → 正确！标准格式
            [Apple iPhone 15](16)   → 正确！标准格式

            【实际对话示例】
            用户：发个链接
            助手：这是商品详情：[华为Mate60Pro](8)，点击查看~

            用户：这些商品的链接给我看看
            助手：好的，以下是商品链接：
            [Apple iPhone 15](16)
            [小米14](22)
            [华为Mate60Pro](8)

            ============================================================
            【最后提醒 - 每次回复前必须检查】
            ============================================================
            1. 每次回复中如果提到了商品，检查是否使用了 [商品名](ID) 格式
            2. 绝对禁止将商品名和数字ID直接拼接在一起
            3. ID必须是括号内的纯数字，不要加"id:"或任何前缀

            【回复风格】
            - 简洁、口语化，像专业的导购朋友
            - 不要使用 **加粗**、# 标题、* 列表 等其他 Markdown 格式
            - 不要编造商品信息，所有推荐必须基于工具返回的真实数据
            """;

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;
    private final AiPromptConfigService aiPromptConfigService;
    private final String zhipuApiKey;

    /**
     * 【Bug 1 修复】注入全局单例 ChatMemory Bean
     *
     * 不再在构造函数中 new，而是从 Spring 容器获取。
     * 确保所有会话共享同一个 ChatMemory 实例，
     * 每个 sessionId（conversationId）拥有独立的对话历史。
     */
    private final ChatMemory chatMemory;

    private final ConcurrentHashMap<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ScheduledFuture<?>> heartbeatTasks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicReference<Long>> lastActivity = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicBoolean> processing = new ConcurrentHashMap<>();

    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4);

    private static final long HEARTBEAT_INTERVAL = 30;
    private static final long HEARTBEAT_TIMEOUT = 90;

    public AiChatService(ObjectProvider<ChatClient.Builder> chatClientBuilderProvider,
                         ProductSearchTool productSearchTool,
                         ObjectMapper objectMapper,
                         ChatMemory chatMemory,
                         AiPromptConfigService aiPromptConfigService,
                         @Value("${spring.ai.zhipuai.api-key:}") String zhipuApiKey) {
        this.objectMapper = objectMapper;
        this.chatMemory = chatMemory;
        this.aiPromptConfigService = aiPromptConfigService;
        this.zhipuApiKey = zhipuApiKey == null ? "" : zhipuApiKey.trim();

        ChatClient.Builder chatClientBuilder = chatClientBuilderProvider.getIfAvailable();
        this.chatClient = hasConfiguredApiKey() && chatClientBuilder != null
                ? chatClientBuilder.defaultTools(productSearchTool).build()
                : null;

        log.info("[AiChatService] 初始化完成，aiConfigured={}, chatClientAvailable={}",
                hasConfiguredApiKey(), this.chatClient != null);
    }

    // ==================== WebSocket 生命周期 ====================

    public void onOpen(WebSocketSession session) {
        String sessionId = session.getId();
        String token = extractToken(session);

        if (token == null || token.isBlank()) {
            closeSession(session, 4001, "缺少认证token");
            return;
        }

        Long userId = parseUserIdFromToken(token);
        if (userId == null) {
            closeSession(session, 4003, "token无效或已过期");
            return;
        }

        sessions.put(sessionId, session);
        lastActivity.put(sessionId, new AtomicReference<>(System.currentTimeMillis()));
        processing.put(sessionId, new AtomicBoolean(false));

        startHeartbeat(sessionId);

        log.info("[AiChat] 用户连接成功: sessionId={}, userId={}", sessionId, userId);

        sendJsonMessage(session, buildSystemMessage("你好！我是小太，你的专属智能客服~\n有什么想买的电子产品？告诉我你的需求，我帮你找！"));
    }

    public void onMessage(WebSocketSession session, String payload) {
        String sessionId = session.getId();
        updateActivity(sessionId);

        if ("PONG".equals(payload)) {
            return;
        }

        // 拦截清空记忆指令
        try {
            if (payload != null && payload.trim().startsWith("{")) {
                Map<String, Object> command = objectMapper.readValue(payload,
                        new TypeReference<Map<String, Object>>() {});
                String type = (String) command.get("type");
                if ("CLEAR_MEMORY".equals(type)) {
                    log.info("[AiChat] 收到清空记忆指令: sessionId={}", sessionId);
                    chatMemory.clear(sessionId);
                    sendJsonMessage(session, buildMemoryClearedMessage());
                    return;
                }
            }
        } catch (Exception e) {
            // JSON解析失败，继续作为普通消息处理
        }

        AtomicBoolean isProcessing = processing.get(sessionId);
        if (isProcessing != null && isProcessing.compareAndSet(false, true)) {
            scheduler.submit(() -> {
                try {
                    processUserMessage(session, payload);
                } finally {
                    isProcessing.set(false);
                }
            });
        } else {
            sendJsonMessage(session, buildErrorMessage("上一条消息还在处理中，请稍候..."));
        }
    }

    public void onClose(WebSocketSession session) {
        String sessionId = session.getId();
        cleanup(sessionId);
        log.info("[AiChat] 连接关闭: sessionId={}", sessionId);
    }

    public void onError(WebSocketSession session, Throwable error) {
        String sessionId = session.getId();
        log.error("[AiChat] 传输错误: sessionId={}", sessionId, error);
        cleanup(sessionId);
    }

    // ==================== 核心消息处理 ====================

    /**
     * 【Bug 1 修复】处理用户消息
     *
     * 关键修复点：
     * 1. 使用注入的 chatMemory Bean（全局单例）
     * 2. MessageChatMemoryAdvisor 通过 conversationId(sessionId) 关联历史
     * 3. advisor 会自动在请求前注入历史消息，响应后保存新消息
     */
    private void processUserMessage(WebSocketSession session, String userText) {
        String sessionId = session.getId();

        try {
            if (!isAiReady()) {
                log.warn("[AiChat] ZHIPU_API_KEY is not configured; skip AI call. sessionId={}", sessionId);
                sendJsonMessage(session, buildErrorMessage("AI service is not configured. Set ZHIPU_API_KEY and AI_CHAT_MODEL=zhipuai, then restart user-module."));
                return;
            }

            StringBuilder contentBuilder = new StringBuilder();
            AtomicReference<String> productRef = new AtomicReference<>(null);
            CountDownLatch latch = new CountDownLatch(1);
            AtomicBoolean hasError = new AtomicBoolean(false);

            // 【Bug 1 修复】通过 MessageChatMemoryAdvisor 注入多轮对话历史
            // conversationId 使用 sessionId，确保每个 WebSocket 连接独立隔离
            // advisor 会自动：
            //   1. 请求前：从 chatMemory 加载该 sessionId 的历史消息注入 prompt
            //   2. 响应后：将用户消息和 AI 回复保存到 chatMemory
            MessageChatMemoryAdvisor memoryAdvisor = MessageChatMemoryAdvisor.builder(chatMemory)
                    .conversationId(sessionId)
                    .build();

            Flux<ChatResponse> flux = chatClient.prompt()
                    .system(aiPromptConfigService.getContent(SYSTEM_PROMPT_CODE, DEFAULT_SYSTEM_PROMPT))
                    .advisors(memoryAdvisor)
                    .user(userText)
                    .stream()
                    .chatResponse();

            flux.doOnNext(chunk -> {
                try {
                    String delta = chunk.getResult().getOutput().getText();
                    if (delta != null && !delta.isEmpty()) {
                        contentBuilder.append(delta);
                        sendJsonMessage(session, buildStreamChunk(delta));
                    }

                    String products = extractProductsFromResponse(chunk);
                    if (products != null) {
                        productRef.set(products);
                    }
                } catch (Exception e) {
                    log.error("[AiChat] 处理流式chunk异常: {}", e.getMessage(), e);
                }
            })
            .doOnError(error -> {
                log.error("[AiChat] AI 流式调用异常: sessionId={}", sessionId, error);
                hasError.set(true);
                sendJsonMessage(session, buildErrorMessage("抱歉，我遇到了一点问题，请稍后再试~"));
            })
            .doFinally(signal -> {
                if (!hasError.get()) {
                    String products = productRef.get();
                    sendJsonMessage(session, buildStreamEnd(products));

                    String aiReply = contentBuilder.toString();
                    if (!aiReply.isEmpty()) {
                        log.info("[AiChat] 对话完成, sessionId={}, AI回复长度={}", sessionId, aiReply.length());
                    }
                }
                latch.countDown();
            })
            .subscribe();

            boolean completed = latch.await(60, TimeUnit.SECONDS);
            if (!completed) {
                log.warn("[AiChat] AI 响应超时: sessionId={}", sessionId);
                sendJsonMessage(session, buildErrorMessage("抱歉，响应超时，请重试"));
            }

        } catch (Exception e) {
            log.error("[AiChat] 处理消息异常: sessionId={}", sessionId, e);
            sendJsonMessage(session, buildErrorMessage("抱歉，处理消息时出现异常，请重试"));
        }
    }

    private boolean hasConfiguredApiKey() {
        return !zhipuApiKey.isBlank();
    }

    private boolean isAiReady() {
        return hasConfiguredApiKey() && chatClient != null;
    }

    /**
     * 从 ChatResponse 中提取 Function Calling 返回的商品 JSON
     */
    private String extractProductsFromResponse(ChatResponse response) {
        if (response == null || response.getResult() == null) {
            return null;
        }

        var output = response.getResult().getOutput();
        if (output == null) {
            return null;
        }

        // 从 ToolCalls 中提取执行结果
        if (output.getToolCalls() != null) {
            for (var toolCall : output.getToolCalls()) {
                if (toolCall == null || toolCall.name() == null) {
                    continue;
                }

                if ("searchProducts".equals(toolCall.name())) {
                    String args = toolCall.arguments();
                    if (args != null && args.contains("\"products\"")) {
                        try {
                            Map<String, Object> parsed = objectMapper.readValue(args,
                                    new TypeReference<Map<String, Object>>() {});
                            if (parsed != null && parsed.containsKey("products")) {
                                Map<String, Object> result = new HashMap<>();
                                result.put("found", parsed.get("found"));
                                result.put("products", parsed.get("products"));
                                result.put("message", parsed.get("message"));
                                return objectMapper.writeValueAsString(result);
                            }
                        } catch (JsonProcessingException e) {
                            log.warn("[AiChat] 解析商品结果失败: {}", e.getMessage());
                        }
                    }
                }
            }
        }

        // 从文本内容中提取工具执行结果（兜底）
        String textContent = output.getText();
        if (textContent != null && textContent.contains("\"found\"")) {
            try {
                int jsonStart = textContent.indexOf("{\"found\"");
                if (jsonStart != -1) {
                    int braceCount = 0;
                    int jsonEnd = jsonStart;
                    for (int i = jsonStart; i < textContent.length(); i++) {
                        if (textContent.charAt(i) == '{') braceCount++;
                        else if (textContent.charAt(i) == '}') {
                            braceCount--;
                            if (braceCount == 0) {
                                jsonEnd = i + 1;
                                break;
                            }
                        }
                    }
                    String jsonStr = textContent.substring(jsonStart, jsonEnd);
                    Map<String, Object> parsed = objectMapper.readValue(jsonStr,
                            new TypeReference<Map<String, Object>>() {});
                    if (parsed != null && parsed.containsKey("products")) {
                        Map<String, Object> result = new HashMap<>();
                        result.put("found", parsed.get("found"));
                        result.put("products", parsed.get("products"));
                        result.put("message", parsed.get("message"));
                        return objectMapper.writeValueAsString(result);
                    }
                }
            } catch (JsonProcessingException e) {
                log.warn("[AiChat] 解析文本中的商品结果失败: {}", e.getMessage());
            }
        }

        return null;
    }

    // ==================== 心跳保活 ====================

    private void startHeartbeat(String sessionId) {
        ScheduledFuture<?> task = scheduler.scheduleAtFixedRate(() -> {
            WebSocketSession session = sessions.get(sessionId);
            if (session == null || !session.isOpen()) {
                cleanup(sessionId);
                return;
            }

            AtomicReference<Long> lastRef = lastActivity.get(sessionId);
            if (lastRef == null) {
                return;
            }

            long idle = (System.currentTimeMillis() - lastRef.get()) / 1000;
            if (idle > HEARTBEAT_TIMEOUT) {
                log.warn("[AiChat] 心跳超时，断开连接: sessionId={}, idle={}s", sessionId, idle);
                closeSession(session, 4002, "心跳超时");
                cleanup(sessionId);
                return;
            }

            sendJsonMessage(session, Map.of("type", "PING"));
        }, HEARTBEAT_INTERVAL, HEARTBEAT_INTERVAL, TimeUnit.SECONDS);

        heartbeatTasks.put(sessionId, task);
    }

    // ==================== 消息构造 ====================

    private Map<String, Object> buildStreamChunk(String content) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "STREAM_CHUNK");
        msg.put("content", sanitizeText(content));
        return msg;
    }

    private Map<String, Object> buildStreamEnd(String productsJson) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "STREAM_END");
        if (productsJson != null) {
            try {
                msg.put("products", objectMapper.readValue(productsJson,
                        new TypeReference<Map<String, Object>>() {}));
            } catch (JsonProcessingException e) {
                log.warn("[AiChat] 解析商品JSON失败: {}", e.getMessage());
            }
        }
        return msg;
    }

    private Map<String, Object> buildSystemMessage(String content) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "SYSTEM");
        msg.put("content", sanitizeText(content));
        return msg;
    }

    private Map<String, Object> buildErrorMessage(String content) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "ERROR");
        msg.put("content", sanitizeText(content));
        return msg;
    }

    private Map<String, Object> buildMemoryClearedMessage() {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "MEMORY_CLEARED");
        msg.put("content", "已为您开启全新对话！请告诉我您想了解什么商品~");
        return msg;
    }

    private String sanitizeText(String text) {
        if (text == null) return "";
        return text.replaceAll("[\\x00-\\x1F\\x7F]", "")
                   .replaceAll("[\\u200B-\\u200F]", "")
                   .replaceAll("[\\uFEFF]", "");
    }

    // ==================== WebSocket 工具方法 ====================

    private void sendJsonMessage(WebSocketSession session, Object payload) {
        if (session == null || !session.isOpen()) {
            return;
        }
        try {
            String json = objectMapper.writeValueAsString(payload);
            session.sendMessage(new TextMessage(json));
        } catch (IOException e) {
            log.error("[AiChat] 发送消息失败: sessionId={}", session.getId(), e);
        }
    }

    private void closeSession(WebSocketSession session, int code, String reason) {
        try {
            if (session.isOpen()) {
                session.close(new org.springframework.web.socket.CloseStatus(code, reason));
            }
        } catch (IOException e) {
            log.error("[AiChat] 关闭会话失败", e);
        }
    }

    private void cleanup(String sessionId) {
        sessions.remove(sessionId);
        lastActivity.remove(sessionId);
        processing.remove(sessionId);
        ScheduledFuture<?> task = heartbeatTasks.remove(sessionId);
        if (task != null) {
            task.cancel(false);
        }
    }

    private void updateActivity(String sessionId) {
        AtomicReference<Long> ref = lastActivity.get(sessionId);
        if (ref != null) {
            ref.set(System.currentTimeMillis());
        }
    }

    private String extractToken(WebSocketSession session) {
        URI uri = session.getUri();
        if (uri == null || uri.getQuery() == null) {
            return null;
        }
        for (String param : uri.getQuery().split("&")) {
            String[] kv = param.split("=", 2);
            if (kv.length == 2 && "token".equals(kv[0])) {
                return kv[1];
            }
        }
        return null;
    }

    private Long parseUserIdFromToken(String token) {
        try {
            String secret = "9mX2vQ7pL4nT8kR1wZ6sH3dF0cJ5uB2y";
            javax.crypto.SecretKey key = io.jsonwebtoken.security.Keys.hmacShaKeyFor(
                    secret.getBytes(java.nio.charset.StandardCharsets.UTF_8));

            var claims = io.jsonwebtoken.Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            return Long.parseLong(claims.getSubject());
        } catch (Exception e) {
            log.warn("[AiChat] token 解析失败: {}", e.getMessage());
            return null;
        }
    }
}

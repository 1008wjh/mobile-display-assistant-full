package com.mobile.assistant.common.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mobile.assistant.common.ai.entity.AiPromptConfig;
import com.mobile.assistant.common.ai.mapper.AiPromptConfigMapper;
import com.mobile.assistant.common.ai.service.AiPromptConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiPromptConfigServiceImpl implements AiPromptConfigService {

    private final AiPromptConfigMapper aiPromptConfigMapper;

    @Value("${ai.prompt.cache-ttl-seconds:60}")
    private long cacheTtlSeconds;

    private final Map<String, String> contentCache = new ConcurrentHashMap<>();
    private final Map<String, Long> loadedAtCache = new ConcurrentHashMap<>();

    @Override
    public String getContent(String code, String defaultContent) {
        if (code == null || code.isBlank()) {
            return defaultContent;
        }

        long now = System.currentTimeMillis();
        Long loadedAt = loadedAtCache.get(code);
        if (loadedAt == null || now - loadedAt > cacheTtlSeconds * 1000) {
            loadOne(code);
        }

        String content = contentCache.get(code);
        return content == null || content.isBlank() ? defaultContent : content;
    }

    @Override
    public void refreshCache() {
        contentCache.clear();
        loadedAtCache.clear();
        log.info("[AiPromptConfig] cache cleared");
    }

    private void loadOne(String code) {
        try {
            AiPromptConfig config = aiPromptConfigMapper.selectOne(
                    new LambdaQueryWrapper<AiPromptConfig>()
                            .eq(AiPromptConfig::getCode, code)
                            .eq(AiPromptConfig::getStatus, 1)
                            .orderByDesc(AiPromptConfig::getVersion)
                            .orderByDesc(AiPromptConfig::getUpdatedAt)
                            .last("LIMIT 1")
            );

            if (config != null && config.getContent() != null && !config.getContent().isBlank()) {
                contentCache.put(code, config.getContent());
            } else {
                contentCache.remove(code);
            }
            loadedAtCache.put(code, System.currentTimeMillis());
        } catch (Exception e) {
            log.warn("[AiPromptConfig] failed to load config: code={}", code, e);
            loadedAtCache.put(code, System.currentTimeMillis());
        }
    }
}

package com.mobile.assistant.common.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mobile.assistant.common.im.entity.ImSensitiveWord;
import com.mobile.assistant.common.im.enums.SensitiveWordLevelEnum;
import com.mobile.assistant.common.im.mapper.ImSensitiveWordMapper;
import com.mobile.assistant.common.im.service.ImSensitiveWordService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImSensitiveWordServiceImpl implements ImSensitiveWordService {

    private final ImSensitiveWordMapper sensitiveWordMapper;

    @Value("${tencent.im.sensitive-word.enabled:true}")
    private boolean sensitiveWordEnabled;

    @Value("${tencent.im.sensitive-word.replacement:***}")
    private String replacement;

    /**
     * 违禁词缓存: word -> ImSensitiveWord
     */
    private volatile Map<String, ImSensitiveWord> sensitiveWordCache = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        refreshCache();
        log.info("[敏感词服务] 初始化完成，加载违禁词 {} 个", sensitiveWordCache.size());
    }

    @Override
    public void refreshCache() {
        LambdaQueryWrapper<ImSensitiveWord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ImSensitiveWord::getStatus, 1);

        List<ImSensitiveWord> words = sensitiveWordMapper.selectList(wrapper);

        Map<String, ImSensitiveWord> newCache = words.stream()
            .collect(Collectors.toMap(
                ImSensitiveWord::getWord,
                word -> word,
                (existing, replacement) -> existing
            ));

        this.sensitiveWordCache = newCache;
        log.info("[敏感词服务] 缓存刷新完成，当前违禁词数量: {}", newCache.size());
    }

    @Override
    public boolean containsSensitiveWord(String content) {
        if (!sensitiveWordEnabled || content == null || content.isEmpty()) {
            return false;
        }

        String lowerContent = content.toLowerCase();
        for (String word : sensitiveWordCache.keySet()) {
            if (lowerContent.contains(word.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String detectAndReplace(String content) {
        if (!sensitiveWordEnabled || content == null || content.isEmpty()) {
            return content;
        }

        String result = content;
        for (Map.Entry<String, ImSensitiveWord> entry : sensitiveWordCache.entrySet()) {
            String word = entry.getKey();
            ImSensitiveWord sensitiveWord = entry.getValue();

            // 根据敏感级别处理
            if (sensitiveWord.getLevel().equals(SensitiveWordLevelEnum.REPLACE.getCode())
                    || sensitiveWord.getLevel().equals(SensitiveWordLevelEnum.BLOCK.getCode())) {
                String replacementWord = sensitiveWord.getReplacement() != null
                    ? sensitiveWord.getReplacement()
                    : this.replacement;
                result = Pattern.compile(Pattern.quote(word), Pattern.CASE_INSENSITIVE)
                        .matcher(result)
                        .replaceAll(replacementWord);
            }
        }

        return result;
    }

    @Override
    public List<String> getAllSensitiveWords() {
        return new ArrayList<>(sensitiveWordCache.keySet());
    }
}

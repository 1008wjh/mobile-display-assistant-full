package com.mobile.assistant.common.ai.service;

public interface AiPromptConfigService {
    String getContent(String code, String defaultContent);

    void refreshCache();
}

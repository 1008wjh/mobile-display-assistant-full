package com.mobile.assistant.common.im.service;

import java.util.List;

public interface ImSensitiveWordService {

    /**
     * 检测文本中是否包含违禁词
     * @param content 待检测文本
     * @return 是否包含违禁词
     */
    boolean containsSensitiveWord(String content);

    /**
     * 检测并替换违禁词
     * @param content 待检测文本
     * @return 替换后的文本
     */
    String detectAndReplace(String content);

    /**
     * 获取所有违禁词列表
     * @return 违禁词列表
     */
    List<String> getAllSensitiveWords();

    /**
     * 刷新违禁词缓存
     */
    void refreshCache();
}

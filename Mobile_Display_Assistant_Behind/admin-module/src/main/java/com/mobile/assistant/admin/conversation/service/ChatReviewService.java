package com.mobile.assistant.admin.conversation.service;

import com.mobile.assistant.common.pagination.PageResponse;

import java.util.List;
import java.util.Map;

public interface ChatReviewService {
    PageResponse<Map<String, Object>> list(int page, int limit, String keyword);
    Map<String, Object> detail(Long conversationId);
    List<Map<String, Object>> messages(Long conversationId);
    void flag(Long conversationId, String reason);
    void unflag(Long conversationId);
    PageResponse<Map<String, Object>> search(String keyword, int page, int limit);
}

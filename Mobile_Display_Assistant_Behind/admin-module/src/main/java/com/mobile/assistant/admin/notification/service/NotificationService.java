package com.mobile.assistant.admin.notification.service;

import com.mobile.assistant.common.pagination.PageResponse;

import java.util.Map;

public interface NotificationService {
    PageResponse<Map<String, Object>> list(int page, int limit);
    void markRead(Long id);
    void markAllRead();
    long unreadCount();
}

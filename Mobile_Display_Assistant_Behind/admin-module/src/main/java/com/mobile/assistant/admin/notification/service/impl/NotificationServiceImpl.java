package com.mobile.assistant.admin.notification.service.impl;

import com.mobile.assistant.admin.config.AdminContext;
import com.mobile.assistant.admin.notification.service.NotificationService;
import com.mobile.assistant.common.pagination.PageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public PageResponse<Map<String, Object>> list(int page, int limit) {
        int offset = (page - 1) * limit;

        int total = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM notification_logs WHERE receiver_type = 'admin' ORDER BY created_at DESC",
                Integer.class);

        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                "SELECT id, event_type AS eventType, title, content, status, created_at AS createdAt FROM notification_logs WHERE receiver_type = 'admin' ORDER BY created_at DESC LIMIT ? OFFSET ?",
                limit, offset);

        return PageResponse.of((long) total, list);
    }

    @Override
    public void markRead(Long id) {
        jdbcTemplate.update("UPDATE notification_logs SET status = 1 WHERE id = ? AND receiver_type = 'admin'", id);
    }

    @Override
    public void markAllRead() {
        jdbcTemplate.update("UPDATE notification_logs SET status = 1 WHERE receiver_type = 'admin' AND status = 0");
    }

    @Override
    public long unreadCount() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM notification_logs WHERE receiver_type = 'admin' AND status = 0", Long.class);
        return count != null ? count : 0;
    }
}

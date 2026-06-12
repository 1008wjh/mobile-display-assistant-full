package com.mobile.assistant.admin.audit.service;

import com.mobile.assistant.common.pagination.PageResponse;

import java.util.List;
import java.util.Map;

public interface AuditService {
    PageResponse<Map<String, Object>> pendingList(int page, int limit);
    PageResponse<Map<String, Object>> listedList(int page, int limit);
    Map<String, Object> detail(Long id);
    void approve(Long id);
    void reject(Long id, String reason);
    void batchApprove(List<Long> ids);
    void forceOffline(Long id, String reason);
    void batchForceOffline(List<Long> ids, String reason);
}

package com.mobile.assistant.admin.log.service;

public interface AuditLogService {
    void record(Long operatorId, String operatorRole, String action, String targetType, Long targetId, String detail, String ipAddress);
}

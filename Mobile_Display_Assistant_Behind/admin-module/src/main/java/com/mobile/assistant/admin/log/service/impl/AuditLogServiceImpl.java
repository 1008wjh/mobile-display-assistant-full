package com.mobile.assistant.admin.log.service.impl;

import com.mobile.assistant.admin.entity.AuditLog;
import com.mobile.assistant.admin.mapper.AuditLogMapper;
import com.mobile.assistant.admin.log.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogMapper auditLogMapper;

    @Override
    public void record(Long operatorId, String operatorRole, String action, String targetType, Long targetId, String detail, String ipAddress) {
        AuditLog auditLog = new AuditLog();
        auditLog.setOperatorId(operatorId);
        auditLog.setOperatorRole(operatorRole);
        auditLog.setAction(action);
        auditLog.setTargetType(targetType);
        auditLog.setTargetId(targetId);
        auditLog.setDetail(detail);
        auditLog.setIpAddress(ipAddress);
        auditLogMapper.insert(auditLog);
        log.debug("[AUDIT] action={}, operator={}, target={}/{}, detail={}", action, operatorId, targetType, targetId, detail);
    }
}

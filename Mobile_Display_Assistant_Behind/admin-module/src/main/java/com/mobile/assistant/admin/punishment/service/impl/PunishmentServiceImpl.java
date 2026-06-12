package com.mobile.assistant.admin.punishment.service.impl;

import com.mobile.assistant.admin.config.AdminContext;
import com.mobile.assistant.admin.log.service.AuditLogService;
import com.mobile.assistant.admin.punishment.service.PunishmentService;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.result.ResultCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PunishmentServiceImpl implements PunishmentService {

    private final JdbcTemplate jdbcTemplate;
    private final AuditLogService auditLogService;

    @Override
    @Transactional
    public void unban(Long id, String targetType) {
        if (!AdminContext.isSuperAdmin()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "暂无操作权限");
        }

        long operatorId = AdminContext.requiredAdminId();

        Integer status = jdbcTemplate.queryForObject(
                "SELECT status FROM users WHERE id = ?", Integer.class, id);
        if (status == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账号不存在");
        }
        if (status != 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该账号未被封禁");
        }

        jdbcTemplate.update("UPDATE users SET status = 1 WHERE id = ?", id);

        auditLogService.record(operatorId, AdminContext.getRole(), "unban", targetType, id, null, null);

        log.info("[PUNISH] 解封成功, targetId={}, targetType={}, operatorId={}", id, targetType, operatorId);
    }
}

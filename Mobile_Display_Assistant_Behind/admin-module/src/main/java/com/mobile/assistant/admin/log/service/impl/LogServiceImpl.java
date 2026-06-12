package com.mobile.assistant.admin.log.service.impl;

import com.mobile.assistant.admin.config.AdminContext;
import com.mobile.assistant.admin.log.service.LogService;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.ResultCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class LogServiceImpl implements LogService {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public PageResponse<Map<String, Object>> list(int page, int limit) {
        if (!AdminContext.isSuperAdmin()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "暂无操作权限");
        }

        int offset = (page - 1) * limit;
        int total = jdbcTemplate.queryForObject("SELECT COUNT(1) FROM audit_logs", Integer.class);
        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                "SELECT id, operator_id AS operatorId, operator_role AS operatorRole, action, target_type AS targetType, target_id AS targetId, detail, ip_address AS ipAddress, created_at AS createdAt FROM audit_logs ORDER BY created_at DESC LIMIT ? OFFSET ?",
                limit, offset);

        return PageResponse.of((long) total, list);
    }

    @Override
    public Map<String, Object> detail(Long id) {
        if (!AdminContext.isSuperAdmin()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "暂无操作权限");
        }

        return jdbcTemplate.queryForMap(
                "SELECT id, operator_id AS operatorId, operator_role AS operatorRole, action, target_type AS targetType, target_id AS targetId, detail, ip_address AS ipAddress, created_at AS createdAt FROM audit_logs WHERE id = ?",
                id);
    }
}

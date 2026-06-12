package com.mobile.assistant.admin.recheck.service.impl;

import com.mobile.assistant.admin.config.AdminContext;
import com.mobile.assistant.admin.log.service.AuditLogService;
import com.mobile.assistant.admin.recheck.service.RecheckService;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.ResultCode;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RecheckServiceImpl implements RecheckService {

    private static final List<String> EXCLUDED_ACTIONS = List.of(
            "login", "login_failed", "create_admin", "update_admin",
            "toggle_admin_status", "reset_admin_password",
            "rollback_operation", "modify_operation"
    );

    private static final Map<String, String> ACTION_LABELS = new LinkedHashMap<>();

    static {
        ACTION_LABELS.put("approve_phone", "商品审核通过");
        ACTION_LABELS.put("reject_phone", "商品审核拒绝");
        ACTION_LABELS.put("force_offline_phone", "商品强制下架");
        ACTION_LABELS.put("delist_product", "商品下架");
        ACTION_LABELS.put("approve_merchant_application", "入驻通过");
        ACTION_LABELS.put("approve_shop_info_update", "店铺信息通过");
        ACTION_LABELS.put("reject_merchant_application", "入驻拒绝");
        ACTION_LABELS.put("reject_shop_info_update", "店铺信息拒绝");
        ACTION_LABELS.put("warn_user", "警告用户");
        ACTION_LABELS.put("ban_user", "封禁用户");
        ACTION_LABELS.put("unban", "解封");
        ACTION_LABELS.put("warn_merchant", "警告商家");
        ACTION_LABELS.put("ban_merchant", "封禁商家");
        ACTION_LABELS.put("flag_conversation", "标记违规会话");
    }

    private final JdbcTemplate jdbcTemplate;
    private final AuditLogService auditLogService;

    @Override
    public PageResponse<Map<String, Object>> list(String action, Integer recheckStatus, int page, int limit) {
        requireSuperAdmin();

        int offset = (page - 1) * limit;
        List<Object> params = new ArrayList<>();
        String where = buildWhere(action, recheckStatus, params);

        Integer total = jdbcTemplate.queryForObject("SELECT COUNT(1) FROM audit_logs " + where,
                Integer.class, params.toArray());

        List<Object> listParams = new ArrayList<>(params);
        listParams.add(limit);
        listParams.add(offset);
        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                "SELECT id, operator_id AS operatorId, operator_role AS operatorRole, action, " +
                        "target_type AS targetType, target_id AS targetId, detail, ip_address AS ipAddress, " +
                        "created_at AS createdAt, recheck_status AS recheckStatus, recheck_remark AS recheckRemark, " +
                        "rechecked_by AS recheckedBy, rechecked_at AS recheckedAt " +
                        "FROM audit_logs " + where + " ORDER BY created_at DESC LIMIT ? OFFSET ?",
                listParams.toArray());

        return PageResponse.of(total == null ? 0L : total.longValue(), list);
    }

    @Override
    public Map<String, Object> detail(Long id) {
        requireSuperAdmin();
        return loadLog(id);
    }

    @Override
    @Transactional
    public void rollback(Long id, String remark) {
        requireSuperAdmin();
        Map<String, Object> log = loadLog(id);
        ensurePending(log);

        rollbackTarget(log);
        markRechecked(id, 1, remark);
        auditLogService.record(AdminContext.requiredAdminId(), AdminContext.getRole(),
                "rollback_operation", asString(log.get("targetType")), asLong(log.get("targetId")),
                "auditLogId=" + id + ", " + remark, null);
    }

    @Override
    @Transactional
    public void modify(Long id, String newDetail, String remark) {
        requireSuperAdmin();
        Map<String, Object> log = loadLog(id);
        ensurePending(log);

        modifyTargetDetail(log, newDetail);
        jdbcTemplate.update("UPDATE audit_logs SET detail = ? WHERE id = ?", newDetail, id);
        markRechecked(id, 2, remark);
        auditLogService.record(AdminContext.requiredAdminId(), AdminContext.getRole(),
                "modify_operation", asString(log.get("targetType")), asLong(log.get("targetId")),
                "auditLogId=" + id + ", " + remark, null);
    }

    @Override
    public List<Map<String, String>> actions() {
        requireSuperAdmin();
        return ACTION_LABELS.entrySet().stream()
                .map(entry -> Map.of("value", entry.getKey(), "label", entry.getValue()))
                .toList();
    }

    private String buildWhere(String action, Integer recheckStatus, List<Object> params) {
        StringBuilder where = new StringBuilder("WHERE action NOT IN (");
        where.append("?,".repeat(EXCLUDED_ACTIONS.size()));
        where.setLength(where.length() - 1);
        where.append(")");
        params.addAll(EXCLUDED_ACTIONS);

        if (action != null && !action.isBlank()) {
            where.append(" AND action = ?");
            params.add(action.trim());
        }
        if (recheckStatus != null) {
            where.append(" AND recheck_status = ?");
            params.add(recheckStatus);
        }
        return where.toString();
    }

    private Map<String, Object> loadLog(Long id) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, operator_id AS operatorId, operator_role AS operatorRole, action, " +
                        "target_type AS targetType, target_id AS targetId, detail, ip_address AS ipAddress, " +
                        "created_at AS createdAt, recheck_status AS recheckStatus, recheck_remark AS recheckRemark, " +
                        "rechecked_by AS recheckedBy, rechecked_at AS recheckedAt " +
                        "FROM audit_logs WHERE id = ?",
                id);
        if (rows.isEmpty()) {
            throw new BusinessException(ResultCode.NOT_FOUND, "操作日志不存在");
        }
        return rows.get(0);
    }

    private void ensurePending(Map<String, Object> log) {
        Integer status = asInteger(log.get("recheckStatus"));
        if (status != null && status != 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该记录已完成复核");
        }
    }

    private void rollbackTarget(Map<String, Object> log) {
        String action = asString(log.get("action"));
        Long targetId = asLong(log.get("targetId"));
        if (targetId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该操作没有可回退目标");
        }

        switch (action) {
            case "approve_phone", "reject_phone" ->
                    jdbcTemplate.update("UPDATE merchant_offer SET status = 4, reject_reason = NULL, reviewed_by = NULL, reviewed_at = NULL WHERE id = ?", targetId);
            case "force_offline_phone", "delist_product" ->
                    jdbcTemplate.update("UPDATE merchant_offer SET status = 1, reject_reason = NULL WHERE id = ?", targetId);
            case "reject_merchant_application", "reject_shop_info_update" ->
                    jdbcTemplate.update("UPDATE merchant_applications SET status = 1, reject_reason = NULL, reviewed_by = NULL, reviewed_at = NULL WHERE id = ?", targetId);
            case "ban_user", "ban_merchant" ->
                    jdbcTemplate.update("UPDATE users SET status = 1 WHERE id = ?", targetId);
            case "warn_user" -> deleteLatestPunishment("user", targetId);
            case "warn_merchant" -> deleteLatestPunishment("merchant", targetId);
            case "flag_conversation" -> {
                jdbcTemplate.update("UPDATE im_conversation SET status = 0 WHERE id = ?", targetId);
                deleteLatestPunishment("conversation", targetId);
            }
            default -> throw new BusinessException(ResultCode.BAD_REQUEST, "该操作缺少历史快照，不能自动回退");
        }
    }

    private void modifyTargetDetail(Map<String, Object> log, String newDetail) {
        String action = asString(log.get("action"));
        Long targetId = asLong(log.get("targetId"));
        if (targetId == null) return;

        switch (action) {
            case "reject_phone", "force_offline_phone", "delist_product" ->
                    jdbcTemplate.update("UPDATE merchant_offer SET reject_reason = ? WHERE id = ?", newDetail, targetId);
            case "reject_merchant_application", "reject_shop_info_update" ->
                    jdbcTemplate.update("UPDATE merchant_applications SET reject_reason = ? WHERE id = ?", newDetail, targetId);
            case "warn_user", "ban_user" -> updateLatestPunishment("user", targetId, newDetail);
            case "warn_merchant", "ban_merchant" -> updateLatestPunishment("merchant", targetId, newDetail);
            case "flag_conversation" -> updateLatestPunishment("conversation", targetId, newDetail);
            default -> {
                // Some audit actions have no mutable business reason. The audit detail itself is still updated below.
            }
        }
    }

    private void deleteLatestPunishment(String targetType, Long targetId) {
        jdbcTemplate.update(
                "DELETE FROM punishment_records WHERE id = (" +
                        "SELECT id FROM (SELECT id FROM punishment_records WHERE target_type = ? AND target_id = ? ORDER BY created_at DESC LIMIT 1) t" +
                        ")",
                targetType, targetId);
    }

    private void updateLatestPunishment(String targetType, Long targetId, String reason) {
        jdbcTemplate.update(
                "UPDATE punishment_records SET reason = ? WHERE id = (" +
                        "SELECT id FROM (SELECT id FROM punishment_records WHERE target_type = ? AND target_id = ? ORDER BY created_at DESC LIMIT 1) t" +
                        ")",
                reason, targetType, targetId);
    }

    private void markRechecked(Long id, int status, String remark) {
        jdbcTemplate.update(
                "UPDATE audit_logs SET recheck_status = ?, recheck_remark = ?, rechecked_by = ?, rechecked_at = NOW() WHERE id = ?",
                status, remark, AdminContext.requiredAdminId(), id);
    }

    private void requireSuperAdmin() {
        if (!AdminContext.isSuperAdmin()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "暂无操作权限");
        }
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Long asLong(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }

    private Integer asInteger(Object value) {
        return value instanceof Number number ? number.intValue() : null;
    }
}

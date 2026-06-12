package com.mobile.assistant.admin.user.service.impl;

import com.mobile.assistant.admin.config.AdminContext;
import com.mobile.assistant.admin.entity.NotificationLog;
import com.mobile.assistant.admin.entity.PunishmentRecord;
import com.mobile.assistant.admin.log.service.AuditLogService;
import com.mobile.assistant.admin.mapper.NotificationLogMapper;
import com.mobile.assistant.admin.mapper.PunishmentRecordMapper;
import com.mobile.assistant.admin.user.service.UserService;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.ResultCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final JdbcTemplate jdbcTemplate;
    private final PunishmentRecordMapper punishmentRecordMapper;
    private final NotificationLogMapper notificationLogMapper;
    private final AuditLogService auditLogService;

    private static final String BASE_SELECT =
            "SELECT u.id, u.nickname, u.avatar, u.phone, u.role, u.status, " +
                    "u.bio, u.disable_reason AS disableReason, " +
                    "u.created_at AS createdAt, u.updated_at AS updatedAt, " +
                    "(SELECT COUNT(1) FROM conversations c WHERE c.user_id = u.id OR c.merchant_id = u.id) AS conversationCount, " +
                    "(SELECT COUNT(1) FROM orders o WHERE o.buyer_id = u.id) AS buyOrderCount, " +
                    "(SELECT COUNT(1) FROM merchant_offer mo WHERE mo.seller_id = u.id AND mo.is_deleted = 0) AS sellPhoneCount, " +
                    "(SELECT COUNT(1) FROM punishment_records p WHERE p.target_type = 'user' AND p.target_id = u.id) AS punishmentCount, " +
                    "(SELECT ma.shop_name FROM merchant_applications ma WHERE ma.user_id = u.id AND ma.status = 1 ORDER BY ma.id DESC LIMIT 1) AS shopName " +
                    "FROM users u ";

    @Override
    public PageResponse<Map<String, Object>> list(String keyword, Integer status, String role, int page, int limit) {
        int offset = (page - 1) * limit;
        StringBuilder where = new StringBuilder(" WHERE u.is_deleted = 0");
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim() + "%";
            where.append(" AND (u.nickname LIKE ? OR u.phone LIKE ? OR u.openid LIKE ?)");
            args.add(like); args.add(like); args.add(like);
        }
        if (status != null) {
            where.append(" AND u.status = ?");
            args.add(status);
        }
        if (role != null && !role.isBlank()) {
            where.append(" AND u.role = ?");
            args.add(role);
        }

        String countSql = "SELECT COUNT(1) FROM users u" + where;
        Integer total = jdbcTemplate.queryForObject(countSql, Integer.class, args.toArray());
        if (total == null) total = 0;

        String listSql = BASE_SELECT + where + " ORDER BY u.id DESC LIMIT ? OFFSET ?";
        args.add(limit);
        args.add(offset);
        List<Map<String, Object>> list = jdbcTemplate.queryForList(listSql, args.toArray());

        return PageResponse.of((long) total, list);
    }

    @Override
    public Map<String, Object> detail(Long id) {
        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                BASE_SELECT + " WHERE u.id = ? AND u.is_deleted = 0", id);
        if (list.isEmpty()) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        Map<String, Object> user = list.get(0);

        // 处罚记录
        List<Map<String, Object>> punishments = jdbcTemplate.queryForList(
                "SELECT id, punishment_level AS punishmentLevel, reason, operator_id AS operatorId, created_at AS createdAt " +
                        "FROM punishment_records WHERE target_type = 'user' AND target_id = ? ORDER BY id DESC",
                id);
        user.put("punishmentRecords", punishments);

        // 商家入驻信息
        List<Map<String, Object>> applications = jdbcTemplate.queryForList(
                "SELECT id, shop_name AS shopName, contact_name AS contactName, contact_phone AS contactPhone, " +
                        "status, type, created_at AS createdAt, reviewed_at AS reviewedAt " +
                        "FROM merchant_applications WHERE user_id = ? ORDER BY id DESC",
                id);
        user.put("merchantApplications", applications);

        // 上架商品
        List<Map<String, Object>> phones = jdbcTemplate.queryForList(
                "SELECT mo.id, s.brand, s.model, mo.price, mo.status, mo.created_at AS createdAt " +
                        "FROM merchant_offer mo INNER JOIN product_spu s ON mo.spu_id = s.id " +
                        "WHERE mo.seller_id = ? AND mo.is_deleted = 0 " +
                        "ORDER BY mo.id DESC LIMIT 20",
                id);
        user.put("phones", phones);

        // 订单概览
        Map<String, Object> orderStats = jdbcTemplate.queryForMap(
                "SELECT " +
                        "(SELECT COUNT(1) FROM orders WHERE buyer_id = ?) AS buyTotal, " +
                        "(SELECT COUNT(1) FROM orders WHERE seller_id = ?) AS sellTotal, " +
                        "(SELECT COALESCE(SUM(total_amount),0) FROM orders WHERE buyer_id = ?) AS buyAmount, " +
                        "(SELECT COALESCE(SUM(total_amount),0) FROM orders WHERE seller_id = ?) AS sellAmount",
                id, id, id, id);
        user.put("orderStats", orderStats);

        if (AdminContext.isSuperAdmin()) {
            Integer logCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM audit_logs WHERE target_type = 'user' AND target_id = ?",
                    Integer.class, id);
            user.put("auditLogCount", logCount);
        }

        return user;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void warn(Long id, String reason) {
        long operatorId = AdminContext.requiredAdminId();
        validateUserExists(id);

        PunishmentRecord record = new PunishmentRecord();
        record.setTargetType("user");
        record.setTargetId(id);
        record.setPunishmentLevel(1);
        record.setReason(reason);
        record.setOperatorId(operatorId);
        punishmentRecordMapper.insert(record);

        auditLogService.record(operatorId, AdminContext.getRole(), "warn_user", "user", id, reason, null);

        NotificationLog notice = new NotificationLog();
        notice.setEventType("warn_user");
        notice.setReceiverType("user");
        notice.setReceiverId(id);
        notice.setTitle("账号警告");
        notice.setContent(reason);
        notice.setChannel("in_app");
        notificationLogMapper.insert(notice);

        log.info("[USER] 用户警告, userId={}, operatorId={}", id, operatorId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void ban(Long id, String reason) {
        long operatorId = AdminContext.requiredAdminId();
        validateUserExists(id);

        jdbcTemplate.update("UPDATE users SET status = 0, disable_reason = ? WHERE id = ? AND is_deleted = 0",
                reason, id);

        PunishmentRecord record = new PunishmentRecord();
        record.setTargetType("user");
        record.setTargetId(id);
        record.setPunishmentLevel(2);
        record.setReason(reason);
        record.setOperatorId(operatorId);
        punishmentRecordMapper.insert(record);

        auditLogService.record(operatorId, AdminContext.getRole(), "ban_user", "user", id, reason, null);

        NotificationLog notice = new NotificationLog();
        notice.setEventType("ban_user");
        notice.setReceiverType("user");
        notice.setReceiverId(id);
        notice.setTitle("账号已被封禁");
        notice.setContent(reason);
        notice.setChannel("in_app");
        notificationLogMapper.insert(notice);

        log.info("[USER] 用户封禁, userId={}, operatorId={}", id, operatorId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unban(Long id, String reason) {
        long operatorId = AdminContext.requiredAdminId();
        validateUserExists(id);

        jdbcTemplate.update("UPDATE users SET status = 1, disable_reason = NULL WHERE id = ? AND is_deleted = 0", id);

        auditLogService.record(operatorId, AdminContext.getRole(), "unban_user", "user", id, reason, null);

        NotificationLog notice = new NotificationLog();
        notice.setEventType("unban_user");
        notice.setReceiverType("user");
        notice.setReceiverId(id);
        notice.setTitle("账号已解封");
        notice.setContent(reason);
        notice.setChannel("in_app");
        notificationLogMapper.insert(notice);

        log.info("[USER] 用户解封, userId={}, operatorId={}", id, operatorId);
    }

    private void validateUserExists(Long id) {
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM users WHERE id = ? AND is_deleted = 0", Integer.class, id);
        if (exists == null || exists == 0) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
    }
}

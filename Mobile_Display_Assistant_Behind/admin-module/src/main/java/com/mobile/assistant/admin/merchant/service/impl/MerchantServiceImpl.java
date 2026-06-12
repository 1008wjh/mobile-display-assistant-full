package com.mobile.assistant.admin.merchant.service.impl;

import com.mobile.assistant.admin.config.AdminContext;
import com.mobile.assistant.admin.entity.NotificationLog;
import com.mobile.assistant.admin.entity.PunishmentRecord;
import com.mobile.assistant.admin.log.service.AuditLogService;
import com.mobile.assistant.admin.mapper.NotificationLogMapper;
import com.mobile.assistant.admin.mapper.PunishmentRecordMapper;
import com.mobile.assistant.admin.merchant.service.MerchantService;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.ResultCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantServiceImpl implements MerchantService {

    private final JdbcTemplate jdbcTemplate;
    private final PunishmentRecordMapper punishmentRecordMapper;
    private final NotificationLogMapper notificationLogMapper;
    private final AuditLogService auditLogService;

    @Override
    public PageResponse<Map<String, Object>> list(String keyword, Integer status, int page, int limit) {
        int offset = (page - 1) * limit;

        StringBuilder countSql = new StringBuilder("SELECT COUNT(1) FROM users WHERE role = 'merchant'");
        StringBuilder listSql = new StringBuilder(
                "SELECT id, nickname, phone, role, status, created_at AS createdAt FROM users WHERE role = 'merchant'");

        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim() + "%";
            countSql.append(" AND (nickname LIKE ? OR phone LIKE ?)");
            listSql.append(" AND (nickname LIKE ? OR phone LIKE ?)");
        }
        if (status != null) {
            countSql.append(" AND status = ?");
            listSql.append(" AND status = ?");
        }
        listSql.append(" ORDER BY created_at DESC LIMIT ? OFFSET ?");

        int total;
        List<Map<String, Object>> list;

        if (keyword != null && !keyword.isBlank() && status != null) {
            String like = "%" + keyword.trim() + "%";
            total = jdbcTemplate.queryForObject(countSql.toString(), Integer.class, like, like, status);
            list = jdbcTemplate.queryForList(listSql.toString(), like, like, status, limit, offset);
        } else if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim() + "%";
            total = jdbcTemplate.queryForObject(countSql.toString(), Integer.class, like, like);
            list = jdbcTemplate.queryForList(listSql.toString(), like, like, limit, offset);
        } else if (status != null) {
            total = jdbcTemplate.queryForObject(countSql.toString(), Integer.class, status);
            list = jdbcTemplate.queryForList(listSql.toString(), status, limit, offset);
        } else {
            total = jdbcTemplate.queryForObject(countSql.toString(), Integer.class);
            list = jdbcTemplate.queryForList(listSql.toString(), limit, offset);
        }

        return PageResponse.of((long) total, list);
    }

    @Override
    public Map<String, Object> detail(Long id) {
        Map<String, Object> merchant = jdbcTemplate.queryForMap(
                "SELECT id, nickname, phone, role, status, created_at AS createdAt FROM users WHERE id = ?", id);

        List<Map<String, Object>> phones = jdbcTemplate.queryForList(
                "SELECT mo.id, CONCAT(ps.brand, ' ', ps.model) AS title, mo.price, mo.status, mo.images, " +
                        "JSON_UNQUOTE(JSON_EXTRACT(mo.images, '$[0]')) AS `image` " +
                        "FROM merchant_offer mo LEFT JOIN product_spu ps ON ps.id = mo.spu_id " +
                        "WHERE mo.seller_id = ? ORDER BY mo.created_at DESC", id);
        merchant.put("phones", phones);

        List<Map<String, Object>> applications = jdbcTemplate.queryForList(
                "SELECT id, status, reject_reason AS rejectReason, created_at AS createdAt FROM merchant_applications WHERE user_id = ? ORDER BY created_at DESC",
                id);
        merchant.put("applications", applications);

        List<Map<String, Object>> punishments = jdbcTemplate.queryForList(
                "SELECT id, punishment_level AS punishmentLevel, reason, created_at AS createdAt FROM punishment_records WHERE target_type = 'merchant' AND target_id = ? ORDER BY created_at DESC",
                id);
        merchant.put("punishmentRecords", punishments);

        return merchant;
    }

    @Override
    public void delistProduct(Long merchantId, Long phoneId, String reason) {
        long operatorId = AdminContext.requiredAdminId();

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM merchant_offer WHERE id = ? AND seller_id = ?", Integer.class, phoneId, merchantId);
        if (count == null || count == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在");
        }

        jdbcTemplate.update("UPDATE merchant_offer SET status = 6 WHERE id = ?", phoneId);

        PunishmentRecord record = new PunishmentRecord();
        record.setTargetType("merchant");
        record.setTargetId(phoneId);
        record.setPunishmentLevel(1);
        record.setReason(reason);
        record.setOperatorId(operatorId);
        record.setRelatedPhoneId(phoneId);
        punishmentRecordMapper.insert(record);

        auditLogService.record(operatorId, AdminContext.getRole(), "delist_product", "merchant_phone",
                phoneId, "商家ID=" + merchantId + ", " + reason, null);

        log.info("[MERCHANT] 商品下架, phoneId={}, merchantId={}, operatorId={}", phoneId, merchantId, operatorId);
    }

    @Override
    public void warn(Long id, String reason) {
        long operatorId = AdminContext.requiredAdminId();

        PunishmentRecord record = new PunishmentRecord();
        record.setTargetType("merchant");
        record.setTargetId(id);
        record.setPunishmentLevel(2);
        record.setReason(reason);
        record.setOperatorId(operatorId);
        punishmentRecordMapper.insert(record);

        auditLogService.record(operatorId, AdminContext.getRole(), "warn_merchant", "merchant", id, reason, null);

        NotificationLog notice = new NotificationLog();
        notice.setEventType("warn_merchant");
        notice.setReceiverType("merchant");
        notice.setReceiverId(id);
        notice.setTitle("店铺警告");
        notice.setContent(reason);
        notice.setChannel("in_app");
        notificationLogMapper.insert(notice);

        log.info("[MERCHANT] 商家警告, merchantId={}, operatorId={}", id, operatorId);
    }

    @Override
    @Transactional
    public void ban(Long id, String reason) {
        long operatorId = AdminContext.requiredAdminId();

        jdbcTemplate.update("UPDATE users SET status = 0 WHERE id = ?", id);

        jdbcTemplate.update("UPDATE merchant_offer SET status = 6 WHERE seller_id = ? AND status IN (1, 2)", id);

        PunishmentRecord record = new PunishmentRecord();
        record.setTargetType("merchant");
        record.setTargetId(id);
        record.setPunishmentLevel(3);
        record.setReason(reason);
        record.setOperatorId(operatorId);
        punishmentRecordMapper.insert(record);

        auditLogService.record(operatorId, AdminContext.getRole(), "ban_merchant", "merchant", id, reason, null);

        NotificationLog notice = new NotificationLog();
        notice.setEventType("ban_merchant");
        notice.setReceiverType("merchant");
        notice.setReceiverId(id);
        notice.setTitle("店铺已被永久封禁");
        notice.setContent(reason);
        notice.setChannel("sms");
        notificationLogMapper.insert(notice);

        log.info("[MERCHANT] 商家封禁, merchantId={}, operatorId={}", id, operatorId);
    }
}

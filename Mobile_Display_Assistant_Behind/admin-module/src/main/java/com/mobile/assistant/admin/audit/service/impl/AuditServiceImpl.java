package com.mobile.assistant.admin.audit.service.impl;

import com.mobile.assistant.admin.config.AdminContext;
import com.mobile.assistant.admin.entity.PunishmentRecord;
import com.mobile.assistant.admin.log.service.AuditLogService;
import com.mobile.assistant.admin.mapper.PunishmentRecordMapper;
import com.mobile.assistant.admin.audit.service.AuditService;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.ResultCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private final JdbcTemplate jdbcTemplate;
    private final PunishmentRecordMapper punishmentRecordMapper;
    private final AuditLogService auditLogService;

    @Override
    public PageResponse<Map<String, Object>> pendingList(int page, int limit) {
        int offset = (page - 1) * limit;

        int total = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM merchant_offer WHERE status = 4", Integer.class);

        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                "SELECT mo.id, mo.seller_id AS merchantId, ma.shop_name AS merchantName, " +
                        "CONCAT(ps.brand, ' ', ps.model) AS title, " +
                        "mo.price, mo.images, mo.status, mo.created_at AS createdAt " +
                        "FROM merchant_offer mo " +
                        "LEFT JOIN product_spu ps ON ps.id = mo.spu_id " +
                        "LEFT JOIN merchant_applications ma ON ma.user_id = mo.seller_id AND ma.status = 1 " +
                        "WHERE mo.status = 4 ORDER BY mo.created_at DESC LIMIT ? OFFSET ?",
                limit, offset);

        return PageResponse.of((long) total, list);
    }

    @Override
    public PageResponse<Map<String, Object>> listedList(int page, int limit) {
        int offset = (page - 1) * limit;

        int total = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM merchant_offer WHERE status = 1", Integer.class);

        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                "SELECT mo.id, mo.seller_id AS merchantId, ma.shop_name AS merchantName, " +
                        "CONCAT(ps.brand, ' ', ps.model) AS title, " +
                        "mo.price, mo.images, mo.status, mo.created_at AS createdAt " +
                        "FROM merchant_offer mo " +
                        "LEFT JOIN product_spu ps ON ps.id = mo.spu_id " +
                        "LEFT JOIN merchant_applications ma ON ma.user_id = mo.seller_id AND ma.status = 1 " +
                        "WHERE mo.status = 1 ORDER BY mo.created_at DESC LIMIT ? OFFSET ?",
                limit, offset);

        return PageResponse.of((long) total, list);
    }

    @Override
    public Map<String, Object> detail(Long id) {
        Map<String, Object> phone = jdbcTemplate.queryForMap(
                "SELECT mo.id, mo.seller_id AS merchantId, ma.shop_name AS merchantName, " +
                        "CONCAT(ps.brand, ' ', ps.model) AS title, " +
                        "mo.price, mo.images, ps.brand, ps.model, " +
                        "JSON_UNQUOTE(JSON_EXTRACT(mo.sku_specs, '$.color')) AS color, " +
                        "JSON_UNQUOTE(JSON_EXTRACT(mo.sku_specs, '$.ram')) AS ram, " +
                        "JSON_UNQUOTE(JSON_EXTRACT(mo.sku_specs, '$.rom')) AS rom, " +
                        "JSON_UNQUOTE(JSON_EXTRACT(mo.sku_specs, '$.network_type')) AS networkType, " +
                        "mo.condition_level AS conditionLevel, mo.condition_desc AS conditionDesc, " +
                        "mo.stock, mo.original_price AS originalPrice, mo.submit_count AS submitCount, " +
                        "JSON_UNQUOTE(JSON_EXTRACT(mo.dynamic_attributes, '$.battery_health')) AS batteryHealth, " +
                        "JSON_UNQUOTE(JSON_EXTRACT(mo.dynamic_attributes, '$.screen_condition')) AS screenCondition, " +
                        "JSON_UNQUOTE(JSON_EXTRACT(mo.dynamic_attributes, '$.body_condition')) AS bodyCondition, " +
                        "JSON_UNQUOTE(JSON_EXTRACT(mo.dynamic_attributes, '$.warranty_status')) AS warrantyStatus, " +
                        "JSON_UNQUOTE(JSON_EXTRACT(mo.dynamic_attributes, '$.accessories')) AS accessories, " +
                        "JSON_UNQUOTE(JSON_EXTRACT(mo.dynamic_attributes, '$.repair_history')) AS repairHistory, " +
                        "mo.description, mo.sku_specs AS specs, " +
                        "mo.status, mo.reject_reason AS rejectReason, " +
                        "mo.created_at AS createdAt, mo.updated_at AS updatedAt " +
                        "FROM merchant_offer mo " +
                        "LEFT JOIN product_spu ps ON ps.id = mo.spu_id " +
                        "LEFT JOIN merchant_applications ma ON ma.user_id = mo.seller_id AND ma.status = 1 " +
                        "WHERE mo.id = ?",
                id);

        Map<String, Object> data = new HashMap<>(phone);

        List<Map<String, Object>> punishments = jdbcTemplate.queryForList(
                "SELECT id, punishment_level AS punishmentLevel, reason, operator_id AS operatorId, created_at AS createdAt FROM punishment_records WHERE related_phone_id = ? ORDER BY created_at DESC",
                id);
        data.put("punishmentRecords", punishments);

        if (AdminContext.isSuperAdmin()) {
            Integer logCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM audit_logs WHERE target_type = 'merchant_phone' AND target_id = ?",
                    Integer.class, id);
            data.put("auditLogCount", logCount);
        }

        return data;
    }

    @Override
    @Transactional
    public void approve(Long id) {
        long operatorId = AdminContext.requiredAdminId();
        String role = AdminContext.getRole();

        Integer status = jdbcTemplate.queryForObject(
                "SELECT status FROM merchant_offer WHERE id = ?", Integer.class, id);
        if (status == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在");
        }
        if (status != 4) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前状态不可审核通过");
        }

        jdbcTemplate.update("UPDATE merchant_offer SET status = 1, reject_reason = NULL WHERE id = ?", id);

        auditLogService.record(operatorId, role, "approve_phone", "merchant_phone", id, null, null);
        log.info("[AUDIT] 商品审核通过, phoneId={}, operatorId={}", id, operatorId);
    }

    @Override
    @Transactional
    public void reject(Long id, String reason) {
        long operatorId = AdminContext.requiredAdminId();
        String role = AdminContext.getRole();

        Integer status = jdbcTemplate.queryForObject(
                "SELECT status FROM merchant_offer WHERE id = ?", Integer.class, id);
        if (status == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在");
        }
        if (status != 4) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前状态不可拒绝");
        }

        jdbcTemplate.update("UPDATE merchant_offer SET status = 5, reject_reason = ? WHERE id = ?", reason, id);

        auditLogService.record(operatorId, role, "reject_phone", "merchant_phone", id, reason, null);
        log.info("[AUDIT] 商品审核拒绝, phoneId={}, operatorId={}, reason={}", id, operatorId, reason);
    }

    @Override
    @Transactional
    public void batchApprove(List<Long> ids) {
        for (Long id : ids) {
            approve(id);
        }
        log.info("[AUDIT] 批量审核通过完成, count={}", ids.size());
    }

    @Override
    @Transactional
    public void forceOffline(Long id, String reason) {
        long operatorId = AdminContext.requiredAdminId();
        String role = AdminContext.getRole();

        Integer status = jdbcTemplate.queryForObject(
                "SELECT status FROM merchant_offer WHERE id = ?", Integer.class, id);
        if (status == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在");
        }
        if (status != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只有已上架的商品才能强制下架");
        }

        jdbcTemplate.update("UPDATE merchant_offer SET status = 6, reject_reason = ? WHERE id = ?", reason, id);

        PunishmentRecord record = new PunishmentRecord();
        record.setTargetType("merchant_phone");
        record.setTargetId(id);
        record.setPunishmentLevel(1);
        record.setReason(reason);
        record.setOperatorId(operatorId);
        record.setRelatedPhoneId(id);
        punishmentRecordMapper.insert(record);

        auditLogService.record(operatorId, role, "force_offline_phone", "merchant_phone", id, reason, null);
        log.info("[AUDIT] 商品强制下架, phoneId={}, operatorId={}, reason={}", id, operatorId, reason);
    }

    @Override
    @Transactional
    public void batchForceOffline(List<Long> ids, String reason) {
        for (Long id : ids) {
            forceOffline(id, reason);
        }
        log.info("[AUDIT] 批量强制下架完成, count={}", ids.size());
    }
}

package com.mobile.assistant.admin.merchant.service.impl;

import com.mobile.assistant.admin.config.AdminContext;
import com.mobile.assistant.admin.entity.NotificationLog;
import com.mobile.assistant.admin.log.service.AuditLogService;
import com.mobile.assistant.admin.mapper.NotificationLogMapper;
import com.mobile.assistant.admin.merchant.service.MerchantApplicationService;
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
public class MerchantApplicationServiceImpl implements MerchantApplicationService {

    private final JdbcTemplate jdbcTemplate;
    private final NotificationLogMapper notificationLogMapper;
    private final AuditLogService auditLogService;

    @Override
    public PageResponse<Map<String, Object>> list(String type, Integer status, int page, int limit) {
        int offset = (page - 1) * limit;

        StringBuilder countSql = new StringBuilder("SELECT COUNT(1) FROM merchant_applications");
        StringBuilder listSql = new StringBuilder(
                "SELECT id, user_id AS userId, type, shop_name AS shopName, " +
                        "contact_name AS contactName, contact_phone AS contactPhone, " +
                        "logo, license_image AS licenseImage, description, " +
                        "open_time AS openTime, close_time AS closeTime, address, " +
                        "status, reject_reason AS rejectReason, created_at AS createdAt " +
                        "FROM merchant_applications");

        List<Object> params = new ArrayList<>();
        StringBuilder whereClause = new StringBuilder();

        if (type != null) {
            whereClause.append(" WHERE type = ?");
            params.add(type);
        }
        if (status != null) {
            whereClause.append(whereClause.length() == 0 ? " WHERE " : " AND ").append("status = ?");
            params.add(status);
        }

        countSql.append(whereClause);
        listSql.append(whereClause);
        listSql.append(" ORDER BY created_at DESC LIMIT ? OFFSET ?");

        params.add(limit);
        params.add(offset);

        int total = jdbcTemplate.queryForObject(countSql.toString(), Integer.class, params.subList(0, params.size() - 2).toArray());
        List<Map<String, Object>> list = jdbcTemplate.queryForList(listSql.toString(), params.toArray());

        return PageResponse.of((long) total, list);
    }

    @Override
    public Map<String, Object> detail(Long id) {
        Map<String, Object> app = jdbcTemplate.queryForMap(
                "SELECT id, user_id AS userId, type, shop_name AS shopName, " +
                        "contact_name AS contactName, contact_phone AS contactPhone, " +
                        "logo, license_image AS licenseImage, description, " +
                        "open_time AS openTime, close_time AS closeTime, address, " +
                        "status, reject_reason AS rejectReason, " +
                        "created_at AS createdAt FROM merchant_applications WHERE id = ?",
                id);
        return app;
    }

    @Override
    @Transactional
    public void approve(Long id) {
        long operatorId = AdminContext.requiredAdminId();
        String role = AdminContext.getRole();

        Integer status = jdbcTemplate.queryForObject(
                "SELECT status FROM merchant_applications WHERE id = ?", Integer.class, id);
        if (status == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "申请不存在");
        }
        if (status != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前状态不可审核");
        }

        Map<String, Object> application = jdbcTemplate.queryForMap(
                "SELECT user_id AS userId, type, shop_name AS shopName, contact_name AS contactName, " +
                        "contact_phone AS contactPhone, logo, license_image AS licenseImage, " +
                        "description, open_time AS openTime, close_time AS closeTime, address " +
                        "FROM merchant_applications WHERE id = ?",
                id);
        Long userId = ((Number) application.get("userId")).longValue();
        String type = (String) application.get("type");
        String shopName = (String) application.get("shopName");
        String contactName = (String) application.get("contactName");
        String contactPhone = (String) application.get("contactPhone");
        String logo = (String) application.get("logo");
        String licenseImage = (String) application.get("licenseImage");
        String description = (String) application.get("description");
        String openTime = (String) application.get("openTime");
        String closeTime = (String) application.get("closeTime");
        String address = (String) application.get("address");

        // 更新申请状态
        jdbcTemplate.update(
                "UPDATE merchant_applications SET status = 2, reviewed_by = ?, reviewed_at = NOW() WHERE id = ?",
                operatorId, id);

        if ("initial".equals(type)) {
            // 入驻申请：设置用户角色为商家，创建店铺
            jdbcTemplate.update("UPDATE users SET role = 'merchant' WHERE id = ?", userId);
            jdbcTemplate.update(
                    "INSERT INTO shops (user_id, shop_name, contact_name, phone, logo, license_image, " +
                            "description, open_time, close_time, address, created_at, updated_at) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW()) " +
                            "ON DUPLICATE KEY UPDATE shop_name = VALUES(shop_name), contact_name = VALUES(contact_name), " +
                            "phone = VALUES(phone), logo = VALUES(logo), license_image = VALUES(license_image), " +
                            "description = VALUES(description), open_time = VALUES(open_time), " +
                            "close_time = VALUES(close_time), address = VALUES(address), updated_at = NOW()",
                    userId, shopName, contactName, contactPhone, logo, licenseImage, description, openTime, closeTime, address);

            auditLogService.record(operatorId, role, "approve_merchant_application", "merchant_application", id, null, null);

            NotificationLog notice = new NotificationLog();
            notice.setEventType("application_approved");
            notice.setReceiverType("user");
            notice.setReceiverId(userId);
            notice.setTitle("入驻申请已通过");
            notice.setContent("您的店铺入驻申请已通过审核，快去发布商品吧！");
            notice.setChannel("in_app");
            notificationLogMapper.insert(notice);

            log.info("[APPLICATION] 入驻申请通过, applicationId={}, userId={}, operatorId={}", id, userId, operatorId);
        } else {
            // 信息修改申请：更新店铺信息
            jdbcTemplate.update(
                    "UPDATE shops SET shop_name = ?, contact_name = ?, phone = ?, logo = ?, " +
                            "license_image = ?, description = ?, open_time = ?, close_time = ?, " +
                            "address = ?, updated_at = NOW() WHERE user_id = ?",
                    shopName, contactName, contactPhone, logo, licenseImage, description, openTime, closeTime, address, userId);

            auditLogService.record(operatorId, role, "approve_shop_info_update", "merchant_application", id, null, null);

            NotificationLog notice = new NotificationLog();
            notice.setEventType("shop_info_approved");
            notice.setReceiverType("user");
            notice.setReceiverId(userId);
            notice.setTitle("店铺信息修改已通过");
            notice.setContent("您提交的店铺信息修改已通过审核，新信息已生效。");
            notice.setChannel("in_app");
            notificationLogMapper.insert(notice);

            log.info("[APPLICATION] 店铺信息修改通过, applicationId={}, userId={}, operatorId={}", id, userId, operatorId);
        }
    }

    @Override
    @Transactional
    public void reject(Long id, String reason) {
        long operatorId = AdminContext.requiredAdminId();

        Integer status = jdbcTemplate.queryForObject(
                "SELECT status FROM merchant_applications WHERE id = ?", Integer.class, id);
        if (status == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "申请不存在");
        }
        if (status != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前状态不可审核");
        }

        String type = jdbcTemplate.queryForObject(
                "SELECT type FROM merchant_applications WHERE id = ?", String.class, id);

        jdbcTemplate.update("UPDATE merchant_applications SET status = 3, reject_reason = ?, reviewed_by = ?, reviewed_at = NOW() WHERE id = ?",
                reason, operatorId, id);

        Long userId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM merchant_applications WHERE id = ?", Long.class, id);

        if ("initial".equals(type)) {
            auditLogService.record(operatorId, AdminContext.getRole(), "reject_merchant_application", "merchant_application",
                    id, reason, null);

            NotificationLog notice = new NotificationLog();
            notice.setEventType("application_rejected");
            notice.setReceiverType("user");
            notice.setReceiverId(userId);
            notice.setTitle("入驻申请未通过");
            notice.setContent(reason);
            notice.setChannel("in_app");
            notificationLogMapper.insert(notice);

            log.info("[APPLICATION] 入驻申请拒绝, applicationId={}, userId={}, reason={}", id, userId, reason);
        } else {
            auditLogService.record(operatorId, AdminContext.getRole(), "reject_shop_info_update", "merchant_application",
                    id, reason, null);

            NotificationLog notice = new NotificationLog();
            notice.setEventType("shop_info_rejected");
            notice.setReceiverType("user");
            notice.setReceiverId(userId);
            notice.setTitle("店铺信息修改未通过");
            notice.setContent("您提交的店铺信息修改未通过审核，原因：" + reason);
            notice.setChannel("in_app");
            notificationLogMapper.insert(notice);

            log.info("[APPLICATION] 店铺信息修改拒绝, applicationId={}, userId={}, reason={}", id, userId, reason);
        }
    }

    @Override
    @Transactional
    public void batchApprove(List<Long> ids) {
        for (Long id : ids) {
            approve(id);
        }
        log.info("[APPLICATION] 批量通过完成, count={}", ids.size());
    }
}

package com.mobile.assistant.admin.spu.service.impl;

import com.mobile.assistant.admin.config.AdminContext;
import com.mobile.assistant.admin.log.service.AuditLogService;
import com.mobile.assistant.admin.spu.service.SpuAuditService;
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
public class SpuAuditServiceImpl implements SpuAuditService {

    private final JdbcTemplate jdbcTemplate;
    private final AuditLogService auditLogService;

    private static final String BASE_SELECT =
            "SELECT ps.id, ps.category_id AS categoryId, c.name AS categoryName, " +
                    "ps.brand, ps.model, ps.official_price AS officialPrice, " +
                    "ps.official_images AS officialImages, ps.dynamic_attributes AS dynamicAttributes, " +
                    "ps.source, ps.verification_status AS verificationStatus, " +
                    "ps.status, ps.created_at AS createdAt, ps.updated_at AS updatedAt, " +
                    "creator.id AS creatorId, creator.nickname AS creatorNickname, creator.phone AS creatorPhone, " +
                    "creator.role AS creatorRole, " +
                    "(SELECT COUNT(1) FROM merchant_offer mo WHERE mo.spu_id = ps.id) AS offerCount " +
                    "FROM product_spu ps " +
                    "LEFT JOIN category c ON c.id = ps.category_id " +
                    "LEFT JOIN users creator ON creator.id = ps.created_by ";

    @Override
    public PageResponse<Map<String, Object>> pendingList(int page, int limit, String keyword, Long categoryId) {
        return query(page, limit, keyword, categoryId, 0, "verification_status = 0 AND source = 'merchant'");
    }

    @Override
    public PageResponse<Map<String, Object>> approvedList(int page, int limit, String keyword, Long categoryId) {
        return query(page, limit, keyword, categoryId, 1, "verification_status = 1 AND source = 'merchant'");
    }

    @Override
    public PageResponse<Map<String, Object>> rejectedList(int page, int limit, String keyword, Long categoryId) {
        return query(page, limit, keyword, categoryId, 2, "verification_status = 2 AND source = 'merchant'");
    }

    private PageResponse<Map<String, Object>> query(int page, int limit, String keyword, Long categoryId, int verifyStatus, String extraWhere) {
        int offset = (page - 1) * limit;
        StringBuilder where = new StringBuilder(" WHERE ").append(extraWhere);
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            where.append(" AND (ps.brand LIKE ? OR ps.model LIKE ?)");
            String kw = "%" + keyword.trim() + "%";
            args.add(kw);
            args.add(kw);
        }
        if (categoryId != null) {
            where.append(" AND ps.category_id = ?");
            args.add(categoryId);
        }

        String countSql = "SELECT COUNT(1) FROM product_spu ps LEFT JOIN category c ON c.id = ps.category_id LEFT JOIN users creator ON creator.id = ps.created_by" + where;
        Integer total = jdbcTemplate.queryForObject(countSql, Integer.class, args.toArray());
        if (total == null) total = 0;

        String listSql = BASE_SELECT + where + " ORDER BY ps.created_at DESC LIMIT ? OFFSET ?";
        args.add(limit);
        args.add(offset);
        List<Map<String, Object>> list = jdbcTemplate.queryForList(listSql, args.toArray());
        return PageResponse.of((long) total, list);
    }

    @Override
    public Map<String, Object> detail(Long id) {
        List<Map<String, Object>> list = jdbcTemplate.queryForList(BASE_SELECT + " WHERE ps.id = ?", id);
        if (list.isEmpty()) {
            throw new BusinessException(ResultCode.NOT_FOUND, "SPU不存在");
        }
        Map<String, Object> spu = list.get(0);

        // 关联商家提交次数和该SPU下的商家报价列表
        List<Map<String, Object>> offers = jdbcTemplate.queryForList(
                "SELECT mo.id, mo.seller_id AS sellerId, u.nickname AS sellerName, u.phone AS sellerPhone, " +
                        "mo.price, mo.condition_level AS conditionLevel, mo.status, mo.created_at AS createdAt " +
                        "FROM merchant_offer mo LEFT JOIN users u ON u.id = mo.seller_id " +
                        "WHERE mo.spu_id = ? ORDER BY mo.created_at DESC LIMIT 20",
                id);
        spu.put("offers", offers);
        return spu;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(Long id, String remark) {
        Map<String, Object> current = jdbcTemplate.queryForMap(
                "SELECT verification_status FROM product_spu WHERE id = ?", id);
        Integer status = (Integer) current.get("verification_status");
        if (status == null || status != 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该SPU不在待审核状态");
        }
        jdbcTemplate.update(
                "UPDATE product_spu SET verification_status = 1, status = 1, updated_at = NOW() WHERE id = ?",
                id);
        Long operatorId = AdminContext.getAdminId();
        String operatorRole = AdminContext.getRole();
        auditLogService.record(operatorId, operatorRole, "SPU_APPROVE", "spu", id,
                remark != null ? "审核通过: " + remark : "审核通过", null);
        log.info("[SPU审核] 通过 spuId={}, operatorId={}", id, operatorId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long id, String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "驳回原因不能为空");
        }
        Map<String, Object> current = jdbcTemplate.queryForMap(
                "SELECT verification_status FROM product_spu WHERE id = ?", id);
        Integer status = (Integer) current.get("verification_status");
        if (status == null || status != 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该SPU不在待审核状态");
        }
        jdbcTemplate.update(
                "UPDATE product_spu SET verification_status = 2, status = 0, updated_at = NOW() WHERE id = ?",
                id);
        Long operatorId = AdminContext.getAdminId();
        String operatorRole = AdminContext.getRole();
        auditLogService.record(operatorId, operatorRole, "SPU_REJECT", "spu", id,
                "驳回原因: " + reason, null);
        log.info("[SPU审核] 驳回 spuId={}, operatorId={}, reason={}", id, operatorId, reason);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchApprove(List<Long> ids, String remark) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "ID列表不能为空");
        }
        Long operatorId = AdminContext.getAdminId();
        String operatorRole = AdminContext.getRole();
        for (Long id : ids) {
            try {
                approve(id, remark);
            } catch (Exception e) {
                log.warn("[SPU批量审核] 跳过 spuId={}, err={}", id, e.getMessage());
            }
        }
    }
}

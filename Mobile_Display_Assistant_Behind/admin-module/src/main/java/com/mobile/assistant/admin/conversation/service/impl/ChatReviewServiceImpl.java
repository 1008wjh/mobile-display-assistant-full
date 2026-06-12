package com.mobile.assistant.admin.conversation.service.impl;

import com.mobile.assistant.admin.config.AdminContext;
import com.mobile.assistant.admin.entity.PunishmentRecord;
import com.mobile.assistant.admin.log.service.AuditLogService;
import com.mobile.assistant.admin.mapper.PunishmentRecordMapper;
import com.mobile.assistant.admin.conversation.service.ChatReviewService;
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

/**
 * 会话复检服务实现
 *
 * 重要：管理端的会话复检数据源使用商家端真实的会话表（conversations、chat_messages），
 * 与商家端/用户端的聊天系统保持一致。原先使用的 im_conversation / im_chat_message
 * 表属于早期 IM 同步中间表，本实现已迁移至 conversations / chat_messages。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatReviewServiceImpl implements ChatReviewService {

    private final JdbcTemplate jdbcTemplate;
    private final PunishmentRecordMapper punishmentRecordMapper;
    private final AuditLogService auditLogService;

    private static final String CONV_BASE_SELECT =
            "SELECT c.id, c.user_id AS buyerId, c.merchant_id AS sellerId, " +
                    "c.last_msg_content AS lastMsg, c.last_msg_time AS lastMsgTime, " +
                    "c.merchant_unread AS merchantUnread, c.user_unread AS userUnread, " +
                    "c.status, c.created_at AS createdAt, c.updated_at AS updatedAt, " +
                    "buyer.nickname AS buyerName, buyer.phone AS buyerPhone, " +
                    "seller.nickname AS sellerName, seller.phone AS sellerPhone, " +
                    "ma.shop_name AS shopName, " +
                    "(SELECT COUNT(1) FROM chat_messages m WHERE m.conversation_id = c.id) AS messageCount " +
                    "FROM conversations c " +
                    "LEFT JOIN users buyer ON buyer.id = c.user_id " +
                    "LEFT JOIN users seller ON seller.id = c.merchant_id " +
                    "LEFT JOIN merchant_applications ma ON ma.user_id = c.merchant_id AND ma.status = 1 ";

    @Override
    public PageResponse<Map<String, Object>> list(int page, int limit, String keyword) {
        return query(page, limit, keyword, null);
    }

    @Override
    public Map<String, Object> detail(Long conversationId) {
        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                CONV_BASE_SELECT + " WHERE c.id = ?", conversationId);
        if (list.isEmpty()) {
            throw new BusinessException(ResultCode.NOT_FOUND, "会话不存在");
        }
        Map<String, Object> conv = new HashMap<>(list.get(0));

        // 最近N条消息预览
        List<Map<String, Object>> recent = jdbcTemplate.queryForList(
                "SELECT id, sender_id AS senderId, " +
                        "CASE sender_type WHEN 1 THEN 'user' WHEN 2 THEN 'merchant' END AS senderRole, " +
                        "content, msg_type AS msgType, revoked, created_at AS createdAt " +
                        "FROM chat_messages WHERE conversation_id = ? " +
                        "ORDER BY id DESC LIMIT 5",
                conversationId);
        conv.put("recentMessages", recent);
        return conv;
    }

    @Override
    public List<Map<String, Object>> messages(Long conversationId) {
        // 确认会话存在
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM conversations WHERE id = ?", Integer.class, conversationId);
        if (exists == null || exists == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "会话不存在");
        }
        return jdbcTemplate.queryForList(
                "SELECT id, sender_id AS senderId, " +
                        "CASE sender_type WHEN 1 THEN 'user' WHEN 2 THEN 'merchant' END AS senderRole, " +
                        "content, msg_type AS msgType, revoked, created_at AS createdAt " +
                        "FROM chat_messages WHERE conversation_id = ? ORDER BY id ASC",
                conversationId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void flag(Long conversationId, String reason) {
        long operatorId = AdminContext.requiredAdminId();

        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM conversations WHERE id = ?", Integer.class, conversationId);
        if (exists == null || exists == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "会话不存在");
        }

        // 记录处罚
        PunishmentRecord record = new PunishmentRecord();
        record.setTargetType("conversation");
        record.setTargetId(conversationId);
        record.setPunishmentLevel(1);
        record.setReason(reason);
        record.setOperatorId(operatorId);
        punishmentRecordMapper.insert(record);

        // 标记会话为违规
        jdbcTemplate.update("UPDATE conversations SET status = -1 WHERE id = ?", conversationId);

        auditLogService.record(operatorId, AdminContext.getRole(), "flag_conversation", "conversation",
                conversationId, reason, null);

        log.info("[CHAT] 会话标记违规, conversationId={}, operatorId={}", conversationId, operatorId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unflag(Long conversationId) {
        long operatorId = AdminContext.requiredAdminId();

        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM conversations WHERE id = ?", Integer.class, conversationId);
        if (exists == null || exists == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "会话不存在");
        }
        jdbcTemplate.update("UPDATE conversations SET status = 1 WHERE id = ?", conversationId);
        auditLogService.record(operatorId, AdminContext.getRole(), "unflag_conversation", "conversation",
                conversationId, "取消标记违规", null);
        log.info("[CHAT] 取消会话违规, conversationId={}, operatorId={}", conversationId, operatorId);
    }

    @Override
    public PageResponse<Map<String, Object>> search(String keyword, int page, int limit) {
        return query(page, limit, keyword, null);
    }

    private PageResponse<Map<String, Object>> query(int page, int limit, String keyword, Integer statusFilter) {
        int offset = (page - 1) * limit;
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            where.append(" AND (CAST(c.id AS CHAR) LIKE ? " +
                    "OR buyer.nickname LIKE ? OR seller.nickname LIKE ? " +
                    "OR buyer.phone LIKE ? OR seller.phone LIKE ? " +
                    "OR c.last_msg_content LIKE ?)");
            String kw = "%" + keyword.trim() + "%";
            for (int i = 0; i < 6; i++) args.add(kw);
        }
        if (statusFilter != null) {
            where.append(" AND c.status = ?");
            args.add(statusFilter);
        }

        String countSql = "SELECT COUNT(1) FROM conversations c " +
                "LEFT JOIN users buyer ON buyer.id = c.user_id " +
                "LEFT JOIN users seller ON seller.id = c.merchant_id " +
                "LEFT JOIN merchant_applications ma ON ma.user_id = c.merchant_id AND ma.status = 1" + where;
        Integer total = jdbcTemplate.queryForObject(countSql, Integer.class, args.toArray());
        if (total == null) total = 0;

        String listSql = CONV_BASE_SELECT + where +
                " ORDER BY COALESCE(c.last_msg_time, c.updated_at) DESC LIMIT ? OFFSET ?";
        args.add(limit);
        args.add(offset);
        List<Map<String, Object>> list = jdbcTemplate.queryForList(listSql, args.toArray());
        return PageResponse.of((long) total, list);
    }
}

package com.mobile.assistant.admin.spu.service;

import com.mobile.assistant.common.pagination.PageResponse;

import java.util.Map;

/**
 * 商家提交新机型(SPU)审核服务
 */
public interface SpuAuditService {

    /**
     * 待审核 SPU 列表
     */
    PageResponse<Map<String, Object>> pendingList(int page, int limit, String keyword, Long categoryId);

    /**
     * 已认证 SPU 列表
     */
    PageResponse<Map<String, Object>> approvedList(int page, int limit, String keyword, Long categoryId);

    /**
     * 已驳回 SPU 列表
     */
    PageResponse<Map<String, Object>> rejectedList(int page, int limit, String keyword, Long categoryId);

    /**
     * SPU 详情
     */
    Map<String, Object> detail(Long id);

    /**
     * 审核通过
     */
    void approve(Long id, String remark);

    /**
     * 审核驳回
     */
    void reject(Long id, String reason);

    /**
     * 批量审核通过
     */
    void batchApprove(java.util.List<Long> ids, String remark);
}

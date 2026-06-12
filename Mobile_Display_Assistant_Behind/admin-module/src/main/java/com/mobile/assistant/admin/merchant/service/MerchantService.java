package com.mobile.assistant.admin.merchant.service;

import com.mobile.assistant.common.pagination.PageResponse;

import java.util.Map;

public interface MerchantService {
    PageResponse<Map<String, Object>> list(String keyword, Integer status, int page, int limit);
    Map<String, Object> detail(Long id);
    void delistProduct(Long merchantId, Long phoneId, String reason);
    void warn(Long id, String reason);
    void ban(Long id, String reason);
}

package com.mobile.assistant.admin.recheck.service;

import com.mobile.assistant.common.pagination.PageResponse;

import java.util.List;
import java.util.Map;

public interface RecheckService {
    PageResponse<Map<String, Object>> list(String action, Integer recheckStatus, int page, int limit);

    Map<String, Object> detail(Long id);

    void rollback(Long id, String remark);

    void modify(Long id, String newDetail, String remark);

    List<Map<String, String>> actions();
}

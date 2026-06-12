package com.mobile.assistant.admin.log.service;

import com.mobile.assistant.common.pagination.PageResponse;

import java.util.Map;

public interface LogService {
    PageResponse<Map<String, Object>> list(int page, int limit);
    Map<String, Object> detail(Long id);
}

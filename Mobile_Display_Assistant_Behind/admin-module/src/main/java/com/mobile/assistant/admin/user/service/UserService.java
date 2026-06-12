package com.mobile.assistant.admin.user.service;

import com.mobile.assistant.common.pagination.PageResponse;

import java.util.Map;

public interface UserService {
    PageResponse<Map<String, Object>> list(String keyword, Integer status, String role, int page, int limit);
    Map<String, Object> detail(Long id);
    void warn(Long id, String reason);
    void ban(Long id, String reason);
    void unban(Long id, String reason);
}

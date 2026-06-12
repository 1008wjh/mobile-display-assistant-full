package com.mobile.assistant.admin.auth.service;

import com.mobile.assistant.common.pagination.PageResponse;

import java.util.Map;

public interface ManageService {
    PageResponse<Map<String, Object>> list(int page, int limit);
    Map<String, Object> create(String username, String password, String nickname, String role);
    void update(Long id, String nickname, String role);
    void toggleStatus(Long id, int status);
    void resetPassword(Long id, String newPassword);
}

package com.mobile.assistant.admin.auth.service;

import com.mobile.assistant.admin.auth.dto.ChangePasswordRequest;

import java.util.Map;

public interface AuthService {
    Map<String, Object> login(String username, String password, String ip);
    void logout();
    void changePassword(ChangePasswordRequest req);
}

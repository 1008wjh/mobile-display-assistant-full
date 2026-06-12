package com.mobile.assistant.admin.auth.controller;

import com.mobile.assistant.admin.auth.dto.ChangePasswordRequest;
import com.mobile.assistant.admin.auth.dto.LoginRequest;
import com.mobile.assistant.admin.auth.service.AuthService;
import com.mobile.assistant.common.result.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/v1/admin/auth")
@RequiredArgsConstructor
@Validated
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginRequest req, HttpServletRequest httpReq) {
        log.info("[AUTH] 登录请求, username={}", req.getUsername());
        String ip = httpReq.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) {
            ip = httpReq.getRemoteAddr();
        }
        Map<String, Object> data = authService.login(req.getUsername(), req.getPassword(), ip);
        return Result.success(data);
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.success();
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        authService.changePassword(req);
        return Result.success();
    }
}

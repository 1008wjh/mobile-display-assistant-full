package com.mobile.assistant.admin.auth.controller;

import com.mobile.assistant.admin.auth.service.ManageService;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/v1/admin/admins")
@RequiredArgsConstructor
@Validated
public class ManageController {

    private final ManageService manageService;

    @GetMapping
    public Result<PageResponse<Map<String, Object>>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return Result.success(manageService.list(page, limit));
    }

    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody CreateAdminRequest req) {
        return Result.success(manageService.create(req.getUsername(), req.getPassword(), req.getNickname(), req.getRole()));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody UpdateAdminRequest req) {
        manageService.update(id, req.getNickname(), req.getRole());
        return Result.success();
    }

    @PutMapping("/{id}/status")
    public Result<Void> toggleStatus(@PathVariable Long id, @RequestBody @Valid StatusRequest req) {
        manageService.toggleStatus(id, req.getStatus());
        return Result.success();
    }

    @PutMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest req) {
        manageService.resetPassword(id, req.getNewPassword());
        return Result.success();
    }

    @Data
    public static class CreateAdminRequest {
        @NotBlank(message = "用户名不能为空")
        private String username;

        @NotBlank(message = "密码不能为空")
        @Size(min = 8, message = "密码至少8位")
        private String password;

        @NotBlank(message = "昵称不能为空")
        private String nickname;

        private String role;
    }

    @Data
    public static class UpdateAdminRequest {
        @NotBlank(message = "昵称不能为空")
        private String nickname;

        @NotBlank(message = "角色不能为空")
        private String role;
    }

    @Data
    public static class StatusRequest {
        @NotNull(message = "状态不能为空")
        private Integer status;
    }

    @Data
    public static class ResetPasswordRequest {
        @NotBlank(message = "新密码不能为空")
        @Size(min = 8, message = "密码至少8位")
        private String newPassword;
    }
}

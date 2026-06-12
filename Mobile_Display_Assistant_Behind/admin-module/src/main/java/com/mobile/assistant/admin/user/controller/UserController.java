package com.mobile.assistant.admin.user.controller;

import com.mobile.assistant.admin.user.dto.PunishRequest;
import com.mobile.assistant.admin.user.service.UserService;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/v1/admin/users")
@RequiredArgsConstructor
@Validated
public class UserController {

    private final UserService userService;

    @GetMapping
    public Result<PageResponse<Map<String, Object>>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String role,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return Result.success(userService.list(keyword, status, role, page, limit));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(userService.detail(id));
    }

    @PostMapping("/{id}/warn")
    public Result<Void> warn(@PathVariable Long id, @Valid @RequestBody PunishRequest req) {
        userService.warn(id, req.getReason());
        return Result.success();
    }

    @PostMapping("/{id}/ban")
    public Result<Void> ban(@PathVariable Long id, @Valid @RequestBody PunishRequest req) {
        userService.ban(id, req.getReason());
        return Result.success();
    }

    @PostMapping("/{id}/unban")
    public Result<Void> unban(@PathVariable Long id, @Valid @RequestBody PunishRequest req) {
        userService.unban(id, req.getReason());
        return Result.success();
    }
}

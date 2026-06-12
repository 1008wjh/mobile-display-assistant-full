package com.mobile.assistant.admin.audit.controller;

import com.mobile.assistant.admin.audit.service.AuditService;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/v1/admin/merchant-phones")
@RequiredArgsConstructor
@Validated
public class AuditController {

    private final AuditService auditService;

    @GetMapping("/pending")
    public Result<PageResponse<Map<String, Object>>> pending(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return Result.success(auditService.pendingList(page, limit));
    }

    @GetMapping("/listed")
    public Result<PageResponse<Map<String, Object>>> listed(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return Result.success(auditService.listedList(page, limit));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(auditService.detail(id));
    }

    @PostMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id) {
        auditService.approve(id);
        return Result.success();
    }

    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @Valid @RequestBody RejectRequest req) {
        auditService.reject(id, req.getReason());
        return Result.success();
    }

    @PostMapping("/batch-approve")
    public Result<Void> batchApprove(@Valid @RequestBody BatchIdsRequest req) {
        auditService.batchApprove(req.getIds());
        return Result.success();
    }

    @PostMapping("/{id}/force-offline")
    public Result<Void> forceOffline(@PathVariable Long id, @Valid @RequestBody ForceOfflineRequest req) {
        auditService.forceOffline(id, req.getReason());
        return Result.success();
    }

    @PostMapping("/batch-force-offline")
    public Result<Void> batchForceOffline(@Valid @RequestBody BatchForceOfflineRequest req) {
        auditService.batchForceOffline(req.getIds(), req.getReason());
        return Result.success();
    }

    @Data
    public static class RejectRequest {
        @NotBlank(message = "拒绝原因不能为空")
        private String reason;
    }

    @Data
    public static class BatchIdsRequest {
        @NotEmpty(message = "ID列表不能为空")
        private List<Long> ids;
    }

    @Data
    public static class ForceOfflineRequest {
        @NotBlank(message = "下架原因不能为空")
        private String reason;
    }

    @Data
    public static class BatchForceOfflineRequest {
        @NotEmpty(message = "ID列表不能为空")
        private List<Long> ids;

        @NotBlank(message = "下架原因不能为空")
        private String reason;
    }
}

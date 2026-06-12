package com.mobile.assistant.admin.spu.controller;

import com.mobile.assistant.admin.spu.service.SpuAuditService;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 商家提交新机型(SPU)审核控制器
 */
@RestController
@RequestMapping("/v1/admin/spu-audit")
@RequiredArgsConstructor
@Validated
public class SpuAuditController {

    private final SpuAuditService spuAuditService;

    @GetMapping("/pending")
    public Result<PageResponse<Map<String, Object>>> pending(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId) {
        return Result.success(spuAuditService.pendingList(page, limit, keyword, categoryId));
    }

    @GetMapping("/approved")
    public Result<PageResponse<Map<String, Object>>> approved(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId) {
        return Result.success(spuAuditService.approvedList(page, limit, keyword, categoryId));
    }

    @GetMapping("/rejected")
    public Result<PageResponse<Map<String, Object>>> rejected(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId) {
        return Result.success(spuAuditService.rejectedList(page, limit, keyword, categoryId));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(spuAuditService.detail(id));
    }

    @PostMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id, @RequestBody(required = false) ApproveRequest req) {
        spuAuditService.approve(id, req != null ? req.getRemark() : null);
        return Result.success();
    }

    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @Valid @RequestBody RejectRequest req) {
        spuAuditService.reject(id, req.getReason());
        return Result.success();
    }

    @PostMapping("/batch-approve")
    public Result<Void> batchApprove(@Valid @RequestBody BatchApproveRequest req) {
        spuAuditService.batchApprove(req.getIds(), req.getRemark());
        return Result.success();
    }

    @Data
    public static class ApproveRequest {
        private String remark;
    }

    @Data
    public static class RejectRequest {
        @NotBlank(message = "驳回原因不能为空")
        private String reason;
    }

    @Data
    public static class BatchApproveRequest {
        @NotEmpty(message = "ID列表不能为空")
        private List<Long> ids;
        private String remark;
    }
}

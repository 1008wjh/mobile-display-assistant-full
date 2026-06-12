package com.mobile.assistant.admin.merchant.controller;

import com.mobile.assistant.admin.merchant.service.MerchantApplicationService;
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
@RequestMapping("/v1/admin/merchant-applications")
@RequiredArgsConstructor
@Validated
public class MerchantApplicationController {

    private final MerchantApplicationService merchantApplicationService;

    /**
     * 获取申请列表（支持按类型和状态筛选）
     */
    @GetMapping
    public Result<PageResponse<Map<String, Object>>> list(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return Result.success(merchantApplicationService.list(type, status, page, limit));
    }

    /**
     * 获取申请详情
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(merchantApplicationService.detail(id));
    }

    /**
     * 审核通过
     */
    @PostMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id) {
        merchantApplicationService.approve(id);
        return Result.success();
    }

    /**
     * 审核拒绝
     */
    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @Valid @RequestBody RejectRequest req) {
        merchantApplicationService.reject(id, req.getReason());
        return Result.success();
    }

    /**
     * 批量审核通过
     */
    @PostMapping("/batch-approve")
    public Result<Void> batchApprove(@Valid @RequestBody BatchApproveRequest req) {
        merchantApplicationService.batchApprove(req.getIds());
        return Result.success();
    }

    @Data
    public static class RejectRequest {
        @NotBlank(message = "拒绝原因不能为空")
        private String reason;
    }

    @Data
    public static class BatchApproveRequest {
        @NotEmpty(message = "ID列表不能为空")
        private List<Long> ids;
    }
}

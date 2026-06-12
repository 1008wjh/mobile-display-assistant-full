package com.mobile.assistant.admin.merchant.controller;

import com.mobile.assistant.admin.merchant.service.MerchantService;
import com.mobile.assistant.admin.user.dto.PunishRequest;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/v1/admin/merchants")
@RequiredArgsConstructor
@Validated
public class MerchantController {

    private final MerchantService merchantService;

    @GetMapping
    public Result<PageResponse<Map<String, Object>>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return Result.success(merchantService.list(keyword, status, page, limit));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(merchantService.detail(id));
    }

    @PostMapping("/{id}/delist-product")
    public Result<Void> delistProduct(@PathVariable Long id, @Valid @RequestBody DelistProductRequest req) {
        merchantService.delistProduct(id, req.getPhoneId(), req.getReason());
        return Result.success();
    }

    @PostMapping("/{id}/warn")
    public Result<Void> warn(@PathVariable Long id, @Valid @RequestBody PunishRequest req) {
        merchantService.warn(id, req.getReason());
        return Result.success();
    }

    @PostMapping("/{id}/ban")
    public Result<Void> ban(@PathVariable Long id, @Valid @RequestBody PunishRequest req) {
        merchantService.ban(id, req.getReason());
        return Result.success();
    }

    @Data
    public static class DelistProductRequest {
        @jakarta.validation.constraints.NotNull(message = "商品ID不能为空")
        private Long phoneId;

        @NotBlank(message = "下架原因不能为空")
        private String reason;
    }
}

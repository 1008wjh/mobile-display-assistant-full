package com.mobile.assistant.admin.recheck.controller;

import com.mobile.assistant.admin.recheck.service.RecheckService;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/v1/admin/recheck")
@RequiredArgsConstructor
@Validated
public class RecheckController {

    private final RecheckService recheckService;

    @GetMapping
    public Result<PageResponse<Map<String, Object>>> list(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) Integer recheckStatus,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return Result.success(recheckService.list(action, recheckStatus, page, limit));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(recheckService.detail(id));
    }

    @PostMapping("/{id}/rollback")
    public Result<Void> rollback(@PathVariable Long id, @Valid @RequestBody RemarkRequest req) {
        recheckService.rollback(id, req.getRemark());
        return Result.success();
    }

    @PostMapping("/{id}/modify")
    public Result<Void> modify(@PathVariable Long id, @Valid @RequestBody ModifyRequest req) {
        recheckService.modify(id, req.getNewDetail(), req.getRemark());
        return Result.success();
    }

    @GetMapping("/actions")
    public Result<List<Map<String, String>>> actions() {
        return Result.success(recheckService.actions());
    }

    @Data
    public static class RemarkRequest {
        @NotBlank(message = "复核备注不能为空")
        private String remark;
    }

    @Data
    public static class ModifyRequest {
        @NotBlank(message = "修改内容不能为空")
        private String newDetail;

        @NotBlank(message = "修改原因不能为空")
        private String remark;
    }
}

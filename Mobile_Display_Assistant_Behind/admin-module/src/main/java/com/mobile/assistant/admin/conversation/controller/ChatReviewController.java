package com.mobile.assistant.admin.conversation.controller;

import com.mobile.assistant.admin.conversation.service.ChatReviewService;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.Result;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/v1/admin/conversations")
@RequiredArgsConstructor
@Validated
public class ChatReviewController {

    private final ChatReviewService chatReviewService;

    @GetMapping
    public Result<PageResponse<Map<String, Object>>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) String keyword) {
        return Result.success(chatReviewService.list(page, limit, keyword));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(chatReviewService.detail(id));
    }

    @GetMapping("/{id}/messages")
    public Result<List<Map<String, Object>>> messages(@PathVariable Long id) {
        return Result.success(chatReviewService.messages(id));
    }

    @PostMapping("/{id}/flag")
    public Result<Void> flag(@PathVariable Long id, @Validated @RequestBody FlagRequest req) {
        chatReviewService.flag(id, req.getReason());
        return Result.success();
    }

    @PostMapping("/{id}/unflag")
    public Result<Void> unflag(@PathVariable Long id) {
        chatReviewService.unflag(id);
        return Result.success();
    }

    @GetMapping("/search")
    public Result<PageResponse<Map<String, Object>>> search(
            @RequestParam @NotBlank String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return Result.success(chatReviewService.search(keyword, page, limit));
    }

    @Data
    public static class FlagRequest {
        @NotBlank(message = "违规原因不能为空")
        private String reason;
    }
}

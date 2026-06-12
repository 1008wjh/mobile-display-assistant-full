package com.mobile.assistant.admin.punishment.controller;

import com.mobile.assistant.admin.punishment.service.PunishmentService;
import com.mobile.assistant.common.result.Result;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/v1/admin/punishments")
@RequiredArgsConstructor
@Validated
public class PunishmentController {

    private final PunishmentService punishmentService;

    @PostMapping("/{id}/unban")
    public Result<Void> unban(@PathVariable Long id, @Validated @RequestBody UnbanRequest req) {
        punishmentService.unban(id, req.getTargetType());
        return Result.success();
    }

    @Data
    public static class UnbanRequest {
        @NotBlank(message = "目标类型不能为空")
        private String targetType;
    }
}

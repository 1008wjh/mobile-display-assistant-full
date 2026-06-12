package com.mobile.assistant.admin.config;

import com.mobile.assistant.common.result.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
public class HealthController {

    @GetMapping("/")
    public String root() {
        return "admin-module is running";
    }

    @GetMapping("/v1/admin/health")
    public Result<Map<String, Object>> health() {
        return Result.success(Map.of("service", "admin-module", "status", "ok", "time", LocalDateTime.now().toString()));
    }
}

package com.mobile.assistant.admin.dashboard.controller;

import com.mobile.assistant.admin.dashboard.service.DashboardService;
import com.mobile.assistant.common.result.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/v1/admin/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public Result<Map<String, Object>> stats() {
        return Result.success(dashboardService.stats());
    }
}

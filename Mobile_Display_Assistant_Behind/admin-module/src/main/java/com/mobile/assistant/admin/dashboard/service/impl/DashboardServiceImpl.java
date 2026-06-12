package com.mobile.assistant.admin.dashboard.service.impl;

import com.mobile.assistant.admin.config.AdminContext;
import com.mobile.assistant.admin.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public Map<String, Object> stats() {
        Map<String, Object> data = new HashMap<>();

        Integer pendingPhones = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM merchant_offer WHERE status = 4", Integer.class);
        data.put("pendingPhoneCount", pendingPhones);

        Integer pendingApplications = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM merchant_applications WHERE status = 1", Integer.class);
        data.put("pendingApplicationCount", pendingApplications);

        Integer todayProcessed = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM audit_logs WHERE DATE(created_at) = CURDATE()", Integer.class);
        data.put("todayProcessedCount", todayProcessed);

        if (AdminContext.isSuperAdmin()) {
            Integer totalUsers = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM users WHERE role = 'user'", Integer.class);
            data.put("totalUserCount", totalUsers);

            Integer totalMerchants = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM users WHERE role = 'merchant'", Integer.class);
            data.put("totalMerchantCount", totalMerchants);

            Integer totalPhones = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM merchant_offer", Integer.class);
            data.put("totalPhoneCount", totalPhones);

            Integer totalPunishments = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM punishment_records", Integer.class);
            data.put("totalPunishmentCount", totalPunishments);
        }

        return data;
    }
}

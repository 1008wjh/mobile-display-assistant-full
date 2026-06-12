package com.mobile.assistant.admin.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.admin")
public class AdminLockConfig {
    private long lockDurationSeconds = 1800;
    private int maxFailAttempts = 5;
}

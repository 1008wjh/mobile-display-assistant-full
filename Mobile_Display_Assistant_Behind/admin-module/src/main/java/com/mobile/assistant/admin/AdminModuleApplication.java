package com.mobile.assistant.admin;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.mobile.assistant.admin", "com.mobile.assistant.common"})
@MapperScan({
        "com.mobile.assistant.admin.mapper",
        "com.mobile.assistant.common.conversation.mapper",
        "com.mobile.assistant.common.im.mapper",
        "com.mobile.assistant.common.ai.mapper"
})
public class AdminModuleApplication {
    public static void main(String[] args) {
        SpringApplication.run(AdminModuleApplication.class, args);
    }
}
